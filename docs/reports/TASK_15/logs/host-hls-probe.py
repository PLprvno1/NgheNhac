"""TASK15 experiment: inspect SoundCloud transcodings via yt-dlp (public tracks only).
Prints redacted summary; never prints client_id, signed URLs or tokens."""
import json, re, sys, time, urllib.request
from urllib.parse import urlsplit
from yt_dlp import YoutubeDL

def redact(u):
    p = urlsplit(u)
    return f"{p.scheme}://{p.hostname}{p.path[:40]}...(query {len(p.query)} chars)"

def fetch(url, limit=4 * 1024 * 1024):
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
    with urllib.request.urlopen(req, timeout=15) as r:
        return r.status, r.headers.get("Content-Type"), r.read(limit)

def probe(page):
    out = {"page": page}
    t0 = time.monotonic()
    with YoutubeDL({"quiet": True, "no_warnings": True, "skip_download": True, "cachedir": False}) as ydl:
        info = ydl.extract_info(page, download=False)
    out["resolve_ms"] = int((time.monotonic() - t0) * 1000)
    out.update(id=info.get("id"), title=info.get("title"), duration=info.get("duration"),
               license=info.get("license"))
    fmts = []
    for f in info.get("formats") or []:
        fmts.append({k: f.get(k) for k in ("format_id", "protocol", "ext", "acodec", "abr", "has_drm")})
    out["formats"] = fmts
    hls = [f for f in info.get("formats") or [] if f.get("protocol") == "m3u8_native" and not f.get("has_drm")]
    hls.sort(key=lambda f: (f.get("acodec") != "aac" and f.get("ext") != "m4a", -(f.get("abr") or 0)))
    if hls:
        f = hls[0]
        out["chosen"] = f["format_id"]
        out["chosen_url"] = redact(f["url"])
        st, ct, body = fetch(f["url"])
        text = body.decode("utf-8", "replace")
        segs = re.findall(r"#EXTINF:([\d.]+)", text)
        out["manifest"] = {"status": st, "content_type": ct, "segments": len(segs),
                           "total_s": round(sum(map(float, segs)), 1),
                           "encrypted": "#EXT-X-KEY" in text and "METHOD=NONE" not in text,
                           "map": "#EXT-X-MAP" in text, "endlist": "#EXT-X-ENDLIST" in text}
        first = next((l for l in text.splitlines() if l and not l.startswith("#")), None)
        m = re.search(r'#EXT-X-MAP:URI="([^"]+)"', text)
        for name, u in (("init", m.group(1) if m else None), ("seg0", first)):
            if u:
                if not u.startswith("http"):
                    u = f["url"].rsplit("/", 1)[0] + "/" + u
                s2, c2, b2 = fetch(u, 512 * 1024)
                out[name] = {"status": s2, "content_type": c2, "bytes": len(b2), "head": b2[:12].hex()}
        exp = re.search(r"Expires=(\d+)|expires=(\d+)", f["url"])
        if exp:
            out["url_expires_in_s"] = int(exp.group(1) or exp.group(2)) - int(time.time())
    return out

if __name__ == "__main__":
    for page in sys.argv[1:]:
        try:
            print(json.dumps(probe(page), ensure_ascii=False, indent=1))
        except Exception as e:
            msg = re.sub(r"client_id=\w+", "client_id=[REDACTED]", str(e))
            print(json.dumps({"page": page, "error": type(e).__name__, "message": msg[:300]}))
