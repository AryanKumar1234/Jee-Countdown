package com.jee.countdown;

import java.io.BufferedReader;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;

/**
 * The institute's test schedule (res/raw/schedule.txt): which test falls on which day, the
 * revision block of the week, and one hand-written quote per day. No Android classes in here.
 */
final class Schedule {
    static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH);
    private static final String SEP = "  \u00B7  ";

    /** One calendar day of the schedule. */
    static final class Entry {
        final LocalDate date;
        final String tests;   // e.g. "GTM-2 + RPTA-1", empty if none
        final String exam;    // e.g. "JEE MAIN", empty if none
        final String quote;

        Entry(LocalDate date, String tests, String exam, String quote) {
            this.date = date;
            this.tests = tests;
            this.exam = exam;
            this.quote = quote;
        }

        /** A day worth listing as a test: an institute test and/or the real exam. */
        boolean isEvent() {
            return !tests.isEmpty() || !exam.isEmpty();
        }

        String label() {
            if (exam.isEmpty()) return tests;
            return tests.isEmpty() ? exam : exam + " + " + tests;
        }
    }

    static final class Block {
        final LocalDate from, to;
        final String text;

        Block(LocalDate from, LocalDate to, String text) {
            this.from = from;
            this.to = to;
            this.text = text;
        }
    }

    private final TreeMap<LocalDate, Entry> days = new TreeMap<>();
    private final List<Block> blocks = new ArrayList<>();

    static Schedule empty() {
        return new Schedule();
    }

    /** Parses schedule.txt. Bad lines are skipped, so a typo never breaks the widget. */
    static Schedule parse(BufferedReader r) throws IOException {
        Schedule s = new Schedule();
        String line;
        while ((line = r.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            try {
                if (line.startsWith("day|")) {
                    String[] f = line.split("\\|", 5);     // day|date|tests|exam|quote
                    if (f.length < 5) continue;
                    LocalDate d = LocalDate.parse(f[1].trim());
                    s.days.put(d, new Entry(d, f[2].trim().replace("+", " + ").replaceAll("\\s+\\+\\s+", " + "),
                            f[3].trim(), f[4].trim()));
                } else if (line.startsWith("block|")) {
                    String[] f = line.split("\\|", 4);     // block|from|to|text
                    if (f.length < 4) continue;
                    s.blocks.add(new Block(LocalDate.parse(f[1].trim()), LocalDate.parse(f[2].trim()), f[3].trim()));
                }
            } catch (Exception ignored) {
                // skip a malformed line
            }
        }
        return s;
    }

    /** Today's date in India, which is the clock the schedule is written in. */
    static LocalDate today() {
        return LocalDate.now(IST);
    }

    /** The hand-written quote for this day, or null if the day is not in the schedule. */
    String quote(LocalDate d) {
        Entry e = days.get(d);
        return e == null || e.quote.isEmpty() ? null : e.quote;
    }

    /** Tests (and real exam days) strictly after {@code after}, soonest first. */
    List<Entry> upcoming(LocalDate after, int max) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : days.tailMap(after, false).values()) {
            if (!e.isEvent()) continue;
            out.add(e);
            if (out.size() >= max) break;
        }
        return out;
    }

    private Entry todayEvent(LocalDate today) {
        Entry e = days.get(today);
        return e != null && e.isEvent() ? e : null;
    }

    /** The institute test or exam on this day, or null if there is none. */
    Entry eventOn(LocalDate d) {
        return todayEvent(d);
    }

    /** Every test or exam strictly after {@code after}, soonest first. */
    List<Entry> upcomingEvents(LocalDate after) {
        return upcoming(after, Integer.MAX_VALUE);
    }

    /** The revision block that covers this day, or null (Sundays, exam days, gaps). */
    Block blockOn(LocalDate today) {
        for (Block b : blocks) {
            if (!today.isBefore(b.from) && !today.isAfter(b.to)) return b;
        }
        return null;
    }

    /** All revision blocks in the schedule file. */
    List<Block> blocks() {
        return new ArrayList<>(blocks);
    }

    /** Short line for the widget, e.g. "Next: RPTM-1 (Sat 12 Dec)  ·  GTM-2 + RPTA-1 (Sun 13 Dec)". Null if nothing is left. */
    String widgetLine(LocalDate today) {
        Entry now = todayEvent(today);
        List<Entry> next = upcoming(today, now != null ? 1 : 2);
        if (now == null && next.isEmpty()) return null;
        StringBuilder sb = new StringBuilder();
        if (now != null) sb.append("Today: ").append(now.label());
        for (int i = 0; i < next.size(); i++) {
            Entry e = next.get(i);
            if (sb.length() > 0) sb.append(SEP);
            if (i == 0) sb.append("Next: ");
            sb.append(e.label()).append(" (").append(DAY_FMT.format(e.date)).append(")");
        }
        return sb.toString();
    }

    /** What this week's revision block covers, or null (Sundays, full-syllabus GTM days). */
    String track(LocalDate today) {
        Block b = blockOn(today);
        return b == null ? null : b.text;
    }

    /**
     * Text for the Style 1 widgets: this week's syllabus plus today's and the next tests.
     * Two logical lines so the widget shows the full picture without opening the app.
     */
    String widgetText(LocalDate today) {
        String track = track(today);
        String tests = widgetLine(today);
        if (track == null && tests == null) return null;
        StringBuilder sb = new StringBuilder();
        if (track != null) sb.append("SYLLABUS \u00B7 ").append(track);
        if (tests != null) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(tests);
        }
        return sb.toString();
    }

    /** Multi-line text for the app screen: this week's track, today's test and the next few. Null if empty. */
    String screenText(LocalDate today, int maxNext) {
        StringBuilder sb = new StringBuilder();
        String track = track(today);
        Entry now = todayEvent(today);
        List<Entry> next = upcoming(today, maxNext);
        if (track != null) sb.append("This week: ").append(track);
        if (now == null && next.isEmpty()) return sb.length() == 0 ? null : sb.toString();
        if (sb.length() > 0) sb.append('\n');
        sb.append("UPCOMING TESTS");
        if (now != null) sb.append("\nToday \u00B7 ").append(now.label());
        for (Entry e : next) {
            sb.append('\n').append(DAY_FMT.format(e.date)).append(" \u00B7 ").append(e.label())
                    .append(" (").append(inDays(today, e.date)).append(")");
        }
        return sb.toString();
    }

    private static String inDays(LocalDate today, LocalDate d) {
        long n = ChronoUnit.DAYS.between(today, d);
        return n == 1 ? "tomorrow" : "in " + n + " days";
    }
}
