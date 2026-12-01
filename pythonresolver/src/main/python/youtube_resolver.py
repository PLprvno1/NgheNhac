"""YouTube public-web extraction probe. No mappings, challenge solver or file download."""
import json
import re
import io
import ssl
import socket
import ipaddress
import urllib.request
import urllib.error
import importlib.util
import shutil
import sys
import time
from urllib.parse import urlsplit, parse_qs
from yt_dlp import YoutubeDL
from yt_dlp.extractor.youtube import YoutubeIE
from yt_dlp.networking.common import Response
from yt_dlp.version import __version__

def _clean(message):
    message = re.sub(r"\x1b\[[0-9;]*m", "", str(message))
    message = re.sub(r"https?://[^\s<>]+", "[URL_REMOVED]", message)
    message = re.sub(r"(?i)(cookie|authorization|po_token)\s*[:=]\s*\S+", r"\1=[REDACTED]", message)
    return message[:1200]

class ProbeLog:
    def __init__(self): self.messages = []
    def debug(self, *_): pass
    def warning(self, value):
        if len(self.messages) < 12: self.messages.append(_clean(value))
    error = warning

def _endpoint(value):
    u = urlsplit(value)
    if u.scheme != "https" or u.hostname != "www.youtube.com" or u.username or u.password or u.port not in (None, 443):
        raise ValueError("TRANSPORT_ORIGIN_REJECTED")
    # Public player JS may be read for metadata constants; it is never executed.
    if (u.path != "/watch" and not u.path.startswith("/youtubei/v1/")
            and not (u.path.startswith("/s/player/") and u.path.endswith("/base.js"))):
        raise ValueError("TRANSPORT_ROUTE_REJECTED")
    for item in socket.getaddrinfo(u.hostname, 443, type=socket.SOCK_STREAM):
        if not ipaddress.ip_address(item[4][0]).is_global:
            raise ValueError("TRANSPORT_PRIVATE_REJECTED")
    return u

class PublicRedirect(urllib.request.HTTPRedirectHandler):
    max_redirections = 3
    max_repeats = 1
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        _endpoint(newurl)
        return super().redirect_request(req, fp, code, msg, headers, newurl)

class PublicWebOnly(YoutubeDL):
    def __init__(self, *args, **kwargs):
        self.requests = []
        super().__init__(*args, **kwargs)

    def urlopen(self, req):
        address = req if isinstance(req, str) else req.url
        u = _endpoint(address)
        data = None if isinstance(req, str) else req.data
        headers = {} if isinstance(req, str) else dict(req.headers)
        # No account session, cookies, token helpers or platform auth passed from Android.
        headers = {k:v for k,v in headers.items() if k.lower() not in
                   {"cookie", "authorization", "proxy-authorization"}}
        headers["Accept-Encoding"] = "identity"
        opener = urllib.request.build_opener(urllib.request.ProxyHandler({}), PublicRedirect(),
                urllib.request.HTTPSHandler(context=ssl.create_default_context()))
        route = "WATCH" if u.path == "/watch" else "PLAYER_JS_METADATA" if u.path.startswith("/s/player/") else "PUBLIC_PLAYER_API"
        try:
            with opener.open(urllib.request.Request(address, data=data, headers=headers), timeout=12) as response:
                _endpoint(response.url)
                body = response.read(8*1024*1024+1)
                event = {"route":route,"status":response.status,"bytes":len(body)}
                if data:
                    try:
                        context = (json.loads(data).get("context") or {}).get("client") or {}
                        event["client_name"] = context.get("clientName")
                    except (ValueError, TypeError): pass
                if route == "PUBLIC_PLAYER_API":
                    try:
                        player = json.loads(body)
                        status = player.get("playabilityStatus") or {}
                        event["playability_status"] = status.get("status")
                        event["playability_reason"] = _clean(status.get("reason") or "")
                        event["response_video_id"] = (player.get("videoDetails") or {}).get("videoId")
                        streams = player.get("streamingData") or {}
                        event["formats"] = len(streams.get("formats") or [])
                        event["sabr_manifest_present"] = bool(streams.get("serverAbrStreamingUrl"))
                        event["hls_manifest_present"] = bool(streams.get("hlsManifestUrl"))
                        event["dash_manifest_present"] = bool(streams.get("dashManifestUrl"))
                        adaptive = streams.get("adaptiveFormats") or []
                        event["adaptive_formats"] = len(adaptive)
                        audio = [f for f in adaptive if str(f.get("mimeType") or "").startswith("audio/")]
                        event["audio_tracks"] = len(audio)
                        event["audio_direct_urls"] = sum(bool(f.get("url")) for f in audio)
                        event["audio_signature_ciphers"] = sum(bool(f.get("signatureCipher") or f.get("cipher")) for f in audio)
                        event["audio_n_challenges"] = sum("n" in parse_qs(urlsplit(f.get("url") or "").query) for f in audio)
                        event["audio_drm_entries"] = sum(bool(f.get("drmFamilies") or f.get("drmTrackType")) for f in audio)
                    except (ValueError, TypeError): pass
                self.requests.append(event)
                if len(body) > 8*1024*1024: raise ValueError("METADATA_SIZE_LIMIT")
                return Response(io.BytesIO(body), response.url, dict(response.headers), status=response.status)
        except urllib.error.HTTPError as error:
            self.requests.append({"route":route,"status":error.code})
            raise

def dependencies():
    return {"python":sys.version.split()[0], "ytdlp":__version__,
            "yt_dlp_ejs":importlib.util.find_spec("yt_dlp_ejs") is not None,
            "js_runtimes":{name:shutil.which(name) is not None for name in ("deno","node","quickjs","qjs","bun")},
            "policy":{"player_client":"upstream_default","player_js_metadata":True,"challenge_solver":False,"public_visitor_header":True,
                      "cookies":False,"po_token":False,"alternate_client_retry":False}}

def resolve(request_json):
    started = time.monotonic()
    log = ProbeLog()
    details = dependencies()
    ydl = None
    try:
        req = json.loads(request_json)
        vid = req.get("video_id", "")
        page = req.get("page", "")
        if not re.fullmatch(r"[A-Za-z0-9_-]{11}", vid) or page != "https://www.youtube.com/watch?v="+vid:
            return json.dumps({"status":"BLOCKED","code":"INVALID_VIDEO_URL","stage":"INPUT","dependencies":details})
        options = {"logger":log, "quiet":True, "no_warnings":False, "noplaylist":True,
            "skip_download":True, "postprocessors":[], "cachedir":False, "plugin_dirs":[],
            "remote_components":{}, "js_runtimes":{}, "socket_timeout":12, "retries":0,
            "extractor_retries":0, "check_formats":False, "allow_unplayable_formats":False, "geo_bypass":False,
            "extractor_args":{"youtube":{
                                        "skip":["hls","dash"],"fetch_pot":["never"]}}}
        ydl = PublicWebOnly(options, auto_init=False)
        ydl.add_info_extractor(YoutubeIE())
        info = ydl.extract_info(page, download=False, process=False)
        if info.get("id") != vid or info.get("_type") in ("playlist", "multi_video", "url", "url_transparent"):
            raise ValueError("IDENTITY_MISMATCH")
        formats = info.get("formats") or []
        candidates = []
        for fmt in formats:
            u = urlsplit(fmt.get("url") or "")
            if (fmt.get("vcodec") != "none" or fmt.get("has_drm") or fmt.get("protocol") not in (None, "https")
                    or fmt.get("fragments") or u.scheme != "https" or u.username or u.password
                    or not (u.hostname or "").endswith(".googlevideo.com")):
                continue
            query = parse_qs(u.query)
            if any(k in query for k in ("n", "pot", "s", "signatureCipher", "cipher", "range")):
                continue
            if fmt.get("ext") not in ("m4a","mp3","aac","webm","ogg","opus"):
                continue
            candidates.append(fmt)
        if not candidates:
            events = ydl.requests
            signatures = sum(e.get("audio_signature_ciphers", 0) for e in events)
            n_challenges = sum(e.get("audio_n_challenges", 0) for e in events)
            blocked = "PLAYER_SIGNATURE_REQUIRED" if signatures else "N_CHALLENGE_REQUIRED" if n_challenges else "NO_UNPROTECTED_DIRECT_AUDIO"
            summary = [{"id":f.get("format_id"),"ext":f.get("ext"),"protocol":f.get("protocol"),
                        "acodec":f.get("acodec"),"vcodec":f.get("vcodec")} for f in formats]
            return json.dumps({"status":"BLOCKED","code":blocked,
                "stage":"FORMAT_SELECTION","video_id":vid,"title":str(info.get("title") or "")[:180],
                "formats":len(formats),"format_summary":summary,"audio_candidates":0,"warnings":log.messages,
                "dependencies":details,"requests":ydl.requests,"elapsed_ms":int((time.monotonic()-started)*1000)})
        chosen = sorted(candidates, key=lambda f:(f.get("ext")=="m4a", f.get("abr") or 0), reverse=True)[0]
        supplied = dict(info.get("http_headers") or {})
        supplied.update(chosen.get("http_headers") or {})
        headers = {k:v for k,v in supplied.items() if k.lower() == "user-agent"}
        # This payload stays in Java RAM. Never log it or persist its locator.
        return json.dumps({"status":"CANDIDATE","stage":"DESCRIPTOR","video_id":vid,"generation":req.get("generation"),
            "descriptor_meta":{"format":chosen.get("ext"),"codec":chosen.get("acodec"),"license":info.get("license"),
                "duration":info.get("duration"),"first_party":True,"challenge_processed":False,"mapping":False},
            "descriptor":{"url":chosen["url"],"headers":headers,"format":chosen.get("ext"),"codec":chosen.get("acodec"),
                          "duration":info.get("duration"),"album":str(info.get("album") or "")[:180],"title":str(info.get("title") or vid)[:180],"creator":str(info.get("uploader") or info.get("channel") or "YouTube")[:180],"license":info.get("license")},
            "warnings":log.messages,"dependencies":details,"requests":ydl.requests})
    except Exception as error:
        message = _clean(error)
        lower = message.lower()
        code = ("ACCESS_DENIED" if any(x in lower for x in ("sign in", "403", "401", "age-restricted", "private video"))
                else "NETWORK_TIMEOUT" if "timed out" in lower
                else "NO_FORMATS" if "no video formats" in lower or "requested format" in lower
                else "EXTRACTION_FAILED")
        return json.dumps({"status":"BLOCKED","code":code,"stage":"EXTRACTOR","error":message,
            "warnings":log.messages,"dependencies":details,"requests":ydl.requests if ydl else [],
            "elapsed_ms":int((time.monotonic()-started)*1000)})
    finally:
        if ydl: ydl.close()
