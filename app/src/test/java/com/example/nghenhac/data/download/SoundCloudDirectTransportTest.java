package com.example.nghenhac.data.download;

import com.example.nghenhac.data.download.resolver.*;
import org.junit.Test;
import static org.junit.Assert.*;

public final class SoundCloudDirectTransportTest {
    private static final String PAGE="https://soundcloud.com/scottbuckley/hiraeth-cc-by";
    @Test public void singleTrackAndSelectionGenerationAreBound(){
        var request=SoundCloudDownloadRequest.fromSourceKey("SOUNDCLOUD:"+PAGE,7);
        assertTrue(request.stillCurrent("SOUNDCLOUD:"+PAGE,7));
        assertFalse(request.stillCurrent("SOUNDCLOUD:"+PAGE,8));
        assertFalse(request.stillCurrent("SOUNDCLOUD:https://soundcloud.com/artist/other",7));
        assertEquals("YTDLP_SOUNDCLOUD:"+PAGE,request.directKey());
    }
    @Test public void playlistProfilePrivateAndForeignInputsAreRejected(){
        for(String bad:new String[]{"https://soundcloud.com/artist/sets/album","https://soundcloud.com/artist",
                "https://soundcloud.com/artist/track?secret_token=unit","https://other.org/artist/track",
                "https://soundcloud.com/artist/tracks","https://soundcloud.com/discover/track"}){
            assertThrows(IllegalArgumentException.class,()->new SoundCloudDownloadRequest(bad,1));
        }
    }
    @Test public void firstPartyPolicyDoesNotRelaxOrdinaryFiles(){
        String direct="https://cf-media.sndcdn.com/original.wav?Policy=unit&Signature=unit";
        assertEquals("cf-media.sndcdn.com",SoundCloudDirectDescriptor.validateMedia(direct).getHost());
        assertThrows(IllegalArgumentException.class,()->DownloadSourceResolver.validate(direct));
    }
    @Test public void unsafeAndCredentialMediaOriginsAreRejected(){
        for(String bad:new String[]{"http://cf-media.sndcdn.com/test.wav","https://sndcdn.com.evil.org/test.wav",
                "https://user@cf-media.sndcdn.com/test.wav","https://cf-media.sndcdn.com/test.wav#x",
                "https://cf-media.sndcdn.com/test.wav?secret_token=unit"}){
            assertThrows(IllegalArgumentException.class,()->SoundCloudDirectDescriptor.validateMedia(bad));
        }
    }
    @Test public void redirectCannotChangeTheOriginalObject(){
        String initial="https://cf-media.sndcdn.com/track/original.wav?Policy=unit";
        SoundCloudDirectDescriptor.redirect(initial.replace("cf-media.","cf-download."),initial);
        assertThrows(IllegalArgumentException.class,()->SoundCloudDirectDescriptor.redirect(initial.replace("original.wav","other.wav"),initial));
        assertThrows(IllegalArgumentException.class,()->SoundCloudDirectDescriptor.redirect("https://other.org/track/original.wav",initial));
    }
}
