package com.example.nghenhac.playback.nativeaudio;

import androidx.annotation.WorkerThread;

interface AudioResolver {
    @WorkerThread AudioResolutionResult resolve(String contentId);
}
