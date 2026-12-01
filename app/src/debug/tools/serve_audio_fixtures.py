"""Serve generated audio fixtures over loopback for the NgheNhac debug PoCs."""

import re
import subprocess
import tempfile
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path


def generate(directory, filename, frequency, seconds, *encoding):
    path = Path(directory) / filename
    subprocess.run([
        "ffmpeg", "-nostdin", "-hide_banner", "-loglevel", "error",
        "-f", "lavfi", "-i", f"sine=frequency={frequency}:sample_rate=44100",
        "-t", str(seconds), *encoding, str(path),
    ], check=True)
    return path


def serve(files):
    class Handler(BaseHTTPRequestHandler):
        def do_GET(self):
            fixture = files.get(self.path)
            if fixture is None:
                self.send_error(404)
                return
            path, mime_type = fixture
            length = path.stat().st_size
            start, end = 0, length - 1
            byte_range = self.headers.get("Range")
            if byte_range:
                match = re.fullmatch(r"bytes=(\d+)-(\d*)", byte_range)
                if not match:
                    self.send_error(416)
                    return
                start = int(match[1])
                end = min(end, int(match[2])) if match[2] else end
                if start > end:
                    self.send_response(416)
                    self.send_header("Content-Range", f"bytes */{length}")
                    self.end_headers()
                    return

            self.send_response(206 if byte_range else 200)
            self.send_header("Accept-Ranges", "bytes")
            self.send_header("Content-Type", mime_type)
            self.send_header("Content-Length", str(end - start + 1))
            if byte_range:
                self.send_header("Content-Range", f"bytes {start}-{end}/{length}")
            self.end_headers()
            sent = 0
            try:
                with path.open("rb") as audio:
                    audio.seek(start)
                    remaining = end - start + 1
                    while remaining:
                        chunk = audio.read(min(4096, remaining))
                        self.wfile.write(chunk)
                        sent += len(chunk)
                        remaining -= len(chunk)
                        time.sleep(0.05)
            except (BrokenPipeError, ConnectionResetError, ConnectionAbortedError):
                pass
            finally:
                print(f"{self.path}: offset={start} bytes_sent={sent} total={length}", flush=True)

    with ThreadingHTTPServer(("127.0.0.1", 8765), Handler) as server:
        print("Serving audio fixtures on 127.0.0.1:8765", flush=True)
        server.serve_forever()


if __name__ == "__main__":
    with tempfile.TemporaryDirectory(prefix="nghenhac-04b-") as directory:
        serve({
            "/short.mp3": (generate(directory, "short.mp3", 330, 36, "-b:a", "128k"), "audio/mpeg"),
            "/long.mp3": (generate(directory, "long.mp3", 440, 150, "-b:a", "128k"), "audio/mpeg"),
            "/fixture.m4a": (generate(directory, "fixture.m4a", 330, 36,
                                     "-c:a", "aac", "-b:a", "128k", "-movflags", "+faststart"), "audio/mp4"),
            "/fixture.webm": (generate(directory, "fixture.webm", 440, 150,
                                      "-c:a", "libopus", "-b:a", "96k"), "audio/webm"),
        })
