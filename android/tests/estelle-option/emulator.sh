#!/usr/bin/env bash
set -euo pipefail
: "${ANDROID_HOME:?SDK requis}" "${RUNNER_TEMP:?}" "${1:?Dossier avec les APK et les voix}"
export PATH="$ANDROID_HOME/platform-tools:$PATH" ANDROID_AVD_HOME="$RUNNER_TEMP/option-avd" ANDROID_SERIAL=emulator-5554
out="$RUNNER_TEMP/option-report"; d="$1"
app_class=io.github.initdv.lectura
pkg=$app_class
apk=Lectura.apk
tests_apk=LecturaTests.apk
phases=(scene-commandes portrait-court scene-video scene-video-paysage video-uhd atlas cadence portrait-allonge parcours-hors-ligne progressive-install recit-estelle progressive-option)
if [[ ${LECTURA_VIDEO_QA:-0} == 1 ]]; then
    out="$RUNNER_TEMP/video-report"
    pkg+=.videoqa
    apk=Lectura-Essai-video.apk
    tests_apk=Lectura-Essai-video-Tests.apk
    # Exercise and dismiss the fresh-install tutorial before opening the recording UI.
    phases=(scene-commandes scene-video scene-video-paysage video-uhd parcours-hors-ligne)
fi
mkdir -p "$out" "$ANDROID_AVD_HOME"
shared="/sdcard/Android/media/$pkg"
remote="$shared/lecture-option"
pulled=0
pull_proofs(){
    timeout 90 adb pull "$shared/verification" "$out/surfaces" > "$out/transfert.txt" 2>&1
}
cleanup(){
    if (( !pulled )); then pull_proofs || true; fi
    adb logcat -d -s AndroidRuntime:E Lectura:E AudioTrack:W > "$out/erreurs-android.txt" 2>&1 || true
    adb emu kill > /dev/null 2>&1 || true
}
trap cleanup EXIT

verify_video(){
    local log=$1 check=$2 video=$3 sha image
    shift 3
    sha=$(sed -nE "/^LECTURA_OK $check : /s/.* SHA-256 MP4 : ([a-f0-9]{64})\r?$/\1/p" "$out/$log.txt")
    if [[ ! $sha =~ ^[a-f0-9]{64}$ ]]; then
        printf '::error title=Preuve MP4 absente::%s : le fichier n’a pas été vérifié sur Android.\n' "$video"
        return 1
    fi
    if ! (cd "$out/surfaces" && printf '%s  %s\n' "$sha" "$video" | sha256sum -c); then
        printf '::error title=Intégrité vidéo::Le fichier transféré %s diffère du fichier décodé sur Android.\n' "$video"
        return 1
    fi
    for image; do
        if [[ ! -s "$out/surfaces/$image" ]]; then
            printf '::error title=Image de preuve absente::%s\n' "$image"
            return 1
        fi
    done
    printf '%s  %s\n' "$sha" "$video" >> "$out/surfaces/sha256-mp4.txt"
}
verify_uhd_proofs(){
    local kind refusal
    for kind in portrait paysage; do
        refusal=android-video-4k-indisponible
        if [[ $kind == paysage ]]; then refusal+=-paysage; fi
        if [[ ! -s "$out/surfaces/lectura-rendu-uhd-$kind.png" ]] ||
            [[ ! -s "$out/surfaces/$refusal.png" && ! -s "$out/surfaces/lectura-4k-$kind.mp4" && ! -s "$out/surfaces/lectura-4k-$kind.webm" ]]; then
            printf '::error title=Preuves UHD absentes::Rendu natif et fichier vidéo (ou capture du refus) attendus en %s.\n' "$kind"
            return 1
        fi
    done
}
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
if [[ $pkg != "$app_class" ]]; then
    adb install "$d/Lectura-public-v1.1.6.apk"
    reference=$(adb shell pm path "$app_class")
    [[ $reference == package:* ]]
fi
adb install "$d/$apk"
adb install "$d/$tests_apk"
if [[ $pkg == "$app_class" ]]; then
    adb shell mkdir -p "$remote"
    head -36 android/voice-bench/assets/100-phrases.txt > "$d/long.txt"
    for file in estelle.zip Estelle-banc-int8.zip long.txt; do adb push "$d/$file" "$remote/$file"; done
fi
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
failed=0
installation_summary=
# After the 600 dp pass, restore the reference viewport before opening the libraries.
for phase in "${phases[@]}"; do
    adb shell am force-stop "$pkg"
    case "$phase" in
        scene-commandes|scene-video|parcours-hors-ligne|recit-estelle) adb shell wm density 160; adb shell wm size 390x780 ;;
        portrait-court) adb shell wm size 320x568 ;;
        portrait-allonge) adb shell wm density 288; adb shell wm size 1080x2400 ;;
    esac
    log="$out/$phase.txt"; rc=0
    timeout 360 adb shell am instrument -w -r -e mode "$phase" "$pkg.tests/$app_class.DeviceChecks" | tee "$log" || rc=$?
    # One success annotation per phase; GitHub limits notices per step.
    summary=
    while IFS= read -r line; do
        line=${line%$'\r'}
        summary+="${summary:+%0A}${line//%/%25}"
    done < <(grep '^LECTURA_OK' "$log")
    case "$phase" in
        progressive-install) installation_summary=$summary; summary= ;;
        progressive-option) summary="${installation_summary}${installation_summary:+${summary:+%0A}}$summary" ;;
    esac
    if [[ -n $summary ]]; then printf '::notice title=%s::%s\n' "$phase" "$summary"; fi
    while IFS= read -r line; do printf '::error title=%s::%s\n' "$phase" "${line%$'\r'}"; done < <(grep '^LECTURA_ERROR' "$log")
    if ((rc)) || grep -q '^LECTURA_ERROR' "$log" || ! grep -q '^LECTURA_COMPLETE' "$log"; then
        echo "::error title=Recette Android · $phase::code $rc ; $(adb shell dumpsys window | grep -m1 mCurrentFocus || true)"
        failed=1
        [[ "$phase" != progressive-install ]] || break
    fi
done
if pull_proofs; then
    pulled=1
    : > "$out/surfaces/sha256-mp4.txt"
    verify_video scene-video video-interface lectura-scene-portrait.mp4 \
        lectura-capture.png scene-mp4-cadre-initial.png scene-mp4-cadre-modifie.png || failed=1
    verify_video scene-video-paysage video-paysage lectura-scene-paysage.mp4 \
        scene-mp4-paysage-cadre-initial.png scene-mp4-paysage-cadre-modifie.png || failed=1
    images=(android-mediatheque.png)
    if [[ $pkg == "$app_class" ]]; then
        verify_video atlas atlas-natif lectura-atlas.mp4 \
            atlas-mp4-hologramme-2-3s.png atlas-mp4-sans-holo-4-5s.png atlas-mp4-sans-holo-7-3s.png atlas-mp4-sans-holo-10-1s.png || failed=1
        images+=(android-rotation-paysage.png android-rotation-retour-portrait.png android-atlas-commandes-320.png
            recit-hologramme-1.png recit-hologramme-2.png recit-hologramme-3.png recit-hologramme-4.png
            train-minuit-bouche-ouverte.png train-minuit-silence.png)
        if [[ ! -s "$out/surfaces/train-minuit-synchro.json" ]]; then
            echo '::error title=Récit Estelle::Le relevé PCM/lèvres et les repères des HOLO manquent.'
            failed=1
        fi
    else
        # The ordinary package must still be installed at the same path after the test.
        adb shell pm list packages -U "$app_class" | tr -d '\r' | tee "$out/paquets.txt"
        uid_public=$(awk -v name="package:$app_class" '$1==name {print $2}' "$out/paquets.txt")
        uid_qa=$(awk -v name="package:$pkg" '$1==name {print $2}' "$out/paquets.txt")
        if [[ $(adb shell pm path "$app_class") != "$reference" || -z $uid_public || -z $uid_qa || $uid_public == "$uid_qa" ]]; then
            echo '::error title=Cohabitation Android::Le paquet public doit rester installé avec un UID distinct.'
            failed=1
        else
            echo '::notice title=Cohabitation Android::La v1.1.6 publique et Lectura Essai vidéo restent installées avec deux UID distincts.'
        fi
    fi
    verify_uhd_proofs || failed=1
    for image in "${images[@]}"; do
        if [[ ! -s "$out/surfaces/$image" ]]; then
            printf '::error title=Capture de recette absente::%s\n' "$image"
            failed=1
        fi
    done
else
    echo '::error title=Transfert des exports Android::La récupération des preuves a échoué ; voir transfert.txt.'
    failed=1
fi
exit "$failed"
