#!/usr/bin/env bash
set -euo pipefail
: "${ANDROID_HOME:?SDK requis}" "${RUNNER_TEMP:?}" "${RECETTE_OUT:?}" "${RECETTE_PROFIL:?}" "${1:?Dossier des APK requis}"
mkdir -p "$RECETTE_OUT"
profile=$RECETTE_PROFIL
cores=${RECETTE_CORES:-4}
export PATH="$ANDROID_HOME/platform-tools:$PATH"
export ANDROID_AVD_HOME="$RUNNER_TEMP/recette-avd"
mkdir -p "$ANDROID_AVD_HOME"
pkg=io.github.initdv.lectura.bancvoix
remote="/sdcard/Android/media/$pkg"
image='system-images;android-31;google_apis;x86_64'
if [[ $profile == PHONON ]]; then
  # Only the canonical source, anonymous. Never upload the model or look for mirrors.
  revision=87f56c5c66cf5c8bdd963b6f409a55a64760930f
  base="https://huggingface.co/gradium/phonon-40m-fr/resolve/$revision"
  model="$RUNNER_TEMP/phonon-prive"; mkdir -p "$model"
  code=$(curl -sSL --retry 1 --connect-timeout 12 --max-time 40 -w '%{http_code}' "$base/config.json" -o "$model/config.json")
  if [[ $code == 401 || $code == 403 ]]; then
    printf 'Phonon 40M français : accès anonyme refusé par la source officielle (HTTP %s). Pas de WAV ni de score.\n' "$code" | tee "$RECETTE_OUT/phonon.txt"
    echo "::notice title=Phonon français non testé::Accès anonyme refusé à l'instantané officiel (HTTP $code) ; aucun poids récupéré ni moteur de substitution."
    exit 0
  fi
  [[ $code == 200 ]] || { echo "Source Phonon indisponible (HTTP $code)"; exit 1; }
  for name in tokenizer.json model.q8.gguf default-voice.safetensors; do
    curl -fsSL --retry 1 --max-time 150 "$base/$name" -o "$model/$name"
  done
  python3 android/voice-bench/pack.py phonon "$model" "$RUNNER_TEMP/Phonon-local.zip"
fi
{
  lscpu
  printf '\nVCPU invité : %s\nRAM invitée : 6144 Mio\n' "$cores"
  uname -a
} > "$RECETTE_OUT/plateforme.txt"
sdkmanager 'platform-tools' 'emulator' "$image" > "$RECETTE_OUT/sdk.txt" 2>&1
printf 'no\n' | avdmanager create avd -f -n voix_recette -k "$image" -d pixel_4
"$ANDROID_HOME/emulator/emulator" -avd voix_recette -cores "$cores" -memory 6144 -partition-size 4096 -no-window -no-snapshot -noaudio \
  -gpu swiftshader_indirect -no-boot-anim -camera-back none > "$RECETTE_OUT/emulateur.txt" 2>&1 &
cleanup(){
  local rc=$?
  trap - EXIT
  adb logcat -d -s AndroidRuntime:E > "$RECETTE_OUT/android-errors.txt" 2>/dev/null || true
  adb emu kill >/dev/null 2>&1 || true
  if ((rc)); then echo "::error title=Recette $profile::Code $rc ; consulter les preuves de ce profil."; fi
  exit "$rc"
}
trap cleanup EXIT
timeout 110 adb wait-for-device
boot=0
for ((i=0;i<150;i++)); do
  if [[ $(adb shell getprop sys.boot_completed | tr -d '\r') == 1 ]]; then boot=1; break; fi
  sleep 1
done
((boot))
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell svc power stayon true
adb install "$1/Banc.apk"
adb install "$1/Recette.apk"
adb shell mkdir -p "$remote"
if [[ $profile == INT8 ]]; then adb push "$1/Estelle-banc-int8.zip" "$remote/Estelle-banc-int8.zip"; fi
if [[ $profile == PHONON ]]; then adb push "$RUNNER_TEMP/Phonon-local.zip" "$remote/Phonon-local.zip"; fi
check(){
  local label=$1 deadline=$2; shift 2
  adb shell am force-stop "$pkg" # Only before entering the paired cold/warm instrumentation, not between runs.
  if ! timeout "$deadline" adb shell am instrument -w -r -e profil "$profile" "$@" \
      "$pkg.recette/io.github.initdv.lectura.VoiceRecette" | tee "$RECETTE_OUT/$label.txt" \
      || ! grep -q '^RECETTE_OK' "$RECETTE_OUT/$label.txt"; then
    local detail; detail=$(tail -c 1250 "$RECETTE_OUT/$label.txt")
    echo "::error title=Android 12 $profile $label::${detail//$'\n'/%0A}"
    return 1
  fi
}
check installation 300 -e mode install
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
{
  adb shell getprop ro.build.fingerprint
  adb shell getprop ro.product.cpu.abi
  printf 'Mode avion : %s\n' "$(adb shell settings get global airplane_mode_on | tr -d '\r')"
  adb shell cat /proc/meminfo | head -4
} >> "$RECETTE_OUT/plateforme.txt"
status=0
check mesures 1800 || status=$?
for phase in froid chaud; do
  if adb shell test -f "$remote/$phase/mesure.json"; then adb pull "$remote/$phase" "$RECETTE_OUT/$phase"; fi
done
python3 - "$RECETTE_OUT" "$cores" <<'PY'
from pathlib import Path
import json, sys
p = Path(sys.argv[1]); cores=int(sys.argv[2]); rows=[]
cpu=next((s.split(':',1)[1].strip() for s in (p/'plateforme.txt').read_text().splitlines() if s.startswith('Model name:')), 'inconnu')
for phase in ('froid','chaud'):
    file=p/phase/'mesure.json'
    if not file.exists(): continue
    r=json.loads(file.read_bytes()); r.update(phase=phase, vcpu=cores, cpu_hote=cpu)
    rows.append(r)
    proof = {k:r[k] for k in ('profil','phase','vcpu','cpu_hote','chargement_ms','generation_ms','premier_son_ms','wav_pret_ms','audio_ms','rss_base_kio','rss_pic_kio','coupures','attente_ms','underruns_audio_track','fichiers_modele_octets','corpus_sha256','wav_sha256','atlas_fenetres','modele_id','threads_par_graphe','temps_retour_ms','verifications_levres','pid','thermique_debut','thermique_fin')}
    print(f'::notice title=Mesure 100 {r["profil"]} {phase} {cores}c::{json.dumps(proof, separators=(",",":"), ensure_ascii=False)}')
if (p/'chaud'/'annulation.json').is_file():
    print('::notice title=Annulation et relance::' + (p/'chaud'/'annulation.json').read_text().replace('\n', ' '))
if (p/'chaud'/'export-video.txt').is_file():
    print('::notice title=MP4 témoin::' + (p/'chaud'/'export-video.txt').read_text().strip())
(p/'mesures.json').write_text(json.dumps(rows, ensure_ascii=False, indent=2)+'\n')
PY
exit "$status"
