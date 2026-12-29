package com.fireframe.home;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Apps that can only be paid through Google Play here, and the message each shows when that fails. For another app,
// add an entry to APPS and its QR code to assets/pay, see docs/CONTRIBUTING.md. Only for one whose payment was seen to
// fail on a TV: a hint would be in the way of an app that takes cards itself.
final class PaymentHints {
    private PaymentHints() {}

    static final class App {
        final String pkg, name, site, picture;
        final String search; // the website's search, without https:// and up to the query, or null
        final String[] titles; // the names of the views that show the film's title, without the package
        final String[] messages; // a part of the message is enough, in each of the app's languages

        App(String pkg, String name, String site, String search, String[] titles, String picture, String... messages) {
            this.pkg = pkg;
            this.name = name;
            this.site = site;
            this.search = search;
            this.titles = titles;
            this.picture = picture;
            this.messages = messages;
        }

        boolean says(String text) {
            for (String part : messages) if (text.contains(part)) return true;
            return false;
        }
    }

    // A text on the app's screen, with the name of its view without the package ("title" for "com.megogo.application:id/title").
    static final class Label {
        final String id, text;

        Label(String id, String text) {
            this.id = id;
            this.text = text;
        }
    }

    // The browsers that the card can open the website in. MEGOGO turns Silk away by its name and offers no payment there
    // (seen on 2026-12-21), but takes TV Bro.
    static final String TV_BRO = "com.phlox.tvwebbrowser", SILK = "com.amazon.cloud9";

    // The version that was tried on a TV, without Firefox's engine: 4 MB instead of more than 150. TV Bro looks for
    // later versions itself.
    static final String TV_BRO_APK = "https://github.com/truefedex/tv-bro/releases/download/v3.2.0/tvbro-3.2.0-generic-geckoExcluded.apk";

    // The one to use, or null.
    static String browser(boolean tvBro, boolean silk) {
        return tvBro ? TV_BRO : silk ? SILK : null;
    }

    static final App[] APPS = {
        // Says that it forgot to put a price in, when no way to pay is left. Texts of version 4.15.0.
        // Its search takes the query without the language, and goes on to the viewer's one: /ua/ (tried on 2026-12-22).
        // The title is in videoTitle on the film's page and in objectTitle over the prices. Other views have "title" in
        // their names too: the actors' names, the price groups, titleImdb (seen on 2026-12-23).
        new App("com.megogo.application", "MEGOGO", "megogo.net", "megogo.net/search-extended?q=",
                new String[] {"videoTitle", "objectTitle"}, "pay/megogo.png",
                "Схоже ми забули вказати ціну",
                "Похоже мы забыли указать цену",
                "It seems we have forgotten to put a price in",
                "Біз бағаны қосуды ұмытып кеткен",
                "zapomnieliśmy podać cenę",
                "am uitat să specificăm prețul",
                "Šķiet, ka cena nav norādīta"),
    };

    // The app whose payment just failed for want of Google Play, or null.
    static App find(String pkg, CharSequence message) {
        if (pkg == null || message == null) return null;
        String text = message.toString();
        for (App app : APPS) if (app.pkg.equals(pkg) && app.says(text)) return app;
        return null;
    }

    // The film that was to be bought, as the app's screen names it: the first text in one of the app's views for the
    // title, not the message itself. Null when there's none, so that nothing else on the screen is searched.
    static String title(App app, List<Label> labels) {
        if (app.titles == null) return null;
        for (Label l : labels) {
            if (l == null || l.id == null || l.text == null || !Arrays.asList(app.titles).contains(l.id)) continue;
            String text = l.text.trim().replaceAll("\\s+", " ");
            if (text.length() < 2 || text.length() > 200 || app.says(text)) continue;
            return text;
        }
        return null;
    }

    // What is asked as the card shows, to see that the website's search is still there: the search without a query, so
    // that the title isn't sent before OK. Null when there's nothing to ask.
    static String searchCheck(App app, String title) {
        if (app.search == null || title == null || title.trim().isEmpty()) return null;
        return "https://" + app.search;
    }

    // Where OK on the code goes, after that check: the website's start when the search is gone (404 or 410). Any other
    // answer keeps the search, and so does 0, for none yet or none at all: the browser would find the same.
    static String page(App app, String title, int searchStatus) {
        return searchStatus == 404 || searchStatus == 410 ? "https://" + app.site : page(app, title);
    }

    // Where OK on the code goes: the search for the film, or the website's start when the title isn't known.
    static String page(App app, String title) {
        if (app.search == null || title == null || title.trim().isEmpty()) return "https://" + app.site;
        try {
            return "https://" + app.search + URLEncoder.encode(title.trim(), "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return "https://" + app.site;
        }
    }

    // The German and French texts. They are here and not in L, so that taking over a later FireFrame stays easy.
    static final Map<String, String> DE = new HashMap<>(), FR = new HashMap<>();
    static {
        DE.put("This TV has no Google Play", "Auf diesem TV gibt es kein Google Play");
        DE.put("%s only takes payments through Google Play here, so the purchase didn't work.", "%s nimmt Zahlungen hier nur über Google Play an, deshalb hat der Kauf nicht geklappt.");
        DE.put("Buy at %s on your phone, with the same account, and watch it here.", "Kaufe auf %s mit dem Handy, mit demselben Konto, und schau hier.");
        DE.put("Got it", "Verstanden");
        DE.put("Open here in Silk", "Hier in Silk öffnen");
        DE.put("Open here in TV Bro", "Hier in TV Bro öffnen");
        DE.put("To buy on this TV, install the TV Bro browser.", "Um auf diesem TV zu kaufen, installiere den Browser TV Bro.");
        DE.put("Install TV Bro", "TV Bro installieren");
        FR.put("This TV has no Google Play", "Ce téléviseur n'a pas Google Play");
        FR.put("%s only takes payments through Google Play here, so the purchase didn't work.", "%s n'accepte ici que les paiements par Google Play, l'achat n'a donc pas abouti.");
        FR.put("Buy at %s on your phone, with the same account, and watch it here.", "Achetez sur %s avec votre téléphone, avec le même compte, et regardez ici.");
        FR.put("Got it", "Compris");
        FR.put("Open here in Silk", "Ouvrir ici dans Silk");
        FR.put("Open here in TV Bro", "Ouvrir ici dans TV Bro");
        FR.put("To buy on this TV, install the TV Bro browser.", "Pour acheter sur ce téléviseur, installez le navigateur TV Bro.");
        FR.put("Install TV Bro", "Installer TV Bro");
    }
}
