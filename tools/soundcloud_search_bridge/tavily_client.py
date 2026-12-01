"""Tavily REST client with a free-plan budget guard."""

import json
import os
import socket
import time
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import HTTPRedirectHandler, Request, build_opener

BASE_URL = "https://api.tavily.com"


class SearchError(Exception):
    def __init__(self, code, status):
        super().__init__(code)
        self.code = code
        self.status = status


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


def load_key():
    value = os.environ.get("TAVILY_API_KEY", "").strip()
    path = Path(__file__).with_name(".env")
    if not value and path.is_file():
        for line in path.read_text(encoding="utf-8-sig").splitlines():
            name, equal, configured = line.partition("=")
            if equal and name.strip() == "TAVILY_API_KEY":
                return configured.strip().strip('"\'')
    return value


class Tavily:
    def __init__(self, key):
        self.key = key
        self.opener = build_opener(NoRedirect())
        self.remaining = 0
        self.checked_at = None
        self.requests = 0
        self.credits = 0

    def request(self, path, payload=None):
        if not self.key:
            raise SearchError("API_KEY_MISSING", 503)
        headers = {"Authorization": f"Bearer {self.key}", "Accept": "application/json"}
        data = None
        if payload is not None:
            headers["Content-Type"] = "application/json"
            data = json.dumps(payload).encode("utf-8")
        try:
            with self.opener.open(Request(BASE_URL + path, data, headers), timeout=10) as response:
                value = json.loads(response.read(1_048_577).decode("utf-8"))
                if not isinstance(value, dict):
                    raise ValueError
                return value
        except HTTPError as error:
            code = error.code
            message = error.read(4096).decode("utf-8", "replace").lower()
            error.close()
            if code == 432 or code == 429 and any(term in message for term in ("credit", "quota", "usage limit")):
                raise SearchError("QUOTA_EXCEEDED", 429) from None
            if code == 429:
                raise SearchError("RATE_LIMITED", 429) from None
            if code in (401, 403):
                raise SearchError("API_KEY_INVALID", 503) from None
            raise SearchError("NETWORK_ERROR", 502) from None
        except (TimeoutError, socket.timeout):
            raise SearchError("TIMEOUT", 504) from None
        except URLError as error:
            code = "TIMEOUT" if isinstance(error.reason, TimeoutError) else "NETWORK_ERROR"
            raise SearchError(code, 504 if code == "TIMEOUT" else 502) from None
        except (OSError, ValueError):
            raise SearchError("NETWORK_ERROR", 502) from None

    def usage(self):
        return self.request("/usage")

    def search(self, query, limit=20):
        now = time.monotonic()
        if self.checked_at is None or now - self.checked_at > 120:
            usage = self.usage()
            account = usage.get("account") or {}
            key = usage.get("key") or {}
            if (str(account.get("current_plan", "")).casefold() not in {"researcher", "free"}
                    or account.get("paygo_limit") not in (0, None)
                    or account.get("paygo_usage") != 0
                    or type(account.get("plan_usage")) is not int
                    or type(account.get("plan_limit")) is not int):
                raise SearchError("FREE_PLAN_REQUIRED", 503)
            self.remaining = account["plan_limit"] - account["plan_usage"]
            if type(key.get("limit")) is int and type(key.get("usage")) is int:
                self.remaining = min(self.remaining, key["limit"] - key["usage"])
            self.checked_at = now
        if self.remaining < 1:
            raise SearchError("QUOTA_EXCEEDED", 429)
        self.remaining -= 1
        self.requests += 1
        response = self.request("/search", {
            "query": query, "search_depth": "basic", "max_results": limit,
            "include_domains": ["soundcloud.com"], "include_domains_mode": "restrict",
            "auto_parameters": False, "include_answer": False, "include_raw_content": False,
            "include_usage": True,
        })
        credits = (response.get("usage") or {}).get("credits")
        if type(credits) is int:
            self.remaining -= max(0, credits - 1)
            self.credits += credits
        if not isinstance(response.get("results"), list):
            raise SearchError("INVALID_RESULT", 502)
        return response
