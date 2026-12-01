"""Canonical public SoundCloud links and lightweight search ranking."""

import math
import re
import unicodedata
from urllib.parse import unquote, urlsplit


def canonical(url):
    if not isinstance(url, str) or len(url) > 1024:
        return None
    try:
        parts = urlsplit(url)
        if (parts.scheme != "https" or parts.netloc.lower() not in
                {"soundcloud.com", "www.soundcloud.com", "m.soundcloud.com"}):
            return None
        if not re.fullmatch(r"/[a-zA-Z0-9_-]+/(?:sets/)?[a-zA-Z0-9_-]+/?", parts.path):
            return None
        owner, *path = parts.path.strip("/").split("/")
        if owner.lower() in {"discover", "search", "charts", "you", "stream", "tags", "pages", "settings"}:
            return None
        if len(path) == 1 and path[0].lower() in {
            "sets", "tracks", "albums", "popular-tracks", "reposts", "likes", "followers", "following", "comments"
        }:
            return None
        if parts.query and not all(re.fullmatch(
                r"(?:si|ref|p|c|in|in_system_playlist|utm_source|utm_medium|utm_campaign|utm_content|utm_term)=[\w.%+~:/-]*",
                value, flags=re.ASCII) for value in parts.query.split("&")):
            return None
        return "https://soundcloud.com" + parts.path.rstrip("/")
    except ValueError:
        return None


def normalize(value):
    value = unicodedata.normalize("NFD", value.casefold().replace("đ", "d"))
    unaccented = "".join(c for c in value if not unicodedata.combining(c))
    return " ".join(re.findall(r"[^\W_]+", unaccented))


def make_result(link, raw):
    title = " ".join(raw["title"].split()) if isinstance(raw.get("title"), str) else ""
    has_byline = title.casefold().startswith(("stream ", "listen to "))
    title = re.sub(r"\s*(?:[-–|]\s*SoundCloud\s*)$", "", title, flags=re.I)
    title = re.sub(r"\s*(?:\|\s*)?Listen(?: online| to .+)? for free(?: on SoundCloud)?[. …]*$",
                   "", title, flags=re.I)
    title = re.sub(r"^Stream\s+", "", title, flags=re.I).strip(" |")
    uploader = ""
    if has_byline and " by " in title:
        candidate, author = title.rsplit(" by ", 1)
        if (candidate and author and not author.endswith(("...", "…"))
                and all(candidate.count(left) == candidate.count(right)
                        for left, right in (("(", ")"), ("[", "]")))):
            title, uploader = candidate, author
    if not title or re.search(r"(?i)tvly-[a-z0-9_-]+", title + uploader):
        return None
    kind = "playlist" if "/sets/" in link else "track"
    tokens = normalize(title).split()
    version = next((label for label in ("remix", "cover", "live", "instrumental", "original")
                    if label in tokens), "")
    score = raw.get("score")
    if not isinstance(score, (int, float)) or not math.isfinite(score):
        score = None
    return {"permalink": link, "title": title[:200], "uploader": uploader[:100],
            "type": kind, "version": version, "score": score}


def rank_key(query, row):
    title = normalize(row["title"])
    owner = unquote(urlsplit(row["permalink"]).path.split("/")[1])
    artist = normalize(row["uploader"] + " " + owner)
    keywords = set(query.split())
    coverage = len(keywords & set((title + " " + artist).split())) / len(keywords)
    return (title == query, coverage, f" {query} " in f" {title} ",
            f" {query} " in f" {artist} ", row["type"] == "track", row["score"] or 0)


def normalize_results(query, raw_results):
    stats = {"raw": len(raw_results), "tracks": 0, "playlists": 0,
             "duplicates": 0, "invalid": 0, "no_keyword_overlap": 0}
    rows = {}
    for raw in raw_results:
        if not isinstance(raw, dict):
            stats["invalid"] += 1
            continue
        link = canonical(raw.get("url"))
        result = make_result(link, raw) if link else None
        if not result:
            stats["invalid"] += 1
            continue
        if link in rows:
            stats["duplicates"] += 1
            if (result["score"] or 0) <= (rows[link]["score"] or 0):
                continue
        rows[link] = result
    term = normalize(query)
    ranked = sorted(rows.values(), key=lambda row: rank_key(term, row), reverse=True)
    for row in ranked:
        stats[row["type"] + "s"] += 1
        if rank_key(term, row)[1] == 0:
            stats["no_keyword_overlap"] += 1
    return ranked, stats
