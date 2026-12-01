"""Single public track, uploader-enabled original download only. No stream fallback."""
import io
import json
import re
import ssl
import socket
import ipaddress
import time
import urllib.request
import urllib.error
from urllib.parse import urlsplit
from yt_dlp import YoutubeDL
from yt_dlp.extractor.soundcloud import SoundcloudIE
from yt_dlp.networking.common import Response
from youtube_resolver import _clean, dependencies

class StopSource(Exception):
    def __init__(self, code): self.code = code

def canonical(page):
    if not isinstance(page, str) or not re.fullmatch(r"https://soundcloud\.com/[A-Za-z0-9_-]+/[A-Za-z0-9_-]+", page):
        raise StopSource("INVALID_TRACK_PERMALINK")
    if page.split("/")[-1] in ("sets", "tracks", "albums", "likes", "reposts"):
        raise StopSource("PLAYLIST_OR_PROFILE_REJECTED")
    return page

def media_uri(value):
    u = urlsplit(value)
    if (u.scheme != "https" or not (u.hostname or "").endswith(".sndcdn.com")
            or u.username or u.password or u.port not in (None, 443) or u.fragment
            or not u.path or len(value) > 16384):
        raise StopSource("MEDIA_ORIGIN_UNSUPPORTED")
    return u

def endpoint(value, method):
    u = urlsplit(value)
    if u.scheme != "https" or u.username or u.password or u.port not in (None, 443):
        raise StopSource("TRANSPORT_ORIGIN_REJECTED")
    if u.hostname == "soundcloud.com":
        if u.path != "/": canonical("https://soundcloud.com" + u.path)
        route = "PUBLIC_PAGE"
    elif u.hostname == "a-v2.sndcdn.com" and u.path.startswith("/assets/") and u.path.endswith(".js"):
        route = "PUBLIC_JS_CLIENT_ID"
    elif u.hostname == "api-v2.soundcloud.com":
        if u.path == "/resolve": route = "TRACK_METADATA"
        elif re.fullmatch(r"/tracks/\d+/download", u.path): route = "ORIGINAL_DOWNLOAD_API"
        else: raise StopSource("STREAM_OR_OTHER_API_REJECTED")
    elif method == "HEAD":
        media_uri(value)
        route = "ORIGINAL_MEDIA_HEAD"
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
        endpoint(newurl, req.get_method())
        return super().redirect_request(req, fp, code, msg, headers, newurl)

class SafeLog:
    def __init__(self): self.messages = []
    def debug(self, *_): pass
    def warning(self, value):
        if len(self.messages) < 8:
            self.messages.append(re.sub(r"(?i)(client_id|secret_token|oauth_token)\s*[:=]\s*\S+", r"\1=[REDACTED]", _clean(value)))
    error = warning

class DownloadOnlyIE(SoundcloudIE):
    """Use upstream parsing/original format extraction, without access-denial retries."""
    def _extract_thumbnails(self, info):
        return []  # No cover request is needed for a download descriptor.

    def _call_api(self, *args, **kwargs):
        query = dict(kwargs.get("query") or {})
        query["client_id"] = self._CLIENT_ID
        kwargs["query"] = query
        return self._download_json(*args, **kwargs)

    def _extract_info_dict(self, info, full_title=None, secret_token=None, extract_flat=False):
        page = canonical(info.get("permalink_url"))
        self._downloader.track = {
            "id": str(info.get("id")), "permalink": page, "title": str(info.get("title") or "")[:180],
            "creator": str((info.get("user") or {}).get("username") or "")[:180],
            "license": info.get("license"), "downloadable": info.get("downloadable") is True,
            "has_downloads_left": info.get("has_downloads_left") is True,
            "policy": info.get("policy"), "public": info.get("sharing") == "public"}
        if page != self._downloader.expected: raise StopSource("IDENTITY_MISMATCH")
        if secret_token or info.get("sharing") != "public": raise StopSource("PRIVATE_TRACK_REJECTED")
        if info.get("policy") in ("BLOCK", "SNIP"): raise StopSource("BLOCKED_OR_PREVIEW")
        if info.get("downloadable") is not True: raise StopSource("UPLOADER_DOWNLOAD_DISABLED")
        if info.get("has_downloads_left") is not True: raise StopSource("DOWNLOAD_LIMIT_REACHED")
        # formats=download in options prevents all progressive/HLS streaming requests.
        return super()._extract_info_dict(info, full_title, None, False)

class PublicSoundCloud(YoutubeDL):
    def __init__(self, expected, *args, **kwargs):
        self.expected, self.requests, self.track = expected, [], None
        super().__init__(*args, **kwargs)

    def urlopen(self, req):
        address = req if isinstance(req, str) else req.url
        data = None if isinstance(req, str) else req.data
        method = "GET" if isinstance(req, str) else req.method
        if method not in ("GET", "HEAD") or data: raise StopSource("METHOD_REJECTED")
        if len(self.requests) >= 16: raise StopSource("REQUEST_LIMIT")
        route = endpoint(address, method)
        headers = {} if isinstance(req, str) else dict(req.headers)
        headers = {k:v for k,v in headers.items() if k.lower() not in
                   ("cookie", "authorization", "proxy-authorization")}
        headers["Accept-Encoding"] = "identity"
        event = {"route": route, "method": method}
        self.requests.append(event)
        opener = urllib.request.build_opener(urllib.request.ProxyHandler({}), Redirect(),
                    urllib.request.HTTPSHandler(context=ssl.create_default_context()))
        try:
            with opener.open(urllib.request.Request(address, headers=headers, method=method), timeout=12) as response:
                endpoint(response.url, method)
                body = b"" if method == "HEAD" else response.read(8*1024*1024+1)
                event.update(status=response.status, bytes=len(body))
                if len(body) > 8*1024*1024: raise StopSource("METADATA_SIZE_LIMIT")
                return Response(io.BytesIO(body), response.url, dict(response.headers), status=response.status)
        except urllib.error.HTTPError as error:
            event["status"] = error.code
            # Do not let yt-dlp turn original HTTP401 into stream fallback.
            raise StopSource("ORIGINAL_REQUIRES_AUTH" if route == "ORIGINAL_DOWNLOAD_API" and error.code == 401
                             else "ACCESS_DENIED" if error.code in (401, 403)
                             else "RATE_LIMITED" if error.code == 429 else "HTTP_" + str(error.code))

def resolve(request_json):
    ydl, log, started = None, SafeLog(), time.monotonic()
    try:
        req = json.loads(request_json)
        page = canonical(req.get("page"))
        options = {"logger":log, "quiet":True, "noplaylist":True, "skip_download":True,
            "cachedir":False, "plugin_dirs":[], "remote_components":{}, "js_runtimes":{},
            "postprocessors":[], "socket_timeout":12, "retries":0, "extractor_retries":0,
            "check_formats":False, "allow_unplayable_formats":False,
            "extractor_args":{"soundcloud":{"formats":["download"]}}}
        ydl = PublicSoundCloud(page, options, auto_init=False)
        ydl.add_info_extractor(DownloadOnlyIE())
        info = ydl.extract_info(page, download=False, process=False)
        track = ydl.track or {}
        if not track or str(info.get("id")) != track["id"] or info.get("_type") in ("playlist", "multi_video", "url", "url_transparent"):
            raise StopSource("IDENTITY_MISMATCH")
        formats = [f for f in info.get("formats") or [] if f.get("format_id") == "download"
                   and not f.get("has_drm") and not f.get("fragments")
                   and f.get("protocol") in (None, "http", "https")
                   and f.get("ext") in ("mp3","wav","m4a","aac","flac","ogg","opus")]
        if not formats: raise StopSource("NO_ORIGINAL_DOWNLOAD")
        chosen = formats[0]
        media_uri(chosen["url"])
        supplied = dict(info.get("http_headers") or {})
        supplied.update(chosen.get("http_headers") or {})
        return json.dumps({"status":"CANDIDATE","stage":"DESCRIPTOR","page":page,"generation":req.get("generation"),
            "track":track,"descriptor":{"url":chosen["url"],"format":chosen["ext"],
                "title":track["title"],"creator":track["creator"],"album":str(info.get("album") or "")[:180],
                "license":track.get("license") or "Uploader enabled original download",
                "track_id":track["id"],
                "headers":{k:v for k,v in supplied.items() if k.lower() == "user-agent"}},
            "requests":ydl.requests,"warnings":log.messages,"runtime":runtime(),
            "elapsed_ms":int((time.monotonic()-started)*1000)})
    except Exception as error:
        code = error.code if isinstance(error, StopSource) else "EXTRACTOR_FAILED"
        message = _clean(error)
        if code == "EXTRACTOR_FAILED" and "timed out" in message.lower(): code = "NETWORK_TIMEOUT"
        return json.dumps({"status":"BLOCKED","stage":"SOURCE","code":code,
            "error":message if not isinstance(error, StopSource) else code,
            "track":ydl.track if ydl else None, "requests":ydl.requests if ydl else [],
            "warnings":log.messages,"runtime":runtime(),"elapsed_ms":int((time.monotonic()-started)*1000)})
    finally:
        if ydl: ydl.close()

def runtime():
    d = dependencies()
    return {"python":d["python"],"ytdlp":d["ytdlp"],"original_only":True,"stream_fallback":False,
            "cookies":False,"account_tokens":False,"client_id_source":"public first-party JS, RAM only"}
