package com.example.nghenhac.ui.settings;

import android.os.Bundle;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import com.example.nghenhac.R;
import com.example.nghenhac.databinding.ActivityAboutBinding;
import com.example.nghenhac.ui.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class AboutActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);EdgeToEdge.enable(this);
        var binding=ActivityAboutBinding.inflate(getLayoutInflater());setContentView(binding.getRoot());Ui.applySystemInsets(binding.getRoot());
        binding.toolbar.setNavigationOnClickListener(v->finish());
        try{binding.version.setText(getString(R.string.settings_version,
                getPackageManager().getPackageInfo(getPackageName(),0).versionName));}
        catch(android.content.pm.PackageManager.NameNotFoundException ignored){binding.version.setVisibility(android.view.View.GONE);}
        binding.licenses.setOnClickListener(v->{
            var scroll=new android.widget.ScrollView(this);var text=new TextView(this);
            int pad=getResources().getDimensionPixelSize(R.dimen.screen_padding);text.setPadding(pad,pad,pad,pad);
            text.setTextIsSelectable(true);scroll.addView(text);
            // The license is a small bundled asset, no network or account is involved.
            com.example.nghenhac.app.MusicApplication.from(this).libraryWorker.execute(()->{
                String content;
                try(var stream=getAssets().open("licenses/LAME-COPYING.txt")){
                    var bytes=new java.io.ByteArrayOutputStream();byte[] buffer=new byte[4096];int length;
                    while((length=stream.read(buffer))!=-1)bytes.write(buffer,0,length);
                    content=getString(R.string.polish_libraries)+"\n\n"+bytes.toString("UTF-8");
                }catch(java.io.IOException unavailable){content=getString(R.string.polish_libraries);}
                String loaded=content;
                runOnUiThread(()->{
                    if(isDestroyed())return;text.setText(loaded);
                    new MaterialAlertDialogBuilder(this).setTitle(R.string.polish_licenses).setView(scroll)
                        .setPositiveButton(R.string.polish_close,null).show();
                });
            });
        });
    }
}
