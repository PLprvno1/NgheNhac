package com.example.nghenhac.data.download.resolver;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

public record ResolverRequest(String requestId, String provider, String contentId, String page,
                              String authorization, long generation, AtomicBoolean cancelled) {
    public static final String PAGE = "https://media.ccc.de/v/gpn21-6-lightningtalks";
    public static final String CONTENT = "gpn21-6-lightningtalks";
    public static final String AUTH = "CCC:GPN21:6:CC-BY-4.0";
    public static final String KEY = "CCC:" + CONTENT;
    public static ResolverRequest approvedCcc(long generation) {
        return new ResolverRequest(UUID.randomUUID().toString(), "CCC", CONTENT, PAGE, AUTH,
                generation, new AtomicBoolean());
    }
    public void cancel() { cancelled.set(true); }
    public boolean approved() {
        return "CCC".equals(provider) && CONTENT.equals(contentId) && PAGE.equals(page) && AUTH.equals(authorization);
    }
}
