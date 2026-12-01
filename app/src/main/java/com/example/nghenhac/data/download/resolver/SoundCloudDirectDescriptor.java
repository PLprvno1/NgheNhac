package com.example.nghenhac.data.download.resolver;

import com.example.nghenhac.data.download.DownloadSourceResolver;
import org.json.JSONObject;
import java.net.URI;
import java.util.*;

/** Only the original file returned by SoundCloud's uploader-enabled download route. */
public record SoundCloudDirectDescriptor(SoundCloudDownloadRequest request,String trackId,
        String title,String creator,String url,String format,String license,Map<String,String> headers,String album) {
    public static URI validateMedia(String address){
        URI uri=URI.create(address);String host=uri.getHost();
        if(!"https".equals(uri.getScheme()) || host==null || !host.endsWith(".sndcdn.com")
                || uri.getRawUserInfo()!=null || uri.getRawFragment()!=null
                || (uri.getPort()!=-1 && uri.getPort()!=443) || uri.getRawPath()==null
                || uri.getRawPath().length()<2 || address.length()>16384)
            throw new IllegalArgumentException("Invalid SoundCloud media origin");
        String query=uri.getRawQuery();
        if(query!=null && query.matches("(?i).*(?:^|&)(?:secret_token|oauth_token|client_id|token)=.*"))
            throw new IllegalArgumentException("Credential in media locator");
        return uri;
    }
    public static URI redirect(String next,String initial){
        URI uri=validateMedia(next);
        if(!Objects.equals(validateMedia(initial).getRawPath(),uri.getRawPath()))
            throw new IllegalArgumentException("Original file path changed");
        return uri;
    }
    private static String text(JSONObject json,String name)throws Exception{
        String value=json.getString(name);
        if(value.trim().isEmpty() || value.length()>180 || value.matches("(?s).*\\p{Cntrl}.*"))
            throw new IllegalArgumentException("Invalid text");
        return value;
    }
    public static SoundCloudDirectDescriptor parse(SoundCloudDownloadRequest request,JSONObject result)throws Exception{
        var track=result.getJSONObject("track");
        if(!"CANDIDATE".equals(result.getString("status")) || !request.page().equals(result.getString("page"))
                || request.generation()!=result.getLong("generation") || !request.page().equals(track.getString("permalink"))
                || !track.getBoolean("downloadable") || !track.getBoolean("has_downloads_left") || !track.getBoolean("public")
                || Arrays.asList("BLOCK","SNIP").contains(track.optString("policy")))
            throw new IllegalArgumentException("Identity/permission mismatch");
        var d=result.getJSONObject("descriptor");String id=d.getString("track_id");
        if(!id.matches("[0-9]+") || !id.equals(track.getString("id")))throw new IllegalArgumentException("Track ID mismatch");
        String address=d.getString("url"),format=d.getString("format");
        validateMedia(address);
        if(!Arrays.asList("mp3","wav","m4a","aac","flac","ogg","opus").contains(format))
            throw new IllegalArgumentException("Unsupported format");
        var headers=new HashMap<String,String>();var supplied=d.getJSONObject("headers");
        var keys=supplied.keys();
        while(keys.hasNext()){
            String name=keys.next(),value=supplied.getString(name);
            if(!"User-Agent".equalsIgnoreCase(name) || value.length()>512 || value.matches("(?s).*\\p{Cntrl}.*"))
                throw new IllegalArgumentException("Unsupported header");
            headers.put("User-Agent",value);
        }
        return new SoundCloudDirectDescriptor(request,id,text(d,"title"),text(d,"creator"),address,format,
            text(d,"license"),Collections.unmodifiableMap(headers),album(d));
    }
    private static String album(JSONObject descriptor){
        String value=descriptor.isNull("album")?"":descriptor.optString("album","");
        value=value.replaceAll("\\p{Cntrl}"," ").trim();
        return value.substring(0,Math.min(value.length(),180));
    }
    public DownloadSourceResolver.Source source(){
        return new DownloadSourceResolver.Source(request.directKey(),title,url,format.toUpperCase(Locale.ROOT),
            creator,license,request.page(),"");
    }
}
