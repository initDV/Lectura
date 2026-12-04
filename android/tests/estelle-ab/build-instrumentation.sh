#!/usr/bin/env bash
# APK de référence inchangé bit à bit par entrée ZIP (hors signature) ; resigner uniquement sur la VM de test.
set -euo pipefail
: "${ANDROID_HOME:?SDK requis}" "${1:?Dossier APK requis}" "${2:?Dossier de sortie requis}" "${3:?Dossier JNI requis}"
dir=$(realpath "$1"); out=$(realpath -m "$2"); mkdir -p "$out"
this=android/tests/estelle-ab
native=$(realpath "$3")
(cd "$native" && sha256sum -c sha256.txt)
bt="$ANDROID_HOME/build-tools/37.0.0"
jar="$ANDROID_HOME/platforms/android-37.0/android.jar"
if [[ ! -f $jar ]]; then jar="$ANDROID_HOME/platforms/android-37/android.jar"; fi
w=$(mktemp -d)
trap 'rm -rf -- "$w"' EXIT
(cd "$dir" && echo 'b1c91172b44fbc964a0204c5c0a51ba280367e442778d5a3454935c54cfe1c7a  Lectura-Banc-Voix.apk' | sha256sum -c)
lame_rev=582bbba6a12f981b984d8fb9e1874499fed85675
curl -fsSL --retry 2 "https://codeload.github.com/zhuker/lamejs/tar.gz/$lame_rev" -o "$w/lame.tar.gz"
tar -xzf "$w/lame.tar.gz" -C "$w" --wildcards '*/src/main/java/mp3/*' '*/src/main/java/mpg/*'
lame="$w/lamejs-$lame_rev/src/main/java"
mkdir -p "$w"/{classes,test,dex}
git archive 2f84762 android/src android/voice-bench/src | tar -x -C "$w"
find "$w/android/src" "$w/android/voice-bench/src" "$lame/mp3" "$lame/mpg" -name '*.java' ! -name Main.java ! -name LameTest.java ! -name Parse.java \
  ! -name GetAudio.java ! -name BRHist.java | sort > "$w/ref"
javac --release 11 -encoding UTF-8 -cp "$jar" -d "$w/classes" @"$w/ref"
jar cf "$w/reference.jar" -C "$w/classes" .
javac --release 11 -encoding UTF-8 -cp "$jar:$w/reference.jar" -d "$w/test" "$this/EstelleAB.java" "$this/EstelleRust.java"
jar cf "$w/test.jar" -C "$w/test" .
"$bt/d8" --release --min-api 31 --lib "$jar" --classpath "$w/reference.jar" --output "$w/dex" "$w/test.jar"
"$bt/aapt2" link -I "$jar" --manifest "$this/AndroidManifest.xml" -o "$w/test.unsigned.apk"
python3 - "$w" "$native" <<'PY'
import sys
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED, ZIP_STORED
w = Path(sys.argv[1])
with ZipFile(w / 'test.unsigned.apk', 'a', ZIP_DEFLATED) as f:
    for dex in sorted((w / 'dex').glob('classes*.dex')):
        f.write(dex, dex.name)
    lib = Path(sys.argv[2]) / 'x86_64'
    for name in ('libestelle_rust_engine.so', 'libestelle_rust.so'):
        f.write(lib / name, 'lib/x86_64/'+name, compress_type=ZIP_STORED)
PY
"$bt/zipalign" -P 16 -f 4 "$w/test.unsigned.apk" "$w/aligned.apk"
keytool -genkeypair -storetype PKCS12 -keystore "$w/ci.p12" -storepass voixrecette -keypass voixrecette \
  -alias test-interne -keyalg RSA -keysize 2048 -validity 3650 -dname 'CN=Recette interne Lectura' >/dev/null
sign(){
  "$bt/apksigner" sign --ks "$w/ci.p12" --ks-key-alias test-interne --ks-pass pass:voixrecette --v4-signing-enabled false --out "$2" "$1"
  "$bt/apksigner" verify "$2"
}
sign "$dir/Lectura-Banc-Voix.apk" "$out/Banc.apk"
sign "$w/aligned.apk" "$out/EstelleAB.apk"
"$bt/zipalign" -c -P 16 4 "$out/EstelleAB.apk"
cp "$native/build.txt" "$native/LICENSE-Kyutai.txt" "$native/sha256.txt" "$out/"
python3 - "$dir/Lectura-Banc-Voix.apk" "$out/Banc.apk" <<'PY'
import sys, re, hashlib
from zipfile import ZipFile
pattern = re.compile(r'META-INF/(MANIFEST\.MF|[^/]+\.(?:SF|RSA|DSA|EC))$', re.I)
def entries(path):
    with ZipFile(path) as f:
        return {n:hashlib.sha256(f.read(n)).digest() for n in f.namelist() if not pattern.match(n)}
assert entries(sys.argv[1]) == entries(sys.argv[2]), 'Le contenu du banc doit rester identique après signature.'
print('Identité SHA-256 des entrées de l’APK vérifiée ; seul le certificat CI diffère.')
PY
