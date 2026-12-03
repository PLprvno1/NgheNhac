package com.example.nghenhac.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Configuration;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewParent;
import android.widget.LinearLayout;
import androidx.appcompat.view.ContextThemeWrapper;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.nghenhac.R;
import com.example.nghenhac.databinding.ActivityAudioPlayerBinding;
import com.example.nghenhac.databinding.ActivityOfflineMusicBinding;
import com.example.nghenhac.databinding.FragmentFavoritesBinding;
import com.example.nghenhac.databinding.FragmentHomeBinding;
import com.example.nghenhac.databinding.FragmentLibraryBinding;
import com.example.nghenhac.databinding.FragmentSearchBinding;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputLayout;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.concurrent.atomic.AtomicReference;

/** TASK 18A design-system checks. Inflates layouts only: no database, prefs or playback is touched. */
@RunWith(AndroidJUnit4.class)
public class Task18AUiTest {
    private final Context target = InstrumentationRegistry.getInstrumentation().getTargetContext();

    private Context themed(int orientation) {
        var config = new Configuration(target.getResources().getConfiguration());
        config.orientation = orientation;
        if (orientation == Configuration.ORIENTATION_LANDSCAPE) {
            config.screenWidthDp = Math.max(config.screenWidthDp, config.screenHeightDp);
            config.screenHeightDp = Math.min(config.screenWidthDp, config.screenHeightDp);
        }
        return new ContextThemeWrapper(target.createConfigurationContext(config), R.style.Theme_NgheNhac);
    }

    private static <T> T onMain(java.util.function.Supplier<T> work) {
        var out = new AtomicReference<T>();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> out.set(work.get()));
        return out.get();
    }

    private static TextInputLayout field(View input) {
        ViewParent parent = input.getParent();
        while (parent != null && !(parent instanceof TextInputLayout)) parent = parent.getParent();
        assertNotNull("input is not inside a TextInputLayout", parent);
        return (TextInputLayout) parent;
    }

    private void assertChoiceLook(Chip chip, Context context) {
        int[] checked = {android.R.attr.state_checked, android.R.attr.state_enabled};
        int[] idle = {android.R.attr.state_enabled};
        assertFalse(chip.isCheckedIconVisible());
        assertTrue(chip.getChipStrokeWidth() > 0f);
        assertEquals(context.getColor(R.color.ds_primary), chip.getChipBackgroundColor().getColorForState(checked, 0));
        assertEquals(context.getColor(R.color.ds_panel), chip.getChipBackgroundColor().getColorForState(idle, 0));
        assertEquals(context.getColor(R.color.ds_line), chip.getChipStrokeColor().getColorForState(idle, 0));
    }

    @Test public void homeXmlChipsAndCodeChipsShareOneLook() {
        Context context = themed(Configuration.ORIENTATION_PORTRAIT);
        onMain(() -> {
            var home = FragmentHomeBinding.inflate(LayoutInflater.from(context));
            assertChoiceLook(home.filterAll, context);
            assertChoiceLook(home.filterOffline, context);
            var group = new ChipGroup(context);
            assertChoiceLook(Ui.choice(group, "Thử", true, () -> {}), context);
            return null;
        });
    }

    @Test public void everyLibrarySearchFieldHasSearchIcon() {
        Context context = themed(Configuration.ORIENTATION_PORTRAIT);
        onMain(() -> {
            var inflater = LayoutInflater.from(context);
            assertNotNull(field(FragmentSearchBinding.inflate(inflater).query).getStartIconDrawable());
            assertNotNull(field(FragmentLibraryBinding.inflate(inflater).libraryQuery).getStartIconDrawable());
            assertNotNull(field(FragmentFavoritesBinding.inflate(inflater).favoriteQuery).getStartIconDrawable());
            assertNotNull(field(ActivityOfflineMusicBinding.inflate(inflater).query).getStartIconDrawable());
            return null;
        });
    }

    @Test public void searchStatusRetryAndRefreshShareOneRow() {
        for (int orientation : new int[]{Configuration.ORIENTATION_PORTRAIT, Configuration.ORIENTATION_LANDSCAPE}) {
            Context context = themed(orientation);
            onMain(() -> {
                var search = FragmentSearchBinding.inflate(LayoutInflater.from(context));
                ViewParent row = search.status.getParent();
                assertTrue(row instanceof LinearLayout);
                assertEquals(LinearLayout.HORIZONTAL, ((LinearLayout) row).getOrientation());
                assertSame(row, search.retry.getParent());
                assertSame(row, search.refreshSearch.getParent());
                return null;
            });
        }
    }

    @Test public void landscapePlayerPutsArtworkBesideControls() {
        Context context = themed(Configuration.ORIENTATION_LANDSCAPE);
        onMain(() -> {
            var player = ActivityAudioPlayerBinding.inflate(LayoutInflater.from(context));
            View artworkColumn = (View) player.artwork.getParent();
            ViewParent split = artworkColumn.getParent();
            assertTrue(split instanceof LinearLayout);
            assertEquals(LinearLayout.HORIZONTAL, ((LinearLayout) split).getOrientation());
            View controlsColumn = (View) player.title.getParent();
            assertSame(split, controlsColumn.getParent());
            assertEquals(2, player.title.getMaxLines());
            assertNotNull(player.toggle);
            assertNotNull(player.openQueue);
            return null;
        });
    }
}
