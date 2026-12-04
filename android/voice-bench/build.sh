#!/usr/bin/env bash
# Separate application, certificate and data; does not use Lectura's signing secrets.
set -euo pipefail
cd "$(dirname "$0")/../.."
lab=android/voice-bench
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
: "${sdk:?Android SDK requis}"
bt=${ANDROID_BUILD_TOOLS:-$sdk/build-tools/37.0.0}
platform=${ANDROID_JAR:-$sdk/platforms/android-37.0/android.jar}
if [[ ! -f $platform && ! -v ANDROID_JAR ]]; then platform=$sdk/platforms/android-37/android.jar; fi
out=${1:---check}
w=$(mktemp -d)
trap 'rm -rf -- "$w"' EXIT
mkdir -p "$w"/{assets/atlas,classes,dex,lib,licenses}
node android/assets.mjs "$w/reference" "$w/res"
for name in g2p.json prononciation.json hd-voices.json version.json; do cp "$w/reference/$name" "$w/assets/"; done
cp "$w/reference/atlas/index.json" "$w/reference/atlas/"calage-*.json "$w/assets/atlas/"
cp "$lab/assets/100-phrases.txt" "$w/assets/"
cp LICENSE THIRD_PARTY_LICENSES.md android/licenses/{LGPL-2.1.txt,SHERPA-APACHE-2.0.txt,COMPOSANTS.md} "$w/assets/"
cp src/vendor/lamejs/LICENSE "$w/assets/LAME-notice.txt"
if [[ -n ${LECTURA_HD_INDEX:-} ]]; then cp "$LECTURA_HD_INDEX" "$w/assets/hd-index.json"; fi
lame=${LECTURA_LAME_SRC:-}
if [[ -z $lame ]]; then
  rev=582bbba6a12f981b984d8fb9e1874499fed85675
  curl -fsSL --retry 2 "https://codeload.github.com/zhuker/lamejs/tar.gz/$rev" -o "$w/lame.tar.gz"
  tar -xzf "$w/lame.tar.gz" -C "$w" --wildcards '*/src/main/java/mp3/*' '*/src/main/java/mpg/*'
  lame="$w/lamejs-$rev/src/main/java"
fi
find android/src "$lab/src" "$lame/mp3" "$lame/mpg" -type f -name '*.java' ! -name 'Main.java' ! -name LameTest.java \
  ! -name Parse.java ! -name GetAudio.java ! -name BRHist.java | sort > "$w/sources"
"${JAVAC:-javac}" -encoding UTF-8 --release 11 -cp "$platform" -d "$w/classes" @"$w/sources"
"${JAR:-jar}" cf "$w/classes.jar" -C "$w/classes" .
inputs=("$w/classes.jar")
if [[ $out != --check ]]; then
  : "${LECTURA_ORT_AAR:?AAR ONNX Runtime requis}" "${LECTURA_VOICE_DEPS:?Dépendances voix requises}" "${BENCH_PHONON_LIBS:?Bibliothèques Phonon requises}"
  for name in ort sherpa; do
    aar=$LECTURA_ORT_AAR; if [[ $name == sherpa ]]; then aar="$LECTURA_VOICE_DEPS/sherpa.aar"; fi
    unzip -p "$aar" classes.jar > "$w/$name.jar"
    inputs+=("$w/$name.jar")
    unzip -qo "$aar" 'jni/*/*.so' -d "$w/$name"
  done
  inputs+=("$LECTURA_VOICE_DEPS/kotlin.jar" "$LECTURA_VOICE_DEPS/compress.jar" "$LECTURA_VOICE_DEPS/io.jar")
  for abi in arm64-v8a x86_64; do
    mkdir -p "$w/lib/$abi"
    cp "$w/ort/jni/$abi/"libonnxruntime*.so "$w/sherpa/jni/$abi/libsherpa-onnx-jni.so" \
      "$BENCH_PHONON_LIBS/$abi/libptts_ffi.so" "$BENCH_PHONON_LIBS/$abi/libbenchphonon.so" "$w/lib/$abi/"
  done
  cp "$BENCH_PHONON_LIBS/"LICENSE-* "$w/assets/"
  python3 - "$LECTURA_ORT_AAR" "$LECTURA_VOICE_DEPS" "$w/assets" <<'PY'
from pathlib import Path
from zipfile import ZipFile
import sys
ort, deps, out = map(Path, sys.argv[1:])
for path in (ort, *(deps / f'{x}.jar' for x in ('kotlin', 'compress', 'io'))):
    with ZipFile(path) as archive:
        for name in archive.namelist():
            base = Path(name).name
            if base.lower().startswith(('license', 'notice', 'thirdpartynotice', 'third-party-notice')):
                (out / (path.stem + '-' + base)).write_bytes(archive.read(name))
PY
fi
"$bt/d8" --release --min-api 31 --lib "$platform" --output "$w/dex" "${inputs[@]}"
"$bt/aapt2" link -I "$platform" --manifest "$lab/AndroidManifest.xml" -A "$w/assets" -o "$w/base.apk"
if [[ $out == --check ]]; then
  echo 'Banc voix : Java, DEX et manifeste compilés ; sans bibliothèques natives ni APK livré.'
  exit 0
fi
# Ephemeral lab certificate: same for app and its CI-only instrumentation, never the distribution key.
"${KEYTOOL:-keytool}" -genkeypair -storetype PKCS12 -keystore "$w/lab.p12" -storepass lecturabanc -keypass lecturabanc \
  -alias voice-bench -keyalg RSA -keysize 2048 -validity 3650 -dname 'CN=Lectura Banc Voix (expérimental)' >/dev/null
package_apk(){
  local base=$1 dex=$2 output=$3 libs=${4:-}
  python3 - "$base" "$dex" "$libs" <<'PY'
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
import sys
base, dex, libs = sys.argv[1:]
with ZipFile(base, 'a', ZIP_DEFLATED) as z:
    for f in sorted(Path(dex).glob('classes*.dex')):
        z.write(f, f.name)
    if libs:
        for f in sorted(Path(libs).glob('*/*.so')):
            z.write(f, 'lib/' + f.relative_to(libs).as_posix())
PY
  "$bt/zipalign" -f 4 "$base" "$w/aligned.apk"
  mkdir -p "$(dirname "$output")"
  "$bt/apksigner" sign --ks "$w/lab.p12" --ks-key-alias voice-bench --ks-pass pass:lecturabanc --v4-signing-enabled false --out "$output" "$w/aligned.apk"
  "$bt/apksigner" verify --verbose --print-certs "$output"
}
package_apk "$w/base.apk" "$w/dex" "$out" "$w/lib"
if [[ -n ${BENCH_TEST_APK:-} ]]; then
  mkdir -p "$w/test" "$w/testdex"
  "${JAVAC:-javac}" -encoding UTF-8 --release 11 -cp "$platform:$w/classes.jar" -d "$w/test" "$lab/tests/BenchDevice.java"
  "${JAR:-jar}" cf "$w/test.jar" -C "$w/test" .
  "$bt/d8" --release --min-api 31 --lib "$platform" --classpath "$w/classes.jar" --output "$w/testdex" "$w/test.jar"
  "$bt/aapt2" link -I "$platform" --manifest "$lab/tests/AndroidManifest.xml" -o "$w/test.apk"
  package_apk "$w/test.apk" "$w/testdex" "$BENCH_TEST_APK"
fi
"$bt/aapt2" dump badging "$out" | sed -n '1p;/^native-code:/p'
