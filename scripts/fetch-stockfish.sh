#!/usr/bin/env bash
# Downloads the pinned official Stockfish ARM64 release and verifies archive SHA-256 + ELF machine.
set -euo pipefail

SF_TAG="sf_19"
SF_ASSET="stockfish-android-arm64-universal.tar.gz"
SF_URL="https://github.com/official-stockfish/Stockfish/releases/download/${SF_TAG}/${SF_ASSET}"
SF_SHA256="ebb24051aa4a222b4daaf049b882ecf1163d370c128fe02316602643f4d5e426"
SF_MEMBER="stockfish/stockfish-android-arm64-universal"

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DEST_DIR="${ROOT_DIR}/app/src/main/jniLibs/arm64-v8a"
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

mkdir -p "$DEST_DIR"
echo "Downloading Stockfish ${SF_TAG} ARM64..."
curl -fL --retry 3 --connect-timeout 20 "${SF_URL}" -o "${TMP_DIR}/${SF_ASSET}"
echo "${SF_SHA256}  ${TMP_DIR}/${SF_ASSET}" | sha256sum -c -
tar -xzf "${TMP_DIR}/${SF_ASSET}" -C "$TMP_DIR" "$SF_MEMBER"

BIN="${TMP_DIR}/${SF_MEMBER}"
if [[ ! -f "$BIN" ]] || [[ "$(stat -c%s "$BIN")" -lt 10000000 ]]; then
  echo "ERROR: Expected ARM64 Stockfish executable not found in verified archive" >&2
  exit 1
fi

python3 - "$BIN" <<'PYELF'
import struct, sys
p = sys.argv[1]
with open(p, "rb") as f:
    h = f.read(64)
if len(h) < 20 or h[:4] != b"\x7fELF" or h[4] != 2 or h[5] != 1:
    raise SystemExit("ERROR: Stockfish file is not a little-endian ELF64 binary")
(machine,) = struct.unpack_from("<H", h, 18)
if machine != 183:  # EM_AARCH64
    raise SystemExit(f"ERROR: Stockfish ELF machine {machine} != EM_AARCH64 (183)")
PYELF

cp "$BIN" "${DEST_DIR}/libstockfish.so"
chmod 0755 "${DEST_DIR}/libstockfish.so" 2>/dev/null || true
test -s "${DEST_DIR}/libstockfish.so"
echo "Verified Stockfish installed: ${DEST_DIR}/libstockfish.so"
