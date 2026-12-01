import unittest
from unittest.mock import Mock

from result_normalizer import canonical, normalize_results
from server import SearchBridge
from tavily_client import SearchError, Tavily


class SearchTests(unittest.TestCase):
    def test_public_permalink_only(self):
        self.assertEqual("https://soundcloud.com/artist/song",
                         canonical("https://m.soundcloud.com/artist/song?si=demo"))
        self.assertEqual("https://soundcloud.com/artist/sets/mix",
                         canonical("https://soundcloud.com/artist/sets/mix"))
        for link in ("https://soundcloud.com/artist", "https://soundcloud.com/artist/tracks",
                     "https://soundcloud.com/discover/music", "https://soundcloud.com/artist/song/s-private",
                     "https://soundcloud.com/artist/song?secret_token=private",
                     "https://soundcloud.com.evil.example/artist/song", "https://someone@soundcloud.com/artist/song"):
            self.assertIsNone(canonical(link), link)

    def test_exact_accented_title_and_duplicate_handling(self):
        rows, counts = normalize_results("noi nay co anh", [
            {"url": "https://soundcloud.com/a/cover", "title": "Nơi Này Có Anh (Cover)", "score": .99},
            {"url": "https://soundcloud.com/a/original", "title": "Stream Nơi Này Có Anh by Artist - SoundCloud", "score": .25},
            {"url": "https://m.soundcloud.com/a/original?si=x", "title": "Nơi Này Có Anh by Artist", "score": .2},
            {"url": "https://soundcloud.com/a", "title": "Artist", "score": 1},
        ])
        self.assertEqual([row["title"] for row in rows], ["Nơi Này Có Anh", "Nơi Này Có Anh (Cover)"])
        self.assertEqual(rows[1]["version"], "cover")
        self.assertEqual(rows[0]["uploader"], "Artist")
        self.assertEqual((counts["duplicates"], counts["invalid"]), (1, 1))

    def test_free_guard_refuses_chargeable_plan_and_exhausted_quota(self):
        for account, code in [
            ({"current_plan": "Project", "plan_limit": 1000, "plan_usage": 0, "paygo_usage": 0}, "FREE_PLAN_REQUIRED"),
            ({"current_plan": "Researcher", "plan_limit": 1000, "plan_usage": 0, "paygo_usage": 0,
              "paygo_limit": 50}, "FREE_PLAN_REQUIRED"),
            ({"current_plan": "Researcher", "plan_limit": 1000, "plan_usage": 1000, "paygo_usage": 0},
             "QUOTA_EXCEEDED"),
        ]:
            client = Tavily("unused")
            client.request = Mock(return_value={"account": account, "key": {}})
            with self.assertRaises(SearchError) as error:
                client.search("demo")
            self.assertEqual(error.exception.code, code)
            client.request.assert_called_once_with("/usage")

    def test_producer_credit_inside_title_is_not_an_uploader(self):
        rows, _ = normalize_results("EMBIETMA", [{
            "url": "https://soundcloud.com/hieuthuhai/embietma",
            "title": "Stream EMBIETMA (prod. by GC) - SoundCloud",
        }])
        self.assertEqual(rows[0]["title"], "EMBIETMA (prod. by GC)")
        self.assertEqual(rows[0]["uploader"], "")

    def test_cache_reuses_query_without_charging(self):
        provider = Mock(requests=1, credits=1)
        provider.search.return_value = {"results": []}
        bridge = SearchBridge(provider)
        self.assertEqual(bridge.search("Demo", 20), bridge.search("demo", 20))
        provider.search.assert_called_once_with("Demo", 20)


if __name__ == "__main__":
    unittest.main()
