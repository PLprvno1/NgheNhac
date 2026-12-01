package com.example.nghenhac.data.download.resolver;

import com.example.nghenhac.playback.soundcloud.SoundCloudLink;

/** Immutable single current Widget track; a playlist URL is never an extraction input. */
public record SoundCloudDownloadRequest(String page,long generation) {
    public static final String SOURCE_PREFIX="SOUNDCLOUD:";
    public static final String DIRECT_PREFIX="YTDLP_SOUNDCLOUD:";
    public SoundCloudDownloadRequest {
        if(page==null || !page.equals(SoundCloudLink.canonical(page))
                || !java.net.URI.create(page).getPath().matches("/[A-Za-z0-9_-]+/[A-Za-z0-9_-]+"))
            throw new IllegalArgumentException("Not a public single-track permalink");
    }
    public static SoundCloudDownloadRequest fromSourceKey(String key,long generation){
        if(key==null || !key.startsWith(SOURCE_PREFIX))throw new IllegalArgumentException("Not a SoundCloud item");
        return new SoundCloudDownloadRequest(key.substring(SOURCE_PREFIX.length()),generation);
    }
    public String sourceKey(){return SOURCE_PREFIX+page;}
    public String directKey(){return DIRECT_PREFIX+page;}
    public boolean stillCurrent(String key,long nextGeneration){return generation==nextGeneration && sourceKey().equals(key);}
}
