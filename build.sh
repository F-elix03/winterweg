#!/bin/bash
# Ubuntu: apt install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 libzxing-core-java default-jdk-headless
# Braucht winterweg.keystore (liegt bewusst nicht im Repository).
set -e; cd "$(dirname "$0")"
JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
ZX=${ZXING_JAR:-/usr/share/maven-repo/com/google/zxing/core/3.4.1/core-3.4.1.jar}
python3 make_page.py
rm -rf build; mkdir -p build/cls build/stubs build/gen
javac -nowarn -source 8 -target 8 -bootclasspath "$JAR" -sourcepath stubs -d build/stubs $(find stubs -name '*.java')
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -A assets -I "$JAR" -F build/raw.apk
javac -Xlint:-options -source 8 -target 8 -encoding UTF-8 -bootclasspath "build/stubs:$JAR" -cp "$ZX" -d build/cls $(find src build/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/cls "$ZX"
(cd build && aapt add raw.apk classes.dex)
zipalign -f 4 build/raw.apk build/aligned.apk
apksigner sign --ks winterweg.keystore --ks-pass "pass:${KS_PASS:?KS_PASS fehlt}" --out Winterweg.apk build/aligned.apk
