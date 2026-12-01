"""Loopback-only bridge used by NgheNhac debug builds."""

import json
import threading
import time
from collections import OrderedDict
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

from result_normalizer import normalize, normalize_results
from tavily_client import SearchError, Tavily, load_key

HOST, PORT = "127.0.0.1", 8766


class SearchBridge:
    def __init__(self, provider):
        self.provider = provider
        self.cache = OrderedDict()
        self.lock = threading.Lock()

    def search(self, query, limit):
        key = (query.casefold(), limit)
        with self.lock:
            now = time.monotonic()
            cached = self.cache.get(key)
            if cached and cached[0] > now:
                return cached[1]
            raw = self.provider.search(query, limit)
            results, _ = normalize_results(query, raw["results"])
            response = {"status": "ok", "results": results}
            self.cache[key] = (now + 600, response)
            self.cache.move_to_end(key)
            if len(self.cache) > 48:
                self.cache.popitem(last=False)
            print(f"search requests={self.provider.requests} credits={self.provider.credits} results={len(results)}", flush=True)
            return response


class Handler(BaseHTTPRequestHandler):
    def setup(self):
        self.request.settimeout(8)
        super().setup()

    def log_message(self, *_args):
        pass

    def send_json(self, status, payload):
        body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Cache-Control", "no-store")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def allowed(self):
        return self.headers.get("Host") == f"{HOST}:{PORT}" and self.headers.get("Origin") is None

    def do_GET(self):
        if self.path == "/health" and self.allowed():
            self.send_json(200, {"status": "ok"})
        else:
            self.send_json(404, {"status": "error"})

    def do_POST(self):
        if self.path != "/api/soundcloud/search" or not self.allowed():
            self.send_json(404, {"status": "error"})
            return
        try:
            length = int(self.headers.get("Content-Length", "0"))
            if (not 0 < length <= 2048 or self.headers.get_content_type() != "application/json"
                    or self.headers.get("Transfer-Encoding")):
                raise ValueError
            body = json.loads(self.rfile.read(length).decode("utf-8"))
            if not isinstance(body, dict) or set(body) - {"query", "limit"}:
                raise ValueError
            query = body.get("query")
            limit = body.get("limit", 20)
            if (not isinstance(query, str) or len(query) > 160 or "://" in query
                    or any(ord(char) < 32 for char in query)
                    or not normalize(query) or type(limit) is not int or not 1 <= limit <= 20):
                raise ValueError
        except (ValueError, TimeoutError):
            self.send_json(400, {"status": "error", "error": "INVALID_QUERY"})
            return
        try:
            response = self.server.bridge.search(" ".join(query.split()), limit)
        except SearchError as error:
            print(f"search error={error.code}", flush=True)
            self.send_json(error.status, {"status": "error", "error": error.code})
            return
        self.send_json(200, {"query": query.strip(), **response})


if __name__ == "__main__":
    with ThreadingHTTPServer((HOST, PORT), Handler) as server:
        server.bridge = SearchBridge(Tavily(load_key()))
        print(f"NgheNhac search bridge http://{HOST}:{PORT}", flush=True)
        try:
            server.serve_forever()
        except KeyboardInterrupt:
            pass
