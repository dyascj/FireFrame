#!/bin/sh
# Runs the checks in test/ on the parts of FireFrame that are plain Java (no Android needed, just a JDK).
set -e
cd "$(dirname "$0")"
rm -rf out/test; mkdir -p out/test
S=app/src/com/fireframe/home
javac -encoding UTF-8 -d out/test $S/Version.java $S/UpdateStep.java $S/Wmo.java $S/L.java $S/Uk.java $S/AppUpdateTexts.java $S/CrashMath.java $S/Pictures.java $S/CsvList.java $S/NightMath.java $S/BootMath.java $S/HdmiPorts.java $S/OpaqueIconSegmenter.java $S/AmazonTexts.java $S/AmazonNode.java $S/AmazonPage.java $S/AmazonCopy.java $S/ApkMirror.java $S/AppCheck.java $S/ApkPage.java $S/ApkChecks.java $S/InstallWays.java $S/UaApps.java $S/PaymentHints.java $S/UaWallpapers.java test/com/fireframe/home/*.java
java -cp out/test com.fireframe.home.Tests
