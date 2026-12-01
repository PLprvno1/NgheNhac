package com.example.nghenhac.data.download;
import com.example.nghenhac.data.download.resolver.YouTubeDownloadRequest;
import org.junit.Test;
import static org.junit.Assert.*;

public final class YouTubeDownloadRequestTest {
    @Test public void playerIdentityProducesOnlyTheCurrentCanonicalWatchUrl(){
        var a=YouTubeDownloadRequest.fromSourceKey("YOUTUBE:vxZL0Fizx-E",1);
        var b=YouTubeDownloadRequest.fromSourceKey("YOUTUBE:M7lc1UVf-VE",2);
        assertEquals("https://www.youtube.com/watch?v=vxZL0Fizx-E",a.canonicalPage());
        assertEquals("https://www.youtube.com/watch?v=M7lc1UVf-VE",b.canonicalPage());
        assertEquals("YOUTUBE:M7lc1UVf-VE",b.sourceKey());
    }
    @Test public void staleConfirmationIsInvalidEvenWhenReturningToTheSameVideo(){
        var a=YouTubeDownloadRequest.fromSourceKey("YOUTUBE:vxZL0Fizx-E",3);
        assertTrue(a.stillCurrent(a.sourceKey(),3));
        assertFalse(a.stillCurrent("YOUTUBE:M7lc1UVf-VE",4));
        assertFalse(a.stillCurrent(a.sourceKey(),5));
    }
    @Test public void invalidIdsPlaylistOrForeignSourceCannotBecomeARequest(){
        for(String key:new String[]{"YOUTUBE:bad","YOUTUBE:vxZL0Fizx-E&list=PLx","SOUNDCLOUD:vxZL0Fizx-E","YOUTUBE:../watch","YOUTUBE:"})
            assertThrows(IllegalArgumentException.class,()->YouTubeDownloadRequest.fromSourceKey(key,0));
        assertThrows(IllegalArgumentException.class,()->new YouTubeDownloadRequest("vxZL0Fizx-E","https://www.youtube.com/watch?v=M7lc1UVf-VE",1));
    }
}
