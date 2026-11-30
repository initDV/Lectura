#!/usr/bin/env bash
set -euo pipefail
lab=$(cd -- "$(dirname -- "$0")" && pwd)
: "${ANDROID_NDK_HOME:?NDK requis}" "${1:?Dossier de sortie requis}"
out=$(realpath -m "$1")
rev=5f9522b3e245846d312caaeb460d3dcae5d1a991 # Gradium v0.7.1
w=$(mktemp -d)
trap 'rm -rf -- "$w"' EXIT
curl -fsSL --retry 2 "https://codeload.github.com/gradium-ai/xn-ptts/tar.gz/$rev" -o "$w/source.tgz"
tar xzf "$w/source.tgz" -C "$w"
cd "$w/xn-ptts-$rev"
rustup target add aarch64-linux-android x86_64-linux-android
unset RUSTFLAGS CARGO_ENCODED_RUSTFLAGS
# Baseline ARM64: don't execute ARMv8.2 instructions on a CPU that lacks them.
common='-C strip=symbols -C link-arg=-Wl,-z,max-page-size=16384'
export CARGO_TARGET_AARCH64_LINUX_ANDROID_RUSTFLAGS="$common -C target-cpu=generic"
export CARGO_TARGET_X86_64_LINUX_ANDROID_RUSTFLAGS="$common -C target-cpu=x86-64"
cargo ndk -p 31 -t arm64-v8a -t x86_64 -o "$out" build --release --locked -p ptts-ffi
bin="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin"
for abi in arm64-v8a x86_64; do
  platform=aarch64-linux-android; if [[ $abi == x86_64 ]]; then platform=x86_64-linux-android; fi
  "$bin/${platform}31-clang" -std=c17 -Wall -Wextra -Werror -shared -O2 -fPIC -Wl,-z,max-page-size=16384 \
    -I ptts-ffi/include "$lab/phonon.c" -L "$out/$abi" -lptts_ffi -o "$out/$abi/libbenchphonon.so"
  "$bin/llvm-readelf" --dynamic "$out/$abi/libbenchphonon.so" | grep -F '[libptts_ffi.so]'
  "$bin/llvm-readelf" --dynamic "$out/$abi/libptts_ffi.so"
done
for license in LICENSE-APACHE LICENSE-MIT; do cp "$license" "$out/$license-Gradium.txt"; done
