#!/bin/sh
# Checks what makes this fork an app of its own. Merging a later FireFrame can bring the original's
# app ID, version or update address back; the app would then crash, or never get an update.
#
#   ./check-fork.sh            the app ID, the version, the update address, the dock, the scripts and the app updates
#   ./check-fork.sh v1.4.0.1   also that this tag fits the version, and that the version code was raised
#                              since every other tag
cd "$(dirname "$0")" || exit 1

ID=ua.ukrsofttech.fireframe
REPO=UkrSoftTech/FireFrameUA
MANIFEST=app/AndroidManifest.xml
CONFIG=app/res/values/config.xml
DOCK="com.megogo.application com.kyivstar.tv.androidtv tv.sweet.tvplayer com.amazon.firetv.youtube com.google.android.youtube.tv com.amazon.cloud9"
TAG=$1
failed=0

problem() { echo "$1"; failed=1; }

grep -qF "package=\"$ID\"" "$MANIFEST" || problem "The app ID in $MANIFEST isn't $ID."

short=$(sed -n 's/.*android:name="\(\.[A-Za-z][^"]*\)".*/\1/p' "$MANIFEST" | tr '\n' ' ' | sed 's/ $//')
[ -z "$short" ] || problem "$MANIFEST names a class without its package: $short"

name=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' "$MANIFEST")
code=$(sed -n 's/.*android:versionCode="\([0-9]*\)".*/\1/p' "$MANIFEST")
release=$(echo "$name" | sed -n 's/^[0-9][0-9]*\.[0-9][0-9]*\.[0-9][0-9]*\.\([0-9][0-9]*\)$/\1/p')
[ -n "$release" ] \
  || problem "versionName should be FireFrame's version and the fork's release, such as 1.4.0.1."
[ -n "$release" ] && [ -n "$code" ] && [ $((code % 100)) -eq "$release" ] \
  || problem "versionCode doesn't fit versionName."

grep -qF "<string name=\"update_repo\">$REPO</string>" "$CONFIG" \
  || problem "update_repo in $CONFIG isn't $REPO."

# FireFrame's code takes its resources from com.fireframe.home.R, which aapt2 would make in the app ID's package.
grep -qF -- '--custom-package com.fireframe.home' build.sh \
  || problem "build.sh doesn't make R in com.fireframe.home, where FireFrame's code looks for it."

# The classes are still in com.fireframe.home, so a class name can't be made from the app ID.
for script in fireframe.sh test-device.sh; do
  if grep -qF -e '$PKG/.' -e '$PKG/$PKG' "$script"; then problem "$script builds a class name from the app ID."; fi
done

for name_in_ps1 in "'$ID'" "'$ID/com.fireframe.home.MainActivity'"; do
  grep -qF "$name_in_ps1" fireframe.ps1 || problem "fireframe.ps1 doesn't name $name_in_ps1."
done

dock=$(sed -n '/ DOCK = {/,/};/p' app/src/com/fireframe/home/UaApps.java | grep -o '"[^"]*"' | tr -d '"' | tr '\n' ' ')
[ "$dock" = "$DOCK " ] || problem "The dock in UaApps.java isn't the fork's own apps."

# The updates of sideloaded apps are called from FireFrame's own files, and a merge can lose such a line without
# breaking the build. Where each belongs is in docs/CONTRIBUTING.md.
calls() {
  [ "$(grep -cF "$2" "app/src/com/fireframe/home/$1")" -eq 1 ] \
    || problem "$1 should have this line once, for the app updates: $2. See docs/CONTRIBUTING.md."
}
calls HomeScreen.java 'AppUpdates.check(this);'
calls HomeScreen.java 'AppUpdates.addTo(items, actions, this, anchor);'
calls SettingsPages.java 'new Setting("app_updates", "Apps", "", null, null),'
calls SettingsPages.java 'if (AppUpdates.owns(st.key)) return AppUpdates.value(s);'
calls SettingsPages.java 'if (AppUpdates.owns(st.key)) { AppUpdates.open(s, v); return; }'
calls L.java 'DE.putAll(AppUpdateTexts.DE);'
grep -qF 'new Setting("update_check",' app/src/com/fireframe/home/SettingsPages.java \
  || problem "SettingsPages.java has no setting update_check any more, which AppUpdates.java goes by."
grep -qF 's.prefs.getString("welcome", "")' app/src/com/fireframe/home/Welcome.java \
  || problem "Welcome.java doesn't note any more under welcome that it was shown, which AppUpdates.java waits for."
if grep -qF 'Nothing leaves the TV' app/src/com/fireframe/home/Welcome.java; then
  problem "The setup guide in Welcome.java says that nothing leaves the TV, but the app updates ask APKMirror."
fi

# The hint about payments without Google Play is called from FireFrame's own files too.
hint() {
  [ "$(grep -cF "$2" "app/src/com/fireframe/home/$1")" -eq "${3:-1}" ] \
    || problem "$1 should have this line${3:+ $3 times}, for the payment hint: $2. See docs/CONTRIBUTING.md."
}
hint HomeService.java 'PaymentHint payments;'
hint HomeService.java 'payments = new PaymentHint(this);'
hint HomeService.java 'if (payments != null) payments.event(e);'
hint HomeService.java 'if (payments != null) payments.close();' 2
hint L.java 'DE.putAll(PaymentHints.DE);'
grep -qF 'typeNotificationStateChanged' app/res/xml/home_service.xml \
  || problem "home_service.xml doesn't ask for typeNotificationStateChanged any more, which the payment hint needs."
if sed -n '/int MORE_EVENTS = /,/;/p' app/src/com/fireframe/home/AmazonSettings.java | grep -qF 'TYPE_NOTIFICATION_STATE_CHANGED'; then
  problem "AmazonSettings.java would switch off the messages that the payment hint needs, once Amazon's settings close."
fi

# The Ukrainian wallpapers are called from FireFrame's own files too.
wallpapers() {
  [ "$(grep -cF "$2" "app/src/com/fireframe/home/$1")" -eq 1 ] \
    || problem "$1 should have this line once, for the Ukrainian wallpapers: $2. See docs/CONTRIBUTING.md."
}
wallpapers Wallpapers.java 'if (src.equals("all") || src.equals(UaWallpapers.SOURCE)) c.addAll(UaWallpapers.keys());'
wallpapers Wallpapers.java 'if (next.startsWith(UaWallpapers.PREFIX)) credit = UaWallpapers.caption(next, L.ukrainian());'
wallpapers Wallpapers.java 'if (key.startsWith(UaWallpapers.PREFIX)) return s.ctx.getAssets().open(UaWallpapers.asset(key));'
wallpapers L.java 'DE.putAll(UaWallpapers.DE);'
wallpapers Welcome.java 'new LinearLayout.LayoutParams(s.px(UaWallpapers.tileWidth(st.values.length)), s.px(100));'
for file in SettingsPages.java Welcome.java; do
  wallpapers "$file" '"builtin", "ukraine"'
  wallpapers "$file" '"Built-in", "Ukraine"'
done

# One-step installs: the setting in FireFrame's settings, and the parts in the manifest.
installs() {
  [ "$(grep -cF "$2" "$1")" -eq 1 ] \
    || problem "$1 should have this line once, for one-step installs: $2. See docs/CONTRIBUTING.md."
}
installs app/src/com/fireframe/home/SettingsPages.java 'new Setting("app_installs", "App installs", "auto", InstallWays.VALUES, InstallWays.SHOWN),'
installs "$MANIFEST" '<service android:name="com.fireframe.home.ApkPageService" android:process=":web" android:exported="false" />'
installs "$MANIFEST" '<receiver android:name="com.fireframe.home.AppInstaller" android:exported="false" />'

# The Ukrainian apps step at the end of the setup guide.
uaapps() {
  [ "$(grep -cF "$1" app/src/com/fireframe/home/Welcome.java)" -eq 1 ] \
    || problem "Welcome.java should have this line once, for the Ukrainian apps step: $1. See docs/CONTRIBUTING.md."
}
uaapps 'if (UaAppsStep.show(this)) return;'
uaapps 'count.setText((index + 1) + " / " + (STEPS.length + UaAppsStep.extra(this)));'
uaapps 'label.setText(L.t(UaAppsStep.label(this, value, st.labels[i])));'
uaapps 'if (UaAppsStep.next(this, value)) return;'

# The home screen: FireFrame's HomeScreen.java calls the fork's own code only in these lines.
home() {
  [ "$(grep -cF "$1" app/src/com/fireframe/home/HomeScreen.java)" -eq "${2:-1}" ] \
    || problem "HomeScreen.java should have this line${2:+ $2 times}, for the home screen: $1. See docs/CONTRIBUTING.md."
}
home '("auto".equals(clockPref) && UaHome.tv24Hours(ctx)); // Ukrainian home'
home 'L.tv = UaHome.tvLanguage(); // Ukrainian home' 2
home 'for (String p : UaApps.dock(DEFAULT_DOCK)) if (apps.containsKey(p) && !out.contains(p)) out.add(p); // Ukrainian home'
home 'UaHome.updateStarted(this); // Ukrainian home'

if [ -n "$TAG" ]; then
  [ "$TAG" = "v$name" ] || problem "The tag $TAG doesn't fit version $name."
  # Android and firetv go by the code, so a release with an old one would never reach a stick.
  for other in $(git tag -l 'v*'); do
    [ "$other" != "$TAG" ] || continue
    old=$(git show "$other:$MANIFEST" | sed -n 's/.*android:versionCode="\([0-9]*\)".*/\1/p')
    [ "${code:-0}" -gt "${old:-0}" ] || problem "versionCode $code isn't higher than $old, which $other has."
  done
fi

[ $failed -eq 0 ] && echo "The fork's identity is in order."
exit $failed
