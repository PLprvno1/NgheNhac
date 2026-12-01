package com.example.nghenhac.data.download;

import com.example.nghenhac.data.download.resolver.*;
import org.junit.Test;
import java.net.URI;
import static org.junit.Assert.*;

public final class ResolverPolicyTest {
    @Test public void approvedRequestIsOneRecordingAndCanBeInvalidated() {
        var request=ResolverRequest.approvedCcc(7);
        assertTrue(request.approved());
        assertEquals(7,request.generation());
        request.cancel();assertTrue(request.cancelled().get());
        assertFalse(new ResolverRequest(request.requestId(),"YOUTUBE","id","https://youtube.com/watch?v=id",
                request.authorization(),8,request.cancelled()).approved());
    }
    @Test public void descriptorOriginCannotBecomeAnArbitraryDownloader() {
        for(String address:new String[]{"http://cdn.media.ccc.de/events/gpn/gpn21/a/gpn21-6-a.mp3",
                "https://cdn.media.ccc.de.evil.org/events/gpn/gpn21/a/gpn21-6-a.mp3",
                "https://cdn.media.ccc.de/events/gpn/gpn22/mp3/gpn21-6-a.mp3",
                "https://cdn.media.ccc.de/events/gpn/gpn21/mp3/gpn21-7-a.mp3",
                "https://user@cdn.media.ccc.de/events/gpn/gpn21/mp3/gpn21-6-a.mp3",
                "https://cdn.media.ccc.de/events/gpn/gpn21/mp3/gpn21-6-a.mp3?sig=x"})
            assertThrows(address,IllegalArgumentException.class,()->ResolvedAudioSource.validateUrl(address));
        ResolvedAudioSource.validateUrl("https://cdn.media.ccc.de/events/gpn/gpn21/mp3/gpn21-6-eng-Lightningtalks_mp3.mp3");
    }
    @Test public void officialMirrorMustKeepTheSameRecordingPath() {
        String path="/events/gpn/gpn21/mp3/gpn21-6-eng-Lightningtalks_mp3.mp3";
        ResolvedAudioSource.validateRedirect("https://ffmuc.media.ccc.de"+path,path);
        assertThrows(IllegalArgumentException.class,()->ResolvedAudioSource.validateRedirect("https://media.ccc.de.evil.org"+path,path));
        assertThrows(IllegalArgumentException.class,()->ResolvedAudioSource.validateRedirect("https://ffmuc.media.ccc.de/other.mp3",path));
        assertThrows(IllegalArgumentException.class,()->ResolvedAudioSource.validateRedirect("http://ffmuc.media.ccc.de"+path,path));
    }
    @Test public void privateTargetsAndRedirectEndpointsAreRejectedBeforeHttp() {
        for(String host:new String[]{"127.0.0.1","192.168.1.1","169.254.169.254","10.0.0.1","[::1]","[fc00::1]","100.64.0.1"})
            assertThrows(java.io.IOException.class,()->DownloadNetworkPolicy.publicEndpoint(URI.create("https://"+host+"/x.mp3")));
    }
}
