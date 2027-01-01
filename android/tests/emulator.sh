#!/usr/bin/env bash
set -Eeuo pipefail
: "${ANDROID_HOME:?SDK absent}" "${LECTURA_REPORT:?Dossier de rapport absent}"
mkdir -p "$LECTURA_REPORT"
log="$LECTURA_REPORT/emulator.txt"
phase=preparation
failed_line= failed_command=
# Keep the exact failing phase even if later screenshot/voice tests lose the emulator.
trap 'failed_line=$LINENO failed_command=$BASH_COMMAND' ERR
report_failure() {
    local code=$? message
    if ((code)); then
        {
            printf 'Phase : %s\nCode : %s\nLigne : %s\nCommande : %s\n' "$phase" "$code" "$failed_line" "$failed_command"
            timeout 8 adb devices -l || true
            df -h "$LECTURA_REPORT" || true
            tail -c 1800 "$log" 2>/dev/null || true
        } >"$LECTURA_REPORT/emulator-echec.txt"
        message="Phase $phase · code $code${failed_line:+ · ligne $failed_line} ${failed_command:0:280}"
        printf '::error file=android/tests/emulator.sh,title=Échec émulateur API 31::%s\n' "${message//%/%25}"
    fi
    timeout 10 adb emu kill >/dev/null 2>&1 || true
    exit "$code"
}
trap report_failure EXIT
package=io.github.initdv.lectura
# Atlas en avion : un seul passage, appelé soit dans la suite complète, soit dans le job Atlas séparé.
atlas_en_avion() {
    phase=atlas-en-avion
    adb shell pm clear "$package" | tee -a "$log" | grep -xE 'Success[[:space:]]*'
    if LECTURA_TIMEOUT=900 instrument atlas-en-avion DeviceChecks -e mode atlas; then
        mkdir -p "$LECTURA_REPORT/atlas"
        if ! pull_proof "$verification/lectura-atlas.mp4" "$LECTURA_REPORT/atlas/lectura-atlas.mp4" ||
            ! check_atlas_mp4; then
            failures=1
        fi
        # Preuves par fenêtre (image du MP4, bande de début) et journal de l’export.
        for image in $(adb shell ls "$verification" | tr -d '\r' | grep -E '^atlas-mp4-.*\.png$|^atlas-journal.*\.txt$|^atlas-diagnostic-paires\.txt$'); do
            if ! pull_proof "$verification/$image" "$LECTURA_REPORT/atlas/$image"; then failures=1; fi
        done
        for image in atlas-mp4-hologramme-2-3s.png atlas-mp4-sans-holo-7-3s.png atlas-mp4-sans-holo-9-2s.png atlas-mp4-sans-holo-10-1s.png; do
            if ! pull_proof "$verification/$image" "$LECTURA_REPORT/atlas/$image" ||
                ! test -s "$LECTURA_REPORT/atlas/$image"; then
                failures=1
            fi
        done
    else
        failures=1
        # Retain decoded evidence of a failing comparison before clearing the app.
        mkdir -p "$LECTURA_REPORT/atlas-echec"
        for media in lectura-atlas.mp4; do
            if adb shell test -f "$verification/$media"; then
                pull_proof "$verification/$media" "$LECTURA_REPORT/atlas-echec/$media" || true
            fi
        done
        # Preuves de l’échec : le MP4 et le journal doivent figurer dans le dossier téléversé.
        echo "::notice title=Preuves Atlas en échec::$(ls -l "$LECTURA_REPORT/atlas-echec" 2>/dev/null | awk 'NR>1{printf "%s %s; ", $5, $9}')"
        # Toutes les bandes et le journal de l’export, comme en cas de réussite (le journal complet n’est lisible que là).
        for image in $(adb shell ls "$verification" 2>/dev/null | tr -d '\r' | grep -E '^atlas-mp4-.*\.png$|^atlas-journal.*\.txt$|^atlas-diagnostic-paires\.txt$'); do
            pull_proof "$verification/$image" "$LECTURA_REPORT/atlas-echec/$image" || true
        done
    fi
}

instrument() {
    local phase="$1" class="$2" rc=0 check_log="$LECTURA_REPORT/android-$1.txt"
    shift 2
    # This function is called in a conditional, so errexit alone cannot catch these errors.
    if ! { adb shell am force-stop "$package" &&
           adb shell input keyevent KEYCODE_WAKEUP &&
           adb shell wm dismiss-keyguard; } >"$check_log" 2>&1; then
        local detail
        detail=$(tail -c 600 "$check_log" | tr '\r\n' ' ')
        printf '::error title=Préparation de l’instrumentation · %s::%s\n' "$phase" "${detail//%/%25}"
        return 1
    fi
    timeout "${LECTURA_TIMEOUT:-330}" adb shell am instrument -w -r "$@" "$package.tests/$package.$class" 2>&1 | tee -a "$check_log" || rc=$?
    cat "$check_log" >> "$LECTURA_REPORT/android-checks.txt"
    local result summary=''
    while IFS= read -r result; do
        result=${result%$'\r'};result=${result//%/%25}
        if [[ $result == LECTURA_ERROR* ]]; then
            printf '::error file=docs/ANDROID_PARITE.md,title=API 31 · %s::%s\n' "$phase" "${result:0:1400}"
        else
            summary+="${summary:+%0A}$result"
        fi
    done < <(grep -E '^LECTURA_(OK|ERROR|SKIP)' "$check_log" || true)
    # Relever les mesures de cadrage, les preuves Atlas et les mises à jour.
    # Les autres succès sont déjà écrits par tee dans le journal et le rapport.
    # Une notice par appel : code de retour, nombre de résultats LECTURA_OK, fin atteinte ou non. Sans elle, une phase
    # qui n’écrit rien reste invisible dans le rapport.
    local complete=non
    grep -q '^LECTURA_COMPLETE' "$check_log" && complete=oui
    printf '::notice file=docs/ANDROID_PARITE.md,title=Instrumentation · %s::code %s, résultats %s, fin %s\n' "$phase" "$rc" "$(grep -c '^LECTURA_OK' "$check_log" || true)" "$complete"
    if [[ -n $summary && ( $phase == atlas-en-avion || $phase == apres-mise-a-jour* || $phase == portrait-* || $phase == studio-paysage || $phase == svg-rendu || $phase == holo-capture || $phase == cadence-mesure || $phase == holo-cout || $phase == holo-export || $phase == holo-securite || $phase == surface-directe || $phase == atlas-panneau ) ]]; then
        printf '::notice file=docs/ANDROID_PARITE.md,title=API 31 · %s::%s\n' "$phase" "$summary"
    fi
    if ((rc)) || grep -q 'LECTURA_ERROR' "$check_log" || ! grep -q '^LECTURA_COMPLETE' "$check_log"; then
        summary=$(tail -c 1100 "$check_log" | tr '\r\n' ' ')
        printf '::error title=Instrumentation Android · %s::Code de retour %s ; %s\n' "$phase" "$rc" "${summary//%/%25}"
        return 1
    fi
}
preuve_mp4() {
    # $1 = dossier de preuves sur l’appareil ; $2 = instant de début de l’essai (secondes, horloge de l’appareil).
    # Imprime : taille, horodatage de modification, instant de début, fraîcheur et empreinte calculée sur l’appareil.
    local out
    out=$(adb shell "f=$1/lectura-atlas.mp4; if [ -f \"\$f\" ]; then echo taille=\$(stat -c %s \"\$f\" 2>/dev/null || wc -c < \"\$f\"); echo mtime=\$(stat -c %Y \"\$f\" 2>/dev/null || echo ?); echo sha=\$(sha256sum \"\$f\" 2>/dev/null | cut -c1-64); else echo absent; fi" 2>/dev/null | tr -d '\r' | tr '\n' ' ') || out='indisponible'
    local taille mtime sha
    taille=$(sed -nE 's/.*taille=([0-9]+).*/\1/p' <<< "$out") || true
    mtime=$(sed -nE 's/.*mtime=([0-9?]+).*/\1/p' <<< "$out") || true
    sha=$(sed -nE 's/.*sha=([a-f0-9]{64}).*/\1/p' <<< "$out") || true
    local fraiche=non
    if [[ $mtime =~ ^[0-9]+$ && $2 =~ ^[0-9]+$ ]] && (( mtime >= $2 )); then fraiche=oui; fi
    if [[ $out == absent ]]; then printf 'MP4 absent'
    else printf 'MP4 taille %s o, modifié %s (début %s, fraîche %s), SHA-256 appareil %s' "${taille:-?}" "${mtime:-?}" "${2:-?}" "$fraiche" "${sha:-?}"; fi
}
pull_journal() {
    # $1 = dossier de preuves sur l’appareil ; $2 = fichier local. Imprime : taille, empreinte et ligne BILAN, ou « journal absent ».
    local remote="$1/atlas-journal.txt" dest="$2" entete taille sha
    if adb pull "$remote" "$dest" >/dev/null 2>&1; then
        taille=$(wc -c < "$dest" | tr -d ' ' || true)
        sha=$(sha256sum "$dest" | cut -c1-64 || true)
        entete=$(tr -d '\r' < "$dest" | head -n 1 | cut -c1-1200 || true)
        printf 'taille %s o, SHA-256 %s, %s' "${taille:-?}" "${sha:-?}" "${entete:-vide}"
    else
        printf 'journal absent'
    fi
}
repete_atlas() {
    # Diagnostic : N essais de la recette Atlas en avion dans la session courante.
    # $1 = étiquette (tôt ou tard), $2 = nombre. Chaque essai : remise à zéro, empreinte du MP4, et trace complète en cas d’échec.
    local tag=$1 n=$2 repdir="$LECTURA_REPORT/atlas-repetitions" essai statut ligne bloc reussis=0 echecs=0 avant principal
    local journaux="$LECTURA_REPORT/atlas-journaux" journal
    local resume="$LECTURA_REPORT/atlas-repetitions-resume.txt" preuves debut pmclear mp4 sha_test
    mkdir -p "$repdir" "$journaux"
    # Rapport de la suite complète (principal) : copié ici, puis restauré à la fin. La boucle réutilise « avant ».
    principal="$repdir/$tag-principal.txt"
    cp "$LECTURA_REPORT/android-atlas-en-avion.txt" "$principal" 2>/dev/null || true
    printf '== %s (%s essais) ==\n' "$tag" "$n" >> "$resume"
    for ((essai=1;essai<=n;essai++)); do
        no_radios
        preuves="/storage/emulated/0/Android/media/$package/verification"
        avant=$(adb shell "ls $preuves 2>/dev/null | wc -l" 2>/dev/null | tr -d '\r' || echo '?')
        pmclear=$(adb shell pm clear "$package" 2>&1 | tr -d '\r' | tr '\n' ' ' || true)
        adb shell "rm -rf $preuves" >/dev/null 2>&1 || true
        apres=$(adb shell "ls $preuves 2>/dev/null | wc -l" 2>/dev/null | tr -d '\r' || echo '?')
        debut=$(adb shell date +%s 2>/dev/null | tr -d '\r' || true)
        statut=oui
        if ! LECTURA_TIMEOUT=900 instrument atlas-en-avion DeviceChecks -e mode atlas >/dev/null 2>&1; then statut=non; fi
        cp "$LECTURA_REPORT/android-atlas-en-avion.txt" "$repdir/$tag-essai-$essai.txt" 2>/dev/null || true
        if [[ $statut == oui ]] && ! grep -q '^LECTURA_OK atlas-natif' "$repdir/$tag-essai-$essai.txt"; then statut=non; fi
        mp4=$(preuve_mp4 "$preuves" "$debut")
        journal=$(pull_journal "$preuves" "$journaux/$tag-essai-$essai.txt")
        sha_test=$(sed -nE 's/.*SHA-256 MP4 : ([a-f0-9]{64}).*/\1/p' "$repdir/$tag-essai-$essai.txt" 2>/dev/null | head -1 || true)
        ligne=''; bloc=''
        # Test de la règle des essais répétés : un échec forcé au premier essai (workflow : echec_force_repetition).
        if [[ ${LECTURA_ECHEC_FORCE_REPETITION:-} == 1 && $essai -eq 1 ]]; then statut=non; fi
        if [[ $statut == non ]]; then
            ligne=$(grep -m1 -E 'LECTURA_ERROR|AssertionError|Exception|crash|Code de retour' "$repdir/$tag-essai-$essai.txt" 2>/dev/null | tr -d '\r' | cut -c1-260 || true)
            [[ ${LECTURA_ECHEC_FORCE_REPETITION:-} == 1 && $essai -eq 1 ]] && ligne='échec forcé pour tester la règle des essais répétés'
            bloc=$(tr -d '\r' < "$repdir/$tag-essai-$essai.txt" 2>/dev/null | sed -n '/LECTURA_ERROR/,/INSTRUMENTATION_CODE/p' || true)
            [[ -n $bloc ]] || bloc=$(tr -d '\r' < "$repdir/$tag-essai-$essai.txt" 2>/dev/null | tail -n 80 || true)
            echecs=$((echecs+1))
        else
            reussis=$((reussis+1))
        fi
        printf 'essai %s : %s (preuves avant/après remise à zéro : %s/%s) | pm clear : %s | %s | SHA-256 du test : %s | %s\n' \
            "$essai" "$statut" "$avant" "$apres" "${pmclear:-?}" "$mp4" "${sha_test:-absent}" "$ligne" >> "$resume"
        printf '  journal : %s\n' "$journal" >> "$resume"
        if [[ $statut == non ]]; then
            printf '  trace complète de l’essai %s :\n' "$essai" >> "$resume"
            printf '%s\n' "$bloc" | sed 's/^/    /' >> "$resume"
        fi
    done
    cp "$principal" "$LECTURA_REPORT/android-atlas-en-avion.txt" 2>/dev/null || true
    printf '%s : %s essais, %s réussis, %s échecs\n' "$tag" "$n" "$reussis" "$echecs" >> "$resume"
}
no_radios() {
    adb shell cmd connectivity airplane-mode enable
    adb shell svc wifi disable
    adb shell svc data disable
}
pull_proof() {
    local remote=$1 dest=$2 output code=0
    output=$(timeout 90 adb pull "$remote" "$dest" 2>&1) || code=$?
    printf '%s\n' "$output" | tee -a "$log"
    if ((code)); then
        output=$(tr '\r\n' ' ' <<< "$output")
        printf '::error title=Transfert de la recette Android::%s · code %s : %s\n' "$remote" "$code" "${output:0:840}"
        return 1
    fi
}
check_atlas_mp4() {
    local dir="$LECTURA_REPORT/atlas" expected
    expected=$(sed -nE '/^LECTURA_OK atlas-natif : /s/.* SHA-256 MP4 : ([a-f0-9]{64})\r?$/\1/p' "$LECTURA_REPORT/android-atlas-en-avion.txt")
    if [[ ! $expected =~ ^[a-f0-9]{64}$ ]]; then
        echo '::error title=Empreinte vidéo Atlas manquante::Le test sur émulateur n’a pas fourni de SHA-256 pour son MP4.'
        return 1
    fi
    printf '%s  lectura-atlas.mp4\n' "$expected" > "$dir/sha256.txt"
    if ! (cd "$dir" && sha256sum -c sha256.txt); then
        echo '::error title=Intégrité vidéo Atlas::Le MP4 récupéré diffère du fichier décodé sur l’émulateur.'
        return 1
    fi
    printf '::notice title=MP4 Atlas transféré::SHA-256 vérifié après récupération : %s\n' "$expected"
}
export PATH="$ANDROID_HOME/platform-tools:$PATH"
export ANDROID_USER_HOME=${RUNNER_TEMP:-${TMPDIR:-/tmp}}/lectura-android
export ANDROID_AVD_HOME=$ANDROID_USER_HOME/avd
mkdir -p "$ANDROID_AVD_HOME"
cli_dir=$(find "$ANDROID_HOME/cmdline-tools" -maxdepth 4 -name sdkmanager -print -quit 2>/dev/null || true)
if [[ -z "$cli_dir" ]]; then
  temp=$(mktemp -d)
  curl -fsSL --retry 2 'https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip' -o "$temp/tools.zip" >"$log" 2>&1
  unzip -qo "$temp/tools.zip" -d "$temp"
  mkdir -p "$ANDROID_HOME/cmdline-tools"
  mv "$temp/cmdline-tools" "$ANDROID_HOME/cmdline-tools/lectura"
  cli_dir="$ANDROID_HOME/cmdline-tools/lectura/bin/sdkmanager"
  rm -rf "$temp"
fi
export PATH="$(dirname "$cli_dir"):$PATH"
echo "::notice file=docs/ANDROID_PARITE.md,title=Outils Android::SDK=${ANDROID_HOME}; sdkmanager=${cli_dir}; KVM=$(test -c /dev/kvm && echo oui || echo non)"
{
  set +o pipefail
  yes | sdkmanager --licenses
  set -o pipefail
  sdkmanager 'platform-tools' 'emulator' 'system-images;android-31;google_apis;x86_64'
  printf 'no\n' | avdmanager create avd --force --name lectura_ci --package 'system-images;android-31;google_apis;x86_64' --device 'pixel_4' --path "$ANDROID_AVD_HOME/lectura_ci.avd"
  ls -la "$ANDROID_AVD_HOME"
  "$ANDROID_HOME/emulator/emulator" -list-avds
  ls -l /dev/kvm
  "$ANDROID_HOME/emulator/emulator" -accel-check
} >"$log" 2>&1
"$ANDROID_HOME/emulator/emulator" -avd lectura_ci -memory 4096 -partition-size 4096 -no-window -gpu swiftshader_indirect -no-snapshot -noaudio -no-boot-anim -camera-back none >>"$log" 2>&1 &
emu=$!
for ((i=0;i<150;i++)); do
    if [[ $(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r') == 1 ]]; then
        adb shell wm size 390x780
        adb shell wm density 160
        adb shell settings put global window_animation_scale 0
        adb shell settings put global transition_animation_scale 0
        adb shell settings put global animator_duration_scale 0
        # Do not let Android's one-time full-screen hint cover the Lectura controls.
        adb shell settings put secure immersive_mode_confirmations confirmed
        adb shell svc power stayon true
        adb shell input keyevent KEYCODE_WAKEUP
        adb shell wm dismiss-keyguard
        tts=()
        if [[ -n ${LECTURA_TEST_TTS_APK:-} ]]; then
            adb install -r "$LECTURA_TEST_TTS_APK"
            adb shell am start -W -n com.reecedunn.espeak/.DownloadVoiceData
            # am start -W waits for launch, not for the voice data extraction. Inspect the
            # activity records rather than assuming a specific spelling of the resumed field.
            for ((attempt=0;attempt<80;attempt++)); do
                activities=$(adb shell dumpsys activity activities)
                if ! grep -Eq 'ActivityRecord\{.*com\.reecedunn\.espeak/[^ ]*DownloadVoiceData' <<< "$activities"; then break; fi
                sleep 0.25
            done
            if ((attempt==80)); then
                echo '::error title=Préparation eSpeak NG::Extraction des données vocales non terminée avant l’instrumentation.'
                exit 1
            fi
            # Only select eSpeak after extraction; an early service start can cache an empty voice list.
            adb shell settings put secure tts_default_synth com.reecedunn.espeak
            adb shell settings put secure tts_default_locale com.reecedunn.espeak:fra-FRA
            tts=(-e espeak true)
        fi
        adb logcat -c
        no_radios
        : > "$LECTURA_REPORT/android-checks.txt"
        if [[ ${LECTURA_MESURES_SEULES:-} == 1 ]]; then
            # Mesures d’hologramme seules (rapport court) : la suite complète est sautée. Les deux APK sont installés ici.
            adb install -r "$1" | tee -a "$log"
            adb install -r "$2" | tee -a "$log"
            phase=holo-cout
            adb shell cmd connectivity airplane-mode disable
            adb shell svc wifi enable
            adb shell svc data enable
            sleep 30
            LECTURA_TIMEOUT=900 instrument holo-cout HoloCostChecks || true
            phase=holo-export
            LECTURA_TIMEOUT=1200 instrument holo-export HoloExportChecks || true
            phase=holo-securite
            LECTURA_TIMEOUT=600 instrument holo-securite HoloCacheSafetyChecks || true
            phase=surface-directe
            LECTURA_TIMEOUT=600 instrument surface-directe DirectSurfaceChecks || true
            exit 0
        fi
        failures=0
        phase=mise-a-jour
        if [[ -n ${LECTURA_PREDECESSOR_APK:-} ]]; then
            adb install "${LECTURA_CANDIDATE_APK:-$LECTURA_PREDECESSOR_APK}" | tee -a "$log"
            adb install "$2" | tee -a "$log"
            if [[ -n ${LECTURA_CANDIDATE_APK:-} ]]; then
                # Run two independent upgrades. Only clean the CI emulator BETWEEN them.
                instrument avant-mise-a-jour-candidat UpgradeChecks -e mode seed || failures=1
                adb install -r "$1" | tee -a "$log"
                instrument apres-mise-a-jour-candidat UpgradeChecks || failures=1
                adb uninstall "$package" | tee -a "$log"
                adb install "$LECTURA_PREDECESSOR_APK" | tee -a "$log"
            fi
            instrument avant-mise-a-jour UpgradeChecks -e mode seed || failures=1
            adb install -r "$1" | tee -a "$log" # No uninstall or clear between these two tests.
            instrument apres-mise-a-jour UpgradeChecks || failures=1
        else
            adb install "$1" | tee -a "$log"
            adb install "$2" | tee -a "$log"
        fi
        if [[ ${LECTURA_ATLAS_SEUL:-} == 1 ]]; then
            # Job Atlas séparé : même émulateur et mêmes APK, sans le reste de la suite.
            verification="/storage/emulated/0/Android/media/$package/verification"
            phase=atlas-seul
            no_radios
            if [[ -n ${LECTURA_REPETE_ATLAS:-} && $LECTURA_REPETE_ATLAS =~ ^[1-9][0-9]?$ ]]; then
                phase=atlas-repetitions-seul
                repete_atlas seul "$LECTURA_REPETE_ATLAS"
            fi
            atlas_en_avion
            exit "$failures"
        fi
        if [[ -n ${LECTURA_REPETE_ATLAS:-} && $LECTURA_REPETE_ATLAS =~ ^[1-9][0-9]?$ ]]; then
            phase=atlas-repetitions-tot
            repete_atlas tôt "$LECTURA_REPETE_ATLAS"
            phase=mise-a-jour
        fi
        verification="/storage/emulated/0/Android/media/$package/verification"
        phase=studio-paysage
        adb shell pm clear "$package" | tee -a "$log" | grep -xE 'Success[[:space:]]*'
        adb shell am force-stop "$package"
        # Android/media can survive pm clear; remove prior proofs so this run cannot
        # accidentally report stale captures if PixelCopy or the instrumentation fails.
        adb shell rm -f "$verification/android-studio-projet-texte.png" "$verification/android-studio-perso.png" \
            "$verification/android-studio-projet-format.png" \
            "$verification/android-studio-plus-export.png"
        adb shell wm density 160
        adb shell wm size 1200x675
        if ! instrument studio-paysage DeviceChecks -e mode studio-paysage; then failures=1; fi
        mkdir -p "$LECTURA_REPORT/studio-paysage"
        for image in android-studio-projet-texte.png android-studio-perso.png \
            android-studio-projet-format.png android-studio-plus-export.png; do
            if ! pull_proof "$verification/$image" "$LECTURA_REPORT/studio-paysage/$image" ||
                ! test -s "$LECTURA_REPORT/studio-paysage/$image"; then
                failures=1
            fi
        done
        adb shell am force-stop "$package"
        adb shell wm size 390x780
        adb shell wm density 160
        phase=holo-webview
        if ! instrument holo-webview HoloWebViewChecks; then failures=1; fi
        phase=svg-rendu
        if ! instrument svg-rendu SvgRenderChecks; then failures=1; fi
        phase=holo-capture
        instrument holo-capture HoloCaptureChecks || true
        phase=cadence-mesure
        instrument cadence-mesure CadenceChecks || true
        # Ces trois mesures lisent le pack Atlas (index, ZIP) : le réseau est rétabli le temps de ces phases, puis coupé.
        phase=holo-cout
        adb shell cmd connectivity airplane-mode disable
        adb shell svc wifi enable
        adb shell svc data enable
        sleep 30
        LECTURA_TIMEOUT=900 instrument holo-cout HoloCostChecks || true
        phase=holo-export
        LECTURA_TIMEOUT=1200 instrument holo-export HoloExportChecks || true
        phase=holo-securite
        LECTURA_TIMEOUT=600 instrument holo-securite HoloCacheSafetyChecks || true
        phase=surface-directe
        LECTURA_TIMEOUT=600 instrument surface-directe DirectSurfaceChecks || true
        no_radios
        if [[ -z ${LECTURA_SANS_ATLAS:-} ]]; then
            atlas_en_avion
        fi
        # The Atlas scenario opens a project, completes a reading and changes the
        # persisted view preference. A fresh install test must not inherit these.
        # Collect all Atlas evidence before resetting; never clear during upgrades.
        # Parité des mouvements Web/Java (dont le sourire doux) : mode scene-commandes, première ouverture attendue (tutoriel non vu).
        phase=mouvements-parite
        adb shell pm clear "$package" | tee -a "$log" | grep -xE 'Success[[:space:]]*'
        instrument mouvements-parite DeviceChecks -e mode scene-commandes || failures=1
        # Texte collé : lettres grasses normalisées et commande épelée par le G2P Java (org.json réel).
        phase=texte-colle
        instrument texte-colle DeviceChecks -e mode texte-colle || failures=1
        phase=installation-en-avion
        adb shell pm clear "$package" | tee -a "$log" | grep -xE 'Success[[:space:]]*'
        instrument installation-en-avion DeviceChecks -e mode clean "${tts[@]}" || failures=1
        phase=video-paysage-en-avion
        instrument video-paysage-en-avion DeviceChecks -e mode scene-video-paysage || failures=1
        phase=cadence
        instrument cadence DeviceChecks -e mode cadence || failures=1
        # Change display metrics with the app stopped; the next phase opens a new surface.
        phase=portrait-allonge
        adb shell am force-stop "$package"
        adb shell wm density 288
        adb shell wm size 1080x2400 # 600 dp, a tall portrait.
        instrument portrait-allonge DeviceChecks -e mode portrait-allonge || failures=1
        # At a shorter phone height, the touch controls must still be reachable by scrolling.
        phase=portrait-court
        adb shell am force-stop "$package"
        adb shell wm density 160
        adb shell wm size 320x568
        instrument portrait-court DeviceChecks -e mode portrait-court || failures=1
        phase=video-uhd
        adb shell am force-stop "$package"
        adb shell wm size 390x780
        instrument video-uhd DeviceChecks -e mode video-uhd || failures=1
        phase=reconnexion-android
        adb shell cmd connectivity airplane-mode disable
        adb shell svc wifi enable
        adb shell svc data enable
        # Fenêtre Atlas HOLO de bout en bout : réseau requis (index, catalogue, miniatures), puis réseau coupé.
        phase=atlas-panneau
        if ! instrument atlas-panneau AtlasPanelChecks; then failures=1; fi
        phase=telechargement
        if instrument telechargement DeviceChecks -e mode download; then
            phase=voix-en-avion
            no_radios
            instrument redemarrage-en-avion DeviceChecks -e mode offline-hd || failures=1
            instrument estelle-en-avion DeviceChecks -e mode offline-estelle || failures=1
            instrument kokoro-en-avion DeviceChecks -e mode offline-kokoro || failures=1
        else
            failures=1
        fi
        phase=face-camera
        face_verification="/storage/emulated/0/Android/media/$package/verification"
        adb shell rm -f "$face_verification/face-camera"* 2>/dev/null || true
        instrument face-camera DeviceChecks -e mode face-camera || failures=1
        mkdir -p "$LECTURA_REPORT/face-camera"
        for media in $(adb shell ls "$face_verification" 2>/dev/null | tr -d '\r' | grep -E '^face-camera.*\.(png|mp4)$'); do
            if ! pull_proof "$face_verification/$media" "$LECTURA_REPORT/face-camera/$media"; then failures=1; fi
        done
        phase=recuperation-du-rapport
        adb logcat -d -s AndroidRuntime:E Lectura:E > "$LECTURA_REPORT/android-errors.txt"
        if ! pull_proof "$verification" "$LECTURA_REPORT/device"; then
            failures=1
        fi
        mkdir -p "$LECTURA_REPORT/studio-paysage"
        for image in android-studio-projet-texte.png android-studio-perso.png \
            android-studio-projet-format.png android-studio-plus-export.png; do
            if [[ -s "$LECTURA_REPORT/device/$image" ]]; then
                mv -f "$LECTURA_REPORT/device/$image" "$LECTURA_REPORT/studio-paysage/$image"
            fi
        done
        mv "$LECTURA_REPORT"/device/android-*.png "$LECTURA_REPORT/" 2>/dev/null || true
        if ((!failures)); then
            mkdir -p "$LECTURA_REPORT/voix"
            for file in texte.txt 01-siwis-douce.wav 02-estelle-avant.wav 03-estelle-projetee.wav; do
                sent="voix-$file"
                if [[ $file == *.wav ]]; then sent="voix-${file%.wav}.bin"; fi
                src="$LECTURA_REPORT/device/$sent"
                dest="$LECTURA_REPORT/voix/$file"
                if [[ -s $src ]]; then
                    mv "$src" "$dest"
                elif ! adb pull "$verification/$sent" "$dest"; then
                    echo "::warning title=Comparatif vocal Android::Fichier non récupéré : $file"
                fi
            done
        fi
        if ((failures)); then
            errors="$LECTURA_REPORT/android-errors.txt"
            logline=$(grep -m 10 -E 'FATAL EXCEPTION|Caused by:| E AndroidRuntime: java\.' "$errors" || true)
            [[ -n $logline ]] || logline=$(head -c 1700 "$errors")
            logline=${logline:0:1700}
            logline=${logline//%/%25}; logline=${logline//$'\r'/%0D}; logline=${logline//$'\n'/%0A}
            printf '::error file=docs/ANDROID_PARITE.md,title=Contrôles natifs::%s\n' "$logline"
        fi
        exit "$failures"
    fi
    if ! kill -0 "$emu" 2>/dev/null; then exit 1; fi
    sleep 2
done
exit 1
