package com.example.nghenhac.ui.settings;

import android.os.Bundle;
import android.content.Intent;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nghenhac.R;
import com.example.nghenhac.MainActivity;
import com.example.nghenhac.data.youtube.YouTubePrivacy;
import com.example.nghenhac.databinding.ActivitySettingsBinding;
import com.example.nghenhac.ui.Ui;

public final class SettingsActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        var binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        binding.toolbar.setNavigationIcon(R.drawable.ic_nav_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        try {
            binding.version.setText(getString(R.string.settings_version,
                    getPackageManager().getPackageInfo(getPackageName(), 0).versionName));
        } catch (android.content.pm.PackageManager.NameNotFoundException ignored) {
            binding.version.setVisibility(android.view.View.GONE);
        }
        int mode = Appearance.mode(this);
        binding.appearance.check(mode == Appearance.LIGHT ? R.id.theme_light
                : mode == Appearance.DARK ? R.id.theme_dark : R.id.theme_system);
        binding.appearance.setOnCheckedChangeListener((group, checked) -> {
            if (checked == R.id.theme_light) Appearance.select(this, Appearance.LIGHT);
            else if (checked == R.id.theme_dark) Appearance.select(this, Appearance.DARK);
            else if (checked == R.id.theme_system) Appearance.select(this, Appearance.SYSTEM);
        });
        binding.library.setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.OPEN_LIBRARY, true)));
        binding.privacy.setOnClickListener(v -> YouTubePrivacy.show(this, () -> {}, () -> {}));
        binding.samples.setOnClickListener(v -> {
            String[] videoIds = {"FN7ALfpGxiI", "60ItHLz5WEA", "M7lc1UVf-VE"};
            new AlertDialog.Builder(this).setTitle(R.string.public_samples)
                    .setItems(R.array.youtube_samples, (dialog, selected) -> {
                        String[] titles = getResources().getStringArray(R.array.youtube_samples);
                        Ui.openVideo(this, videoIds[selected], titles[selected], null);
                    })
                    .show();
        });
    }
}
