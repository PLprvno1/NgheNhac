package com.example.nghenhac.data.download.resolver;

import com.example.nghenhac.data.download.DownloadSourceResolver;
import org.json.JSONObject;

/** An allowlisted descriptor, never the entire extractor response. */
public record ResolvedAudioSource(ResolverRequest request, String title, String creator, String mediaUrl,
                                  String format, String codec, long durationMs) {
    public ResolvedAudioSource {
        if(request==null || !request.approved() || request.cancelled().get()
                || title==null || title.trim().isEmpty() || title.length()>180
                || creator==null || creator.length()>180 || title.matches("(?s).*\\p{Cntrl}.*")
                || creator.matches("(?s).*\\p{Cntrl}.*")
                || !java.util.Arrays.asList("mp3","m4a","aac","ogg","flac","wav").contains(format)
                || (codec!=null && (codec.length()>64 || codec.matches("(?s).*\\p{Cntrl}.*")))
                || durationMs < -1 || durationMs>86_400_000)
            throw new IllegalArgumentException("Invalid audio descriptor");
        validateUrl(mediaUrl);
    }
    public static ResolvedAudioSource validate(ResolverRequest request, String payload) throws Exception {
        if (request.cancelled().get()) throw new ResolverException("CANCELLED");
        if (!request.approved()) throw new ResolverException("AUTHORIZATION_REQUIRED");
        var json = new JSONObject(payload);
        if (json.has("error")) throw new ResolverException(json.getString("error"));
        if (!request.requestId().equals(json.getString("request"))
                || request.generation()!=json.getLong("generation")
                || !"CCC".equals(json.getString("provider"))
                || !request.contentId().equals(json.getString("content"))
                || !request.page().equals(json.getString("page"))
                || !request.authorization().equals(json.getString("authorization"))
                || !"CC BY 4.0".equals(json.getString("license"))
                || !json.getString("extractor_id").matches("[0-9]+"))
            throw new ResolverException("IDENTITY_MISMATCH");
        String address=json.getString("url"), format=json.getString("format");
        validateUrl(address);
        if (!java.util.Arrays.asList("mp3","m4a","aac","ogg","flac","wav").contains(format)
                || json.getJSONObject("headers").length()!=0
                || !json.isNull("expiry") || !json.isNull("content_length"))
            throw new ResolverException("UNSUPPORTED_FORMAT");
        String title=json.getString("title"), creator=json.getString("creator");
        if (title.trim().isEmpty() || title.length()>180 || creator.length()>180
                || title.matches("(?s).*\\p{Cntrl}.*") || creator.matches("(?s).*\\p{Cntrl}.*"))
            throw new ResolverException("DESCRIPTOR_INVALID");
        long duration=json.isNull("duration")?-1:json.getLong("duration");
        if (duration < -1 || duration>24*60*60) throw new ResolverException("DESCRIPTOR_INVALID");
        return new ResolvedAudioSource(request,title,creator,address,format,
                json.isNull("codec")?null:json.getString("codec"),duration<0?-1:duration*1000);
    }
    public static void validateUrl(String address) {
        var uri=DownloadSourceResolver.validate(address);
        if (!"cdn.media.ccc.de".equals(uri.getHost()) || !uri.getPath().startsWith("/events/gpn/gpn21/")
                || !uri.getPath().contains("/gpn21-6-"))
            throw new IllegalArgumentException("Source outside approved recording");
    }
    public static void validateRedirect(String address,String originalPath) {
        var uri=DownloadSourceResolver.validate(address);
        // Official CCC CDN distributes files through named mirrors under its own domain.
        if(!uri.getHost().endsWith(".media.ccc.de") || !uri.getRawPath().equals(originalPath))
            throw new IllegalArgumentException("Redirect outside approved recording");
    }
    public DownloadSourceResolver.Source source() {
        if(request.cancelled().get() || !request.approved())throw new IllegalStateException("CANCELLED");
        validateUrl(mediaUrl);
        return new DownloadSourceResolver.Source(ResolverRequest.KEY,title,mediaUrl,format.toUpperCase(java.util.Locale.ROOT),
                creator,"CC BY 4.0",request.page()+" · Entropia / CCC · Sarah","");
    }
}
