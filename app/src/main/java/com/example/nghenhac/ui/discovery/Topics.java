package com.example.nghenhac.ui.discovery;

import android.content.Context;
import android.view.ContextThemeWrapper;

import com.example.nghenhac.R;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.function.Consumer;

public enum Topics {
    VPOP(R.string.topic_vpop, "nhạc V-pop"),
    USUK(R.string.topic_usuk, "US UK music"),
    KPOP(R.string.topic_kpop, "K-pop music"),
    EDM(R.string.topic_edm, "EDM music"),
    REMIX(R.string.topic_remix, "remix nhạc Việt Nam"),
    LOFI(R.string.topic_lofi, "lo-fi music"),
    CHILL(R.string.topic_chill, "chill music"),
    ACOUSTIC(R.string.topic_acoustic, "acoustic music"),
    STUDY(R.string.topic_study, "nhạc học tập"),
    RELAX(R.string.topic_relax, "nhạc thư giãn"),
    WORKOUT(R.string.topic_workout, "nhạc tập luyện"),
    SAD(R.string.topic_sad, "nhạc buồn");

    public final int label;
    public final String query;

    Topics(int label, String query) {
        this.label = label;
        this.query = query;
    }

    public static void show(ChipGroup group, Topics[] topics, Consumer<Topics> onTopic) {
        for (Topics topic : topics) {
            Chip chip = assistChip(group.getContext());
            chip.setText(topic.label);
            chip.setOnClickListener(v -> onTopic.accept(topic));
            group.addView(chip);
        }
    }

    public static Chip assistChip(Context context) {
        var theme = new ContextThemeWrapper(context, com.google.android.material.R.style.Widget_Material3_Chip_Assist);
        Chip chip = new Chip(theme);
        chip.setEnsureMinTouchTargetSize(true);
        return chip;
    }
}
