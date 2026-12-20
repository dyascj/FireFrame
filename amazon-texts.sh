#!/bin/sh
# After an update of Fire OS: lists the texts of Amazon's settings that have no Ukrainian one yet.
#
#   ./amazon-texts.sh <tv-ip>          texts of up to six words, such as the names of settings
#   ./amazon-texts.sh <tv-ip> --long   also the longer ones
#
# What is missing comes out as app/assets/amazon-uk.txt needs it, to be added there with a translation. Lines that
# start with "# Not found" name texts in that file that Amazon may have dropped. A text that should stay English goes into
# the file as a comment, "# en: …". Exits with 1 if anything is missing.
#
# It copies Amazon's settings apps from the TV to a temporary folder, reads them there and deletes them again.
# Nothing changes on the TV. Needs a JDK, adb, and the Android SDK that build.sh needs.
set -e
cd "$(dirname "$0")"

IP=$1
[ -n "$IP" ] || { sed -n '2,12p' "$0" | sed 's/^# \{0,1\}//'; exit 2; }
case "$IP" in *:*|emulator-*) ;; *) IP=$IP:5555 ;; esac
LENGTH=short; [ "$2" = --long ] && LENGTH=long

# adb and SDK lookup, same as fireframe.sh and build.sh
ADB=$(command -v adb || true)
for a in /opt/homebrew/share/android-commandlinetools/platform-tools/adb "$HOME/Library/Android/sdk/platform-tools/adb" "$HOME/Android/Sdk/platform-tools/adb"; do
  [ -n "$ADB" ] || { [ -x "$a" ] && ADB=$a; }
done
[ -n "$ADB" ] || { echo "adb not found. macOS: brew install --cask android-platform-tools" >&2; exit 2; }
SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
[ -n "$SDK" ] || for d in /opt/homebrew/share/android-commandlinetools "$HOME/Library/Android/sdk" "$HOME/Android/Sdk"; do [ -d "$d" ] && SDK=$d && break; done
AAPT=$SDK/build-tools/34.0.0/aapt2
[ -x "$AAPT" ] || { echo "Android SDK not found. Set ANDROID_HOME, and install build-tools;34.0.0." >&2; exit 2; }

TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT
"$ADB" connect "$IP" >/dev/null 2>&1 || true

# dump <package>: its resources as text, in $TMP/<package>.txt
dump() {
  path=$("$ADB" -s "$IP" shell pm path "$1" </dev/null | tr -d '\r' | sed -n '1s/^package://p')
  [ -n "$path" ] || { echo "The TV has no $1." >&2; return 1; }
  "$ADB" -s "$IP" exec-out "cat '$path'" </dev/null > "$TMP/$1.apk" # one argument: Git Bash would change a path
  "$AAPT" dump resources "$TMP/$1.apk" > "$TMP/$1.txt"
}

# Amazon keeps the texts of its settings that get translated in an app of their own. All of those count. The
# others have many texts that never show up in the settings, so they only tell what is still in use.
WANTED=com.amazon.tv.settings.v2.overlay.localisation.common
dump $WANTED || exit 2
set --
for p in com.amazon.tv.settings.v2 com.amazon.tv.launcher com.amazon.tv.devicecontrolsettings com.amazon.vizzini com.amazon.tv.livetv \
    com.amazon.venezia com.amazon.tv.notificationcenter com.amazon.tv.legal.notices com.amazon.tv.legal.notices.overlay.localisation.common \
    com.amazon.tv.parentalcontrols com.amazon.tv.parentalcontrols.overlay.localisation.common; do
  if dump $p; then set -- "$@" "$TMP/$p.txt"; fi
done

mkdir -p "$TMP/classes"
S=app/src/com/fireframe/home
javac -encoding UTF-8 -d "$TMP/classes" $S/AmazonTexts.java test/com/fireframe/home/AmazonDump.java
code=0
java -cp "$TMP/classes" com.fireframe.home.AmazonDump app/assets/amazon-uk.txt "$TMP/$WANTED.txt" $LENGTH "$@" || code=$?
cat "$TMP/$WANTED.txt.result"
[ $code -ne 0 ] || echo "Nothing is missing."
exit $code
