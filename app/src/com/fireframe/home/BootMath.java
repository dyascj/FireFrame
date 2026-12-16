package com.fireframe.home;

// The boot receiver's rule, kept apart from MainActivity so test.sh can check it with plain javac.
final class BootMath {
    private BootMath() {}

    // Whether FireFrame comes to the front after a boot. `front` is the screen HomeService last saw come to the
    // front, as "package/class", or null if it hasn't seen one. Fire OS tells apps about the boot one at a time,
    // so this can be half a minute after Amazon's home screen first showed: HomeService has covered it by then,
    // and the user may be in an app. So only over Amazon's home screen, or when nothing is known. Its settings
    // screens live in its launcher too, and stay, as HomeService leaves them alone.
    static boolean openAtBoot(String front, String amazonHome) {
        if (front == null) return true;
        if (!front.startsWith(amazonHome + "/")) return false;
        return !front.substring(amazonHome.length() + 1).contains("Settings");
    }
}
