package com.example.nghenhac.data.download;
import com.example.nghenhac.data.download.resolver.YouTubeDirectDescriptor;
import org.junit.Test;
import static org.junit.Assert.*;

public final class YouTubeDirectTransportTest {
    private String uri(String host,String suffix){return "https://"+host+"/videoplayback?id=unit&itag=140&expire="+(System.currentTimeMillis()/1000+600)+suffix;}
    @Test public void transientFirstPartyUrlDoesNotRelaxOrdinaryDirectFileValidation(){
        String valid=uri("r1.googlevideo.com","&sig=unit");
        assertEquals("r1.googlevideo.com",YouTubeDirectDescriptor.validateMedia(valid).getHost());
        assertThrows(IllegalArgumentException.class,()->DownloadSourceResolver.validate(valid));
    }
    @Test public void protectedPartialExpiredAndForeignSourcesAreRejected(){
        for(String bad:new String[]{uri("googlevideo.com.evil.org",""),uri("r1.googlevideo.com","&n=opaque"),
                uri("r1.googlevideo.com","&pot=opaque"),uri("r1.googlevideo.com","&range=0-20"),
                uri("r1.googlevideo.com","&id=duplicate"),"https://r1.googlevideo.com/videoplayback?id=unit&itag=140&expire=1"}){
            assertThrows(IllegalArgumentException.class,()->YouTubeDirectDescriptor.validateMedia(bad));
        }
    }
    @Test public void redirectsStayBoundToTheSameMediaAndFormat(){
        String first=uri("r1.googlevideo.com","&sig=unit");
        YouTubeDirectDescriptor.redirect(first.replace("r1.","r2."),first);
        assertThrows(IllegalArgumentException.class,()->YouTubeDirectDescriptor.redirect(first.replace("id=unit","id=other"),first));
        assertThrows(IllegalArgumentException.class,()->YouTubeDirectDescriptor.redirect(first.replace("itag=140","itag=251"),first));
    }
}
