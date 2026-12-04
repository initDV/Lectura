#!/usr/bin/env bash
set -euo pipefail
: "${ANDROID_HOME:?SDK requis}" "${RUNNER_TEMP:?}" "${1:?boot, complet, progressif, epreuves ou stop requis}"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
export ANDROID_AVD_HOME="$RUNNER_TEMP/progressif-avd" ANDROID_SERIAL=emulator-5554
out="$RUNNER_TEMP/progressif"
pkg=io.github.initdv.lectura.bancvoix
remote="/sdcard/Android/media/$pkg/estelle-progressif"
test="$pkg.estelleprogressif/io.github.initdv.lectura.EstelleProgressive"
mkdir -p "$out"
boot_id(){ adb shell cat /proc/sys/kernel/random/boot_id | tr -d '\r'; }
check(){
    local mode=$1 seconds=$2 log="$out/$1.txt"
    adb shell am force-stop "$pkg"
    if ! timeout "$seconds" adb shell am instrument -w -r -e mode "$mode" "$test" | tee "$log" \
        || ! grep -q '^INT8_PROGRESSIF_OK' "$log"; then
        local msg; msg=$(tail -c 1650 "$log"); echo "::error title=Estelle progressif $mode::${msg//$'\n'/%0A}"
        return 1
    fi
}
case "$1" in
  boot)
    : "${2:?Dossier APK vérifiés}"
    image='system-images;android-31;google_apis;x86_64'
    sdkmanager 'platform-tools' 'emulator' "$image" > "$out/sdk.txt" 2>&1
    mkdir -p "$ANDROID_AVD_HOME"
    printf 'no\n' | avdmanager create avd -f -n estelle_progressif -k "$image" -d pixel_4
    emu="$ANDROID_HOME/emulator/emulator"
    "$emu" -accel-check | tee "$out/kvm.txt"
    "$emu" -avd estelle_progressif -port 5554 -accel on -cores 4 -memory 6144 -partition-size 4096 \
      -no-window -no-snapshot -noaudio -gpu swiftshader_indirect -no-boot-anim -camera-back none -qemu -cpu host \
      < /dev/null > "$out/emulateur.txt" 2>&1 &
    timeout 140 adb wait-for-device
    ready=0
    for ((i=0;i<150;i++)); do
        if [[ $(adb shell getprop sys.boot_completed | tr -d '\r') == 1 ]]; then ready=1; break; fi
        sleep 1
    done
    ((ready))
    boot_id > "$out/boot-id"; test -s "$out/boot-id"
    adb shell cat /proc/cpuinfo > "$out/cpu-invite.txt"
    grep -qw avx2 "$out/cpu-invite.txt" || { echo '::error title=AVX2::Le CPU de référence de cette recette n’est pas exposé'; exit 1; }
    adb shell input keyevent KEYCODE_WAKEUP
    adb shell wm dismiss-keyguard
    adb shell svc power stayon true
    adb install "$2/Banc.apk"
    adb install "$2/EstelleProgressive.apk"
    adb shell mkdir -p "$remote"
    adb push "$2/Estelle-banc-int8.zip" "$remote/Estelle-banc-int8.zip"
    check install 420
    adb shell cmd connectivity airplane-mode enable
    adb shell svc wifi disable
    adb shell svc data disable
    {
        lscpu
        printf '\nAndroid invité : %s ; 4 vCPU / 6144 Mio ; boot %s\n' "$(adb shell getprop ro.build.fingerprint | tr -d '\r')" "$(boot_id)"
        printf 'Mode avion : %s\n' "$(adb shell settings get global airplane_mode_on | tr -d '\r')"
    } > "$out/plateforme.txt"
    ;;
  complet|progressif|epreuves)
    [[ $(boot_id) == "$(cat "$out/boot-id")" ]]
    rc=0; check "$1" 1700 || rc=$?
    if adb shell test -d "$remote/$1"; then adb pull "$remote/$1" "$out/$1"; fi
    exit "$rc"
    ;;
  stop)
    adb logcat -d -s AndroidRuntime:E libc:E > "$out/android-errors.txt" 2>&1 || true
    adb emu kill >/dev/null 2>&1 || true
    ;;
  *) exit 2 ;;
esac
