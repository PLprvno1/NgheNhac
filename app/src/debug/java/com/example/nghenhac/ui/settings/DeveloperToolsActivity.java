package com.example.nghenhac.ui.settings;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.example.nghenhac.MainActivity;
import com.example.nghenhac.R;
import com.example.nghenhac.ui.Ui;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import static com.example.nghenhac.ui.personal.PersonalizationActivity.*;

public final class DeveloperToolsActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        var content=screen(this,getString(R.string.polish_developer));
        text(content,getString(R.string.polish_developer_note),14);
        if(com.example.nghenhac.BuildConfig.PYTHON_RESOLVER_ENABLED)
            button(content,getString(R.string.resolver_tool_title),()->startActivity(new Intent(this,UrlResolverTestActivity.class)));
        button(content,getString(R.string.fixture_label),()->startActivity(new Intent(this,MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("developerFixture",true))).setIconResource(R.drawable.ic_import);
        button(content,getString(R.string.stream_poc_title),()->startActivity(new Intent(this,
                com.example.nghenhac.playback.nativeaudio.StreamingPocActivity.class)));
        button(content,getString(R.string.public_samples),()->{
            String[] ids={"FN7ALfpGxiI","60ItHLz5WEA","M7lc1UVf-VE"};
            String[] names=getResources().getStringArray(R.array.youtube_samples);
            new MaterialAlertDialogBuilder(this).setTitle(R.string.public_samples).setItems(names,
                    (dialog,index)->Ui.openVideo(this,ids[index],names[index],null)).show();
        }).setIconResource(R.drawable.ic_video);
    }
}
