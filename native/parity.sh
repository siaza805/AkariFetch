#!/bin/sh
# Compares the Blood parser with the Kotlin one on the host. Run the Kotlin unit tests first.
set -eu
root=$(cd "$(dirname "$0")/.." && pwd)
BLOOD=${BLOOD:-blood}
work=$root/native/build
mkdir -p "$work"
(cd "$root/native/akari" && "$BLOOD" test && "$BLOOD" lint && \
    "$BLOOD" build . --emit cdylib --emit-header "$work/akari.h" -o "$work/libakari.so")
${CC:-cc} -O2 -Wall -I"$work" "$root/native/parity.c" -L"$work" -lakari -Wl,-rpath,"$work" -o "$work/parity"
"$work/parity" "$root/app/build/parity/vectors.txt"
