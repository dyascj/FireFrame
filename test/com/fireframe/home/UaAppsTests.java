package com.fireframe.home;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Checks for the setup guide's last step: which apps it offers, and which of them it installs.
final class UaAppsTests {
    static void check(String what, boolean ok) {
        Tests.check("Ukrainian apps: " + what, ok);
    }

    static Set<String> set(String... pkgs) {
        return new HashSet<>(Arrays.asList(pkgs));
    }

    static void run() throws Exception {
        String fork = new String(Files.readAllBytes(Paths.get("check-fork.sh")), StandardCharsets.UTF_8);
        String dock = fork.substring(fork.indexOf("DOCK=\"") + 6);
        List<String> first = Arrays.asList(dock.substring(0, dock.indexOf('"')).split(" ")).subList(0, 3);
        check("the dock's first three apps, then TV Bro", Arrays.asList(UaApps.PKGS).subList(0, 3).equals(first)
                && UaApps.PKGS[3].equals(PaymentHints.TV_BRO) && UaApps.NAMES.length == UaApps.PKGS.length);

        // The dock when nothing is saved yet: the fork's apps, then FireFrame's, each once.
        String[] fireframe = {"com.netflix.ninja", "com.amazon.firetv.youtube", "com.disney.disneyplus"};
        check("the fork's dock is the one check-fork.sh expects",
                String.join(" ", UaApps.DOCK).equals(dock.substring(0, dock.indexOf('"'))));
        check("the fork's dock comes before FireFrame's, without repeats", Arrays.asList(UaApps.dock(fireframe)).equals(Arrays.asList(
                "com.megogo.application", "com.kyivstar.tv.androidtv", "tv.sweet.tvplayer",
                "com.amazon.firetv.youtube", "com.google.android.youtube.tv", "com.amazon.cloud9",
                "com.netflix.ninja", "com.disney.disneyplus")));

        String megogo = "com.megogo.application", kyivstar = "com.kyivstar.tv.androidtv", sweet = "tv.sweet.tvplayer";
        List<String> missing = UaApps.missing(set(sweet));
        check("the missing ones, in order", missing.equals(Arrays.asList(megogo, kyivstar, PaymentHints.TV_BRO)));
        check("nothing missing", UaApps.missing(set(megogo, kyivstar, sweet, PaymentHints.TV_BRO)).isEmpty());
        check("an unchecked app isn't installed", UaApps.toInstall(missing, set(megogo), set()).equals(Arrays.asList(kyivstar, PaymentHints.TV_BRO)));
        check("an app installed meanwhile isn't installed again", UaApps.toInstall(missing, set(), set(kyivstar)).equals(Arrays.asList(megogo, PaymentHints.TV_BRO)));
        check("all unchecked: nothing", UaApps.toInstall(missing, set(megogo, kyivstar, PaymentHints.TV_BRO), Collections.<String>emptySet()).isEmpty());

        InstallWays.Entry bro = UaApps.entry(PaymentHints.TV_BRO);
        check("TV Bro comes from its own release", bro.direct() && bro.page.equals(PaymentHints.TV_BRO_APK)
                && bro.sha256.matches("[0-9a-f]{64}") && PaymentHints.TV_BRO_APK.contains("/v" + bro.version + "/"));
        InstallWays.Entry s = UaApps.entry(sweet);
        check("the others are looked up on APKMirror", !s.direct() && s.page == null && s.name.equals("SWEET.TV"));

        for (String text : new String[] {UaApps.TITLE, UaApps.TEXT, UaApps.HINT}) Tests.translated(text, "UaApps.java");
        check("Kyivstar TV is called as it calls itself in Ukrainian", "Київстар ТБ".equals(Uk.TEXTS.get("Kyivstar TV")));
    }
}
