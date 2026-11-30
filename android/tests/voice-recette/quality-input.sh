#!/usr/bin/env bash
set -euo pipefail
: "${RUNNER_TEMP:?}" "${ANDROID_HOME:?}" "${1:?Fichier JSON à générer}"
w="$RUNNER_TEMP/plan-parle"; mkdir -p "$w"
platform="$ANDROID_HOME/platforms/android-37.0/android.jar"
if [[ ! -f $platform ]]; then platform="$ANDROID_HOME/platforms/android-37/android.jar"; fi
lame_rev=582bbba6a12f981b984d8fb9e1874499fed85675
curl -fsSL --retry 2 "https://codeload.github.com/zhuker/lamejs/tar.gz/$lame_rev" -o "$w/lame.tar.gz"
tar -xzf "$w/lame.tar.gz" -C "$w" --wildcards '*/src/main/java/mp3/*' '*/src/main/java/mpg/*'
lame="$w/lamejs-$lame_rev/src/main/java"
curl -fsSL --retry 2 'https://repo.maven.apache.org/maven2/org/json/json/20250517/json-20250517.jar' -o "$w/json.jar"
find android/src android/voice-bench/src "$lame/mp3" "$lame/mpg" -name '*.java' ! -name Main.java ! -name LameTest.java ! -name Parse.java \
  ! -name GetAudio.java ! -name BRHist.java | sort > "$w/src"
javac --release 11 -encoding UTF-8 -cp "$w/json.jar:$platform" -d "$w/classes" @"$w/src" \
  android/voice-bench/tests/BenchHostEstelle.java android/tests/voice-recette/BenchHostRecette.java
java -cp "$w/classes:$w/json.jar:$platform" io.github.initdv.lectura.BenchHostRecette plan "$1"
