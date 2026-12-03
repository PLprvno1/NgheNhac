package com.example.nghenhac.ui.home;

import com.example.nghenhac.R;
import com.example.nghenhac.data.soundcloud.SoundCloudSearchClient.Result;

import java.util.List;

/** Hai truy vấn cùng chủ đề, chỉ dùng truy vấn thứ hai khi danh sách còn ngắn. */
enum MusicMood {
    CHILL(R.string.mood_chill, "chill lofi relaxing song", "chill acoustic mellow track"),
    VIET(R.string.mood_viet, "nhạc Việt V-pop ca khúc", "nhạc trẻ Việt Nam indie bài hát"),
    EDM(R.string.mood_edm, "EDM dance remix", "electronic house remix single"),
    STUDY(R.string.mood_study, "lofi study instrumental", "focus ambient piano instrumental"),
    MELANCHOLY(R.string.mood_melancholy, "nhạc buồn tâm trạng", "sad melancholy ballad"),
    ENERGY(R.string.mood_energy, "upbeat feel good uplifting song", "happy energetic pop dance");

    static final String EXTRA = "musicMood";
    static final int MIN = 12;
    static final int MAX = 20;
    final int label;
    final List<String> queries;

    MusicMood(int label, String first, String second) {
        this.label = label;
        this.queries = List.of(first, second);
    }

    static boolean needsMore(List<List<Result>> pages) {
        return DailyDiscovery.merge(pages, MIN).size() < MIN;
    }

    static boolean fresh(long savedAt, long now) {
        return savedAt > 0 && now >= savedAt && now - savedAt < DailyDiscovery.TTL_MS;
    }
}
