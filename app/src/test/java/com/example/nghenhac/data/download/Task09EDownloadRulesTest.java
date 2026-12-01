package com.example.nghenhac.data.download;

import org.junit.Test;
import static org.junit.Assert.*;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.io.IOException;
import java.net.SocketTimeoutException;

public final class Task09EDownloadRulesTest {
    @Test public void utf8FilenameBudgetIncludesNonLatinAndAstralTitles(){
        for(String text:new String[]{"Nhạc Việt ".repeat(50),"🎵".repeat(100),"字".repeat(100),"A".repeat(300)}){
            String stem=DownloadNames.stem(text);
            assertFalse(stem.isEmpty());assertTrue(stem.getBytes(StandardCharsets.UTF_8).length<=180);
            assertFalse(Character.isHighSurrogate(stem.charAt(stem.length()-1)));
            assertEquals(Normalizer.normalize(stem,Normalizer.Form.NFC),stem);
        }
    }
    @Test public void filenamesArePortableAndNeverDotOnly(){
        assertEquals("NgheNhac",DownloadNames.stem(" ... "));
        assertEquals("_CON",DownloadNames.stem("CON"));
        assertEquals("_nul.mp3",DownloadNames.stem("nul.mp3"));
        assertEquals("a_b_c_d_e",DownloadNames.stem("a/b:c*d?e"));
        assertEquals("Bài hát",DownloadNames.stem("  Bài hát. "));
    }
    @Test public void timeoutKeepsItsCategoryThroughIoWrappers(){
        assertEquals("timeout",AudioDownloadClient.error(new IOException("outer",new SocketTimeoutException())));
        assertEquals("offline",AudioDownloadClient.error(new AudioDownloadClient.Failure("offline")));
        assertEquals("network",AudioDownloadClient.error(new IOException("other")));
    }
}
