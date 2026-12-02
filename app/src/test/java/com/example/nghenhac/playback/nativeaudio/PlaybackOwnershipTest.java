package com.example.nghenhac.playback.nativeaudio;
import org.junit.Test;
import static org.junit.Assert.*;

public final class PlaybackOwnershipTest {
    @Test public void oldOwnerCannotReleaseOrPublishOverNewSource(){
        var gate=new PlaybackOwnership();Object youtube=new Object(),soundcloud=new Object();
        long first=gate.enter(youtube,PlaybackOwnership.Source.YOUTUBE);
        long second=gate.enter(soundcloud,PlaybackOwnership.Source.SOUNDCLOUD);
        assertFalse(gate.accepts(youtube,first));assertFalse(gate.leave(youtube));
        assertTrue(gate.accepts(soundcloud,second));assertEquals(PlaybackOwnership.Source.SOUNDCLOUD,gate.source());
    }
    @Test public void reenterIsIdempotentButRecreatedOwnerGetsNewGeneration(){
        var gate=new PlaybackOwnership();Object owner=new Object();
        long token=gate.enter(owner,PlaybackOwnership.Source.YOUTUBE);
        assertEquals(token,gate.enter(owner,PlaybackOwnership.Source.YOUTUBE));
        assertTrue(gate.leave(owner));assertFalse(gate.leave(owner));
        long next=gate.enter(new Object(),PlaybackOwnership.Source.YOUTUBE);assertTrue(next>token);
    }
    @Test public void explicitNativeSelectionInvalidatesEveryOnlineCallback(){
        var gate=new PlaybackOwnership();Object owner=new Object();long token=gate.enter(owner,PlaybackOwnership.Source.SOUNDCLOUD);
        gate.nativeSelected();assertFalse(gate.embedded());assertFalse(gate.accepts(owner,token));
        assertFalse(gate.leave(owner));assertEquals(PlaybackOwnership.Source.NATIVE,gate.source());
    }
    @Test public void onlineCapabilityDoesNotInventSystemOrBackgroundControls(){
        var state=new OnlinePlaybackState(PlaybackOwnership.Source.YOUTUBE,1,"id","title",null,null,-1,-1,
            OnlinePlaybackState.Status.READY,false,false,true);
        assertFalse(state.systemControls());assertFalse(state.background());assertEquals(-1,state.positionMs());
    }
}
