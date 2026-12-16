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
        HomeWatcher.start(this);
        screen.onShown(false);
        screen.post(screen.welcome::startIfFresh);
        // Once this has drawn, the overlay covering Amazon's launcher can step aside. Not sooner, or
        // Amazon's launcher shows through for a moment.
        screen.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                screen.getViewTreeObserver().removeOnPreDrawListener(this);
                screen.postDelayed(HomeService::appShown, 150);
                return true;
            }
        });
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
