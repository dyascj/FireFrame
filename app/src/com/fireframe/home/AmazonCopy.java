package com.fireframe.home;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

// What FireFrame draws over Amazon's settings, and when. Amazon reports where its list is only about every 100 ms
// while it moves, so the copy slides by itself to the row that Amazon says is selected. It never guesses that row.
// Times are in milliseconds. Used from one thread only.
final class AmazonCopy {
    static final long GIVE_UP_MS = 700; // for as long, Amazon's page may be hidden without being understood
    static final long SLIDE_MS = 220;
    static final long MESSAGE_MS = 3500; // as long as Android shows a long one

    static final class Line {
        final int index;
        final boolean heading;
        final String title, sub; // in Ukrainian, or Amazon's own if there is no translation; sub can be null

        Line(int index, boolean heading, String title, String sub) {
            this.index = index;
            this.heading = heading;
            this.title = title;
            this.sub = sub;
        }
    }

    static final class Frame {
        boolean cover;               // the whole screen in the background colour
        AmazonPage page;             // null for none
        AmazonPage.Parts parts = new AmazonPage.Parts();
        List<Line> lines = new ArrayList<>();
        float position;              // the index of the line in the selected place, with a fraction while sliding
        boolean moving;
        String captionTitle, captionText; // if parts.caption; the text can be null

        boolean empty() {
            return !cover && !parts.title && !parts.list && !parts.details && !parts.caption && !parts.grid;
        }
    }

    private AmazonTexts texts;
    private boolean inGrid, coversGrid;
    private int gridWindow;
    private long coverEnds = -1, failsAt = -1; // when to give up on the cover, and on the page; -1 for not
    private long messageEnds = -1;
    private AmazonPage page;
    private AmazonPage.Parts parts = new AmazonPage.Parts();
    private boolean listCovered;
    private final TreeMap<Integer, AmazonPage.Row> rows = new TreeMap<>(); // also those that left the screen
    private Integer first; // the index of the first row of the list, once it has been in sight
    private List<Line> lines = new ArrayList<>();
    private int selected;
    private float from;
    private long slideStart, followedAt;

    AmazonCopy(AmazonTexts texts) { this.texts = texts; }

    // The table takes a moment to load. Nothing is known without it.
    void use(AmazonTexts loaded) { texts = loaded; }

    // Amazon's grid comes to the front. Covered until it's read, unless it can be seen already: then a cover would
    // only flicker.
    void gridOpened(int window, long now, boolean cover) {
        forget();
        inGrid = true;
        gridWindow = window;
        coversGrid = cover;
        coverEnds = cover ? now + GIVE_UP_MS : -1;
        failsAt = cover ? -1 : now + GIVE_UP_MS; // until then, it's worth looking again
    }

    // Another window is there. From the grid, that is a page: cover it before it draws. The grid's own window can be
    // reported after the grid has opened, and isn't one.
    void windowAdded(int window, long now) {
        if (!inGrid || window == gridWindow) return;
        coversGrid = false;
        coverEnds = now + GIVE_UP_MS;
    }

    // A page comes to the front. From the grid, it's covered like its window. What is added later, such as a dialog,
    // isn't a page from the grid any more.
    void pageOpened(long now) {
        expire(now);
        if (inGrid && coverEnds < 0) windowAdded(gridWindow - 1, now);
        inGrid = false;
    }

    // Amazon shows a short message. Android draws it below this window, so make room.
    void message(long now) {
        messageEnds = now + MESSAGE_MS;
    }

    // Something else comes to the front.
    void leave() {
        forget();
        inGrid = false;
        coverEnds = messageEnds = -1;
    }

    private void forget() {
        page = null;
        parts = new AmazonPage.Parts();
        rows.clear();
        first = null;
        lines = new ArrayList<>();
        failsAt = -1;
    }

    // What was read: the page, or null if there was nothing to read. began is when the reading started.
    void read(AmazonPage read, long began, long now) {
        expire(now);
        boolean list = read != null && read.kind == AmazonPage.Kind.LIST;
        if (read == null || list && read.selected < 0) {
            if (coverEnds < 0 && failsAt < 0) failsAt = now + GIVE_UP_MS; // until then, it's read again
            return;
        }
        failsAt = -1;
        if (!list) {
            // Under the cover, this is still the grid, or a page that isn't complete yet.
            if (read.kind == AmazonPage.Kind.GRID && coversGrid || read.kind == AmazonPage.Kind.OTHER) coverEnds = -1;
            forget();
            if (read.kind == AmazonPage.Kind.UNKNOWN && coverEnds < 0) inGrid = false; // a page of another layout
            if (read.kind == AmazonPage.Kind.GRID) {
                inGrid = true;
                page = read;
                parts = read.parts(texts);
            }
            return;
        }
        coverEnds = -1;
        inGrid = false;
        boolean same = page != null && page.kind == read.kind && same(page.title, read.title) && same(page.heading, read.heading);
        if (!same) forget();
        page = read;
        parts = read.parts(texts);
        listCovered = same ? listCovered && read.plainRows : parts.list;
        parts.list = listCovered;
        parts.caption = !listCovered && texts.find(read.rows.get(read.selected).title) != null;
        remember(read, began, now);
    }

    private static boolean same(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    // Adds the rows to those remembered, and slides to the selected one.
    private void remember(AmazonPage read, long began, long now) {
        Integer base = fit(read);
        boolean fresh = base == null;
        if (fresh) {
            rows.clear();
            first = null;
            base = 0;
        }
        for (int i = 0; i < read.rows.size(); i++) rows.put(base + i, read.rows.get(i));
        if (read.atTop) {
            first = base;
            rows.headMap(base).clear();
        }
        if (read.atEnd()) rows.tailMap(base + read.rows.size()).clear(); // a switch can hide the rows after it
        int to = base + read.selected;
        if (fresh) {
            selected = to;
            from = to;
            slideStart = now - SLIDE_MS;
        } else if (began >= followedAt) {
            slide(to, now);
        }
        lines = lines();
    }

    // The index of the first row that was read, going by the rows remembered; null if they don't fit together.
    private Integer fit(AmazonPage read) {
        if (rows.isEmpty()) return null;
        Integer best = null;
        int most = 0;
        for (int base = rows.firstKey() - read.rows.size() + 1; base <= rows.lastKey(); base++) {
            int equal = 0;
            boolean fits = true;
            for (int i = 0; i < read.rows.size(); i++) {
                AmazonPage.Row known = rows.get(base + i);
                if (known == null) continue;
                if (known.title.equals(read.rows.get(i).title)) equal++;
                else fits = false;
            }
            boolean nearer = best != null && equal == most
                    && Math.abs(base + read.selected - selected) < Math.abs(best + read.selected - selected);
            if (fits && equal > 0 && (equal > most || nearer)) {
                best = base;
                most = equal;
            }
        }
        return best;
    }

    // Amazon selected the row with this title. True if the copy follows already; otherwise the next reading tells.
    boolean focused(String title, long now) {
        if (page == null || !listCovered) return false;
        Integer to = null;
        for (Map.Entry<Integer, AmazonPage.Row> e : rows.entrySet()) {
            if (!e.getValue().title.equals(title)) continue;
            if (to != null) return false; // two rows with this name
            to = e.getKey();
        }
        if (to == null || Math.abs(to - selected) > 1) return false; // a key moves by one: this may be another row with that name
        followedAt = now;
        slide(to, now);
        return true;
    }

    private void slide(int to, long now) {
        if (to == selected) return;
        from = position(now);
        selected = to;
        slideStart = now;
    }

    private float position(long now) {
        float t = Math.max(0, Math.min(1, (now - slideStart) / (float) SLIDE_MS));
        return t == 1 ? selected : from + (selected - from) * (1 - (1 - t) * (1 - t));
    }

    private List<Line> lines() {
        List<Line> found = new ArrayList<>();
        if (first != null && page.heading != null) found.add(new Line(first - 1, true, translated(page.heading), null));
        for (Map.Entry<Integer, AmazonPage.Row> e : rows.entrySet()) {
            AmazonPage.Row r = e.getValue();
            found.add(new Line(e.getKey(), false, translated(r.title), r.sub == null ? null : translated(r.sub)));
        }
        return found;
    }

    String translated(String english) {
        String uk = texts.find(english);
        return uk == null ? english : uk;
    }

    private void expire(long now) {
        if (coverEnds >= 0 && now >= coverEnds) {
            coverEnds = -1;
            if (page == null) inGrid = false;
        }
        if (messageEnds >= 0 && now >= messageEnds) messageEnds = -1;
        if (failsAt >= 0 && now >= failsAt) forget();
    }

    // When the frame changes without anything being called, or -1.
    long wakeAt() {
        long first = -1;
        for (long t : new long[] {coverEnds, failsAt, messageEnds}) if (t >= 0 && (first < 0 || t < first)) first = t;
        return first;
    }

    // The page isn't there yet, so it's worth reading it again soon.
    boolean waiting() { return coverEnds >= 0 || failsAt >= 0; }

    Frame frame(long now) {
        expire(now);
        Frame f = new Frame();
        if (messageEnds >= 0) return f;
        f.cover = coverEnds >= 0;
        if (f.cover || page == null) return f;
        f.page = page;
        f.parts = parts;
        f.lines = lines;
        if (parts.caption) {
            f.captionTitle = texts.find(page.rows.get(page.selected).title);
            f.captionText = texts.find(page.details);
        }
        f.position = position(now);
        f.moving = now - slideStart < SLIDE_MS;
        return f;
    }
}
