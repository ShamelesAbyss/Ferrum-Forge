# Reproducible Android release preparation

This work does not replace or re-sign any public v1.0.0 Ignition artifact.

An independent build at the original release commit matched 147 of 149 APK
entry payloads. The only payload differences were two 20-byte ELF build IDs;
the corresponding arm64-v8a and x86_64 library bytes were otherwise identical.
Clang now maps build, checkout, sysroot and fetched WAMR paths to fixed
locations. The release signing script preserves the ZIP alignment it checks.
The signing certificate, key custody, and release gates remain unchanged.

The Android reproducibility workflow builds the exact same tree in different
checkout paths with task build caching disabled, using the pinned Android
toolchain. It compares the entire unsigned APK and reports differing entries.
This is one controlled test, not F-Droid certification. Before a catalog
submission, build on the actual F-Droid-compatible toolchain, copy the
developer signature without a private key, independently verify the rebuilt
package, and clear policy and artwork gates.
