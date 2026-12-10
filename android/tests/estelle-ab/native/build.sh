#!/usr/bin/env bash
# Only the benchmark's JNI/preset runner. No model weights or Lectura signing key.
set -euo pipefail
: "${ANDROID_NDK_HOME:?NDK requis}" "${1:?Cible Rust requise}" "${2:?Dossier de sortie requis}"
lab=$(cd -- "$(dirname -- "$0")" && pwd)
target=$1; out=$(realpath -m "$2"); mkdir -p "$out"
case "$target" in
  x86_64-linux-android) abi=x86_64; cpu=x86-64-v3 ;;
  aarch64-linux-android) abi=arm64-v8a; cpu=generic ;;
  *) echo "Cible inconnue : $target" >&2; exit 2 ;;
esac
w=$(mktemp -d)
trap 'rm -rf -- "$w"' EXIT
rev=a922b912dfa366975294afb568d815b305acde5d # Kyutai v4.0.1 (binary version 3.3.0)
curl -fsSL --retry 2 "https://codeload.github.com/kyutai-labs/pocket-tts/tar.gz/$rev" -o "$w/source.tgz"
tar xzf "$w/source.tgz" -C "$w"
cd "$w/pocket-tts-$rev/rust"
cp Cargo.lock "$w/Cargo.original.lock"
python3 "$lab/prepare.py" "$PWD"
cp "$lab/bridge.rs" src/
# Keep the pinned graph from upstream while dropping optional remote and audio-input dependencies.
rustup target add "$target"
rm .cargo/config.toml
bin="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin"
t="${target//-/_}"; T="${t^^}"
export "CARGO_TARGET_${T}_LINKER=$bin/${target}31-clang" "CC_$t=$bin/${target}31-clang" "CXX_$t=$bin/${target}31-clang++" "AR_$t=$bin/llvm-ar"
unset RUSTFLAGS CARGO_ENCODED_RUSTFLAGS
export "CARGO_TARGET_${T}_RUSTFLAGS=-C target-cpu=$cpu -C strip=symbols -C link-arg=-Wl,-z,max-page-size=16384 -C link-arg=-Wl,-soname,libestelle_rust_engine.so"
cargo build --release --lib --target "$target"
python3 - "$w/Cargo.original.lock" Cargo.lock <<'PY'
from pathlib import Path
import tomllib,sys

def packages(p):
    return {(a['name'],a['version'],a.get('source'),a.get('checksum')) for a in tomllib.loads(Path(p).read_text())['package']}
original, final = map(packages,sys.argv[1:])
assert not (final-original), f'Unexpected dependency drift: {final-original}'
assert not {p[0] for p in final}.intersection({'hf-hub','reqwest','tokio','sentencepiece','axum'})
PY
install -D "target/$target/release/libestelle_rust_engine.so" "$out/$abi/libestelle_rust_engine.so"
"$bin/${target}31-clang" -std=c17 -Wall -Wextra -Werror -shared -O2 -fPIC -Wl,-z,max-page-size=16384 -Wl,--no-undefined \
  "$lab/estelle.c" -L "$out/$abi" -lestelle_rust_engine -o "$out/$abi/libestelle_rust.so"
"$bin/llvm-readelf" -h -d "$out/$abi/"*.so
{ printf 'Kyutai Pocket TTS v4.0.1 %s\nTarget %s (CPU %s), NDK API 31\n' "$rev" "$target" "$cpu"; rustc -V; } > "$out/build.txt"
cp ../LICENSE "$out/LICENSE-Kyutai.txt"
cp Cargo.lock "$out/pocket-tts-android.lock"
