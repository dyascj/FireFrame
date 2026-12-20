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
        dump();
        pages();
        opening();
        following();
        steppingAside();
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

        // What Amazon puts into a placeholder is a name or a number, never a piece of a sentence.
        AmazonTexts loose = AmazonTexts.parse(pair("%1$s with %2$s", "%1$s, %2$s") + pair("Connected to %1$s", "Під’єднано до %1$s") + pair("%1$d Channels", "Каналів: %1$d"));
        check("names and numbers", "Під’єднано до Perun 5G".equals(loose.find("Connected to Perun 5G")) && "Каналів: 1,016".equals(loose.find("1,016 Channels")));
        check("no match inside a sentence", loose.find("Pair your phone with your Fire TV to use it as a remote.") == null
                && loose.find("Are you sure? Everything will be removed, along with Your Account.") == null
                && loose.find("Connected to the internet") == null && loose.find("Connected to Perun. Press Back") == null);
        check("a number is a number", loose.find("Favorite Channels") == null);

        AmazonTexts real = real();
        // Made up, so that a translation of a real text never gets in the way.
        for (String en : new String[] {"Pair your phone with your Fire TV to use it as a remote.", "Wi-Fi with guests", "Search Engine",
                "Connected to the internet through your phone", "Choose a color for the cover of your Fire TV",
                "Remove all pictures and games from your Streaming Media Player."}) {
            check("stays Amazon's: " + en, real.find(en) == null);
        }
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

    // ---- Amazon's texts in an app, as "aapt2 dump resources" prints them, for amazon-texts.sh ----

    static void dump() {
        String dump = "Binary APK\nPackage name=x id=7f\n"
                + "  type array id=01 entryCount=2\n"
                + "    resource 0x7f010000 array/colour_titles\n      (en-rUS) (array) size=3\n        [\"Default\", \"White\", \n         \"Red\"]\n"
                + "    resource 0x7f010001 array/colour_values\n      (en-rUS) (array) size=2\n        [\"WHITE\", \"RED\"]\n"
                + "    resource 0x7f020002 plurals/days\n      (en-rUS) (plurals) size=2\n        one=\"Day\"\n        other=\"Days\"\n"
                + "    resource 0x7f0302d5 string/card\n      (en-rUS) \"Equipment\n      Control\"\n"
                + "    resource 0x7f0302d6 string/quoted\n      () \"Say \"Alexa\" first\"\n      (de) \"Sag \"Alexa\"\"\n"
                + "    resource 0x7f0302d7 string/both\n      () \"Colour\"\n      (en-rUS) \"Color\"\n"
                + "    resource 0x7f0302d8 string/german\n      (de) \"Nur deutsch\"\n"
                + "    resource 0x7f0302da string/bold\n      (en-rUS) (styled string) \"No devices\" b:0,9\n"
                + "    resource 0x7f0302d9 string/link\n      () @0x7f0302d5\n"
                + "    resource 0x7f040000 layout/page\n      () (file) res/layout/page.xml type=XML\n";
        check("texts of an app", AmazonDump.texts(dump).equals(java.util.Arrays.asList(
                "Default", "White", "Red", "Day", "Days", "Equipment Control", "Say \"Alexa\" first", "Color", "No devices")));

        String table = pair("Day", "День") + pair("Gone", "Немає") + "# en: Red\n";
        check("what has no translation, and what Amazon doesn't use any more", AmazonDump.compare(table, java.util.Arrays.asList("Day", "Red", "White", "One two three four five six seven"), java.util.Arrays.asList("Day"), false)
                .equals("en: White\nuk: \n\n# Not found in Amazon's apps: Gone\n"));
        check("with the long ones", AmazonDump.compare(table, java.util.Arrays.asList("One two three four five six seven", "%1$s", "4K"), java.util.Arrays.asList("Gone"), true)
                .equals("en: One two three four five six seven\nuk: \n\n# Not found in Amazon's apps: Day\n"));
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
        AmazonPage grid = AmazonPage.of(read("grid"));
        AmazonPage badge = AmazonPage.of(change(read("grid"), n -> {
            if (!n.description.equals("0. Notifications")) return n;
            List<AmazonNode> in = new ArrayList<>(n.children);
            in.add(0, new AmazonNode("", "android.widget.TextView", "3", "", n.left, n.top, n.right, n.top + 30, false, true, false, new ArrayList<>()));
            return new AmazonNode(n.id, n.cls, n.text, "3. Notifications", n.left, n.top, n.right, n.bottom, n.focused, true, false, in);
        }));
        check("a tile with a number on it", badge.tiles.size() == 13 && badge.parts(real()).grid && badge.tiles.stream().anyMatch(x -> x.name.equals("Notifications")));
        check("13 tiles", grid.tiles.size() == 13 && grid.tiles.get(0).name.equals("My Fire TV"));
        check("where a tile and its name are", java.util.Arrays.equals(grid.tiles.get(0).box, new int[] {452, 164, 775, 430})
                && java.util.Arrays.equals(grid.tiles.get(0).nameBox, new int[] {547, 316, 681, 349}));
        check("a name with a line break", grid.tiles.stream().anyMatch(x -> x.name.equals("Equipment\nControl")));
        check("a grid with translations", grid.parts(real()).grid);
        check("an English grid if a tile has none", !grid.parts(t).grid);
        check("a grid that isn't built yet", AmazonPage.of(change(read("grid"), n -> n.text.isEmpty() ? n : null)) == null);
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
        check("a row with a status and a switch", !AmazonPage.of(change(read("display-and-sounds-audio"), n -> {
            if (!n.id.equals("action_switch")) return n;
            List<AmazonNode> both = new ArrayList<>();
            both.add(new AmazonNode("action_description", n.cls, "Connected", "", 0, 0, 9, 9, false, true, false, new ArrayList<>()));
            return new AmazonNode(n.id, n.cls, n.text, "", n.left, n.top, n.right, n.bottom, false, true, false, both);
        })).plainRows);
        check("a slider in a row", !AmazonPage.of(change(raw, n -> n.text.equals("Audio")
                ? new AmazonNode("bar", "android.widget.SeekBar", "", "", 0, 0, 9, 9, false, true, false, new ArrayList<>()) : n)).plainRows);
        check("what isn't visible doesn't count", AmazonPage.of(change(raw, n -> n.text.equals("Audio")
                ? new AmazonNode("icon", "android.widget.ImageView", "", "", 0, 0, 9, 9, false, false, false, new ArrayList<>()) : n)).plainRows);
    }

    // ---- What is drawn ----

    static final AmazonTexts TEXTS = table("Display & Sounds", "Alexa Home Theater", "Screensaver", "Display", "Audio", "ON", "OFF",
            "Enable Display Mirroring", "HDMI CEC Device Control", "Audio and Video Diagnostics", "See All Networks", "Network",
            "My Fire TV", "Account & Profile Settings", "Applications", "Controllers & Bluetooth Devices", "Preferences", "Equipment\\nControl",
            "Live TV", "Notifications", "Alexa", "Accessibility", "Help");

    static AmazonPage page(String name) throws Exception {
        return AmazonPage.of(read(name));
    }

    // A list page with these rows, the selected one marked with "*". A row can have a line under it: "Wi-Fi/ON".
    static AmazonPage list(String heading, boolean atTop, String... rows) {
        AmazonPage p = new AmazonPage();
        p.kind = AmazonPage.Kind.LIST;
        p.title = p.heading = heading;
        p.atTop = atTop;
        p.titleBox = p.listBox = p.selectedBox = new int[4];
        for (String row : rows) {
            AmazonPage.Row r = new AmazonPage.Row();
            if (row.startsWith("*")) p.selected = p.rows.size();
            String[] both = row.replace("*", "").split("/");
            r.title = both[0];
            r.sub = both.length > 1 ? both[1] : null;
            r.box = new int[4];
            p.rows.add(r);
        }
        return p;
    }

    // The same page with places for the list and its rows, as on the TV.
    static AmazonPage placed(AmazonPage p) {
        p.listBox = new int[] {720, 116, 1320, 1080};
        for (int i = 0; i < p.rows.size(); i++) p.rows.get(i).box = new int[] {720, 372 + 128 * (i - p.selected), 1320, 500 + 128 * (i - p.selected)};
        return p;
    }

    static AmazonCopy showing(AmazonPage page) {
        AmazonCopy c = new AmazonCopy(TEXTS);
        c.read(page, 1000, 1000);
        return c;
    }

    static String titles(AmazonCopy.Frame f) {
        StringBuilder s = new StringBuilder();
        for (AmazonCopy.Line l : f.lines) s.append(l.heading ? "#" : "").append(l.index).append(':').append(l.title.replace("Текст: ", "")).append(l.sub == null ? "" : "/" + l.sub.replace("Текст: ", "")).append(", ");
        return s.toString();
    }

    static void opening() throws Exception {
        AmazonPage display = page("display-and-sounds"), unknown = page("help"), grid = page("grid");

        AmazonCopy c = new AmazonCopy(TEXTS);
        check("nothing to draw at first", c.frame(0).empty() && c.wakeAt() == -1);
        c.gridOpened(7, 500, true);
        check("the grid opens under a cover", c.frame(500).cover && !c.frame(500).empty());
        c.read(grid, 600, 650);
        check("which goes once the grid is read", !c.frame(650).cover);
        check("and Ukrainian names stay", !c.frame(650).empty() && c.frame(650).parts.grid && c.frame(5000).page == grid);
        c.windowAdded(8, 1000);
        check("a page opens under a cover", c.frame(1000).cover);
        c.read(null, 1050, 1100);
        c.read(grid, 1150, 1200);
        c.read(unknown, 1200, 1250);
        check("still covered while the page is being built", c.frame(1300).cover);
        check("looks again by itself", c.wakeAt() == 1700);
        check("gives up", !c.frame(1699).empty() && c.frame(1700).empty() && c.wakeAt() == -1);
        c.read(display, 1750, 1800);
        check("a page that comes later still gets its copy", c.frame(1800).parts.list);

        c = new AmazonCopy(TEXTS);
        c.gridOpened(7, 1000, true);
        c.windowAdded(8, 2000);
        c.read(grid, 2050, 2100);
        check("a window that wasn't a page: the grid comes back", c.frame(2100).cover && !c.frame(2700).cover && c.frame(2700).parts.grid);

        c = new AmazonCopy(TEXTS);
        c.gridOpened(7, 1000, true);
        c.windowAdded(8, 2000);
        c.read(display, 2200, 2300);
        AmazonCopy.Frame f = c.frame(2300);
        check("the copy replaces the cover", !f.cover && f.parts.title && f.parts.list && !f.moving && f.position == 0);
        check("with its heading and rows", titles(f).startsWith("#-1:Display & Sounds, 0:Alexa Home Theater, 1:Screensaver, 2:Display, 3:Audio, "));
        check("a row without a translation shows Amazon's text", titles(showing(list("Display", true, "*Audio", "Netflix")).frame(1000)).contains("1:Netflix"));
        check("no heading once the list has moved", !titles(showing(page("display-and-sounds-audio")).frame(1000)).contains("#"));

        // Android may report the grid's window as added only after it has opened.
        c = new AmazonCopy(TEXTS);
        c.gridOpened(7, 1000, true);
        c.windowAdded(7, 1005);
        c.read(grid, 1050, 1100);
        check("the grid's own window isn't a page", !c.frame(1100).cover);
        c.windowAdded(8, 3000);
        check("another one is", c.frame(3000).cover);

        c = new AmazonCopy(TEXTS);
        c.gridOpened(7, 1000, false);
        check("no cover over a grid that can be seen already", c.frame(1000).empty() && c.wakeAt() == 1700);
        c.windowAdded(8, 2000);
        check("but over the page that opens from it", c.frame(2000).cover);

        // Amazon's quick panel, the keyboard or another app over the grid
        AmazonPage other = AmazonPage.other();
        c = new AmazonCopy(TEXTS);
        c.gridOpened(7, 1000, true);
        c.read(grid, 1050, 1100);
        c.windowAdded(8, 2000);
        c.read(other, 2030, 2060);
        check("no cover over something that isn't a page", c.frame(2060).empty() && c.wakeAt() == -1);
        c.read(grid, 3000, 3050);
        check("the grid comes back after it", c.frame(3050).parts.grid && !c.frame(3050).cover);

        c = new AmazonCopy(TEXTS);
        c.gridOpened(7, 1000, true);
        c.read(grid, 1050, 1100);
        c.pageOpened(2000);
        check("a page that opens without its window being reported", c.frame(2000).cover);
        c.read(unknown, 2050, 2100);
        check("is given up as well", c.frame(2700).empty());
        c.windowAdded(9, 60000);
        check("a dialog over it later isn't covered", c.frame(60000).empty());
        c = new AmazonCopy(TEXTS);
        c.gridOpened(7, 1000, true);
        c.windowAdded(8, 2000);
        c.read(unknown, 2050, 2100);
        check("given up on an unknown page", c.frame(2700).empty());
        c.windowAdded(9, 3000);
        check("what opens over it isn't covered either", c.frame(3000).empty());
        c.read(grid, 4000, 4050);
        c.windowAdded(10, 5000);
        check("but a page is, once the grid is back", c.frame(5000).cover);
        c.pageOpened(5010);
        c.read(grid, 5015, 5020);
        c.read(unknown, 5800, 5810);
        c.windowAdded(11, 9000);
        check("a late reading of the grid doesn't change that", c.frame(9000).empty());

        c = new AmazonCopy(TEXTS);
        c.pageOpened(2000);
        check("no cover over a page that didn't open from the grid", c.frame(2000).empty());

        c = new AmazonCopy(TEXTS);
        c.windowAdded(8, 1000);
        check("a window doesn't cover anything without the grid", c.frame(1000).empty());
        c.read(display, 1000, 1100);
        c.windowAdded(8, 1200);
        check("nor over a page", !c.frame(1200).cover && c.frame(1200).parts.list);
    }

    static void following() throws Exception {
        AmazonCopy c = showing(page("display-and-sounds"));
        check("a known row at once", c.focused("Screensaver", 3000));
        AmazonCopy.Frame f = c.frame(3110);
        check("slides", f.moving && f.position > 0.5f && f.position < 1);
        check("arrives", c.frame(3220).position == 1 && !c.frame(3220).moving);
        check("an unknown row waits for the reading", !c.focused("Matter Casting", 3300) && c.frame(3600).position == 1);
        c.read(page("display-and-sounds-audio"), 3390, 3400);
        check("the reading wins", c.frame(3620).position == 3);
        check("rows that left the screen are remembered", titles(c.frame(3620)).contains("0:Alexa Home Theater, 1:Screensaver, 2:Display, 3:Audio"));
        check("and new ones added", titles(c.frame(3620)).contains("5:HDMI CEC Device Control/ON, 6:Audio and Video Diagnostics, 7:Matter Casting"));
        check("the heading too", titles(c.frame(3620)).startsWith("#-1:Display & Sounds"));

        c = showing(list("Display", true, "*Audio", "Screensaver", "Display", "Alexa Home Theater", "A", "B"));
        float last = 0;
        boolean back = false;
        String[] down = {"Screensaver", "Display", "Alexa Home Theater", "A", "B"};
        for (int i = 0; i < down.length; i++) {
            c.focused(down[i], 2000 + 30 * i);
            float p = c.frame(2010 + 30 * i).position;
            back |= p < last;
            last = p;
        }
        c.read(list("Display", true, "Audio", "Screensaver", "Display", "*Alexa Home Theater", "A", "B"), 2100, 2130);
        for (int t = 2130; t < 2400; t += 10) {
            float p = c.frame(t).position;
            back |= p < last;
            last = p;
        }
        check("a burst ends at its last row", last == 5);
        check("without jumping back for an older reading", !back);

        c = showing(list("Display", true, "*Audio", "Screensaver", "Display", "A"));
        check("only the next row can follow at once", !c.focused("Display", 2000) && c.frame(2300).position == 0 && c.focused("Screensaver", 2400));

        c = showing(placed(list("Display", true, "*Audio/ON", "Screensaver", "Display", "A")));
        c.read(placed(list("Display", true, "*Audio/OFF")), 1100, 1110);
        check("rows that a switch hides are gone", titles(c.frame(1110)).equals("#-1:Display, 0:Audio/OFF, "));
        c = showing(placed(list("Display", true, "A", "*Audio", "Screensaver")));
        c.read(placed(list("Display", true, "*Audio", "Screensaver")), 1100, 1110);
        check("so is a first row", titles(c.frame(1400)).equals("#0:Display, 1:Audio, 2:Screensaver, ") && c.frame(1400).position == 1);

        c = showing(list("Display", true, "*Audio", "Screensaver", "Audio"));
        check("two rows with the same name wait for the reading", !c.focused("Audio", 2000) && c.frame(2300).position == 0);
        c.read(list("Display", true, "Audio", "Screensaver", "*Audio"), 2310, 2320);
        check("which tells them apart", c.frame(2600).position == 2);

        c = showing(list("Display", true, "*Audio/ON", "Screensaver"));
        check("a switch", titles(c.frame(1000)).contains("0:Audio/ON"));
        c.read(list("Display", true, "*Audio/OFF", "Screensaver"), 1100, 1110);
        check("after switching it", titles(c.frame(1110)).contains("0:Audio/OFF") && c.frame(1110).position == 0);

        c.read(list("Audio", true, "*Display", "Audio"), 1200, 1210);
        check("another page starts afresh", titles(c.frame(1210)).equals("#-1:Audio, 0:Display, 1:Audio, ") && !c.frame(1210).moving);

        c = showing(list("Display", true, "*Audio", "Screensaver", "Display"));
        c.read(list("Display", true, "Audio", "Alexa Home Theater", "*Screensaver", "Display"), 1100, 1110);
        check("a row that is new in the middle", titles(c.frame(1500)).equals("#-1:Display, 0:Audio, 1:Alexa Home Theater, 2:Screensaver, 3:Display, ") && c.frame(1500).position == 2);
    }

    static void steppingAside() throws Exception {
        AmazonCopy w = showing(AmazonPage.of(select(read("network"), "See All Networks")));
        check("the caption", "Текст: See All Networks".equals(w.frame(1000).captionTitle) && w.frame(1000).captionText == null);
        AmazonPage explained = AmazonPage.of(select(read("network"), "See All Networks"));
        explained.details = "Screensaver";
        check("with the description, if it has a translation", "Текст: Screensaver".equals(showing(explained).frame(1000).captionText));

        AmazonPage display = page("display-and-sounds"), question = page("reset-question");

        AmazonCopy c = showing(display);
        c.read(question, 1100, 1110);
        check("a question is never hidden", c.frame(1110).empty());

        c = showing(display);
        c.read(null, 2000, 2010);
        check("a failed reading changes nothing yet", c.frame(2500).parts.list && c.wakeAt() == 2710);
        c.read(null, 2600, 2610);
        check("several end the copy", c.frame(2709).parts.list && c.frame(2710).empty());
        c = showing(display);
        c.read(null, 2000, 2010);
        c.read(display, 2300, 2310);
        check("unless one succeeds", c.frame(3000).parts.list && c.wakeAt() == -1);
        c = showing(display);
        c.read(list("Display & Sounds", true, "Screensaver", "Display"), 2000, 2010);
        check("a list without a selected row counts as failed", c.frame(2500).parts.list && c.frame(2710).empty());
        c = showing(display);
        c.read(page("keyboard"), 2000, 2010);
        check("the page under the keyboard is left alone at once", c.frame(2010).empty());

        // After the keyboard closes, the first reading can come before a row is selected again.
        c = showing(display);
        c.read(page("keyboard"), 2000, 2010);
        check("nothing to wait for while the keyboard is open", c.wakeAt() == -1);
        c.read(null, 5000, 5010);
        check("a reading without a result is repeated for a moment", c.frame(5010).empty() && c.wakeAt() == 5710);
        c.read(null, 5600, 5610);
        check("but not forever", c.wakeAt() == 5710 && c.frame(5710).empty() && c.wakeAt() == -1);

        c = showing(display);
        c.leave();
        check("leaving empties the copy", c.frame(2000).empty());
        c = new AmazonCopy(TEXTS);
        c.gridOpened(7, 1000, true);
        c.leave();
        c.read(page("grid"), 1001, 1005);
        c.leave();
        c.windowAdded(8, 1010);
        check("also over the grid, under the cover, and Home's window brings none back", c.frame(1010).empty() && c.wakeAt() == -1);

        // Android draws a short message at the bottom of the screen under this window.
        c = showing(display);
        c.message(2000);
        check("a message from Amazon can be seen", c.frame(2000).empty() && c.frame(5400).empty() && c.wakeAt() == 5500);
        c.read(display, 2100, 2110);
        check("also when the page is read again", c.frame(2110).empty());
        check("and the copy comes back", c.frame(5500).parts.list && c.wakeAt() == -1);

        c = showing(list("Display", true, "*Audio", "Screensaver", "Netflix"));
        c.read(list("Display", false, "Screensaver", "Netflix", "*Plex", "YouTube", "Megogo"), 1100, 1110);
        check("fewer translations further down don't take the list back", c.frame(1110).parts.list);
        AmazonPage icons = list("Display", false, "Netflix", "*Plex", "YouTube");
        icons.plainRows = false;
        c.read(icons, 1200, 1210);
        check("an icon does", !c.frame(1210).parts.list);
        c.read(list("Display", true, "*Audio", "Screensaver", "Netflix"), 1300, 1310);
        check("for as long as the page is open, with a caption instead", !c.frame(1310).parts.list && c.frame(1310).parts.caption);
    }
}
