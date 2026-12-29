package com.fireframe.home;

import android.content.Context;

import java.util.Locale;

// What this fork adds to FireFrame's home screen. HomeScreen calls it in lines marked "// Ukrainian home", so that
// taking over a later FireFrame stays easy: see docs/CONTRIBUTING.md. The fork's dock apps are in UaApps.
final class UaHome {
    private UaHome() {}

    // The first language chosen for the TV. Locale.getDefault() can be another one: Android gives an app that has
    // no resources in the first language the next one it knows, which is English on a Ukrainian Fire TV.
    static Locale tvLanguage() {
        return android.os.Build.VERSION.SDK_INT >= 24 ? android.os.LocaleList.getDefault().get(0) : Locale.getDefault();
    }

    // What the owner set for the TV, or what is usual in its language. DateFormat.is24HourFormat would go by the
    // language Android gives this app, see tvLanguage.
    static boolean tv24Hours(Context c) {
        String set = android.provider.Settings.System.getString(c.getContentResolver(), android.provider.Settings.System.TIME_12_24);
        if ("12".equals(set) || "24".equals(set)) return "24".equals(set);
        String usual = android.text.format.DateFormat.getBestDateTimePattern(L.tv(), "jmm");
        return usual.indexOf('H') >= 0 || usual.indexOf('k') >= 0;
    }

    // FireFrame's own update, chosen in the gear's menu. With the file downloaded already, Android asks at once, so
    // the caption says to confirm instead of downloading.
    static void updateStarted(HomeScreen s) {
        if (Updater.step.now == UpdateStep.CONFIRM) s.showCaption(L.t("Confirm on the TV"));
    }
}
