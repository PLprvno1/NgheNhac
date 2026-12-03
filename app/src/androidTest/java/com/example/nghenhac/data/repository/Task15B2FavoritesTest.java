package com.example.nghenhac.data.repository;

import android.content.Context;
import android.net.Uri;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.nghenhac.data.database.MusicDatabase;
import com.example.nghenhac.data.local.LocalMusicProvider;
import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.TrackKey;
import com.example.nghenhac.playback.soundcloud.SoundCloudIdentity;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.UUID;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class Task15B2FavoritesTest {
    @Test public void favoritesDeduplicateByCanonicalIdentityAndSurviveReopen() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String name = "task15b2_" + UUID.randomUUID();
        var song = SoundCloudIdentity.track("https://soundcloud.com/Test-Artist/Test-Recording", "Tên bài", "Nghệ sĩ",
                "https://i1.sndcdn.com/artworks-x.jpg?token=x", 1200L);
        var other = SoundCloudIdentity.track("https://soundcloud.com/Other-Artist/Test-Recording", "Tên bài", "Nghệ sĩ",
                null, 1200L);
        var local = LocalMusicProvider.track(Uri.parse("content://media/external/audio/media/999999"),
                "Tên bài", "Nghệ sĩ", null, 1200L);
        var alias = new MusicTrack(new TrackKey(MusicSource.SOUNDCLOUD,
                "https://m.soundcloud.com/test-artist/test-recording/?si=x"), "Other text", null,
                null, null, null, "https://cf-media.sndcdn.com/signed", MusicTrack.Availability.UNKNOWN);
        try {
            MusicDatabase db = Room.databaseBuilder(context, MusicDatabase.class, name).build();
            try {
                var repo = new MusicRepository(null, null, db.library());
                repo.setFavorite(song, true);
                repo.setFavorite(alias, true);
                repo.setFavorite(other, true);
                repo.setFavorite(local, true);
                assertEquals(3, db.library().favoriteKeys().size());
                assertEquals(1, db.library().storedTracks().size());
                try (var cursor = db.query("SELECT uri,title,artwork,durationMs FROM local_tracks WHERE trackKey=?",
                        new Object[]{song.key.storageKey()})) {
                    assertTrue(cursor.moveToFirst());
                    assertEquals(song.key.id, cursor.getString(0));
                    assertEquals(song.title, cursor.getString(1));
                    assertTrue(cursor.isNull(2));
                    assertEquals(1200L, cursor.getLong(3));
                }
            } finally {
                db.close();
            }
            db = Room.databaseBuilder(context, MusicDatabase.class, name).build();
            try {
                var repo = new MusicRepository(null, null, db.library());
                assertTrue(repo.favoriteNow(song.key.storageKey()));
                repo.setFavorite(alias, false);
                assertFalse(repo.favoriteNow(song.key.storageKey()));
                assertTrue(repo.favoriteNow(other.key.storageKey()));
                assertTrue(repo.favoriteNow(local.key.storageKey()));
                try (var cursor = db.query("SELECT COUNT(*) FROM local_tracks WHERE trackKey=?",
                        new Object[]{song.key.storageKey()})) {
                    assertTrue(cursor.moveToFirst());
                    assertEquals(0, cursor.getInt(0));
                }
            } finally {
                db.close();
            }
        } finally {
            context.deleteDatabase(name);
        }
    }
}
