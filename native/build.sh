#!/bin/bash
set -e
cd "$(dirname "$0")"
SDK="$HOME/workspace/tools/android-build/sdk"; JDK="$HOME/workspace/tools/android-build/jdk"
GRADLE_LIB="$HOME/workspace/tools/android-build/gradle-8.11.1/lib"
export PATH="$JDK/bin:$PATH"
BT="$SDK/build-tools/34.0.0"; JAR="$SDK/platforms/android-34/android.jar"
rm -rf build/classes build/gen build/dex build/stage
mkdir -p build/classes build/gen build/dex build/stage/assets ../dist
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/app-unsigned.apk -I "$JAR" --manifest AndroidManifest.xml --java build/gen --min-sdk-version 26 --target-sdk-version 34 build/res.zip
"$JDK/bin/javac" -cp "$JAR" -d build/classes $(find build/gen -name '*.java')
java -cp "$GRADLE_LIB/kotlin-compiler-embeddable-2.0.20.jar:$GRADLE_LIB/kotlin-stdlib-2.0.20.jar:$GRADLE_LIB/annotations-24.0.1.jar:$GRADLE_LIB/kotlinx-coroutines-core-jvm-1.6.4.jar:$GRADLE_LIB/trove4j-1.0.20200330.jar" \
  org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -classpath "$JAR:build/classes:$GRADLE_LIB/kotlin-stdlib-2.0.20.jar" \
  -jvm-target 1.8 -no-stdlib -no-reflect -d build/classes $(find src -name '*.kt') 2>&1 | grep -v '^warning:' || true
test -f build/classes/com/certificatemintra/app/MainActivity.class
"$BT/d8" --lib "$JAR" --min-api 26 --output build/dex $(find build/classes -name '*.class') "$GRADLE_LIB/kotlin-stdlib-2.0.20.jar"
cd build
for d in dex/classes*.dex; do n=$(basename "$d"); cp "$d" "$n" && zip -q app-unsigned.apk "$n" && rm "$n"; done
cp ../assets/* stage/assets/ && cd stage && zip -qr ../app-unsigned.apk assets && cd ../..
"$BT/zipalign" -f 4 build/app-unsigned.apk build/app-aligned.apk
PASS=$(grep '^storePassword=' ../key.properties | cut -d= -f2-)
ALIAS=$(grep '^keyAlias=' ../key.properties | cut -d= -f2-)
"$BT/apksigner" sign --min-sdk-version 26 --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --ks ../certificatemintra.keystore --ks-pass "pass:$PASS" --key-pass "pass:$PASS" --ks-key-alias "$ALIAS" \
  --out ../dist/CertificateMitra-v6.0.apk build/app-aligned.apk
"$BT/apksigner" verify ../dist/CertificateMitra-v6.0.apk
ls -lh ../dist/CertificateMitra-v6.0.apk; sha256sum ../dist/CertificateMitra-v6.0.apk
