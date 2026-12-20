package com.fireframe.home;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

// Checks for Amazon's settings in Ukrainian: the table of texts, what a page is, and what is drawn over it.
final class AmazonTests {
    static void check(String what, boolean ok) {
        Tests.check("Amazon's settings: " + what, ok);
    }

    static void run() throws Exception {
        texts();
        pages();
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

    // ---- Pages, recorded on a stick with uiautomator. Names, numbers and the like were replaced. ----

    static AmazonNode read(String name) throws Exception {
        Element e = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(Paths.get("test/amazon/" + name + ".xml").toFile()).getDocumentElement();
        return node(children(e).get(0));
    }

    static List<Element> children(Element e) {
        List<Element> found = new ArrayList<>();
        for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling()) if (n instanceof Element) found.add((Element) n);
        return found;
    }

    static AmazonNode node(Element e) {
        List<AmazonNode> in = new ArrayList<>();
        for (Element c : children(e)) in.add(node(c));
        String id = e.getAttribute("resource-id");
        String[] b = e.getAttribute("bounds").replaceAll("[\\[\\]]+", ",").substring(1).split(",");
        return new AmazonNode(id.substring(id.indexOf('/') + 1), e.getAttribute("class"),
                e.getAttribute("text"), e.getAttribute("content-desc"),
                Integer.parseInt(b[0]), Integer.parseInt(b[1]), Integer.parseInt(b[2]), Integer.parseInt(b[3]),
                "true".equals(e.getAttribute("focused")), true, "true".equals(e.getAttribute("scroll-back")), in);
    }

    // The same tree with some nodes changed; one that becomes null is left out.
    static AmazonNode change(AmazonNode n, UnaryOperator<AmazonNode> how) {
        List<AmazonNode> in = new ArrayList<>();
        for (AmazonNode c : n.children) {
            AmazonNode changed = change(c, how);
            if (changed != null) in.add(changed);
        }
        return how.apply(new AmazonNode(n.id, n.cls, n.text, n.description, n.left, n.top, n.right, n.bottom,
                n.focused, n.visible, n.canScrollBack, in));
    }

    static AmazonNode with(AmazonNode n, String text, String description, boolean focused) {
        return new AmazonNode(n.id, n.cls, text, description, n.left, n.top, n.right, n.bottom,
                focused, n.visible, n.canScrollBack, n.children);
    }

    // The page with another row selected.
    static AmazonNode select(AmazonNode root, String title) {
        return change(root, n -> {
            boolean row = n.id.equals("layout_dialog_action_item_container");
            boolean it = false;
            if (row) for (AmazonNode c : n.children) for (AmazonNode d : c.children) it |= d.text.equals(title);
            return row ? with(n, n.text, n.description, it) : n;
        });
    }

    static AmazonTexts table(String... english) {
        StringBuilder file = new StringBuilder();
        for (String en : english) file.append(pair(en, "Текст: " + en));
        return AmazonTexts.parse(file.toString());
    }

    static String parts(AmazonPage page, AmazonTexts texts) {
        AmazonPage.Parts p = page.parts(texts);
        return ((p.title ? "title " : "") + (p.list ? "list " : "") + (p.details ? "details " : "") + (p.caption ? "caption " : "")).trim();
    }

    static void pages() throws Exception {
        AmazonTexts t = table("Display & Sounds", "Alexa Home Theater", "Screensaver", "Display", "Audio", "ON",
                "Enable Display Mirroring", "HDMI CEC Device Control", "Audio and Video Diagnostics", "Matter Casting",
                "Manage home theater system settings for your Fire TV and Echo device(s).",
                "Specify audio output, set Dialogue Boost and personalize navigation sounds.",
                "My Fire TV", "Storage", "Network", "Install Update", "Beta Access",
                "Applications", "Manage Installed Applications", "Clear all Application Caches", "Auto Offload", "Show", "Sort",
                "View and manage installed applications, including force stop, uninstall, clear data, and clear cache.",
                "See All Networks", "Join Other Network", "Save Wi-Fi Passwords to Amazon", "Wi-Fi",
                "Preferences", "Time Zone", "Europe", "Africa");
        AmazonPage display = AmazonPage.of(read("display-and-sounds")), scrolled = AmazonPage.of(read("display-and-sounds-audio"));

        check("a standard page", display.kind == AmazonPage.Kind.LIST);
        check("its title and heading", "Display & Sounds".equals(display.title) && "Display & Sounds".equals(display.heading));
        check("its rows", display.rows.size() == 6 && display.rows.get(1).title.equals("Screensaver") && display.rows.get(1).sub == null);
        check("a switch", "ON".equals(scrolled.rows.get(3).sub));
        check("the selected row", display.selected == 0 && scrolled.rows.get(scrolled.selected).title.equals("Audio"));
        check("the start of the list", display.atTop && !scrolled.atTop);
        check("where the parts are", java.util.Arrays.equals(display.listBox, new int[] {720, 116, 1320, 1080})
                && java.util.Arrays.equals(display.selectedBox, new int[] {720, 368, 1320, 496})
                && java.util.Arrays.equals(display.titleBox, new int[] {104, 660, 616, 711})
                && java.util.Arrays.equals(display.detailsBox, new int[] {1400, 404, 1800, 506}));

        check("all parts of a standard page", parts(display, t).equals("title list details"));
        check("About keeps Amazon's panel", parts(AmazonPage.of(read("about")), t).equals("title list"));
        check("so does Applications", parts(AmazonPage.of(read("applications")), t).equals("title list"));
        AmazonNode network = read("network");
        check("icons in the rows", !AmazonPage.of(network).plainRows);
        check("a network has no caption", parts(AmazonPage.of(network), t).equals("title"));
        check("a row of Amazon's has one", parts(AmazonPage.of(select(network, "See All Networks")), t).equals("title caption"));
        check("the same list without icons in sight", parts(AmazonPage.of(read("network-join")), t).equals("title list"));
        check("a list of apps keeps its icons", parts(AmazonPage.of(read("installed-apps")), t).equals("title caption"));
        check("a list without a heading stays Amazon's", parts(AmazonPage.of(read("time-zones")), t).equals("title"));
        check("Help is unknown", AmazonPage.of(read("help")).kind == AmazonPage.Kind.UNKNOWN);
        check("so is the question before a reset", AmazonPage.of(read("reset-question")).kind == AmazonPage.Kind.UNKNOWN);
        check("nothing is covered on an unknown page", parts(AmazonPage.of(read("reset-question")), t).isEmpty());
        check("the grid", AmazonPage.of(read("grid")).kind == AmazonPage.Kind.GRID && parts(AmazonPage.of(read("grid")), t).isEmpty());
        check("nothing to read", AmazonPage.of(null) == null);

        AmazonNode raw = read("display-and-sounds");
        AmazonPage german = AmazonPage.of(change(raw, n -> with(n, n.text.isEmpty() ? "" : n.text + "en", n.description.isEmpty() ? "" : n.description + "en", n.focused)));
        check("German pages are left alone", parts(german, t).isEmpty());
        check("a description without a translation stays Amazon's", parts(display, table("Display & Sounds", "Display", "Audio", "Screensaver")).equals("title list"));
        check("half of the rows are enough", parts(display, table("Display", "Audio", "Screensaver")).equals("list"));
        check("fewer aren't", parts(display, table("Display", "Audio")).isEmpty());
        check("no list without a selected row", parts(AmazonPage.of(select(raw, "nothing")), t).equals("title details"));
        check("a text outside the parts makes a page unknown", AmazonPage.of(change(raw, n -> n.id.equals("icon")
                ? with(n, "Are you sure?", "", false) : n)).kind == AmazonPage.Kind.UNKNOWN);
        check("a slider in a row", !AmazonPage.of(change(raw, n -> n.text.equals("Audio")
                ? new AmazonNode("bar", "android.widget.SeekBar", "", "", 0, 0, 9, 9, false, true, false, new ArrayList<>()) : n)).plainRows);
        check("what isn't visible doesn't count", AmazonPage.of(change(raw, n -> n.text.equals("Audio")
                ? new AmazonNode("icon", "android.widget.ImageView", "", "", 0, 0, 9, 9, false, false, false, new ArrayList<>()) : n)).plainRows);
    }
}
