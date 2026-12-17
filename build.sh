#!/bin/bash
set -eu
B=$ANDROID_HOME/build-tools/35.0.0
J=$ANDROID_HOME/platforms/android-35/android.jar
mkdir -p build/classes build/gen
"$B/aapt2" compile --dir res -o build/res.zip
"$B/aapt2" link -I "$J" -o build/base.apk --manifest AndroidManifest.xml --java build/gen build/res.zip
if [ -n "${ECJ:-}" ]; then
 java -jar "$ECJ" -1.8 -bootclasspath "$J" -d build/classes $(find java build/gen -name '*.java')
else
 javac -source 8 -target 8 -bootclasspath "$J" -d build/classes $(find java build/gen -name '*.java')
fi
"$B/d8" --lib "$J" --min-api 30 --output build $(find build/classes -name '*.class')
(cd build && zip -q base.apk classes.dex)
"$B/zipalign" -f 4 build/base.apk build/aligned.apk
"$B/apksigner" sign --ks "${KEYSTORE:-debug.jks}" --ks-pass env:STOREPASS --out Luma.apk build/aligned.apk
"$B/apksigner" verify --verbose Luma.apk
