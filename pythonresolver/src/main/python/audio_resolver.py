"""Pinned, metadata-only CCC resolver. No downloader/postprocessor/account access."""
import json
import socket
import ipaddress
import io
import ssl
import urllib.request
from yt_dlp.networking.common import Response
from urllib.parse import urlsplit
from yt_dlp import YoutubeDL
from yt_dlp.extractor.ccc import CCCIE
from yt_dlp.version import __version__

PAGE = "https://media.ccc.de/v/gpn21-6-lightningtalks"
AUTH = "CCC:GPN21:6:CC-BY-4.0"
SLUG = "gpn21-6-lightningtalks"
LIMIT = 200 * 1024 * 1024

class ResolverFailure(Exception):
    pass

class QuietLog:
    def debug(self, *_): pass
    def warning(self, *_): pass
    def error(self, *_): pass

def _https(value, hosts):
    u = urlsplit(value)
    if (u.scheme != "https" or u.hostname not in hosts or u.username or u.password
            or u.port not in (None, 443) or u.query or u.fragment):
        raise ResolverFailure("DESCRIPTOR_INVALID")
    return u

def _public(host):
    # Only the pinned official metadata host is contacted by this extractor.
    for item in socket.getaddrinfo(host, 443, type=socket.SOCK_STREAM):
        if not ipaddress.ip_address(item[4][0]).is_global:
            raise ResolverFailure("SOURCE_REJECTED")

class MetadataRedirect(urllib.request.HTTPRedirectHandler):
    max_redirections = 4
    max_repeats = 1

    def redirect_request(self, req, fp, code, msg, headers, newurl):
        target = _https(newurl, {"media.ccc.de"})
        _public(target.hostname)
        return super().redirect_request(req, fp, code, msg, headers, newurl)

class SingleCCC(YoutubeDL):
    def urlopen(self, req):
        # Metadata transport only. Every hop is checked BEFORE a request; Java downloads audio.
        address = req if isinstance(req, str) else req.url
        target = _https(address, {"media.ccc.de"})
        if target.path != "/v/" + SLUG and not (
                target.path.startswith("/public/events/") and target.path.rsplit("/", 1)[-1].isdigit()):
            raise ResolverFailure("SOURCE_REJECTED")
        _public(target.hostname)
        opener = urllib.request.build_opener(urllib.request.ProxyHandler({}), MetadataRedirect(),
                urllib.request.HTTPSHandler(context=ssl.create_default_context()))
        headers = {"User-Agent": "NgheNhac/1.0 (CCC metadata resolver)", "Accept-Encoding": "identity"}
        with opener.open(urllib.request.Request(address, headers=headers), timeout=12) as response:
            _https(response.url, {"media.ccc.de"})
            payload = response.read(2 * 1024 * 1024 + 1)
            if len(payload) > 2 * 1024 * 1024:
                raise ResolverFailure("SIZE_LIMIT")
            return Response(io.BytesIO(payload), response.url, dict(response.headers), status=response.status)

    def process_ie_result(self, result, download=True, extra_info=None):
        if result.get("_type") in {"playlist", "multi_video", "compat_list", "url", "url_transparent"}:
            raise ResolverFailure("UNSUPPORTED")
        if result.get("is_live"):
            raise ResolverFailure("UNSUPPORTED")
        return super().process_ie_result(result, download, extra_info)

def _options():
    return {"quiet": True, "no_warnings": True, "logger": QuietLog(),
            "noplaylist": True, "skip_download": True, "postprocessors": [],
            "socket_timeout": 12, "retries": 0, "extractor_retries": 0,
            "fragment_retries": 0, "cachedir": False, "plugin_dirs": [],
            "remote_components": {}, "js_runtimes": {}, "check_formats": False,
            "format": "bestaudio[ext=mp3]/bestaudio[ext=m4a]/bestaudio[ext=aac]/bestaudio[ext=ogg]/bestaudio[ext=flac]/bestaudio[ext=wav]"}

def runtime_status():
    import sys
    with SingleCCC(_options(), auto_init=False) as ydl:
        ydl.add_info_extractor(CCCIE())
        initialized = True
    return json.dumps({"python": sys.version.split()[0], "ytdlp": __version__,
                       "hello": 2 + 3, "youtube_dl": initialized})

def resolve(request_json):
    try:
        request = json.loads(request_json)
        if request.get("page") != PAGE or request.get("authorization") != AUTH:
            raise ResolverFailure("AUTHORIZATION_REQUIRED")
        if request.get("content") != SLUG or request.get("provider") != "CCC":
            raise ResolverFailure("UNSUPPORTED")
        with SingleCCC(_options(), auto_init=False) as ydl:
            ydl.add_info_extractor(CCCIE())
            info = ydl.extract_info(PAGE, download=False)
        if info.get("display_id") != SLUG or not str(info.get("id", "")).isdigit():
            raise ResolverFailure("IDENTITY_MISMATCH")
        if info.get("vcodec") != "none" or info.get("protocol") != "https":
            raise ResolverFailure("UNSUPPORTED_FORMAT")
        ext = info.get("ext")
        if ext not in {"mp3", "m4a", "aac", "ogg", "flac", "wav"}:
            raise ResolverFailure("UNSUPPORTED_FORMAT")
        direct = info.get("url", "")
        _https(direct, {"cdn.media.ccc.de"})
        # CCC reports rounded file size; do not mislabel it as a Content-Length.
        if info.get("filesize") and info["filesize"] > LIMIT:
            raise ResolverFailure("SIZE_LIMIT")
        duration = info.get("duration")
        codec = info.get("acodec")
        if codec in (None, "none"): codec = None
        return json.dumps({"request": request["request"], "generation": request["generation"],
             "provider": "CCC", "content": SLUG, "page": PAGE, "authorization": AUTH,
             "extractor_id": str(info["id"]), "title": str(info.get("title") or "Lightningtalks")[:180],
             "creator": str(info.get("creator") or "Entropia / CCC")[:180],
             "url": direct, "format": ext, "codec": codec, "duration": duration,
             "content_length": None, "expiry": None, "headers": {},
             "license": "CC BY 4.0"})
    except ResolverFailure as error:
        return json.dumps({"error": str(error)})
    except (socket.timeout, TimeoutError):
        return json.dumps({"error": "TIMEOUT"})
    except Exception:
        # Extractor exceptions can contain URLs/headers: never propagate raw strings.
        return json.dumps({"error": "EXTRACTION_FAILED"})
