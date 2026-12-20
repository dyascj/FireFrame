package com.fireframe.home;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Finds Amazon's texts that have no Ukrainian one yet. For amazon-texts.sh; not part of the app.
final class AmazonDump {
    private static final Pattern RESOURCE = Pattern.compile("(?m)^    resource 0x[0-9a-f]+ (string|array|plurals)/(\\S+)(.*)\\R");
    private static final Pattern CONFIG = Pattern.compile("(?m)^      \\(([\\w+-]*)\\) ");
    private static final int SHORT = 6; // words

    // The English texts in what "aapt2 dump resources" prints: those for the USA, or else the default ones.
    static List<String> texts(String dump) {
        List<String> found = new ArrayList<>();
        Matcher m = RESOURCE.matcher(dump);
        while (m.find()) {
            if (m.group(1).equals("array") && m.group(2).endsWith("values")) continue; // stored, never shown
            int end = next(dump, m.end());
            String english = english(dump.substring(m.end(), end));
            if (english == null) continue;
            if (m.group(1).equals("string")) {
                if (english.startsWith("(styled string) ")) english = english.substring(16);
                int to = english.lastIndexOf('"');
                if (english.startsWith("\"") && to > 0) found.add(one(english.substring(1, to)));
            } else {
                Matcher item = Pattern.compile("(?s)[\\[=,]\\s*\"(.*?)\"(?=,\\s|\\]|\\R|$)|(?m)^ +\"(.*?)\"(?=,|\\])").matcher(english);
                while (item.find()) found.add(one(item.group(1) != null ? item.group(1) : item.group(2)));
            }
        }
        return found;
    }

    private static int next(String dump, int from) {
        Matcher m = Pattern.compile("(?m)^(    resource |  type )").matcher(dump);
        return m.find(from) ? m.start() : dump.length();
    }

    private static String english(String block) {
        Matcher m = CONFIG.matcher(block);
        String fallback = null;
        while (m.find()) {
            Matcher after = CONFIG.matcher(block);
            String value = block.substring(m.end(), after.find(m.end()) ? after.start() : block.length()).trim();
            if (m.group(1).equals("en-rUS")) return value;
            if (m.group(1).isEmpty()) fallback = value;
        }
        return fallback;
    }

    private static String one(String s) { return s.replaceAll("[\\s\\u00a0]+", " ").trim(); }

    // The entries to add to the table, and what it has that Amazon doesn't use. "# en: " in the table names a text that
    // stays English on purpose.
    static String compare(String table, Collection<String> wanted, Collection<String> used, boolean alsoLong) {
        AmazonTexts texts = AmazonTexts.parse(table);
        Set<String> on = new LinkedHashSet<>(), known = new LinkedHashSet<>(), all = new LinkedHashSet<>(used);
        for (String line : table.split("\\R")) if (line.startsWith("# en: ")) on.add(one(line.substring(6).replace("\\n", " ")));
        for (String en : texts.all().keySet()) known.add(one(en));
        all.addAll(wanted);
        StringBuilder out = new StringBuilder();
        for (String en : new LinkedHashSet<>(wanted)) {
            boolean words = en.replaceAll("\\$[({]\\w+[)}]|%(\\d+\\$)?(\\.\\d+)?[a-z]", "").matches("(?s).*[A-Za-z]{2}.*");
            if (!words || known.contains(en) || on.contains(en) || !alsoLong && en.split(" ").length > SHORT) continue;
            out.append("en: ").append(en).append("\nuk: \n\n");
        }
        for (String en : known) if (!all.contains(en)) out.append("# Not found in Amazon's apps: ").append(en).append('\n');
        return out.toString();
    }

    // arguments: the table, the dump whose texts need a translation, "long" or "short", and the dumps of the other apps
    public static void main(String[] args) throws Exception {
        List<String> wanted = texts(read(Paths.get(args[1]))), used = new ArrayList<>();
        for (int i = 3; i < args.length; i++) used.addAll(texts(read(Paths.get(args[i]))));
        String out = compare(read(Paths.get(args[0])), wanted, used, args[2].equals("long"));
        Files.write(Paths.get(args[1] + ".result"), out.getBytes(StandardCharsets.UTF_8));
        System.exit(out.startsWith("en: ") ? 1 : 0); // 1: something has no translation
    }

    private static String read(Path p) throws Exception {
        return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
    }
}
