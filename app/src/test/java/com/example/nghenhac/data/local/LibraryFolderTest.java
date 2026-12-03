package com.example.nghenhac.data.local;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** TASK16: MediaStore folder normalisation for the Folder view. */
public class LibraryFolderTest {
    @Test public void relativePathAndLegacyDataPath() {
        assertEquals("Music/NgheNhac", LocalMusicProvider.folder("Music/NgheNhac/", true));
        assertEquals("Download", LocalMusicProvider.folder("Download/", true));
        assertEquals("Music/Album", LocalMusicProvider.folder("/storage/emulated/0/Music/Album/song.mp3", false));
        assertEquals("", LocalMusicProvider.folder(null, true));
        assertEquals("", LocalMusicProvider.folder("", false));
    }
}
