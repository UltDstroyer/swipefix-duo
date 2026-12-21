#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
C=(java -jar "${ECJ:?Set ECJ to ecj-3.39.0.jar}" -8 -proc:none -encoding UTF-8)
T=$(mktemp -d)
trap 'rm -rf "$T"' EXIT
"${C[@]}" -d "$T/test" src/Punctuation.java src/Spelling.java src/Rules.java src/Context.java src/Weights.java src/Net.java src/Sequence.java tests/*.java
java -cp "$T/test" dev.lena.swipefix.Checks
java -cp "$T/test" dev.lena.swipefix.Compare
java -cp "$T/test" dev.lena.swipefix.SequenceTest
java -cp "$T/test" dev.lena.swipefix.DuoChecks
if [[ "${1:-}" == "--test" ]]; then exit 0; fi
B=${BUILD_TOOLS:-$ANDROID_HOME/build-tools/35.0.0}
A=${ANDROID_JAR:-$ANDROID_HOME/platforms/android-35/android.jar}
java -cp "$T/test" dev.lena.swipefix.PunctChecks
"${C[@]}" -bootclasspath "$A:$B/core-lambda-stubs.jar" -d "$T/classes" src/*.java
"$B/aapt2" compile --dir res -o "$T/resources.zip"
"$B/aapt2" link -A assets -I "$A" --manifest AndroidManifest.xml -o "$T/base.apk" "$T/resources.zip"
"$B/d8" --lib "$A" --min-api 33 --output "$T" "$T"/classes/dev/lena/swipefix/*.class
(cd "$T"; zip -q base.apk classes.dex)
"$B/zipalign" -f 4 "$T/base.apk" "$T/aligned.apk"
K=${KEYSTORE:-$HOME/.android/swipefix-test.p12}
mkdir -p "$(dirname "$K")"
if [[ ! -f "$K" ]]; then
 keytool -genkeypair -keystore "$K" -storepass android -alias test -keyalg RSA -keysize 3072 -validity 3650 -dname CN=SwipeFixTest
fi
"$B/apksigner" sign --ks "$K" --ks-pass pass:android --v4-signing-enabled false --out SwipeFix-0.9.apk "$T/aligned.apk"
"$B/apksigner" verify --verbose SwipeFix-0.9.apk
