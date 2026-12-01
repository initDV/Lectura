#!/usr/bin/env bash
set -euo pipefail
: "${ANDROID_HOME:?SDK requis}" "${RUNNER_TEMP:?}" "${1:?Dossier avec les APK et les voix}"
export PATH="$ANDROID_HOME/platform-tools:$PATH" ANDROID_AVD_HOME="$RUNNER_TEMP/option-avd" ANDROID_SERIAL=emulator-5554
out="$RUNNER_TEMP/option-report"; d="$1"; mkdir -p "$out" "$ANDROID_AVD_HOME"
pkg=io.github.initdv.lectura
remote="/sdcard/Android/media/$pkg/lecture-option"
cleanup(){
    adb pull "/sdcard/Android/media/$pkg/verification" "$out/surfaces" > /dev/null 2>&1 || true
    adb logcat -d -s AndroidRuntime:E Lectura:E AudioTrack:W > "$out/erreurs-android.txt" 2>&1 || true
    adb emu kill > /dev/null 2>&1 || true
}
trap cleanup EXIT
image='system-images;android-31;google_apis;x86_64'
sdkmanager 'platform-tools' 'emulator' "$image" > "$out/sdk.txt" 2>&1
printf 'no\n' | avdmanager create avd -f -n estelle_option -k "$image" -d pixel_4
"$ANDROID_HOME/emulator/emulator" -avd estelle_option -port 5554 -accel on -cores 4 -memory 6144 -partition-size 4096 \
    -no-window -no-snapshot -noaudio -gpu swiftshader_indirect -no-boot-anim -camera-back none -qemu -cpu host \
    < /dev/null > "$out/emulateur.txt" 2>&1 &
timeout 135 adb wait-for-device
ready=0
for ((i=0;i<140;i++)); do
    if [[ $(adb shell getprop sys.boot_completed | tr -d '\r') == 1 ]]; then ready=1; break; fi
    sleep 1
done
((ready))
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
# The test exercises the app, not the OS tutorial on first entry to immersive mode.
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell svc power stayon true
adb install "$d/Lectura.apk"
adb install "$d/LecturaTests.apk"
adb shell mkdir -p "$remote"
head -36 android/voice-bench/assets/100-phrases.txt > "$d/long.txt"
for file in estelle.zip Estelle-banc-int8.zip long.txt; do adb push "$d/$file" "$remote/$file"; done
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
failed=0
for phase in scene-commandes portrait-court progressive-install progressive-option; do
    case "$phase" in
        scene-commandes) adb shell wm size 390x780; adb shell wm density 160 ;;
        portrait-court) adb shell wm size 320x568 ;;
        progressive-install) adb shell wm size 390x780 ;;
    esac
    adb shell am force-stop "$pkg"
    log="$out/$phase.txt"; rc=0
    timeout 360 adb shell am instrument -w -r -e mode "$phase" "$pkg.tests/$pkg.DeviceChecks" | tee "$log" || rc=$?
    while IFS= read -r line; do printf '::notice title=%s::%s\n' "$phase" "${line%$'\r'}"; done < <(grep '^LECTURA_OK' "$log")
    while IFS= read -r line; do printf '::error title=%s::%s\n' "$phase" "${line%$'\r'}"; done < <(grep '^LECTURA_ERROR' "$log")
    if ((rc)) || grep -q '^LECTURA_ERROR' "$log" || ! grep -q '^LECTURA_COMPLETE' "$log"; then
        echo "::error title=Recette Android · $phase::code $rc ; $(adb shell dumpsys window | grep -m1 mCurrentFocus || true)"
        failed=1
        [[ "$phase" != progressive-install ]] || break
    fi
done
exit "$failed"
