package com.fireframe.home;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.UserManager;
import android.provider.Settings;

// Fire OS 6 can take over a minute to deliver BOOT_COMPLETED. Starting immediately at
// LOCKED_BOOT_COMPLETED loses focus to Amazon Home on AFTMM. Let it start its activity
// first, without holding up the ordered broadcast or delaying other receivers.
public class EarlyBoot extends Service {
    private static final String LAST_SHOWN = "last_shown_boot";
    private static final int DELAY_MS = 1600;

    public static class Receiver extends BroadcastReceiver {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(i.getAction()) && HomeWatcher.wanted(c)) {
                c.startService(new Intent(c, EarlyBoot.class));
            }
        }
    }

    private static int bootCount(Context c) {
        if (Build.VERSION.SDK_INT < 24) return -1;
        return Settings.Global.getInt(c.getContentResolver(), Settings.Global.BOOT_COUNT, -1);
    }

    static boolean alreadyShown(Context c) {
        int boot = bootCount(c);
        return boot >= 0 && Safe.prefs(c).getInt(LAST_SHOWN, -1) == boot;
    }

    // Record a real resume, not just a launch request. A late broadcast mustn't
    // interrupt playback even if the user has already left FireFrame.
    static void recordShown(Context c) {
        int boot = bootCount(c);
        if (boot >= 0 && Safe.prefs(c).getInt(LAST_SHOWN, -1) != boot) {
            Safe.prefs(c).edit().putInt(LAST_SHOWN, boot).apply();
        }
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        new Handler(getMainLooper()).postDelayed(() -> {
            try {
                // Safe and MainActivity need credential protected storage. If locked,
                // or if we can't deduplicate launches, leave it to BOOT_COMPLETED.
                if (Build.VERSION.SDK_INT != 25) return;
                UserManager user = getSystemService(UserManager.class);
                if (user == null || !user.isUserUnlocked()) return;
                if (bootCount(this) < 0 || alreadyShown(this) || Safe.active(this)) return;
                startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } finally {
                stopSelf(id);
            }
        }, DELAY_MS);
        return START_NOT_STICKY;
    }
}
