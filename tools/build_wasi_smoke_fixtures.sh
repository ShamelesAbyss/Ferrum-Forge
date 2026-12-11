#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUTPUT_DIR="${1:-$ROOT_DIR/app/build/generated/wasi-test-assets}"
RUST_TOOLCHAIN="${FERRUM_RUST_TOOLCHAIN:-1.97.1}"
mkdir -p "$OUTPUT_DIR"

if ! rustup target list --toolchain "$RUST_TOOLCHAIN" --installed | grep -qx 'wasm32-wasip1'; then
  rustup target add --toolchain "$RUST_TOOLCHAIN" wasm32-wasip1
fi

for name in smoke nonzero busy memory output filesystem_denied; do
  rustc "+$RUST_TOOLCHAIN" \
    --edition=2021 \
    --target=wasm32-wasip1 \
    -C opt-level=s \
    -C panic=abort \
    -C debuginfo=0 \
    "$ROOT_DIR/app/src/androidTest/rust/$name.rs" \
    -o "$OUTPUT_DIR/$name.wasm"
done

(
  cd "$OUTPUT_DIR"
  sha256sum ./*.wasm > SHA256SUMS
)
