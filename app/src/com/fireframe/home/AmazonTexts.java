package com.fireframe.home;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Amazon's texts in Ukrainian, from app/assets/amazon-uk.txt. Amazon's English text is the key, as on the TV.
// A file instead of a table in Java, because this many texts come close to the size limit of one method.
final class AmazonTexts {
    // Android's placeholders, such as %s, %1$s or %.1f, and Amazon's own, such as $(pn) for the product's name.
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\(\\w+\\)|%(?:\\d+\\$)?(?:\\.\\d+)?[sdf]");
    private static final Pattern SPACES = Pattern.compile("[\\s\\u00a0]+"); // compiled once: loading takes long enough
    private static final int MIN_LETTERS = 3; // beside the placeholders: "%s" alone would match everything
    // What Amazon fills in is a number, or a name. "Connected to the internet" isn't "Connected to %s": words like
    // these, or the end of a sentence, mean that the pattern only happens to fit.
    private static final String NUMBER = "(\\d[\\d.,]*)", NAME = "(.{1,40}?)";
    private static final Pattern SENTENCE = Pattern.compile(
            "(^|.*[^\\p{L}])(the|your|a|an|to|of|and|or|with|is|are|for|it|this|that|be|in|on|if|when|you|will|from)([^\\p{L}].*|$)|.*[.!?] .*");

    // An English text with placeholders, as a pattern for what Amazon makes of it.
    private static final class Template {
        private final String regex;
        private Pattern pattern; // made when it's first needed
        final List<String> names;
        final String uk;
        final int letters;

        Template(String en, String uk) {
            this.uk = uk;
            names = names(en);
            StringBuilder regex = new StringBuilder();
            StringBuilder fixed = new StringBuilder();
            Matcher m = PLACEHOLDER.matcher(en);
            int at = 0;
            while (m.find()) {
                regex.append(Pattern.quote(percent(en.substring(at, m.start())))).append(m.group().matches("%.*[df]") ? NUMBER : NAME);
                fixed.append(en, at, m.start());
                at = m.end();
            }
            regex.append(Pattern.quote(percent(en.substring(at))));
            fixed.append(en.substring(at));
            this.regex = regex.toString();
            int n = 0;
            for (int i = 0; i < fixed.length(); i++) if (Character.isLetter(fixed.charAt(i))) n++;
            letters = n;
        }

        // The Ukrainian text with the values Amazon put into the English one; null if this isn't that text.
        String fill(String text) {
            if (pattern == null) pattern = Pattern.compile(regex);
            Matcher m = pattern.matcher(text);
            if (!m.matches()) return null;
            Map<String, String> values = new HashMap<>();
            for (int i = 0; i < names.size(); i++) {
                if (SENTENCE.matcher(m.group(i + 1)).matches()) return null;
                values.put(names.get(i), m.group(i + 1));
            }
            StringBuilder out = new StringBuilder();
            List<String> wanted = names(uk);
            Matcher p = PLACEHOLDER.matcher(uk);
            int at = 0;
            for (int i = 0; p.find(); i++) {
                out.append(percent(uk.substring(at, p.start()))).append(values.get(wanted.get(i)));
                at = p.end();
            }
            return out.append(percent(uk.substring(at))).toString();
        }
    }

    private final Map<String, String> all = new LinkedHashMap<>(), exact = new HashMap<>();
    private final List<Template> templates = new ArrayList<>(); // the one with the most fixed letters first

    private AmazonTexts() {}

    // The file has pairs of lines, "en: …" and "uk: …". "\n" is a line break inside a text, "#" starts a comment.
    static AmazonTexts parse(String file) {
        AmazonTexts t = new AmazonTexts();
        String en = null;
        int n = 0;
        for (String line : file.split("\r?\n", -1)) {
            n++;
            if (line.trim().isEmpty() || line.startsWith("#")) continue;
            if (line.startsWith("en: ") && en == null) {
                en = text(line, n);
                if (t.exact.containsKey(normal(en))) throw bad(n, "this text is there twice: " + en);
            } else if (line.startsWith("uk: ") && en != null) {
                t.add(en, text(line, n), n);
                en = null;
            } else {
                throw bad(n, (en == null ? "expected \"en: \"" : "expected \"uk: \"") + ", not: " + line);
            }
        }
        if (en != null) throw bad(n, "no Ukrainian text for: " + en);
        Collections.sort(t.templates, (a, b) -> b.letters - a.letters);
        return t;
    }

    private void add(String en, String uk, int line) {
        List<String> a = names(en), b = names(uk);
        Collections.sort(a);
        Collections.sort(b);
        if (!a.equals(b)) throw bad(line, "other placeholders than in: " + en);
        all.put(en, uk);
        exact.put(normal(en), uk);
        if (a.isEmpty()) return;
        Template t = new Template(normal(en), uk);
        if (t.letters >= MIN_LETTERS) templates.add(t);
    }

    private static String text(String line, int n) {
        String s = line.substring(4).trim().replace("\\n", "\n");
        if (s.trim().isEmpty()) throw bad(n, "empty text");
        return s;
    }

    private static IllegalArgumentException bad(int line, String what) {
        return new IllegalArgumentException("line " + line + ": " + what);
    }

    // The Ukrainian text for what Amazon shows, or null if there is none.
    String find(String english) {
        if (english == null) return null;
        String key = normal(english);
        if (key.isEmpty()) return null;
        String uk = exact.get(key);
        for (int i = 0; uk == null && i < templates.size(); i++) uk = templates.get(i).fill(key);
        return uk;
    }

    int size() { return all.size(); }

    Map<String, String> all() { return Collections.unmodifiableMap(all); }

    static boolean hasPlaceholder(String text) { return PLACEHOLDER.matcher(text).find(); }

    // Amazon breaks lines where its own layout needs it, so spaces and line breaks are all the same.
    private static String normal(String s) {
        return SPACES.matcher(s).replaceAll(" ").trim();
    }

    private static String percent(String s) { return s.replace("%%", "%"); }

    // The placeholders of a text. Those without a number are told apart by their order.
    private static List<String> names(String s) {
        List<String> names = new ArrayList<>();
        if (s.indexOf('%') < 0 && s.indexOf('$') < 0) return names; // most texts
        Matcher m = PLACEHOLDER.matcher(s);
        for (int i = 1; m.find(); i++) {
            String name = m.group();
            names.add(name.startsWith("%") && name.indexOf('$') < 0 ? i + name : name);
        }
        return names;
    }
}
