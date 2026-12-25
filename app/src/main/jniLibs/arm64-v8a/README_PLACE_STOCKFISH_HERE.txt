Official Stockfish ARM64 binary (libstockfish.so) is downloaded automatically by GitHub Actions.

For a verified local copy, run from the project root:
  ./scripts/fetch-stockfish.sh

The script pins Stockfish sf_19, checks the official archive SHA-256, extracts the exact
ARM64 executable, verifies ELF64 AArch64 machine type (EM_AARCH64 = 183), and writes it to:
  app/src/main/jniLibs/arm64-v8a/libstockfish.so

With jniLibs.useLegacyPackaging = true, Android extracts it into nativeLibraryDir where
ProcessBuilder can execute it under Android 10+ W^X rules. Only arm64-v8a is built.
