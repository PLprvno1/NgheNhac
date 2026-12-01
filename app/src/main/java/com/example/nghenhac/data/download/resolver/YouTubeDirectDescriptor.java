package com.example.nghenhac.data.download.resolver;

import com.example.nghenhac.data.download.DownloadSourceResolver;
import org.json.JSONObject;
import java.net.URI;
import java.net.URLDecoder;
import java.util.*;

/** First-party, expiring locator kept only in RAM. Never decrypts or rewrites signatures. */
public record YouTubeDirectDescriptor(YouTubeDownloadRequest request,String title,String creator,
                                      String url,String format,String license,Map<String,String> headers,String album) {
    public static final String PREFIX="YTDLP_YOUTUBE:";
    public static URI validateMedia(String address){
        URI uri=URI.create(address);
        String host=uri.getHost();
        if(!"https".equals(uri.getScheme()) || host==null || !host.endsWith(".googlevideo.com")
                || uri.getRawUserInfo()!=null || uri.getRawFragment()!=null
                || (uri.getPort()!=-1 && uri.getPort()!=443) || !"/videoplayback".equals(uri.getPath())
                || address.length()>16384)throw new IllegalArgumentException("Invalid first-party locator");
        var query=query(uri);
        for(String rejected:Arrays.asList("n","pot","s","signatureCipher","cipher","range"))
            if(query.containsKey(rejected))throw new IllegalArgumentException("Protected/partial transport unsupported");
        long expires=Long.parseLong(query.getOrDefault("expire","0"));
        long now=System.currentTimeMillis()/1000;
        if(expires<=now+10 || expires>now+86400 || query.getOrDefault("id","").isEmpty()
                || query.getOrDefault("itag","").isEmpty())throw new IllegalArgumentException("Invalid/expired locator");
        return uri;
    }
    private static Map<String,String> query(URI uri){
        var result=new HashMap<String,String>();
        if(uri.getRawQuery()==null)throw new IllegalArgumentException("No locator parameters");
        for(String part:uri.getRawQuery().split("&")){
            String[] kv=part.split("=",2);
            try{
                String key=URLDecoder.decode(kv[0],"UTF-8");
                if(result.put(key,kv.length==2?URLDecoder.decode(kv[1],"UTF-8"):"")!=null)
                    throw new IllegalArgumentException("Duplicate parameter");
            }catch(java.io.UnsupportedEncodingException impossible){throw new IllegalStateException(impossible);}
        }
        return result;
    }
    public static URI redirect(String next,String initial){
        URI uri=validateMedia(next);var first=query(validateMedia(initial));var after=query(uri);
        if(!first.get("id").equals(after.get("id")) || !first.get("itag").equals(after.get("itag")))
            throw new IllegalArgumentException("Media identity changed");
        return uri;
    }
    public static YouTubeDirectDescriptor parse(YouTubeDownloadRequest request,JSONObject result)throws Exception{
        if(!"CANDIDATE".equals(result.getString("status")) || !request.videoId().equals(result.getString("video_id"))
                || request.generation()!=result.getLong("generation"))throw new IllegalArgumentException("Identity mismatch");
        var d=result.getJSONObject("descriptor");
        String url=d.getString("url"),title=d.getString("title"),format=d.getString("format");
        validateMedia(url);
        if(!Arrays.asList("m4a","mp3","aac","webm","ogg","opus").contains(format)
                || title.trim().isEmpty() || title.length()>180 || title.matches("(?s).*\\p{Cntrl}.*"))
            throw new IllegalArgumentException("Unsupported descriptor");
        String creator=d.optString("creator","YouTube");
        if(creator.length()>180 || creator.matches("(?s).*\\p{Cntrl}.*"))throw new IllegalArgumentException("Invalid creator");
        String license=d.isNull("license")?"Chỉ tải khi bạn có quyền lưu nội dung này":d.getString("license");
        var headers=new HashMap<String,String>();var supplied=d.getJSONObject("headers");
        var names=supplied.keys();
        while(names.hasNext()){
            String name=names.next(),value=supplied.getString(name);
            if(!"user-agent".equalsIgnoreCase(name) || value.length()>512 || value.matches("(?s).*\\p{Cntrl}.*"))
                throw new IllegalArgumentException("Unsafe header");
            headers.put("User-Agent",value);
        }
        return new YouTubeDirectDescriptor(request,title,creator,url,format,license,Collections.unmodifiableMap(headers),album(d));
    }
    private static String album(JSONObject descriptor){
        String value=descriptor.isNull("album")?"":descriptor.optString("album","");
        value=value.replaceAll("\\p{Cntrl}"," ").trim();
        return value.substring(0,Math.min(value.length(),180));
    }
    public DownloadSourceResolver.Source source(){
        validateMedia(url);
        return new DownloadSourceResolver.Source(PREFIX+request.videoId(),title,url,format.toUpperCase(Locale.ROOT),
            creator,license,request.canonicalPage(),"");
    }
}
