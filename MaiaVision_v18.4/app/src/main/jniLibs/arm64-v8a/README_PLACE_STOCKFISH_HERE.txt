Place your compiled Android ARM64 Stockfish executable in this directory and rename it to:

    libstockfish.so

Android 10+ (W^X policy) prohibits executing binaries from /assets or /data/data/<pkg>/files.
Packaging Stockfish as `app/src/main/jniLibs/arm64-v8a/libstockfish.so` with
`android:extractNativeLibs="true"` and `jniLibs.useLegacyPackaging = true` ensures Android
extracts it into `applicationInfo.nativeLibraryDir` with executable permissions.

(Delete or ignore this .txt note — Gradle only packages `.so` files from jniLibs.)
