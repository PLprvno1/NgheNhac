package com.example.nghenhac.playback.nativeaudio;

/** Main-thread ownership gate. A stale owner can neither publish nor release a newer session. */
public final class PlaybackOwnership {
    public enum Source { NATIVE, YOUTUBE, SOUNDCLOUD, EMBEDDED }
    private Object owner;
    private Source source=Source.NATIVE;
    private long generation;
    public long enter(Object next,Source kind){
        if(next==null || kind==Source.NATIVE)throw new IllegalArgumentException("Embedded owner required");
        if(owner!=next){owner=next;source=kind;generation++;}
        return generation;
    }
    public boolean accepts(Object candidate,long token){return owner==candidate && generation==token;}
    public boolean leave(Object candidate){
        if(owner!=candidate)return false;
        owner=null;source=Source.NATIVE;generation++;return true;
    }
    public void nativeSelected(){owner=null;source=Source.NATIVE;generation++;}
    public Source source(){return source;}
    public long generation(){return generation;}
    public boolean embedded(){return owner!=null;}
}
