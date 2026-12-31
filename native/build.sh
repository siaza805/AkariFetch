#!/bin/sh
# Builds the Blood core and its JNI bridge for arm64-v8a into app/src/main/jniLibs (git ignored).
# Without it the app still builds and uses the Kotlin implementation.
# Needs: blood (BLOOD, default "blood"), Android NDK (ANDROID_NDK_HOME, or the newest one in ANDROID_HOME/ndk).
set -eu
root=$(cd "$(dirname "$0")/.." && pwd)
BLOOD=${BLOOD:-blood}
NDK=${ANDROID_NDK_HOME:-$(ls -d "${ANDROID_HOME:?set ANDROID_HOME or ANDROID_NDK_HOME}"/ndk/* | sort -V | tail -1)}
bin=$(ls -d "$NDK"/toolchains/llvm/prebuilt/*/bin | head -1)
out=$root/app/src/main/jniLibs/arm64-v8a
work=$root/native/build
mkdir -p "$out" "$work"

(cd "$root/native/akari" && ANDROID_NDK_HOME=$NDK "$BLOOD" build . --target android-arm64 --emit cdylib \
    --emit-header "$work/akari.h" -o "$out/libakari.so")

"$bin/aarch64-linux-android28-clang" -shared -fPIC -O2 -Wall -Werror -I"$work" \
    -Wl,-z,max-page-size=16384 -Wl,--no-undefined \
    "$root/native/akari_jni.c" -L"$out" -lakari -o "$out/libakarijni.so"

"$bin/llvm-strip" --strip-unneeded "$out/libakari.so" "$out/libakarijni.so"
ls -l "$out"
