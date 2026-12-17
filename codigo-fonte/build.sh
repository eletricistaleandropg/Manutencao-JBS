#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
BT="${BT:-$PWD/sdk/build-tools/android-15}"
ANDROID_JAR="${ANDROID_JAR:-$PWD/sdk/platform/android-35/android.jar}"
ECJ="${ECJ:-$PWD/sdk/ecj.jar}"
rm -rf build
mkdir -p build/{classes,dex} release
"$BT/aapt2" compile --dir appsrc/res -o build/resources.zip
"$BT/aapt2" link -I "$ANDROID_JAR" --manifest appsrc/AndroidManifest.xml -A appsrc/assets -o build/unsigned.apk build/resources.zip
java -jar "$ECJ" -source 8 -target 8 -bootclasspath "$ANDROID_JAR:$BT/core-lambda-stubs.jar" -d build/classes $(find appsrc/java -name '*.java')
"$BT/d8" --release --min-api 26 --lib "$ANDROID_JAR" --output build/dex $(find build/classes -name '*.class')
(cd build/dex && zip -q -j ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
echo "APK alinhado e preparado, falta assinar."
