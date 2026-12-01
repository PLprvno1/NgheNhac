package com.example.nghenhac.ui.library;

import org.junit.Test;
import static org.junit.Assert.*;

public final class LibraryTextTest {
    @Test public void vietnameseSearchFoldsMarksAndLetterD() {
        assertEquals("dem saigon", LibraryText.normalize("  ĐÊM SÀIGÒN  "));
        assertTrue(LibraryText.matches("nhac dem", "Nhạc Đêm", null));
        assertFalse(LibraryText.matches("dem", "Buổi sáng", null));
    }
}
