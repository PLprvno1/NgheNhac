package com.example.nghenhac.ui.stats;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.nghenhac.MainActivity;
import com.example.nghenhac.R;
import com.example.nghenhac.databinding.ActivityListeningStatsBinding;
import com.example.nghenhac.databinding.RowPersonalBinding;
import com.example.nghenhac.databinding.StatsMetricBinding;
import com.example.nghenhac.ui.Ui;
import com.example.nghenhac.ui.library.ListeningHistoryActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class ListeningStatsActivity extends AppCompatActivity {
    private ActivityListeningStatsBinding binding;
    private ListeningStatsViewModel model;
    private final TextView[] metrics = new TextView[4];
    private boolean chartCounts;
    private ListeningStatistics current;

    public static void open(AppCompatActivity host) {
        host.startActivity(new Intent(host, ListeningStatsActivity.class));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        binding = ActivityListeningStatsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemInsets(binding.getRoot());
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        model = new ViewModelProvider(this).get(ListeningStatsViewModel.class);
        if (state != null) chartCounts = state.getBoolean("chartCounts");
        addMetrics();
        int[] periods = {R.string.stats_7_days, R.string.stats_30_days, R.string.stats_all_time};
        for (var item : new ListeningStatistics.Period[]{ListeningStatistics.Period.WEEK, ListeningStatistics.Period.MONTH, ListeningStatistics.Period.ALL}) {
            Ui.choice(binding.periods, getString(periods[item.ordinal()]), model.period() == item,
                    () -> model.select(item));
        }
        Ui.choice(binding.metrics, getString(R.string.stats_daily_time), !chartCounts, () -> chart(false));
        Ui.choice(binding.metrics, getString(R.string.stats_daily_plays), chartCounts, () -> chart(true));
        Ui.choice(binding.ranking, getString(R.string.stats_rank_plays), model.rankBy() == ListeningStatistics.RankBy.PLAYS,
                () -> model.sort(ListeningStatistics.RankBy.PLAYS));
        Ui.choice(binding.ranking, getString(R.string.stats_rank_time), model.rankBy() == ListeningStatistics.RankBy.TIME,
                () -> model.sort(ListeningStatistics.RankBy.TIME));
        binding.openLibrary.setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra(MainActivity.OPEN_LIBRARY, true));
            finish();
        });
        binding.openHistory.setOnClickListener(v -> ListeningHistoryActivity.open(this));
        model.data().observe(this, this::render);
        model.error().observe(this, failed -> {
            if (failed) {
                binding.message.setText(R.string.stats_error);
                binding.message.setVisibility(View.VISIBLE);
            }
        });
    }

    private void addMetrics() {
        int[] titles = {R.string.stats_time, R.string.stats_plays, R.string.stats_tracks, R.string.stats_artists};
        for (int i = 0; i < 2; i++) {
            var row = new LinearLayout(this);
            binding.overview.addView(row);
            for (int j = 0; j < 2; j++) {
                int index = i * 2 + j;
                var tile = StatsMetricBinding.inflate(getLayoutInflater(), row, false);
                var size = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
                int space = getResources().getDimensionPixelSize(R.dimen.space_8);
                size.setMarginEnd(j == 0 ? space : 0);
                size.bottomMargin = space;
                row.addView(tile.getRoot(), size);
                tile.metricLabel.setText(titles[index]);
                metrics[index] = tile.metricValue;
            }
        }
    }

    private void render(ListeningStatistics stats) {
        current = stats;
        boolean empty = stats.overall.time == 0;
        metrics[0].setText(Ui.time(this, stats.overall.time));
        var number = java.text.NumberFormat.getIntegerInstance();
        metrics[1].setText(number.format(stats.overall.plays));
        metrics[2].setText(number.format(stats.trackCount));
        metrics[3].setText(number.format(stats.artistCount));
        binding.activeDays.setText(getResources().getQuantityString(R.plurals.stats_active_days_count,
                stats.daysActive, stats.daysActive));
        binding.message.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.message.setText(R.string.stats_empty);
        binding.openLibrary.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.activityPanel.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.chartWindow.setVisibility(model.period() == ListeningStatistics.Period.ALL ? View.VISIBLE : View.GONE);
        chart(chartCounts);
        ranks(binding.tracks, stats.tracks, false);
        ranks(binding.artists, stats.artists, true);
    }

    private void chart(boolean counts) {
        chartCounts = counts;
        if (current != null) binding.chart.setData(current, counts);
    }

    private void ranks(LinearLayout shelf, java.util.List<ListeningStatistics.Rank> ranks, boolean artists) {
        shelf.removeAllViews();
        if (ranks.isEmpty()) {
            var empty = new TextView(this);
            empty.setTextAppearance(R.style.TextAppearance_NgheNhac_Body);
            empty.setText(R.string.stats_no_rank);
            shelf.addView(empty);
            return;
        }
        int index = 0;
        for (var rank : ranks) {
            var row = RowPersonalBinding.inflate(getLayoutInflater(), shelf, false);
            String name = Ui.or(this, rank.name, R.string.track_missing_title);
            row.name.setText(getString(R.string.stats_rank_name, ++index, name));
            String detail = getString(R.string.stats_rank_detail, rank.count.plays, Ui.time(this, rank.count.time));
            row.detail.setText(detail);
            Ui.cover(row.artwork, rank.artwork, rank.uri);
            if (!artists) row.getRoot().setOnClickListener(v ->
                    new MaterialAlertDialogBuilder(this).setTitle(name)
                            .setMessage(Ui.or(this, rank.artist, R.string.unknown_artist) + "\n" + detail)
                            .setPositiveButton(android.R.string.ok, null).show());
            shelf.addView(row.getRoot());
        }
    }

    @Override protected void onStart() { super.onStart(); model.visible(true); }
    @Override protected void onStop() { model.visible(false); super.onStop(); }

    @Override protected void onSaveInstanceState(Bundle bundle) {
        bundle.putBoolean("chartCounts", chartCounts);
        super.onSaveInstanceState(bundle);
    }
}
