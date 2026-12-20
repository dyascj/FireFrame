package com.fireframe.home;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Checks for the parts of FireFrame that are plain Java. Run them with ./test.sh
public class Tests {
    static int failed;

    static void check(String what, boolean ok) {
        if (!ok) { failed++; System.out.println("FAIL  " + what); }
    }

    static final String QUOTED = "\"((?:[^\"\\\\]|\\\\.)*)\"";

    // The texts in quotes that a pattern finds in Java code, as the app sees them.
    static List<String> find(String code, String pattern) {
        List<String> found = new ArrayList<>();
        Matcher m = Pattern.compile(pattern).matcher(code);
        while (m.find()) found.add(m.group(1).replace("\\n", "\n").replace("\\\"", "\""));
        return found;
    }

    // Every text inside L.t(...), also one of two, and those of a variable that is passed to it.
    static List<String> textsIn(String code) {
        List<String> found = new ArrayList<>();
        for (int i = code.indexOf("L.t("); i >= 0; i = code.indexOf("L.t(", i + 1)) {
            int end = i + 4;
            for (int open = 1; open > 0; end++) {
                char c = code.charAt(end);
                if (c == '"') while (code.charAt(++end) != '"') if (code.charAt(end) == '\\') end++;
                if (c == '(') open++;
                if (c == ')') open--;
            }
            String inside = code.substring(i + 4, end - 1);
            found.addAll(find(inside, QUOTED));
            if (!inside.matches("\\w+")) continue;
            Matcher m = Pattern.compile("\\b" + inside + " = ([^;]*);").matcher(code);
            while (m.find()) found.addAll(find(m.group(1), QUOTED));
        }
        return found;
    }

    static void translated(String text, String file) {
        check("German text for, in " + file + ": " + text, L.DE.containsKey(text));
        check("Ukrainian text for, in " + file + ": " + text, Uk.TEXTS.containsKey(text));
    }

    public static void main(String[] args) throws Exception {
        // Version.newer
        check("1.10.0 is newer than 1.9.2", Version.newer("1.10.0", "1.9.2"));
        check("1.9.2 is not newer than 1.10.0", !Version.newer("1.9.2", "1.10.0"));
        check("1.1.4 is not newer than itself", !Version.newer("1.1.4", "1.1.4"));
        check("1.2 equals 1.2.0", !Version.newer("1.2", "1.2.0") && !Version.newer("1.2.0", "1.2"));
        check("2.0.0 is newer than 1.9.9", Version.newer("2.0.0", "1.9.9"));
        check("1.1.5 is newer than 1.1.4", Version.newer("1.1.5", "1.1.4"));
        check("1.2.0-beta counts as 1.2.0", !Version.newer("1.2.0-beta", "1.2.0"));
        check("rubbish is not newer", !Version.newer("abc", "1.0.0"));

        // Wmo
        check("code 0 is Clear", Wmo.describe(0).equals("Clear"));
        check("code 3 is Cloudy", Wmo.describe(3).equals("Cloudy"));
        check("code 63 is Rain", Wmo.describe(63).equals("Rain"));
        check("code 73 is Snow", Wmo.describe(73).equals("Snow"));
        check("code 81 is Showers", Wmo.describe(81).equals("Showers"));
        check("code 95 is Thunderstorm", Wmo.describe(95).equals("Thunderstorm"));
        check("unknown code is empty", Wmo.describe(-1).isEmpty() && Wmo.describe(1234).isEmpty());
        check("0 C is 32 F", Wmo.toFahrenheit(0) == 32);
        check("100 C is 212 F", Wmo.toFahrenheit(100) == 212);

        // Every weather name the app can show has a German text.
        for (int code = 0; code < 100; code++) {
            String name = Wmo.describe(code);
            check("German text for " + name, name.isEmpty() || L.DE.containsKey(name));
        }

        // L.t
        L.lang = "en";
        check("English stays English", L.t("Apps").equals("Apps") && L.t("Settings").equals("Settings"));
        L.lang = "de";
        check("German settings", L.t("Settings").equals("Einstellungen"));
        check("Unknown text stays as it is", L.t("No such text").equals("No such text"));
        check("Format strings keep %s", String.format(L.t("Weather: %s"), "Berlin").equals("Wetter: Berlin"));

        // Every text in FireFrame's code is in the tables: those passed to L.t, and those of the settings, the guide and the quick menu.
        for (File f : new File("app/src/com/fireframe/home").listFiles()) {
            String name = f.getName();
            if (name.equals("L.java") || name.equals("Uk.java")) continue;
            String code = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            boolean all = name.matches("(Welcome|SettingsPages|QuickMenu)\\.java");
            for (String text : all ? find(code, QUOTED) : textsIn(code)) {
                // Stored values and keys are in small letters. The languages are written in their own.
                if (text.matches("(?s)[A-Z←↑].*|\\d+[- ][a-z]+") && !text.matches("English|Deutsch|US")) translated(text, name);
            }
        }

        // Ukrainian: every text has one, and none is left over
        for (String en : L.DE.keySet()) check("Ukrainian text for: " + en, Uk.TEXTS.containsKey(en));
        for (java.util.Map.Entry<String, String> e : Uk.TEXTS.entrySet()) {
            check("FireFrame still uses: " + e.getKey(), L.DE.containsKey(e.getKey()));
            check("%s is kept in: " + e.getValue(),
                    e.getKey().split("%s", -1).length == e.getValue().split("%s", -1).length);
            check("not empty: " + e.getKey(), !e.getValue().trim().isEmpty());
        }
        for (int code = 0; code < 100; code++) {
            String name = Wmo.describe(code);
            check("Ukrainian text for " + name, name.isEmpty() || Uk.TEXTS.containsKey(name));
        }
        L.lang = "uk";
        check("Ukrainian settings", L.t("Settings").equals("Налаштування"));
        check("Ukrainian dates", L.locale().getLanguage().equals("uk"));
        check("Unknown text stays English", L.t("No such text").equals("No such text"));

        // Auto follows the TV's first language, whatever Android picked for the app
        Locale before = Locale.getDefault();
        Locale.setDefault(Locale.US);
        L.lang = "auto";
        L.tv = new Locale("uk", "UA");
        check("Auto is Ukrainian on a Ukrainian TV", L.t("Settings").equals("Налаштування"));
        check("its dates too", L.locale().getLanguage().equals("uk"));
        L.tv = Locale.GERMANY;
        check("Auto is German on a German TV", L.t("Settings").equals("Einstellungen"));
        L.tv = Locale.US;
        check("Auto is English on an English TV", L.t("Settings").equals("Settings"));
        L.tv = Locale.FRANCE;
        check("Auto is English on a French TV, with French dates",
                L.t("Settings").equals("Settings") && L.locale().equals(Locale.FRANCE));
        L.lang = "en";
        L.tv = new Locale("uk", "UA");
        check("English can be chosen on a Ukrainian TV", L.t("Settings").equals("Settings"));
        Locale.setDefault(before);

        // Crash guard (CrashMath.tooMany): 3 crashes within 5 minutes switches safe mode on
        long min = 60 * 1000, now = 100 * min;
        check("3 crashes in 1 minute is too many", CrashMath.tooMany(new long[] {now - 50_000, now - 30_000, now - 10_000}, now));
        check("2 crashes is not too many", !CrashMath.tooMany(new long[] {now - 30_000, now - 10_000}, now));
        check("3 crashes spread over 10 minutes is not too many",
                !CrashMath.tooMany(new long[] {now - 9 * min, now - 4 * min, now}, now));
        check("crashes older than 5 minutes are ignored",
                !CrashMath.tooMany(new long[] {now - 20 * min, now - 10 * min, now - 6 * min, now - 1 * min}, now));
        check("no crashes is not too many", !CrashMath.tooMany(new long[0], now));

        // Pictures of the day
        check("1920x1080 is a wallpaper", Pictures.suitable(1920, 1080));
        check("a small logo is not", !Pictures.suitable(400, 400));
        check("a portrait picture is not", !Pictures.suitable(1500, 2000));
        check("a thumbnail is not", !Pictures.suitable(640, 360));
        check("widen swaps the width in a thumbnail address",
                Pictures.widen("https://upload.wikimedia.org/x/thumb/a/b/Name.jpg/640px-Name.jpg", 1920)
                        .equals("https://upload.wikimedia.org/x/thumb/a/b/Name.jpg/1920px-Name.jpg"));

        // CsvList (the hidden apps)
        check("a listed item is in the list", CsvList.has("a,b,c", "b"));
        check("part of an item is not in the list", !CsvList.has("a,b,c", "ab") && !CsvList.has("a,b,c", "a,b"));
        check("nothing is in the empty list", !CsvList.has("", "a") && !CsvList.has("a", ""));
        check("add to the empty list", CsvList.add("", "a").equals("a"));
        check("add to the end", CsvList.add("a,b", "c").equals("a,b,c"));
        check("add twice is once", CsvList.add("a,b", "a").equals("a,b"));
        check("add nothing changes nothing", CsvList.add("a", "").equals("a"));
        check("remove from the middle", CsvList.remove("a,b,c", "b").equals("a,c"));
        check("remove the only item", CsvList.remove("a", "a").isEmpty());
        check("remove what isn't there", CsvList.remove("a,b", "z").equals("a,b"));
        check("remove from the empty list", CsvList.remove("", "a").isEmpty());
        check("remove drops empty items", CsvList.remove("a,,b", "a").equals("b"));
        check("add then remove is empty", CsvList.remove(CsvList.add("", "x"), "x").isEmpty());

        // OpaqueIconSegmenter: a white-matted rounded gradient icon with a bright foreground mark.
        int iw = 96, ih = 96;
        int[] iconPixels = new int[iw * ih];
        int[] iconAlpha = new int[iw * ih];
        for (int y = 0; y < ih; y++) for (int x = 0; x < iw; x++) {
            int i = y * iw + x;
            int dx = Math.max(0, Math.max(12 - x, x - 83));
            int dy = Math.max(0, Math.max(12 - y, y - 83));
            boolean inside = dx * dx + dy * dy <= 12 * 12 || (x >= 12 && x <= 83 && y >= 12 && y <= 83);
            int red = 12 + y / 3;
            int green = 30 + y;
            int blue = 75 + y / 2;
            int color = inside ? (0xff000000 | red << 16 | green << 8 | blue) : 0xffffffff;
            boolean logo = (x >= 30 && x <= 37 && y >= 27 && y <= 69)
                    || (x >= 58 && x <= 65 && y >= 27 && y <= 69)
                    || (x >= 37 && x <= 58 && Math.abs(y - (27 + (x - 37) * 2)) <= 3);
            if (inside && logo) color = 0xfff8f8f8;
            iconPixels[i] = color;
            iconAlpha[i] = 255;
        }
        OpaqueIconSegmenter.Result segmented = OpaqueIconSegmenter.segment(iw, ih, iconPixels, iconAlpha);
        check("opaque rounded icon is segmented", segmented != null);
        if (segmented != null) {
            check("opaque segmenter removes outside matte", segmented.alpha[0] == 0);
            check("opaque segmenter retains central logo", segmented.alpha[48 * iw + 33] > 120);
            check("opaque segmenter removes gradient background", segmented.alpha[48 * iw + 75] < 30);
            check("opaque segmenter reports useful confidence", segmented.confidence >= 0.20f);
        }

        // A transparent rounded tile with a small contrasting play-mark cut-out
        // should keep the enclosing silhouette and make the inner mark transparent.
        int[] tilePixels = new int[iw * ih];
        int[] tileAlpha = new int[iw * ih];
        for (int y = 0; y < ih; y++) for (int x = 0; x < iw; x++) {
            boolean tile = x >= 10 && x <= 85 && y >= 10 && y <= 85;
            boolean playCutout = x >= 39 && x <= 62 && y >= 32 && y <= 64
                    && x >= 39 + Math.abs(y - 48) * 0.45f;
            int i = y * iw + x;
            if (tile) {
                tilePixels[i] = playCutout ? 0xfff8f8f8 : 0xffe52525;
                tileAlpha[i] = 255;
            }
        }
        OpaqueIconSegmenter.Result cutout = OpaqueIconSegmenter.segment(iw, ih, tilePixels, tileAlpha);
        check("enclosing tile polarity is detected", cutout != null);
        if (cutout != null) {
            check("enclosing tile remains visible", cutout.alpha[48 * iw + 20] > 120);
            check("contrasting inner play mark becomes a cut-out", cutout.alpha[48 * iw + 50] < 30);
        }

        // A full-bleed icon with no outer matte must not be cropped as a squircle.
        int[] fullBleed = new int[iw * ih];
        for (int y = 0; y < ih; y++) for (int x = 0; x < iw; x++) {
            int color = 0xff10243a;
            boolean mark = (x >= 24 && x <= 30 && y >= 20 && y <= 76)
                    || (x >= 66 && x <= 72 && y >= 20 && y <= 76)
                    || (x >= 30 && x <= 66 && Math.abs(y - (20 + (x - 30) * 1.55f)) < 3);
            if (mark) color = 0xff1ed760;
            fullBleed[y * iw + x] = color;
        }
        OpaqueIconSegmenter.Result fullBleedResult = OpaqueIconSegmenter.segment(iw, ih, fullBleed, null);
        check("full-bleed opaque icon is segmented", fullBleedResult != null);
        if (fullBleedResult != null) {
            check("full-bleed icon is not mistaken for an outer squircle matte", !fullBleedResult.removedOuterMatte);
            check("full-bleed icon foreground is retained", fullBleedResult.alpha[48 * iw + 27] > 120);
        }

        // NightMath (the night schedule)
        check("23:00 is night from 22 to 6", NightMath.inWindow(23, 22, 6));
        check("0:00 and 3:00 are night from 22 to 6", NightMath.inWindow(0, 22, 6) && NightMath.inWindow(3, 22, 6));
        check("22:00 is the first night hour", NightMath.inWindow(22, 22, 6));
        check("6:00 is already day", !NightMath.inWindow(6, 22, 6));
        check("noon and 21:00 are day", !NightMath.inWindow(12, 22, 6) && !NightMath.inWindow(21, 22, 6));
        check("the other choices: 20 to 8", NightMath.inWindow(20, 20, 8) && NightMath.inWindow(7, 20, 8) && !NightMath.inWindow(8, 20, 8) && !NightMath.inWindow(19, 20, 8));
        check("a window inside one day", NightMath.inWindow(13, 12, 14) && !NightMath.inWindow(14, 12, 14) && !NightMath.inWindow(11, 12, 14));
        check("every hour is day or night, never both ends open",
                java.util.stream.IntStream.range(0, 24).filter(h -> NightMath.inWindow(h, 22, 6)).count() == 8);

        // BootMath (the boot receiver: FireFrame comes up after a boot only over Amazon's home screen)
        String amazon = "com.amazon.tv.launcher";
        check("nothing seen in front yet: FireFrame opens", BootMath.openAtBoot(null, amazon));
        check("Amazon's home screen in front: FireFrame opens",
                BootMath.openAtBoot(amazon + "/com.amazon.tv.launcher.ui.HomeActivity_vNext", amazon));
        check("another app in front: it stays",
                !BootMath.openAtBoot("com.netflix.ninja/com.netflix.ninja.MainActivity", amazon));
        check("Fire TV settings in front: they stay",
                !BootMath.openAtBoot("com.amazon.tv.settings.v2/com.amazon.tv.settings.v2.tv.SettingsActivity", amazon));
        check("Amazon's settings inside its launcher: they stay",
                !BootMath.openAtBoot(amazon + "/com.amazon.tv.launcher.ui.MainSettingsActivity", amazon));
        check("a package that only starts like Amazon's launcher is another app",
                !BootMath.openAtBoot(amazon + ".extra/x.HomeActivity", amazon));

        AmazonTests.run(); // Amazon's settings in Ukrainian

        if (failed > 0) { System.out.println(failed + " failed"); System.exit(1); }
        System.out.println("All checks passed");
    }
}
