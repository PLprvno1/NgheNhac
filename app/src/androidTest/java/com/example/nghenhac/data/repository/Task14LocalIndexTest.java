package com.example.nghenhac.data.repository;

import android.os.CancellationSignal;
import android.os.OperationCanceledException;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.nghenhac.domain.model.MusicSource;
import com.example.nghenhac.domain.model.MusicTrack;
import com.example.nghenhac.domain.model.TrackKey;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class Task14LocalIndexTest {
    @Test public void matchesTextWithoutMergingDifferentVersions() {
        var canonical = song("1", "Đêm Mưa", "Ánh", "Hè");
        var cover = song("2", "Đêm Mưa (Cover)", "Khánh", null);
        var other = song("3", "Khuya", "Ca sĩ Đêm Mưa", null);
        var index = new LocalSearchIndex(List.of(other, cover, canonical));
        var signal = new CancellationSignal();
        assertEquals(List.of(canonical, cover, other), index.find("  DEM\u2003mua ", signal));
        assertEquals(List.of(canonical, cover, other), index.find("Đêm Mưa", signal));
        assertEquals(List.of(canonical), index.find("mua anh he", signal));
        signal.cancel();
        assertThrows(OperationCanceledException.class, () -> index.find("dem", signal));
    }

    private static MusicTrack song(String id, String title, String artist, String album) {
        String uri = "content://fixture/" + id;
        return new MusicTrack(new TrackKey(MusicSource.LOCAL, uri), title, artist, album, null, null, uri,
                MusicTrack.Availability.AVAILABLE);
    }
}
