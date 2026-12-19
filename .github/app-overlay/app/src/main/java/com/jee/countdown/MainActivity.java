package com.jee.countdown;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import java.util.Calendar;

public class MainActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean ticking = false;
    private TextView title, sub, tests, label;
    private Button btnMains, btnAdvanced, btnTests;
    private int lastAccent = 0;
    private TextView[] nums;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!ticking) return;
            bind();
            long delay = 1000L - (System.currentTimeMillis() % 1000L);
            h.postAtTime(this, android.os.SystemClock.uptimeMillis() + Math.max(1L, delay));
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);
        title = findViewById(R.id.a_title);
        sub = findViewById(R.id.a_sub);
        tests = findViewById(R.id.a_tests);
        label = findViewById(R.id.a_label);
        nums = new TextView[]{
                findViewById(R.id.a_y), findViewById(R.id.a_d), findViewById(R.id.a_h),
                findViewById(R.id.a_m), findViewById(R.id.a_s)};

        Button mains = findViewById(R.id.a_mains);
        Button advanced = findViewById(R.id.a_advanced);
        btnMains = mains;
        btnAdvanced = advanced;
        btnTests = findViewById(R.id.a_open_tests);
        btnTests.setOnClickListener(v -> startActivity(new Intent(this, TestsActivity.class)));

        mains.setOnClickListener(v -> {
            Updater.selectMains(this);
            updateExamButtons(mains, advanced);
            bind();
        });
        // A normal tap selects the published JEE Advanced 2027 date.
        // Long-press remains available for a custom date.
        advanced.setOnClickListener(v -> {
            Updater.selectAdvancedDefault(this);
            updateExamButtons(mains, advanced);
            bind();
        });
        advanced.setOnLongClickListener(v -> {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(Updater.advancedEpochMillis(this));
            new DatePickerDialog(this, (view, year, month, day) -> {
                // the countdown always ends at 12:00 AM (midnight) IST on the chosen day, like JEE Mains
                long midnight = java.time.ZonedDateTime.of(year, month + 1, day, 0, 0, 0, 0, Schedule.IST)
                        .toInstant().toEpochMilli();
                Updater.selectAdvanced(this, midnight);
                updateExamButtons(mains, advanced);
                bind();
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
            return true;
        });
        updateExamButtons(mains, advanced);

        findViewById(R.id.a_gear).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        Updater.schedule(this);
        Updater.startLive(this);   // keeps widget seconds running too
        Updater.pokeForce(this);   // fetch the latest date and news
        ticking = true;
        h.post(tick);
    }

    @Override
    protected void onPause() {
        ticking = false;
        h.removeCallbacks(tick);
        super.onPause();
    }

    private void updateExamButtons(Button mains, Button advanced) {
        boolean isAdvanced = Updater.isAdvanced(this);
        mains.setAlpha(isAdvanced ? 0.55f : 1f);
        advanced.setAlpha(isAdvanced ? 1f : 0.55f);
        lastAccent = 0;   // force the accent colour to be re-applied for the new selection
        applyAccent();
    }

    /** Colours the screen with the selected exam's phase colour, like the Style 1 widget. */
    private void applyAccent() {
        int accent = Updater.accentColor(this);
        if (accent == lastAccent || btnMains == null || btnTests == null) return;
        lastAccent = accent;
        boolean isAdvanced = Updater.isAdvanced(this);
        ColorStateList on = ColorStateList.valueOf(accent);
        ColorStateList off = ColorStateList.valueOf(0xFF343438);
        btnMains.setBackgroundTintList(isAdvanced ? off : on);
        btnAdvanced.setBackgroundTintList(isAdvanced ? on : off);
        btnTests.setBackgroundTintList(ColorStateList.valueOf(accent));
        label.setTextColor(accent);
    }

    private void bind() {
        applyAccent();
        final int accent = lastAccent != 0 ? lastAccent : 0xFFE10600;
        long[] v = Updater.parts(this);
        boolean leadingZero = true;
        for (int i = 0; i < 5; i++) {
            if (v[i] != 0) leadingZero = false;
            nums[i].setText(v[i] < 10 ? "0" + v[i] : String.valueOf(v[i]));
            nums[i].setTextColor(leadingZero && i < 4 ? accent : 0xFFFFFFFF);
        }
        title.setText(Updater.title(this));
        sub.setText(Updater.subtitle(this));
        String t = Updater.testsScreenText(this);
        if (t == null) {
            tests.setVisibility(View.GONE);
        } else {
            tests.setVisibility(View.VISIBLE);
            if (!t.contentEquals(tests.getText())) tests.setText(t);   // avoid re-laying out every second
        }
    }
}
