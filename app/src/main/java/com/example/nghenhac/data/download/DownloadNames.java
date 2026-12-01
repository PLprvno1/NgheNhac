package com.example.nghenhac.data.download;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;

/** A bounded UTF-8 filename stem; never truncates half a code point. */
public final class DownloadNames {
    private DownloadNames(){}
    public static String stem(String title){
        String clean=Normalizer.normalize(title==null?"":title,Normalizer.Form.NFC)
            .replaceAll("[\\p{Cntrl}/\\\\:*?\"<>|]","_").trim().replaceAll("^[. ]+|[. ]+$","");
        if(clean.isEmpty())clean="NgheNhac";
        if(clean.matches("(?i)(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(?:\\..*)?"))clean="_"+clean;
        var result=new StringBuilder();int bytes=0;
        for(int i=0;i<clean.length();){
            int cp=clean.codePointAt(i);String part=new String(Character.toChars(cp));
            int size=part.getBytes(StandardCharsets.UTF_8).length;
            if(bytes+size>180)break;
            result.append(part);bytes+=size;i+=Character.charCount(cp);
        }
        return result.toString().replaceAll("[. ]+$","");
    }
}
