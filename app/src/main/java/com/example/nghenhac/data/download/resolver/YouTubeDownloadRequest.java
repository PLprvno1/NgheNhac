package com.example.nghenhac.data.download.resolver;

/** Immutable identity captured from the current player item, not a user-pasted media URL. */
public record YouTubeDownloadRequest(String videoId, String canonicalPage, long generation) {
    public YouTubeDownloadRequest {
        if(videoId==null || !videoId.matches("[A-Za-z0-9_-]{11}")
                || !("https://www.youtube.com/watch?v="+videoId).equals(canonicalPage))
            throw new IllegalArgumentException("Invalid YouTube content identity");
    }
    public static YouTubeDownloadRequest fromSourceKey(String key,long generation) {
        if(key==null || !key.startsWith("YOUTUBE:"))throw new IllegalArgumentException("Not a YouTube item");
        String id=key.substring("YOUTUBE:".length());
        return new YouTubeDownloadRequest(id,"https://www.youtube.com/watch?v="+id,generation);
    }
    public String sourceKey(){return "YOUTUBE:"+videoId;}
    public boolean stillCurrent(String key,long currentGeneration){
        return generation==currentGeneration && sourceKey().equals(key);
    }
}
