package com.fireframe.home;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

// Amazon's settings in Ukrainian. Amazon has no Ukrainian texts, and they can't be added without root. So this reads
// the page in front through the accessibility service, and lays a Ukrainian copy over the parts it understands.
// Amazon's page keeps working underneath: the copy never gets a key. AmazonCopy decides what is drawn, AmazonView draws.
final class AmazonSettings {
    static final String GRID = ".MainSettingsActivity"; // in Amazon's launcher
    // The pages of the settings with the standard layout, in several of Amazon's apps: the start of their activities' names.
    static final String[] PAGES = {
        "com.amazon.tv.settings.v2.tv.", "com.amazon.tv.devicecontrolsettings.", "com.amazon.vizzini.setting.",
        "com.amazon.tv.livetv.settings.", "com.amazon.venezia.settings.", "com.amazon.tv.notificationcenter.settings.",
        "com.amazon.tv.legal.notices.", "com.amazon.tv.parentalcontrols.",
    };
    static final String PANEL = "com.amazon.tv.quicksettings.ui"; // opens over any page with a long press on Home
    static final int MORE_EVENTS = AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED | AccessibilityEvent.TYPE_VIEW_FOCUSED
            | AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED; // the last one for Android's short messages
    // Without this flag Android leaves out the icons in a list, and the copy would hide them.
    static final int MORE_VIEWS = AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;
    static final int MOST_NODES = 600; // a page has about 40

    private final HomeService service;
    private final WindowManager wm;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final AmazonCopy copy = new AmazonCopy(AmazonTexts.parse(""));
    private AmazonView view;
    private HandlerThread thread; // reading a page takes 10 to 100 ms, so it never happens on the main thread
    private Handler reader;
    private boolean attached, open, loaded, failed;
    private volatile int visit; // counts up when the settings are left, so that a late reading is dropped
    private int nodes; // of the page being read

    AmazonSettings(HomeService service, WindowManager wm) {
        this.service = service;
        this.wm = wm;
    }

    // The setting makes sense at all: Fire OS 8, and FireFrame in Ukrainian.
    static boolean possible() {
        return Build.VERSION.SDK_INT >= 30 && L.ukrainian();
    }

    private boolean wanted() {
        SharedPreferences p = Updater.prefs(service);
        return possible() && "on".equals(p.getString("amazon_uk", "on")) && !Safe.active(service);
    }

    // The window is there from the start, hidden: adding it when the settings open would take too long.
    void attach() {
        if (attached || Build.VERSION.SDK_INT < 30) return;
        try {
            view = new AmazonView(service, copy, this::fail);
            view.setVisibility(View.GONE);
            wm.addView(view, new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, HomeService.HIDDEN, PixelFormat.TRANSLUCENT));
            attached = true;
            main.postDelayed(preload, 10000); // not at once: the TV may just be starting
            listen(false); // in case the last process ended while the settings were open
        } catch (RuntimeException e) {
            Log.w("FireFrame", "No window over Amazon's settings", e);
        }
    }

    void detach() {
        leave();
        main.removeCallbacks(preload);
        if (attached) {
            try { wm.removeViewImmediate(view); } catch (RuntimeException e) { /* already gone */ }
        }
        attached = false;
        if (thread != null) thread.quitSafely();
        thread = null;
    }

    // FireFrame is about to open the settings. Showing a hidden window takes a few tenths of a second, so start now.
    void prepare() {
        attach();
        if (!attached || open || !wanted()) return;
        view.setVisibility(View.VISIBLE);
        main.removeCallbacks(tidy);
        main.postDelayed(tidy, 5000);
    }

    private final Runnable tidy = new Runnable() {
        @Override public void run() { if (!open) view.setVisibility(View.GONE); }
    };
    private final Runnable look = new Runnable() {
        @Override public void run() { if (copy.waiting()) request(); redraw(); }
    };

    void event(AccessibilityEvent e) {
        if (!attached && Build.VERSION.SDK_INT < 30) return;
        try {
            handle(e);
        } catch (Throwable t) {
            fail(t);
        }
    }

    private void handle(AccessibilityEvent e) {
        long now = SystemClock.uptimeMillis();
        int type = e.getEventType();
        String pkg = String.valueOf(e.getPackageName()), cls = String.valueOf(e.getClassName());
        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            boolean grid = pkg.equals(HomeService.AMAZON_HOME) && cls.endsWith(GRID);
            if (grid || isPage(cls)) {
                boolean ready = view != null && view.getVisibility() == View.VISIBLE;
                if (failed || !start()) return;
                if (grid) copy.gridOpened(e.getWindowId(), now, ready); else copy.pageOpened(now);
                request();
                redraw();
            } else if (isOther(pkg, cls)) {
                failed = false; // the next time the settings open, it's worth another try
                leave();
            } else if (open) {
                request(); // a dialog, the keyboard, or a view that calls itself a window
            }
            return;
        }
        if (!open) return;
        if (type == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            if ((e.getWindowChanges() & AccessibilityEvent.WINDOWS_CHANGE_ADDED) != 0 && isApp(e.getWindowId())) {
                copy.windowAdded(e.getWindowId(), now);
                redraw();
            }
        } else if (type == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED) {
            if (!cls.contains("Toast")) return;
            copy.message(now);
            redraw();
        } else if (type == AccessibilityEvent.TYPE_VIEW_FOCUSED && !e.getText().isEmpty()) {
            if (copy.focused(String.valueOf(e.getText().get(0)), now)) redraw();
        }
        request();
    }

    // Another app, or another screen of Amazon's: its home screen, or the quick menu. Within the settings, dialogs and
    // lists report themselves as windows too, with names of Android's.
    private boolean isOther(String pkg, String cls) {
        if (HomeService.IGNORED.contains(pkg) || pkg.equals(PANEL) || pkg.equals(service.getPackageName())) return false;
        // The keyboard, which needn't be Amazon's, opens over the settings without leaving them.
        String keyboard = Settings.Secure.getString(service.getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
        if (keyboard != null && keyboard.startsWith(pkg + "/")) return false;
        return !isFamily(pkg) || cls.startsWith("com.amazon.");
    }

    private static boolean isFamily(String pkg) {
        if (pkg.equals(HomeService.AMAZON_HOME)) return true;
        for (String start : PAGES) if (start.startsWith(pkg + ".")) return true;
        return false;
    }

    private static boolean isPage(String cls) {
        for (String start : PAGES) if (cls.startsWith(start)) return true;
        return false;
    }

    // Only an app's window can be a page: not FireFrame's own, the keyboard or the system's. One that is so new that
    // it isn't listed yet may be.
    private boolean isApp(int window) {
        for (AccessibilityWindowInfo w : service.getWindows()) {
            if (w.getId() == window) return w.getType() == AccessibilityWindowInfo.TYPE_APPLICATION;
        }
        return true;
    }

    private boolean start() {
        if (open) return true;
        attach();
        if (!attached || !wanted()) return false;
        open = true;
        listen(true);
        view.setVisibility(View.VISIBLE);
        load();
        return true;
    }

    // Loading the table takes a few tenths of a second, longer than a page may stay covered.
    private final Runnable preload = new Runnable() {
        @Override public void run() { if (attached && wanted()) load(); }
    };

    private void load() {
        if (thread == null) {
            thread = new HandlerThread("amazon-settings");
            thread.start();
            reader = new Handler(thread.getLooper());
        }
        if (loaded) return;
        loaded = true;
        reader.post(this::readTable); // before the first reading, on the same thread
    }

    // Something else is in front: draw nothing, and stop listening.
    void leave() {
        try {
            stop();
        } catch (Throwable t) {
            Log.w("FireFrame", "Can't leave Amazon's settings", t);
        }
    }

    private void stop() {
        visit++;
        copy.leave();
        main.removeCallbacks(look);
        if (view != null) {
            view.setVisibility(View.GONE);
            view.invalidate();
        }
        if (!open) return;
        open = false;
        if (reader != null) reader.removeCallbacks(read);
        listen(false);
    }

    private void fail() { fail(null); }

    // Whatever went wrong here must not take the Home button with it, so it ends here.
    private void fail(Throwable t) {
        if (t != null) Log.w("FireFrame", "Amazon's settings stay in English", t);
        failed = true;
        leave();
    }

    // Asks for more events and views while the settings are open, and only then: it costs time in every app.
    private void listen(boolean more) {
        AccessibilityServiceInfo info = service.getServiceInfo();
        if (info == null) return; // the service is going away
        info.eventTypes = more ? info.eventTypes | MORE_EVENTS : info.eventTypes & ~MORE_EVENTS;
        info.flags = more ? info.flags | MORE_VIEWS : info.flags & ~MORE_VIEWS;
        service.setServiceInfo(info);
    }

    private void readTable() {
        try (InputStream in = service.getAssets().open("amazon-uk.txt")) {
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            byte[] part = new byte[16384];
            for (int n; (n = in.read(part)) > 0; ) all.write(part, 0, n);
            AmazonTexts texts = AmazonTexts.parse(all.toString("UTF-8"));
            main.post(() -> copy.use(texts));
            texts.find("no such text"); // looks through all patterns, so that they are ready before they are needed
        } catch (Throwable t) {
            main.post(() -> { loaded = false; fail(t); });
        }
    }

    // ---- Reading ----

    private void request() {
        if (!open || reader == null) return;
        reader.removeCallbacks(read); // one reading for a burst of events
        reader.post(read);
    }

    private final Runnable read = new Runnable() {
        @Override public void run() {
            int now = visit;
            long began = SystemClock.uptimeMillis();
            try {
                AmazonPage page = page();
                main.post(() -> { if (now == visit && open) show(page, began); });
            } catch (Throwable t) {
                main.post(() -> { if (now == visit) fail(t); });
            }
        }
    };

    // The page in front. Null if there is nothing to read at the moment.
    private AmazonPage page() {
        for (AccessibilityWindowInfo w : service.getWindows()) {
            if (w.getType() == AccessibilityWindowInfo.TYPE_INPUT_METHOD) return AmazonPage.other(); // the copy would hide it
        }
        AccessibilityNodeInfo root = service.getRootInActiveWindow();
        if (root == null) return null;
        String pkg = String.valueOf(root.getPackageName());
        // FireFrame itself can still be in front for a moment after it opened the settings.
        if (!isFamily(pkg)) return pkg.equals(service.getPackageName()) ? new AmazonPage() : AmazonPage.other();
        nodes = 0;
        AmazonNode copied = copy(root);
        return nodes > MOST_NODES ? new AmazonPage() : AmazonPage.of(copied);
    }

    private AmazonNode copy(AccessibilityNodeInfo n) {
        nodes++;
        List<AmazonNode> children = new ArrayList<>();
        for (int i = 0; i < n.getChildCount() && nodes <= MOST_NODES; i++) {
            AccessibilityNodeInfo c = n.getChild(i);
            if (c == null) continue;
            children.add(copy(c));
            c.recycle();
        }
        Rect b = new Rect();
        n.getBoundsInScreen(b);
        String id = text(n.getViewIdResourceName());
        return new AmazonNode(id.substring(id.indexOf('/') + 1), text(n.getClassName()), text(n.getText()), text(n.getContentDescription()),
                b.left, b.top, b.right, b.bottom, n.isFocused(), n.isVisibleToUser(),
                n.getActionList().contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD), children);
    }

    private static String text(CharSequence s) { return s == null ? "" : s.toString(); }

    private void show(AmazonPage page, long began) {
        try {
            copy.read(page, began, SystemClock.uptimeMillis());
            redraw();
        } catch (Throwable t) {
            fail(t);
        }
    }

    // Draws, and looks again as long as a page isn't there yet: Amazon doesn't report every step of building it.
    private void redraw() {
        view.invalidate();
        main.removeCallbacks(look);
        long wake = copy.wakeAt();
        if (wake < 0) return;
        long left = Math.max(0, wake - SystemClock.uptimeMillis());
        main.postDelayed(look, copy.waiting() ? Math.min(100, left) : left);
    }
}
