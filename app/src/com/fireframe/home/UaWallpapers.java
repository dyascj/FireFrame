package com.fireframe.home;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// The Ukrainian wallpapers of this fork: ten photos in assets/wallpapers-ua, chosen as the wallpaper source "Ukraine"
// and shown in "All" before NASA's. They are here and not in Wallpapers, so that taking over a later FireFrame stays
// easy; FireFrame's files only call this in the lines listed in docs/CONTRIBUTING.md. Credits: THIRD_PARTY_NOTICES.md.
final class UaWallpapers {
    private UaWallpapers() {}

    static final String SOURCE = "ukraine"; // the stored value of bg_source
    static final String PREFIX = "ua:"; // a wallpaper key is PREFIX + the file name without .jpg

    // The file name, the caption in English and in Ukrainian, as the wallpaper changes.
    static final String[][] PHOTOS = {
        {"synevyr-park", "Synevyr National Park  ·  Rbrechko, CC BY-SA 4.0",
                "Національний парк «Синевир»  ·  Rbrechko, CC BY-SA 4.0"},
        {"synevyr-lake", "Morning on Lake Synevyr  ·  Misha Reme, CC BY-SA 4.0",
                "Ранок на озері Синевир  ·  Misha Reme, CC BY-SA 4.0"},
        {"carpathian-morning", "Frosty morning in the Carpathians  ·  Vian, CC BY-SA 4.0",
                "Морозний ранок у Карпатах  ·  Vian, CC BY-SA 4.0"},
        {"hoverla", "Hoverla and Petros from the Kukul meadow  ·  Misha Reme, CC BY-SA 4.0",
                "Говерла і Петрос з полонини Кукул  ·  Misha Reme, CC BY-SA 4.0"},
        {"vukhatyi-kamin", "Rhododendrons at dawn on Vukhatyi Kamin  ·  Misha Reme, CC BY-SA 4.0",
                "Рододендрони на світанку на Вухатому Камені  ·  Misha Reme, CC BY-SA 4.0"},
        {"dniester-hills", "Hills over the Dniester  ·  Serhii Zysko, CC BY-SA 4.0",
                "Пагорби над Дністром  ·  Serhii Zysko, CC BY-SA 4.0"},
        {"kamianets", "Kamianets-Podilskyi Fortress  ·  Rbrechko, CC BY-SA 4.0",
                "Кам’янець-Подільська фортеця  ·  Rbrechko, CC BY-SA 4.0"},
        {"khotyn", "Khotyn Fortress  ·  Rbrechko, CC BY-SA 4.0",
                "Хотинська фортеця  ·  Rbrechko, CC BY-SA 4.0"},
        {"kyiv-night", "The Dnipro and its bridges in Kyiv at night  ·  Maksym Diachenko, Unsplash",
                "Дніпро і мости Києва вночі  ·  Maksym Diachenko, Unsplash"},
        {"lviv-bernardine", "Bernardine Monastery, Lviv  ·  Dima Pima, Unsplash",
                "Бернардинський монастир, Львів  ·  Dima Pima, Unsplash"},
    };

    // The German and French texts. The Ukrainian one is in Uk.
    static final Map<String, String> DE = new HashMap<>(), FR = new HashMap<>();
    static {
        DE.put("Ukraine", "Ukraine");
        FR.put("Ukraine", "Ukraine");
    }

    // The width of a choice in the setup guide, which shows them in a row from x 140 on a 1920 wide screen, 24 apart.
    // 360 as in FireFrame, narrower when more would run off the screen: the wallpaper step has five with Ukraine.
    static int tileWidth(int tiles) {
        return Math.min(360, (1920 - 2 * 140 - 24 * (tiles - 1)) / tiles);
    }

    static List<String> keys() {
        List<String> keys = new ArrayList<>();
        for (String[] p : PHOTOS) keys.add(PREFIX + p[0]);
        return keys;
    }

    static String asset(String key) {
        return "wallpapers-ua/" + key.substring(PREFIX.length()) + ".jpg";
    }

    // The caption of a listed photo, or null.
    static String caption(String key, boolean ukrainian) {
        for (String[] p : PHOTOS) if ((PREFIX + p[0]).equals(key)) return ukrainian ? p[2] : p[1];
        return null;
    }
}
