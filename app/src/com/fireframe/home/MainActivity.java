package com.fireframe.home;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.ViewTreeObserver;

// FireFrame as an app: the Home screen in a window of its own. See HomeScreen for everything else.
public class MainActivity extends Activity {
    HomeScreen screen;
    int resumeId;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Safe.active(this)) {
            // After repeated crashes only the app list opens FireFrame; anything else (Home, boot) leaves
            // Amazon's home screen alone. The app list's launch counts as the user wanting it back.
            if (!getIntent().hasCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)) {
                finish();
                return;
            }
            Safe.clear(this);
        }
        screen = new HomeScreen(this);
        screen.applyExtras(getIntent());
        setContentView(screen);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        screen.applyExtras(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (screen == null) return; // finished in onCreate by the crash guard, see there
        if (android.os.Build.VERSION.SDK_INT == 25) EarlyBoot.recordShown(this);
        HomeService.pausedUntil = 0;
        HomeService.appInFront(true);
        HomeWatcher.start(this);
        screen.onShown(false);
        screen.post(screen.welcome::startIfFresh);
        final int id = ++resumeId;
        // Once this has drawn, the overlay covering Amazon's launcher can step aside. Not sooner, or
        // Amazon's launcher shows through for a moment.
        screen.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                screen.getViewTreeObserver().removeOnPreDrawListener(this);
                if (id == resumeId) tellWhenDrawn(id);
                return true;
            }
        });
    }

    // Drawing can take longer than any fixed delay when memory is short, so wait until the picture has gone to the
    // screen, and a little more for Android to show the window. The long delay is only in case that is never reported.
    private void tellWhenDrawn(int id) {
        final Runnable shown = new Runnable() {
            boolean told;
            @Override public void run() {
                if (told || id != resumeId) return;
                told = true;
                screen.removeCallbacks(this);
                HomeService.appShown();
            }
        };
        if (android.os.Build.VERSION.SDK_INT < 29 || !screen.isHardwareAccelerated()) {
            screen.postDelayed(shown, 150);
            return;
        }
        screen.getViewTreeObserver().registerFrameCommitCallback(() -> screen.postDelayed(shown, 150));
        screen.postDelayed(shown, 2000);
    }

    @Override
    protected void onPause() {
        // A late frame or timeout from this visit must not dismiss the next Home overlay.
        resumeId++;
        super.onPause();
    }

    @Override
    protected void onStop() {
        super.onStop();
        HomeService.appInFront(false);
    }

    // Fire TV starts on Amazon's home screen; this opens FireFrame as soon as the TV has booted, or FireFrame has updated.
    public static class Boot extends BroadcastReceiver {
        @Override
        public void onReceive(Context c, Intent i) {
            HomeWatcher.start(c);
            // Fire OS 6: EarlyBoot already showed FireFrame on this boot, so don't open it again over an app.
            if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())
                    && android.os.Build.VERSION.SDK_INT == 25 && EarlyBoot.alreadyShown(c)) return;
            // A new version likely fixes whatever crashed, so an update ends the crash guard's pause.
            if (Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())) Safe.clear(c);
            if (Safe.active(c)) return; // after repeated crashes, leave Amazon's home screen alone
            // Fire OS tells apps about the boot one at a time, so this can come long after HomeService has covered
            // Amazon's home screen, when the user is in an app: leave that app in front (see BootMath).
            if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()) && HomeService.running != null
                    && !BootMath.openAtBoot(HomeService.front, HomeService.AMAZON_HOME)) return;
            c.startActivity(new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
    }
}
