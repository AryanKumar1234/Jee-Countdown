package com.jee.countdown;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

/** All upcoming tests and the full syllabus plan, in one structured screen. */
public class TestsActivity extends Activity {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter RANGE =
            DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
    private static final String[] SUBJECTS = {"MATHS", "PHYSICS", "CHEMISTRY"};

    private float d;
    private int accent;
    private LinearLayout content;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_tests);
        d = getResources().getDisplayMetrics().density;
        accent = Updater.accentColor(this);
        content = findViewById(R.id.t_content);
        TextView title = findViewById(R.id.t_title);
        title.setTextColor(accent);
        TextView today = findViewById(R.id.t_today);
        today.setText("Today \u00B7 " + DAY.format(Schedule.today()) + " "
                + DATE.format(Schedule.today()));
        findViewById(R.id.t_back).setOnClickListener(v -> finish());
        build();
    }

    private void build() {
        Schedule s = Updater.scheduleData(this);
        LocalDate today = Schedule.today();
        content.removeAllViews();

        // ---- this week's syllabus
        Schedule.Block current = s.blockOn(today);
        content.addView(section("THIS WEEK'S SYLLABUS"));
        if (current == null) {
            content.addView(note("No revision block this week."));
        } else {
            content.addView(syllabusCard(current, true));
        }

        // ---- upcoming tests
        content.addView(section("UPCOMING TESTS"));
        Schedule.Entry todayEvent = s.eventOn(today);
        List<Schedule.Entry> next = s.upcomingEvents(today);
        int shown = 0;
        if (todayEvent != null) {
            content.addView(testCard(todayEvent, today));
            shown++;
        }
        for (Schedule.Entry e : next) {
            content.addView(testCard(e, today));
            shown++;
        }
        if (shown == 0) content.addView(note("No upcoming tests in the schedule."));

        // ---- full syllabus plan
        content.addView(section("SYLLABUS PLAN"));
        for (Schedule.Block blk : s.blocks()) {
            content.addView(syllabusCard(blk, blk == current));
        }
    }

    private TextView section(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(accent);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setLetterSpacing(0.2f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(24);
        lp.bottomMargin = dp(10);
        tv.setLayoutParams(lp);
        return tv;
    }

    private View note(String text) {
        LinearLayout card = card(0xFF2A2A30, 0);
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(0xFF9A9AA2);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        card.addView(tv);
        return card;
    }

    /** One upcoming test: date on the left, test name and countdown on the right. */
    private View testCard(Schedule.Entry e, LocalDate today) {
        boolean isToday = e.date.equals(today);
        LinearLayout card = card(isToday ? accent : 0xFF2A2A30, dp(1));
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout dateCol = new LinearLayout(this);
        dateCol.setOrientation(LinearLayout.VERTICAL);
        dateCol.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(64),
                LinearLayout.LayoutParams.WRAP_CONTENT);
        dlp.setMarginEnd(dp(12));
        dateCol.setLayoutParams(dlp);

        TextView dow = new TextView(this);
        dow.setText(DAY.format(e.date).toUpperCase(Locale.ENGLISH));
        dow.setTextColor(accent);
        dow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        dow.setTypeface(Typeface.DEFAULT_BOLD);
        dow.setLetterSpacing(0.12f);
        dow.setGravity(Gravity.CENTER);
        dateCol.addView(dow);

        TextView date = new TextView(this);
        date.setText(DATE.format(e.date).toUpperCase(Locale.ENGLISH));
        date.setTextColor(0xFFFFFFFF);
        date.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        date.setTypeface(Typeface.DEFAULT_BOLD);
        date.setGravity(Gravity.CENTER);
        dateCol.addView(date);
        card.addView(dateCol);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView name = new TextView(this);
        name.setText(e.label());
        name.setTextColor(0xFFFFFFFF);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        info.addView(name);

        LinearLayout meta = new LinearLayout(this);
        meta.setOrientation(LinearLayout.HORIZONTAL);
        meta.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = dp(4);
        meta.setLayoutParams(mlp);

        TextView when = new TextView(this);
        when.setText(whenText(today, e.date));
        when.setTextColor(isToday ? accent : 0xFFB8B8C0);
        when.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        when.setTypeface(Typeface.DEFAULT_BOLD);
        meta.addView(when);

        if (!e.exam.isEmpty()) {
            TextView badge = new TextView(this);
            badge.setText(e.exam);
            badge.setTextColor(0xFFFFFFFF);
            badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            badge.setTypeface(Typeface.DEFAULT_BOLD);
            badge.setLetterSpacing(0.08f);
            badge.setPadding(dp(7), dp(2), dp(7), dp(2));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(accent);
            bg.setCornerRadius(dp(6));
            badge.setBackground(bg);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            blp.setMarginStart(dp(8));
            badge.setLayoutParams(blp);
            meta.addView(badge);
        }
        info.addView(meta);
        card.addView(info);
        return card;
    }

    /** One syllabus block: date range and subject-wise topics. */
    private View syllabusCard(Schedule.Block blk, boolean highlight) {
        LinearLayout card = card(highlight ? accent : 0xFF2A2A30, highlight ? dp(2) : dp(1));

        TextView range = new TextView(this);
        range.setText(RANGE.format(blk.from) + " \u2013 " + RANGE.format(blk.to));
        range.setTextColor(highlight ? accent : 0xFF9A9AA2);
        range.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        range.setTypeface(Typeface.DEFAULT_BOLD);
        range.setLetterSpacing(0.08f);
        card.addView(range);

        String[] parts = blk.text.split("\\|");
        for (int i = 0; i < parts.length; i++) {
            String topics = parts[i].trim();
            if (topics.isEmpty()) continue;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = dp(8);
            row.setLayoutParams(rlp);

            TextView subj = new TextView(this);
            subj.setText(i < SUBJECTS.length ? SUBJECTS[i] : "OTHER");
            subj.setTextColor(accent);
            subj.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            subj.setTypeface(Typeface.DEFAULT_BOLD);
            subj.setLetterSpacing(0.08f);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(74),
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            subj.setLayoutParams(slp);
            row.addView(subj);

            TextView body = new TextView(this);
            body.setText(topics);
            body.setTextColor(0xFFE4E4EA);
            body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            body.setLineSpacing(dp(2), 1f);
            body.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(body);
            card.addView(row);
        }
        return card;
    }

    private LinearLayout card(int stroke, int strokeWidth) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF141418);
        g.setCornerRadius(dp(14));
        if (strokeWidth > 0) g.setStroke(strokeWidth, stroke);
        c.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        c.setLayoutParams(lp);
        return c;
    }

    private String whenText(LocalDate today, LocalDate date) {
        long n = ChronoUnit.DAYS.between(today, date);
        if (n <= 0) return "Today";
        if (n == 1) return "Tomorrow";
        return "in " + n + " days";
    }

    private int dp(int v) {
        return Math.round(v * d);
    }
}
