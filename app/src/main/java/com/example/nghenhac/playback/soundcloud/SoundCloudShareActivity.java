package com.example.nghenhac.playback.soundcloud;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.R;

public final class SoundCloudShareActivity extends Activity {
    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        // TASK 19A: a shared link waits for the sign-in choice (AccountGate replays it afterwards).
        if (!com.example.nghenhac.account.AccountGate.allowed(this)) return;
        Intent intent = getIntent();
        String link = null;
        if (Intent.ACTION_SEND.equals(intent.getAction()) && "text/plain".equals(intent.getType())) {
            try {
                link = SoundCloudLink.fromSharedText(intent.getCharSequenceExtra(Intent.EXTRA_TEXT));
            } catch (RuntimeException ignored) {
                // Another app can supply an extra with an incompatible type.
            }
        }
        if (link == null) {
            Toast.makeText(this, R.string.sc_bad_link, Toast.LENGTH_LONG).show();
            if (BuildConfig.DEBUG) Log.i("SoundCloudShare", "rejected");
        } else {
            if (BuildConfig.DEBUG) Log.i("SoundCloudShare", "accepted");
            startActivity(new Intent(this, SoundCloudDiscoveryActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    .putExtra(SoundCloudDiscoveryActivity.EXTRA_LINK, link));
        }
        finish();
    }
}
