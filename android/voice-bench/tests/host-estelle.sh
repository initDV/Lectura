#!/usr/bin/env bash
set -euo pipefail
: "${ANDROID_HOME:?SDK requis}" "${1:?Pack Estelle requis}" "${2:?Graphe INT8 requis}" "${3:?Dossier de rapport requis}"
lab=android/voice-bench
jar="$ANDROID_HOME/platforms/android-37.0/android.jar"
if [[ ! -f $jar ]]; then jar="$ANDROID_HOME/platforms/android-37/android.jar"; fi
w=$(mktemp -d)
trap 'rm -rf -- "$w"' EXIT
lame_rev=582bbba6a12f981b984d8fb9e1874499fed85675
curl -fsSL --retry 2 "https://codeload.github.com/zhuker/lamejs/tar.gz/$lame_rev" -o "$w/lame.tar.gz"
tar -xzf "$w/lame.tar.gz" -C "$w" --wildcards '*/src/main/java/mp3/*' '*/src/main/java/mpg/*'
lame="$w/lamejs-$lame_rev/src/main/java"
repo=https://repo.maven.apache.org/maven2
curl -fsSL --retry 2 "$repo/org/json/json/20250517/json-20250517.jar" -o "$w/json.jar"
curl -fsSL --retry 2 "$repo/com/microsoft/onnxruntime/onnxruntime/1.24.3/onnxruntime-1.24.3.jar" -o "$w/ort.jar"
find android/src "$lab/src" "$lame/mp3" "$lame/mpg" -name '*.java' ! -name Main.java ! -name LameTest.java ! -name Parse.java \
  ! -name GetAudio.java ! -name BRHist.java | sort > "$w/src"
javac --release 11 -encoding UTF-8 -cp "$w/json.jar:$jar" -d "$w/classes" @"$w/src" "$lab/tests/BenchHost.java" "$lab/tests/BenchHostEstelle.java"
cp="$w/classes:$w/json.jar:$jar:$w/ort.jar"
java -cp "$cp" io.github.initdv.lectura.BenchHost | tee "$3/controle-hote.txt"
for p in REFERENCE PREPACK THREADS TUNED INT8 PARALLEL; do
  graph=-; if [[ $p == INT8 ]]; then graph=$2; fi
  /usr/bin/time -f '%M KiB RSS max; %e s temps processus' -o "$3/$p.rss" timeout 230 \
    java -Xmx256m -cp "$cp" io.github.initdv.lectura.BenchHostEstelle "$1" "$graph" "$p" "$3"
done
