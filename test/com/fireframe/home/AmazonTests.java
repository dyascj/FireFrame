package com.fireframe.home;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

// Checks for Amazon's settings in Ukrainian: the table of texts, what a page is, and what is drawn over it.
final class AmazonTests {
    static void check(String what, boolean ok) {
        Tests.check("Amazon's settings: " + what, ok);
    }

    static void run() throws Exception {
        texts();
    }

    // ---- The table ----

    static String pair(String en, String uk) {
        return "en: " + en + "\nuk: " + uk + "\n\n";
    }

    static void texts() throws Exception {
        AmazonTexts t = AmazonTexts.parse("# test\n"
                + pair("Display & Sounds", "Екран і звук")
                + pair("Equipment\\nControl", "Керування\\nтехнікою")
                + pair("Restart your $(pn).", "Перезапустіть $(pn).")
                + pair("%1$s of %2$s used", "Зайнято %1$s з %2$s")
                + pair("%1$s of 5 GB used", "Із 5 ГБ зайнято %1$s")
                + pair("%2$s made by %1$s", "%1$s: %2$s")
                + pair("Costs $5 (about)", "Коштує $5 (приблизно)")
                + pair("%s", "%s"));
        check("a text", "Екран і звук".equals(t.find("Display & Sounds")));
        check("line breaks and spaces don't matter", "Керування\nтехнікою".equals(t.find(" Equipment  Control ")));
        check("Amazon's own placeholder", "Перезапустіть Fire TV.".equals(t.find("Restart your Fire TV.")));
        check("Android's placeholders", "Зайнято 3 GB з 8 GB".equals(t.find("3 GB of 8 GB used")));
        check("the text with more fixed letters wins", "Із 5 ГБ зайнято 3 GB".equals(t.find("3 GB of 5 GB used")));
        check("placeholders in another order", "Queen: Innuendo".equals(t.find("Innuendo made by Queen")));
        check("signs that mean something in a pattern", "Коштує $5 (приблизно)".equals(t.find("Costs $5 (about)")));
        check("a value with such signs", "Перезапустіть $1 \\ TV.".equals(t.find("Restart your $1 \\ TV.")));
        check("a placeholder alone matches nothing", t.find("Netflix") == null);
        check("a text that isn't there", t.find("No such text") == null && t.find("") == null && t.find(null) == null);
        check("the number of texts", t.size() == 8);

        refuses("a missing Ukrainian text", "en: A\n\nen: B\nuk: Б\n", 3);
        refuses("a text that is there twice", pair("Audio", "Звук") + pair("Audio", "Аудіо"), 4);
        refuses("the same text with other spaces", pair("Audio on", "Звук") + pair("Audio  on", "Аудіо"), 4);
        refuses("an empty text", "en: A\nuk: \n", 2);
        refuses("a lost placeholder", pair("%1$s of %2$s used", "Зайнято %1$s"), 2);
        refuses("another placeholder", pair("Used: %1$s", "Зайнято %2$s"), 2);
        refuses("a line of another kind", "en: A\nde: Ä\n", 2);
        refuses("a Ukrainian text without an English one", "uk: А\n", 1);

        AmazonTexts real = real();
        check("the real table has texts", real.size() > 0);
        for (String en : real.all().keySet()) {
            if (!AmazonTexts.hasPlaceholder(en)) check("found: " + en, real.all().get(en).equals(real.find(en)));
        }
    }

    static AmazonTexts real() throws Exception {
        return AmazonTexts.parse(new String(Files.readAllBytes(Paths.get("app/assets/amazon-uk.txt")), StandardCharsets.UTF_8));
    }

    static void refuses(String what, String file, int line) {
        try {
            AmazonTexts.parse(file);
            check("refuses " + what, false);
        } catch (IllegalArgumentException e) {
            check("names the line of " + what + ": " + e.getMessage(), String.valueOf(e.getMessage()).contains("line " + line + ":"));
        }
    }
}
