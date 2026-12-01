package com.example.nghenhac.playback.soundcloud;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SoundCloudCatalogTest {
    @Test public void matchesTitlesAndArtistsWithOrWithoutVietnameseDiacritics() {
        assertTrue(SoundCloudCatalog.matches("Hẹn Gặp Em Dưới Ánh Trăng HIEUTHUHAI", "hen gap ANH trang"));
        assertTrue(SoundCloudCatalog.matches("Cô Gái Bàn Bên Đen · Nhạc Việt", "den nhac Việt"));
        assertFalse(SoundCloudCatalog.matches("Lạ Lùng · Vũ.", "vu edm"));
    }

    @Test public void matchesCategoryAndPlaylistTerms() {
        assertTrue(SoundCloudCatalog.matches("Lo-Fi Study Music · Ghostrifter Official · Playlist", "ghost lo-fi playlist"));
    }
}
