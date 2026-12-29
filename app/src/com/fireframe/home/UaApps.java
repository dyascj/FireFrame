package com.fireframe.home;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

// The apps that the setup guide's last step offers to a fresh stick: the fork's first three dock apps, and the
// TV Bro browser, which the payment hint offers too. Plain Java, so test.sh covers it. UaAppsStep shows them.
final class UaApps {
    private UaApps() {}

    static final String[] PKGS = {"com.megogo.application", "com.kyivstar.tv.androidtv", "tv.sweet.tvplayer", PaymentHints.TV_BRO};
    static final String[] NAMES = {"MEGOGO", "Kyivstar TV", "SWEET.TV", "TV Bro"};

    // The fork's apps at the front of the dock when nothing is saved yet: MEGOGO, Kyivstar TV, SWEET.TV, YouTube and
    // the Silk browser. See check-fork.sh.
    static final String[] DOCK = {
        "com.megogo.application", "com.kyivstar.tv.androidtv", "tv.sweet.tvplayer",
        "com.amazon.firetv.youtube", "com.google.android.youtube.tv", "com.amazon.cloud9",
    };

    // The fork's apps, then FireFrame's own DEFAULT_DOCK, each once. HomeScreen.dockApps goes by it.
    static String[] dock(String[] fireframe) {
        List<String> out = new ArrayList<>(Arrays.asList(DOCK));
        for (String p : fireframe) if (!out.contains(p)) out.add(p);
        return out.toArray(new String[0]);
    }

    // TV Bro doesn't come from APKMirror but from its own release, the one the payment hint uses, checked against
    // the hash it had on 2026-12-24.
    static final String TV_BRO_VERSION = "3.2.0";
    static final String TV_BRO_SHA256 = "4e610697825f57b468c5da13a66b9473411d0a39282d2cf4759ca475613de510";

    static final String TITLE = "Ukrainian apps";
    static final String TEXT = "Uncheck the ones you don't want, then press Next. Each one is installed after your OK on the TV.";
    static final String HINT = "OK Check or uncheck  ·  Back Leave the guide";

    // The apps that aren't installed, in the order of the list.
    static List<String> missing(Set<String> installed) {
        List<String> out = new ArrayList<>();
        for (String p : PKGS) if (!installed.contains(p)) out.add(p);
        return out;
    }

    // What Next installs: the missing ones the owner left checked, and that weren't installed meanwhile.
    static List<String> toInstall(List<String> missing, Set<String> unchecked, Set<String> installedNow) {
        List<String> out = new ArrayList<>();
        for (String p : missing) if (!unchecked.contains(p) && !installedNow.contains(p)) out.add(p);
        return out;
    }

    static String name(String pkg) {
        for (int i = 0; i < PKGS.length; i++) if (PKGS[i].equals(pkg)) return NAMES[i];
        return pkg;
    }

    static InstallWays.Entry entry(String pkg) {
        if (PaymentHints.TV_BRO.equals(pkg)) {
            return new InstallWays.Entry(pkg, name(pkg), TV_BRO_VERSION, PaymentHints.TV_BRO_APK, 0, false, TV_BRO_SHA256);
        }
        return new InstallWays.Entry(pkg, name(pkg), "", null, 0, false, "");
    }
}
