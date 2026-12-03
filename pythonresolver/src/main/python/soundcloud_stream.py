"""TASK15: public SoundCloud track -> short-lived AAC HLS playlist locator for native Media3 playback.

Scope is deliberately narrow and separate from the download-only resolver:
- single public track, exact canonical permalink, no secret token / private / playlist;
- policy BLOCK or SNIP (preview) is rejected, previews and DRM/encrypted HLS are never returned;
- only `hls_aac` transcodings (AAC in fMP4 HLS) are requested; nothing is downloaded or converted here;
- no cookies, account tokens, OAuth or login; the public web client identifier is read from SoundCloud's own
  public JavaScript by the upstream extractor and kept in process RAM only (never logged or returned).
The returned playlist URL is signed and expires; the caller keeps it in memory only.
"""
import io
import ipaddress
import json
import re
import socket
import ssl
import time
import urllib.error
import urllib.request
from urllib.parse import urlsplit, parse_qs

from yt_dlp import YoutubeDL
from yt_dlp.extractor.soundcloud import SoundcloudIE
from yt_dlp.networking.common import Response
from youtube_resolver import _clean, dependencies

_PERMALINK = re.compile(r"https://soundcloud\.com/[A-Za-z0-9_-]+/[A-Za-z0-9_-]+")
_TRANSCODING = re.compile(r"/media/soundcloud:tracks:\d+/[A-Za-z0-9-]+/stream/hls")
_RESERVED = ("sets", "tracks", "albums", "likes", "reposts", "popular-tracks")
_MEDIA_HOSTS = ("playback.media-streaming.soundcloud.cloud",)
_client_id = None  # RAM only, shared by later resolves in this process.
_tls_context = None  # TASK 18B: one verifying default context per process (CA store loaded once).


def _tls():
    global _tls_context
    if _tls_context is None:
        _tls_context = ssl.create_default_context()
    return _tls_context


class StopSource(Exception):
    def __init__(self, code):
        super().__init__(code)
        self.code = code


def canonical(page):
    if not isinstance(page, str) or not _PERMALINK.fullmatch(page) or page.split("/")[-1] in _RESERVED:
        raise StopSource("INVALID_TRACK_PERMALINK")
    return page


def media_uri(value):
    u = urlsplit(value)
    host = u.hostname or ""
    if (u.scheme != "https" or u.username or u.password or u.port not in (None, 443) or u.fragment
            or not (host in _MEDIA_HOSTS or host.endswith(".sndcdn.com")) or len(value) > 16384):
        raise StopSource("MEDIA_ORIGIN_UNSUPPORTED")
    return u


def endpoint(value):
    u = urlsplit(value)
    if u.scheme != "https" or u.username or u.password or u.port not in (None, 443):
        raise StopSource("TRANSPORT_ORIGIN_REJECTED")
    if u.hostname == "soundcloud.com":
        if u.path not in ("/", ""):
            canonical("https://soundcloud.com" + u.path)
        route = "PUBLIC_PAGE"
    elif u.hostname == "a-v2.sndcdn.com" and u.path.startswith("/assets/") and u.path.endswith(".js"):
        route = "PUBLIC_JS_CLIENT_ID"
    elif u.hostname == "api-v2.soundcloud.com":
        if u.path == "/resolve":
            route = "TRACK_METADATA"
        elif _TRANSCODING.fullmatch(u.path):
            route = "HLS_TRANSCODING"
        else:
            raise StopSource("OTHER_API_REJECTED")
    else:
        raise StopSource("TRANSPORT_ORIGIN_REJECTED")
    for item in socket.getaddrinfo(u.hostname, 443, type=socket.SOCK_STREAM):
        if not ipaddress.ip_address(item[4][0]).is_global:
            raise StopSource("PRIVATE_ENDPOINT_REJECTED")
    return route


class Redirect(urllib.request.HTTPRedirectHandler):
    max_redirections = 3
    max_repeats = 1

    def redirect_request(self, req, fp, code, msg, headers, newurl):
        endpoint(newurl)
        return super().redirect_request(req, fp, code, msg, headers, newurl)


class SafeLog:
    def __init__(self):
        self.messages = []

    def debug(self, *_):
        pass

    def warning(self, value):
        if len(self.messages) < 8:
            text = re.sub(r"(?i)(client_id|secret_token|oauth_token|signature|policy|key-pair-id)\s*[:=]\s*\S+",
                          r"\1=[REDACTED]", _clean(value))
            self.messages.append(re.sub(r"https://\S+", "[URL]", text))

    error = warning


class StreamOnlyIE(SoundcloudIE):
    """Upstream parsing of public track metadata + hls_aac transcodings, with access gates."""

    def _initialize_pre_login(self):
        global _client_id
        self._CLIENT_ID = _client_id
        if not self._CLIENT_ID:
            self._update_client_id()

    def _store_client_id(self, client_id):
        global _client_id
        _client_id = client_id

    def _extract_thumbnails(self, info):
        return []

    def _extract_info_dict(self, info, full_title=None, secret_token=None, extract_flat=False):
        page = canonical(info.get("permalink_url"))
        artwork = info.get("artwork_url") or (info.get("user") or {}).get("avatar_url")
        self._downloader.track = {
            "id": str(info.get("id")), "permalink": page, "title": str(info.get("title") or "")[:180],
            "creator": str((info.get("user") or {}).get("username") or "")[:180],
            "duration_ms": info.get("duration") if isinstance(info.get("duration"), int) else None,
            "full_duration_ms": info.get("full_duration") if isinstance(info.get("full_duration"), int) else None,
            "artwork": artwork.replace("-large.", "-t500x500.") if isinstance(artwork, str) else None,
            "policy": info.get("policy"), "public": info.get("sharing") == "public",
            "license": info.get("license")}
        if page != self._downloader.expected:
            raise StopSource("IDENTITY_MISMATCH")
        if secret_token or info.get("sharing") != "public":
            raise StopSource("PRIVATE_TRACK_REJECTED")
        if info.get("policy") == "BLOCK":
            raise StopSource("BLOCKED")
        if info.get("policy") == "SNIP":
            raise StopSource("PREVIEW_ONLY")
        if info.get("streamable") is False:
            raise StopSource("NOT_STREAMABLE")
        # Streaming never touches the original-download endpoint (that path is login-gated, see TASK 09D/09E).
        return super()._extract_info_dict(dict(info, downloadable=False), full_title, None, False)


class PublicSoundCloud(YoutubeDL):
    def __init__(self, expected, *args, **kwargs):
        self.expected, self.requests, self.track = expected, [], None
        super().__init__(*args, **kwargs)

    def urlopen(self, req):
        address = req if isinstance(req, str) else req.url
        data = None if isinstance(req, str) else req.data
        method = "GET" if isinstance(req, str) else req.method
        if method != "GET" or data:
            raise StopSource("METHOD_REJECTED")
        if len(self.requests) >= 16:
            raise StopSource("REQUEST_LIMIT")
        route = endpoint(address)
        headers = {} if isinstance(req, str) else dict(req.headers)
        headers = {k: v for k, v in headers.items()
                   if k.lower() not in ("cookie", "authorization", "proxy-authorization")}
        headers["Accept-Encoding"] = "identity"
        event = {"route": route}
        self.requests.append(event)
        opener = urllib.request.build_opener(urllib.request.ProxyHandler({}), Redirect(),
                                             urllib.request.HTTPSHandler(context=_tls()))
        try:
            with opener.open(urllib.request.Request(address, headers=headers, method=method), timeout=12) as response:
                endpoint(response.url)
                body = response.read(8 * 1024 * 1024 + 1)
                event.update(status=response.status, bytes=len(body))
                if len(body) > 8 * 1024 * 1024:
                    raise StopSource("METADATA_SIZE_LIMIT")
                return Response(io.BytesIO(body), response.url, dict(response.headers), status=response.status)
        except urllib.error.HTTPError as error:
            event["status"] = error.code
            if error.code in (401, 403) and route in ("TRACK_METADATA", "HLS_TRANSCODING"):
                # Forget a possibly stale public identifier; the caller's single bounded retry re-reads it.
                global _client_id
                _client_id = None
            if error.code == 404:
                raise StopSource("NOT_FOUND")
            raise StopSource("RATE_LIMITED" if error.code == 429 else
                             "ACCESS_DENIED" if error.code in (401, 403) else "HTTP_" + str(error.code))


def _expiry_ms(url):
    values = parse_qs(urlsplit(url).query).get("expires") or parse_qs(urlsplit(url).query).get("Expires")
    try:
        return int(values[0]) * 1000 if values else None
    except ValueError:
        return None


def resolve_stream(request_json):
    ydl, log, started = None, SafeLog(), time.monotonic()
    try:
        req = json.loads(request_json)
        if req.get("warm") is True:
            return _warm(log)
        page = canonical(req.get("page"))
        options = {"logger": log, "quiet": True, "noplaylist": True, "skip_download": True,
                   "cachedir": False, "plugin_dirs": [], "remote_components": {}, "js_runtimes": {},
                   "postprocessors": [], "socket_timeout": 12, "retries": 0, "extractor_retries": 0,
                   "check_formats": False, "allow_unplayable_formats": False,
                   "extractor_args": {"soundcloud": {"formats": ["hls_aac"]}}}
        ydl = PublicSoundCloud(page, options, auto_init=False)
        ydl.add_info_extractor(StreamOnlyIE())
        info = ydl.extract_info(page, download=False, process=False)
        track = ydl.track or {}
        if not track or str(info.get("id")) != track["id"] or info.get("_type") in (
                "playlist", "multi_video", "url", "url_transparent"):
            raise StopSource("IDENTITY_MISMATCH")
        formats = [f for f in info.get("formats") or [] if str(f.get("format_id", "")).startswith("hls_aac_")
                   and "preview" not in str(f.get("format_id")) and not f.get("has_drm")
                   and f.get("protocol") == "m3u8_native" and f.get("ext") == "m4a"]
        if not formats:
            raise StopSource("NO_FULL_AAC_HLS")
        formats.sort(key=lambda f: -(f.get("abr") or 0))
        chosen = formats[0]
        media_uri(chosen["url"])
        return json.dumps({"status": "CANDIDATE", "page": page, "generation": req.get("generation"),
                           "track": track,
                           "stream": {"url": chosen["url"], "format": chosen["format_id"],
                                      "abr": chosen.get("abr"), "codec": chosen.get("acodec"),
                                      "protocol": "HLS", "expires_at_ms": _expiry_ms(chosen["url"])},
                           "requests": ydl.requests, "warnings": log.messages, "runtime": runtime(),
                           "elapsed_ms": int((time.monotonic() - started) * 1000)})
    except Exception as error:
        code = error.code if isinstance(error, StopSource) else "EXTRACTOR_FAILED"
        message = _clean(error)
        if code == "EXTRACTOR_FAILED":
            low = message.lower()
            if "timed out" in low or "timeout" in low:
                code = "NETWORK_TIMEOUT"
            elif "429" in low:
                code = "RATE_LIMITED"
            elif "401" in low or "403" in low:
                code = "ACCESS_DENIED"
            elif "geo" in low or "not available from your location" in low:
                code = "BLOCKED"
            elif "urlopen error" in low or "name resolution" in low or "getaddrinfo" in low:
                code = "NETWORK_UNAVAILABLE"
        return json.dumps({"status": "BLOCKED", "code": code, "track": ydl.track if ydl else None,
                           "requests": ydl.requests if ydl else [], "warnings": log.messages,
                           "runtime": runtime(), "elapsed_ms": int((time.monotonic() - started) * 1000)})
    finally:
        if ydl:
            ydl.close()


def _warm(log):
    """TASK 18B: learn the public client id once per process (same PUBLIC_PAGE/PUBLIC_JS_CLIENT_ID routes as a
    resolve, RAM only). No track metadata or stream locator is requested."""
    global _client_id
    if _client_id:
        return json.dumps({"status": "WARM", "cached": True})
    ydl = None
    try:
        ydl = PublicSoundCloud("https://soundcloud.com/", {"logger": log, "quiet": True, "cachedir": False,
                                                          "plugin_dirs": [], "remote_components": {},
                                                          "js_runtimes": {}, "socket_timeout": 12, "retries": 0},
                               auto_init=False)
        ie = StreamOnlyIE()
        ydl.add_info_extractor(ie)
        ie.initialize()
        return json.dumps({"status": "WARM" if _client_id else "COLD", "requests": ydl.requests})
    except Exception as error:
        return json.dumps({"status": "COLD", "code": _clean(error)})
    finally:
        if ydl:
            ydl.close()


def runtime():
    d = dependencies()
    return {"python": d["python"], "ytdlp": d["ytdlp"], "mode": "public_hls_aac_stream",
            "cookies": False, "account_tokens": False, "client_id_source": "public first-party JS, RAM only"}
