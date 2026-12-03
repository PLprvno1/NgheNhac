"""Compare single-GET vs 10 MiB Range-chunk throughput for a public YouTube audio format (no URL printed)."""
import json, sys, time, urllib.request
from urllib.parse import urlsplit, parse_qs
from yt_dlp import YoutubeDL

vid = sys.argv[1]
opts = {"quiet": True, "no_warnings": True, "cachedir": False, "skip_download": True,
        "extractor_args": {"youtube": {"skip": ["hls", "dash"], "fetch_pot": ["never"]}}}
with YoutubeDL(opts) as y:
    info = y.extract_info("https://www.youtube.com/watch?v=" + vid, download=False, process=False)
cands = []
for f in info.get("formats") or []:
    u = urlsplit(f.get("url") or "")
    q = parse_qs(u.query)
    if f.get("vcodec") == "none" and f.get("protocol") in (None, "https") and not any(k in q for k in ("n", "pot", "s", "range")):
        cands.append(f)
if not cands:
    print(json.dumps({"error": "no unprotected audio", "formats": len(info.get("formats") or [])})); sys.exit()
f = sorted(cands, key=lambda f: (f.get("ext") == "m4a", f.get("abr") or 0), reverse=True)[0]
url, ua = f["url"], (info.get("http_headers") or {}).get("User-Agent", "Mozilla/5.0")
size = f.get("filesize") or int(parse_qs(urlsplit(url).query).get("clen", ["0"])[0])
res = {"format": f.get("format_id"), "ext": f.get("ext"), "abr": f.get("abr"), "size_bytes": size,
       "duration_s": info.get("duration")}

def get(rng=None, limit=None, budget=None):
    h = {"User-Agent": ua, "Accept-Encoding": "identity"}
    if rng: h["Range"] = rng
    t = time.monotonic(); n = 0
    with urllib.request.urlopen(urllib.request.Request(url, headers=h), timeout=20) as r:
        status = r.status
        while True:
            b = r.read(256 * 1024)
            if not b: break
            n += len(b)
            if limit and n >= limit: break
            if budget and time.monotonic() - t > budget: break
    return status, n, time.monotonic() - t

s, n, dt = get(budget=float(sys.argv[2]) if len(sys.argv) > 2 else 30)
res["single_get"] = {"status": s, "bytes": n, "seconds": round(dt, 1), "KiBps": int(n / dt / 1024)}
CH = 10 << 20
t = time.monotonic(); total = 0; chunks = 0
for start in range(0, size, CH):
    s, n, _ = get(rng=f"bytes={start}-{min(start + CH, size) - 1}")
    total += n; chunks += 1
dt = time.monotonic() - t
res["range_chunks"] = {"status": s, "chunks": chunks, "bytes": total, "seconds": round(dt, 1), "KiBps": int(total / dt / 1024),
                       "complete": total == size}
print(json.dumps(res))
