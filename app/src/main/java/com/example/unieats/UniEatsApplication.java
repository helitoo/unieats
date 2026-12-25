package com.example.unieats;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

public class UniEatsApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Every layout uses light colors only; in dark mode the status bar icons would be white on white.
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
    }
}
