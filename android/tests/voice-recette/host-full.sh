#!/usr/bin/env bash
# The SDK, Java dependencies and voice weights are prepared first; all measurements take place in an isolated netns.
set -euo pipefail
: "${ANDROID_HOME:?SDK requis}" "${RUNNER_TEMP:?}" "${1:?Dossier ZIP INT8}" "${2:?Dossier résultats}" "${3:?Profil de runner}"
root=$PWD; work="$RUNNER_TEMP/voix-hote"; mkdir -p "$work" "$2"
out=$(realpath "$2"); int8=$(realpath "$1")/Estelle-banc-int8.zip
jar="$ANDROID_HOME/platforms/android-37.0/android.jar"
if [[ ! -f $jar ]]; then jar="$ANDROID_HOME/platforms/android-37/android.jar"; fi
lame_rev=582bbba6a12f981b984d8fb9e1874499fed85675
curl -fsSL --retry 2 "https://codeload.github.com/zhuker/lamejs/tar.gz/$lame_rev" -o "$work/lame.tar.gz"
tar -xzf "$work/lame.tar.gz" -C "$work" --wildcards '*/src/main/java/mp3/*' '*/src/main/java/mpg/*'
lame="$work/lamejs-$lame_rev/src/main/java"
fetch(){ curl -fsSL --retry 2 --connect-timeout 20 --max-time 200 "$1" -o "$2"; }
maven=https://repo.maven.apache.org/maven2
fetch "$maven/org/json/json/20250517/json-20250517.jar" "$work/json.jar"
fetch "$maven/com/microsoft/onnxruntime/onnxruntime/1.24.3/onnxruntime-1.24.3.jar" "$work/ort.jar"
fetch 'https://github.com/ByBrawe/Okuvia-models/releases/download/pocket-multilingual-preset-20261026/fr-pocket-tts-202610-preset.zip' "$work/estelle.zip"
(cd "$work" && echo '6068d9e5fa2b91c92bda8a3d874c34a3f99799cd5bef45634644b4e37febf718  estelle.zip' | sha256sum -c)
(cd "$(dirname "$int8")" && echo 'e35361b3b76045650ba9e9fb235fede05668394febec6a713a44dd3f0ceada17  Estelle-banc-int8.zip' | sha256sum -c)
unzip -q "$work/estelle.zip" -d "$work/estelle"
pack=$(dirname "$(dirname "$(find "$work/estelle" -name 'estelle.preset' -print -quit)")")
test -s "$pack/models/flow_lm_main.onnx"
# Use the same known layout as the Android and earlier host checks.
graph="$work/main-int8.onnx"
unzip -p "$int8" flow_lm_main.onnx > "$graph"
find android/src android/voice-bench/src "$lame/mp3" "$lame/mpg" -name '*.java' ! -name Main.java ! -name LameTest.java ! -name Parse.java \
  ! -name GetAudio.java ! -name BRHist.java | sort > "$work/src"
javac --release 11 -encoding UTF-8 -cp "$work/json.jar:$jar" -d "$work/classes" @"$work/src" \
  android/voice-bench/tests/BenchHostEstelle.java android/tests/voice-recette/BenchHostRecette.java
cp="$work/classes:$work/json.jar:$jar:$work/ort.jar"
java=$(command -v java)
if [[ $3 == x86_64 ]]; then
  mkdir -p "$work/rust"
  release=https://github.com/kyutai-labs/pocket-tts/releases/download/v4.0.1
  distribution=pocket-tts-3.3.0-x86_64-unknown-linux-gnu.tar.gz
  fetch "$release/$distribution" "$work/rust/$distribution"
  fetch "$release/SHA256SUMS" "$work/rust/SHA256SUMS"
  (cd "$work/rust" && grep -F "$distribution" SHA256SUMS | sha256sum -c && tar -xzf "$distribution")
  binary=$(find "$work/rust" -type f -name pocket-tts -print -quit); test -x "$binary"
  "$binary" --version > "$out/pocket-tts-version.txt"
  source=https://huggingface.co/kyutai/pocket-tts-without-voice-cloning/resolve
  fetch "$source/1e08e6a23401048648a9fdcfde2f89348215c2a7/languages/french/model.safetensors" "$work/rust/model.safetensors"
  fetch "$source/8843db76457a91db32077edf8dfcd1c0e3e755fd/languages/french/tokenizer.json" "$work/rust/tokenizer.json"
  fetch "$source/a3055dcb533cf2ec90458008a01e7cef550bae2a/languages/french/embeddings/estelle.safetensors" "$work/rust/estelle.safetensors"
  fetch 'https://raw.githubusercontent.com/kyutai-labs/pocket-tts/v4.0.1/pocket_tts/config/french.yaml' "$work/french-orig.yaml"
  sed -e "/^weights_path_without_voice_cloning:/d" -e "s|^weights_path:.*|weights_path: '$work/rust/model.safetensors'|" \
    -e "s|tokenizer_path:.*|tokenizer_path: '$work/rust/tokenizer.json'|" "$work/french-orig.yaml" > "$work/rust/french-local.yaml"
  (cd "$work/rust" && sha256sum model.safetensors tokenizer.json estelle.safetensors) > "$out/rust-poids.sha256"
fi
lscpu > "$out/hote.txt"
run(){
  local profile=$1; shift
  mkdir -p "$out/$profile"
  sudo env PR_OUT="$out/$profile" unshare --net bash -euc '
    ip link set lo up
    ip -brief address | tee "$PR_OUT/reseau.txt"
    test "$(ip -o link | wc -l)" = 1
    test -z "$(ip route)"
    exec runuser -u "$SUDO_USER" -- env RAYON_NUM_THREADS=4 POCKET_TTS_SEED=84973151 LC_ALL=C.UTF-8 timeout 850 "$@"
  ' bash /usr/bin/time -f '%M KiB RSS max; %e secondes (processus)' -o "$out/$profile/time.txt" \
    "$java" -Xmx320m -cp "$cp" io.github.initdv.lectura.BenchHostRecette "$profile" "$out/$profile" "$@" \
    2>&1 | tee "$out/$profile/run.txt"
}
cd "$root"
"$java" -cp "$cp" io.github.initdv.lectura.BenchHostRecette plan "$out/plan-parle.json"
status=0
if [[ $3 == x86_64 ]]; then
  run RUST "$binary" "$work/rust/french-local.yaml" "$work/rust/estelle.safetensors" || status=1
  run REFERENCE "$pack" - || status=1
  run INT8 "$pack" "$graph" || status=1
else
  for p in REFERENCE PREPACK THREADS TUNED INT8 PARALLEL; do
    g=-; if [[ $p == INT8 ]]; then g=$graph; fi
    run "$p" "$pack" "$g" || status=1
  done
fi
exit "$status"
