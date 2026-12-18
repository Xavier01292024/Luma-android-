#!/usr/bin/env bash
set -euo pipefail

root=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
cd "$root"
: "${LUMA_TOOLS:?Set LUMA_TOOLS to the directory containing aapt2, api34.jar, ecj.jar, r8.jar, and usr/share/java}"
: "${LUMA_RUNTIME:?Set LUMA_RUNTIME to the absolute path of Luma Runtime Payload ZIP}"
stage=${LUMA_BUILD_DIR:-"$root/.build"}
aapt="$LUMA_TOOLS/aapt2"
api="$LUMA_TOOLS/api34.jar"
ecj="$LUMA_TOOLS/ecj.jar"
r8="$LUMA_TOOLS/r8.jar"
jars="$LUMA_TOOLS/usr/share/java"
mkdir -p "$stage"/{compiled,helpers,apk-tools,manifest}
cp -R src/legacy-smali/. "$stage/helpers/"
cp -R build/manifest/. "$stage/manifest/"
(cd "$stage/manifest" && python3 nativeman.py)
cp "$stage/manifest/auto.axml" "$stage/auto.axml"

java -jar "$ecj" -1.8 -nowarn -cp "$api:$ecj:$r8:$jars/apksig.jar" -d "$stage/compiled" src/java/*.java
(cd "$stage/compiled" && zip -qr "$stage/helpers.jar" .)
java -cp "$r8" com.android.tools.r8.D8 --min-api 29 --lib "$api" --classpath "$ecj" --output "$stage/helper-dex.zip" "$stage/helpers.jar"
java -cp "$jars/*" org.jf.baksmali.Main d "$stage/helper-dex.zip" -o "$stage/helpers"
java -cp "$jars/*" org.jf.smali.Main a "$stage/helpers" -o "$stage/classes.dex"
"$aapt" compile --dir src/res -o "$stage/res.zip"
"$aapt" link -I "$api" --manifest src/resources-manifest.xml --stable-ids src/resource-ids.txt -o "$stage/resources.apk" "$stage/res.zip"
"$aapt" link -I "$api" --manifest src/generated-app-manifest.xml -o "$stage/generated.apk"
java -Xmx2g -cp "$r8" com.android.tools.r8.D8 --min-api 29 --lib "$api" --output "$stage/apk-tools" "$r8" "$jars/apksig.jar"
python3 build/package.py "$stage" "$LUMA_RUNTIME"
printf 'Unsigned APK at %s\n' "$stage/unsigned.apk"
