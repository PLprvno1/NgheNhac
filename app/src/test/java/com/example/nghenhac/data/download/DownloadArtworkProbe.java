package com.example.nghenhac.data.download;

/** Test-only access to the package-private cover check. */
public final class DownloadArtworkProbe {
    private DownloadArtworkProbe() {}
    public static boolean picture(byte[] bytes) { return DownloadArtwork.picture(bytes); }
}
