#!/usr/bin/env bash
set -euo pipefail
: "${ANDROID_HOME:?SDK requis}" "${BANC_REPORT:?Dossier de rapport requis}" "${1:?Dossier des APK requis}"
mkdir -p "$BANC_REPORT"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
export ANDROID_AVD_HOME="$RUNNER_TEMP/banc-avd"
mkdir -p "$ANDROID_AVD_HOME"
pkg=io.github.initdv.lectura.bancvoix
remote="/sdcard/Android/media/$pkg"
image='system-images;android-31;google_apis;x86_64'
sdkmanager 'platform-tools' 'emulator' "$image"
printf 'no\n' | avdmanager create avd -f -n banc_voix -k "$image" -d pixel_4
"$ANDROID_HOME/emulator/emulator" -avd banc_voix -memory 6144 -partition-size 4096 -no-window -no-snapshot -noaudio \
  -gpu swiftshader_indirect -no-boot-anim -camera-back none > "$BANC_REPORT/emulator.txt" 2>&1 &
trap 'adb logcat -d -s AndroidRuntime:E > "$BANC_REPORT/android-errors.txt" || true; adb emu kill >/dev/null 2>&1 || true' EXIT
adb wait-for-device
boot=0
for ((i=0;i<120;i++)); do
  if [[ $(adb shell getprop sys.boot_completed | tr -d '\r') == 1 ]]; then boot=1; break; fi
  sleep 1
done
((boot))
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb install "$1/Lectura-Banc-Voix.apk"
adb install "$1/BancTests.apk"
adb shell mkdir -p "$remote"
adb push "$1/Estelle-banc-int8.zip" "$remote/Estelle-banc-int8.zip"
check(){
  local name=$1
  shift
  adb shell am force-stop "$pkg"
  if ! timeout 290 adb shell am instrument -w -r "$@" "$pkg.tests/io.github.initdv.lectura.BenchDevice" | tee "$BANC_REPORT/$name.txt" \
    || ! grep -q '^BANC_OK ' "$BANC_REPORT/$name.txt"; then
    local detail; detail=$(tail -c 1500 "$BANC_REPORT/$name.txt")
    echo "::error title=Android 12 · $name::${detail//$'\n'/%0A}"
    return 1
  fi
}
check installation -e mode install
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
check interface -e mode ui
for profil in REFERENCE PREPACK THREADS TUNED INT8 PARALLEL PROGRESSIVE PIPER KOKORO; do
  extra=(); if [[ $profil == PIPER ]]; then extra=(-e mp4 true); fi
  check "$profil" -e profil "$profil" "${extra[@]}"
  adb pull "$remote/$profil" "$BANC_REPORT/$profil" >/dev/null
  python3 - "$BANC_REPORT/$profil/mesure.json" <<'PY'
import json,sys
from pathlib import Path
r=json.loads(Path(sys.argv[1]).read_bytes())
print(f"::notice title=Émulateur {r['profil']}::WAV {r['wav_pret_ms']} ms ; 1er son {r['premier_son_ms']} ms ; audio {r['audio_ms']} ms ; {r['coupures']} attentes ({r['attente_ms']} ms)")
PY
done
python3 - "$BANC_REPORT" <<'PY'
from pathlib import Path
import json,sys
p=Path(sys.argv[1])
r=json.loads((p/'REFERENCE/mesure.json').read_bytes())
other=json.loads((p/'PROGRESSIVE/mesure.json').read_bytes())
assert r['corpus_sha256']==other['corpus_sha256'] and r['wav_sha256']==other['wav_sha256']
print('PROGRESSIVE: même WAV complet que la référence, à graine identique')
parallel=json.loads((p/'PARALLEL/mesure.json').read_bytes())
assert parallel['phrases']==r['phrases'] and parallel['corpus_sha256']==r['corpus_sha256']
print('PARALLEL: même corpus, repères contrôlés ; le nombre de fils peut changer le PCM')
PY
