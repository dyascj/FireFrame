#!/bin/sh
# Checks what makes this fork an app of its own. Merging a later FireFrame can bring the original's
# app ID, version or update address back; the app would then crash, or never get an update.
#
#   ./check-fork.sh            the app ID, the version, the update address, the dock and the scripts
#   ./check-fork.sh v1.4.0.1   also that this tag fits the version, and that the version code was raised
#                              since every other tag
cd "$(dirname "$0")" || exit 1

ID=ua.ukrsofttech.fireframe
REPO=UkrSoftTech/FireFrameUA
MANIFEST=app/AndroidManifest.xml
CONFIG=app/res/values/config.xml
HOME_SCREEN=app/src/com/fireframe/home/HomeScreen.java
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

# The classes are still in com.fireframe.home, so a class name can't be made from the app ID.
for script in fireframe.sh test-device.sh; do
  if grep -qF -e '$PKG/.' -e '$PKG/$PKG' "$script"; then problem "$script builds a class name from the app ID."; fi
done

for name_in_ps1 in "'$ID'" "'$ID/com.fireframe.home.MainActivity'"; do
  grep -qF "$name_in_ps1" fireframe.ps1 || problem "fireframe.ps1 doesn't name $name_in_ps1."
done

dock=$(sed -n '/ DEFAULT_DOCK = {/,/};/p' "$HOME_SCREEN" | grep -o '"[^"]*"' | head -6 | tr -d '"' | tr '\n' ' ')
[ "$dock" = "$DOCK " ] || problem "The dock in HomeScreen.java doesn't start with the fork's own apps."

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
