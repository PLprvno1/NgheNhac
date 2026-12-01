package com.example.nghenhac.ui.settings;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

public final class Appearance {
    public static final int SYSTEM = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
    public static final int LIGHT = AppCompatDelegate.MODE_NIGHT_NO;
    public static final int DARK = AppCompatDelegate.MODE_NIGHT_YES;

    private Appearance() {}

    public static int mode(Context context) {
        return context.getSharedPreferences("appearance", Context.MODE_PRIVATE).getInt("night_mode", DARK);
    }

    public static void select(Context context, int mode) {
        context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit().putInt("night_mode", mode).apply();
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    public static boolean dynamicColor(Context context) {
        return context.getSharedPreferences("appearance", Context.MODE_PRIVATE).getBoolean("dynamic_color", true);
    }

    public static void setDynamicColor(Context context, boolean enabled) {
        context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit().putBoolean("dynamic_color", enabled).apply();
    }
}
