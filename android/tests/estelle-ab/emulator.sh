#!/usr/bin/env bash
# Each invocation acts on the one AVD started by this CI job; never approximate a pairing across runners.
set -euo pipefail
: "${ANDROID_HOME:?SDK requis}" "${RUNNER_TEMP:?}" "${1:?boot, smoke, tour-1, tour-2 ou stop requis}"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
export ANDROID_AVD_HOME="$RUNNER_TEMP/estelle-avd"
base="$RUNNER_TEMP/estelle-ab"
package=io.github.initdv.lectura.bancvoix
remote="/sdcard/Android/media/$package"
serial=emulator-5554
export ANDROID_SERIAL="$serial"
component="$package.estelleab/io.github.initdv.lectura.EstelleAB"
image='system-images;android-31;google_apis;x86_64'
mkdir -p "$base"
vmid(){ adb shell cat /proc/sys/kernel/random/boot_id | tr -d '\r'; }
check_vm(){ test "$(cat "$base/boot-id")" = "$(vmid)"; }
check(){
  local output=$1 deadline=$2; shift 2
  adb shell am force-stop "$package" # Not between the cold and resident calls of a pair.
  if ! timeout "$deadline" adb shell am instrument -w -r "$@" "$component" | tee "$output" \
      || ! grep -q '^ESTELLE_AB_OK' "$output"; then
    local detail; detail=$(tail -c 1800 "$output")
    echo "::error title=Recette Estelle Android::${detail//$'\n'/%0A}"
    return 1
  fi
}
case $1 in
  boot)
    : "${2:?Dossier des APK requis}" "${3:?Dossier des poids Rust requis}"
    apk=$(realpath "$2"); rust=$(realpath "$3")
    mkdir -p "$ANDROID_AVD_HOME"
    sdkmanager 'platform-tools' 'emulator' "$image" > "$base/sdk.txt" 2>&1
    printf 'no\n' | avdmanager create avd -f -n estelle_ab -k "$image" -d pixel_4
    emu="$ANDROID_HOME/emulator/emulator"
    "$emu" -accel-check | tee "$base/kvm.txt"
    # The default Android x86 CPU model can mask AVX2 even with KVM. Expose the same host CPU to all four profiles.
    "$emu" -avd estelle_ab -port 5554 -accel on -cores 4 -memory 6144 -partition-size 4096 -no-window -no-snapshot -noaudio \
      -gpu swiftshader_indirect -no-boot-anim -camera-back none -qemu -cpu host < /dev/null > "$base/emulateur.txt" 2>&1 &
    timeout 140 adb wait-for-device
    boot=0
    for ((i=0;i<150;i++)); do
      if [[ $(adb shell getprop sys.boot_completed | tr -d '\r') == 1 ]]; then boot=1; break; fi
      sleep 1
    done
    ((boot))
    vmid > "$base/boot-id"; test -s "$base/boot-id"
    adb shell cat /proc/cpuinfo > "$base/cpu-invite.txt"
    # v3: fail with a platform diagnostic instead of running unsupported instructions.
    cpu_flags=$(awk -F: '$1 ~ /^flags[[:space:]]*$/ {print $2; exit}' "$base/cpu-invite.txt")
    for flag in avx avx2 bmi1 bmi2 cx16 f16c fma movbe popcnt sse4_1 sse4_2 xsave; do
      if ! grep -qw "$flag" <<< "$cpu_flags"; then echo "::error title=CPU de la VM::Instruction x86-64-v3 absente : $flag"; exit 1; fi
    done
    if ! grep -Eqw 'abm|lzcnt' <<< "$cpu_flags"; then echo "::error title=CPU de la VM::Instruction LZCNT absente"; exit 1; fi
    adb shell input keyevent KEYCODE_WAKEUP
    adb shell wm dismiss-keyguard
    adb shell svc power stayon true
    adb install "$apk/Banc.apk"
    adb install "$apk/EstelleAB.apk"
    adb shell mkdir -p "$remote/poids-rust"
    adb push "$apk/Estelle-banc-int8.zip" "$remote/Estelle-banc-int8.zip"
    for f in model.safetensors tokenizer.json estelle.safetensors manifest.json; do adb push "$rust/$f" "$remote/poids-rust/$f"; done
    cp "$rust/manifest.json" "$base/poids-rust.json"
    cp "$apk/build.txt" "$base/rust-build.txt"
    cp "$apk/sha256.txt" "$base/rust-jni.sha256"
    sha256sum "$apk/"{Banc.apk,EstelleAB.apk,Estelle-banc-int8.zip} | sed 's|  .*/|  |' > "$base/apk.sha256"
    check "$base/installation.txt" 420 -e mode install
    adb shell cmd connectivity airplane-mode enable
    adb shell svc wifi disable
    adb shell svc data disable
    {
      lscpu
      printf '\nAndroid invité : 4 vCPU / 6144 Mio / boot %s\n' "$(vmid)"
      uname -a
      adb shell getprop ro.build.fingerprint
      adb shell getprop ro.product.cpu.abi
      printf 'Mode avion : %s\n' "$(adb shell settings get global airplane_mode_on | tr -d '\r')"
      adb shell cat /proc/meminfo | head -4
    } > "$base/plateforme.txt"
    ;;
  smoke)
    check_vm
    out="$base/tour-0"; mkdir -p "$out"
    status=0
    check "$out/essai.txt" 200 -e mode smoke -e profil RUST -e tour 0 || status=$?
    if adb shell test -f "$remote/tour-0/RUST/froid/mesure.json"; then adb pull "$remote/tour-0/RUST/froid" "$out/froid"; fi
    exit "$status"
    ;;
  tour-1|tour-2)
    check_vm
    tour=${1#tour-}
    out="$base/$1"; mkdir -p "$out"
    cp "$base/"{boot-id,cpu-invite.txt,kvm.txt,plateforme.txt,poids-rust.json,rust-build.txt,rust-jni.sha256,apk.sha256} "$out/"
    if [[ $tour == 1 ]]; then order=(REFERENCE PREPACK INT8 RUST); else order=(RUST INT8 PREPACK REFERENCE); fi
    printf '%s\n' "${order[@]}" > "$out/ordre.txt"
    result=0
    for profile in "${order[@]}"; do
      check_vm
      status=0
      check "$out/$profile.txt" 1650 -e profil "$profile" -e tour "$tour" || status=$?
      if adb shell test -d "$remote/$1/$profile"; then adb pull "$remote/$1/$profile" "$out/$profile"; fi
      if [[ -f $out/$profile/froid/mesure.json ]]; then
        # One compact annotation per pair; all fields/files remain in the artifact.
        python3 - "$out" "$profile" <<'PY'
from pathlib import Path
import json, sys
p=Path(sys.argv[1]); profile=sys.argv[2]
rows=[]
for phase in ('froid','chaud'):
    f=p/profile/phase/'mesure.json'
    if f.is_file(): rows.append(json.loads(f.read_bytes()))
print(f'::notice title=Tour {p.name[-1]} {profile}::'+json.dumps(rows,ensure_ascii=False,separators=(',',':')))
PY
      fi
      if ((status)); then result=$status; fi  # Preserve the other profiles even if a single engine fails.
    done
    exit "$result"
    ;;
  stop)
    adb logcat -d -s AndroidRuntime:E libc:E > "$base/android-errors.txt" 2>&1 || true
    adb emu kill >/dev/null 2>&1 || true
    ;;
  *) echo "Mode inconnu : $1" >&2; exit 2 ;;
esac
