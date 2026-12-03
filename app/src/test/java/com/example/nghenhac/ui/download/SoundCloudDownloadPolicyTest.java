package com.example.nghenhac.ui.download;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.nghenhac.R;
import com.example.nghenhac.data.download.DownloadArtworkProbe;

import org.junit.Test;

/** TASK15A: refusal reasons are specific, and only real JPEG/PNG covers are kept. */
public class SoundCloudDownloadPolicyTest {
    @Test public void refusalCodesMapToSpecificVietnameseReasons() {
        assertEquals(R.string.sc_download_requires_auth, SoundCloudDownloadAction.message("ORIGINAL_REQUIRES_AUTH"));
        assertEquals(R.string.sc_download_disabled, SoundCloudDownloadAction.message("UPLOADER_DOWNLOAD_DISABLED"));
        assertEquals(R.string.sc_download_limit, SoundCloudDownloadAction.message("DOWNLOAD_LIMIT_REACHED"));
        assertEquals(R.string.sc_dl_check_failed, SoundCloudDownloadAction.message("NETWORK_TIMEOUT"));
        assertEquals(R.string.sc_dl_no_verified_source, SoundCloudDownloadAction.message("BLOCKED_OR_PREVIEW"));
        assertEquals(R.string.sc_dl_no_verified_source, SoundCloudDownloadAction.message(null));
    }

    @Test public void onlyImageBytesAreAcceptedAsCover() {
        assertTrue(DownloadArtworkProbe.picture(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00}));
        assertTrue(DownloadArtworkProbe.picture(new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}));
        assertFalse(DownloadArtworkProbe.picture("<html>".getBytes()));
        assertFalse(DownloadArtworkProbe.picture(new byte[0]));
    }
}
