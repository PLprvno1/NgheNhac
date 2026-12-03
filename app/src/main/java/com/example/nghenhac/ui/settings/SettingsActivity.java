package com.example.nghenhac.ui.settings;

import android.os.Bundle;
import android.content.Intent;
import android.view.View;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import com.example.nghenhac.BuildConfig;
import com.example.nghenhac.R;
import com.example.nghenhac.data.youtube.YouTubePrivacy;
import com.example.nghenhac.databinding.ActivitySettingsBinding;
import com.example.nghenhac.ui.Ui;

public final class SettingsActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);EdgeToEdge.enable(this);
        var binding=ActivitySettingsBinding.inflate(getLayoutInflater());setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        binding.toolbar.setNavigationIcon(R.drawable.ic_nav_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v->finish());
        var configuration=getResources().getConfiguration();
        boolean narrow=configuration.screenWidthDp<360 || configuration.fontScale>1.15f;
        binding.appearance.setOrientation(narrow?android.widget.LinearLayout.VERTICAL:android.widget.LinearLayout.HORIZONTAL);
        for(int i=0;i<binding.appearance.getChildCount();i++){
            var choice=binding.appearance.getChildAt(i);
            var params=(android.widget.LinearLayout.LayoutParams)choice.getLayoutParams();
            params.width=narrow?-1:0;params.weight=narrow?0:1;choice.setLayoutParams(params);
        }
        int mode=Appearance.mode(this);
        binding.appearance.check(mode==Appearance.LIGHT?R.id.theme_light:mode==Appearance.DARK?R.id.theme_dark:R.id.theme_system);
        binding.appearance.setOnCheckedChangeListener((group,id)->{
            if(id==R.id.theme_light)Appearance.select(this,Appearance.LIGHT);
            else if(id==R.id.theme_dark)Appearance.select(this,Appearance.DARK);
            else if(id==R.id.theme_system)Appearance.select(this,Appearance.SYSTEM);
        });
        binding.dynamicColor.setChecked(Appearance.dynamicColor(this));
        binding.dynamicColor.setOnCheckedChangeListener((v,on)->Appearance.setDynamicColor(this,on));
        binding.account.setOnClickListener(v->startActivity(new android.content.Intent(this,com.example.nghenhac.ui.account.AccountActivity.class)));
        binding.personalization.setOnClickListener(v->com.example.nghenhac.ui.personal.PersonalizationActivity.open(this,-1));
        binding.wrapped.setOnClickListener(v->com.example.nghenhac.ui.personal.WrappedActivity.open(this));
        binding.library.setOnClickListener(v->com.example.nghenhac.ui.download.OfflineMusicActivity.open(this,null,true));
        binding.downloads.setOnClickListener(v->com.example.nghenhac.ui.download.DownloadManagerActivity.open(this));
        binding.equalizer.setOnClickListener(v->com.example.nghenhac.ui.player.EqualizerActivity.open(this));
        binding.visualizer.setOnClickListener(v->com.example.nghenhac.ui.player.VisualizerActivity.open(this));
        binding.about.setOnClickListener(v->startActivity(new Intent(this,AboutActivity.class)));
        binding.privacy.setOnClickListener(v->YouTubePrivacy.show(this,()->{},()->{}));
        binding.developer.setVisibility(BuildConfig.DEBUG?View.VISIBLE:View.GONE);
        binding.developer.setOnClickListener(v->startActivity(new Intent().setClassName(this,
                getPackageName()+".ui.settings.DeveloperToolsActivity")));
    }
}
