# Owner-managed Ignition signing

Ignition is distributed as a signed APK, not a debug or unsigned artifact. Its app identity is `com.shamelessabyss.ferrumforge`. Android requires the same signing identity for updates. If you signed a Ferrum Forge build that users must upgrade in place, configure **that existing release key**. Do not substitute a new one. Keep a tested private backup of the PKCS#12 file, alias and passwords somewhere you control. Never send these through chat, Git, issues or build artifacts.

## One-time owner setup

On a trusted computer with Python 3, JDK `keytool` and an already authenticated GitHub CLI for the repository owner:

```sh
python tools/configure_release_signing.py --keystore /safe/path/ferrum-forge.p12 --alias ferrum-ignition
```

If there has never been a Ferrum Forge release-signing key, add `--create` to create a dedicated RSA-3072 PKCS#12 key. Choose a new path outside the repository. The script refuses to replace an existing key or signing configuration. It uses GitHub CLI to store a single encrypted Actions secret `FERRUM_APK_SIGNING` and the public certificate fingerprint as repository Actions variable `FERRUM_SIGNING_CERT_SHA256`. Existing keystores remain in place. The script never outputs secret JSON or key bytes.

If provisioning is already complete, only these names and the expected public fingerprint need to be checked; do not retrieve the secret or regenerate the key. The suitable existing secret format is a JSON object containing `pkcs12` (base64 whole file), `alias`, `store_password` and `key_password`. Base64 is **not** encryption; GitHub CLI encrypts the secret before uploading it. The variable is the 64 lowercase hexadecimal characters of the signing certificate's SHA-256 fingerprint.

## Release gate

Run **Ignition release** from `main` only, after its exact Android CI run has passed. The job assembles an unsigned APK on an x86-64 runner, verifies its checksum in a separate signing job, then aligns and signs it with the persistent owner key. It checks the published certificate fingerprint, native ABIs, 16 KiB ELF/ZIP alignment, package/version identity and non-debuggable manifest. Release claims require proof that the exact signed bytes installed and passed device checks. The publisher refuses a pre-existing tag or release. No production key is used by pull request builds.

The release workflow does not use the app's Rust compiler endpoint or its bearer token. These are unrelated credentials. See [Android's signing guide](https://developer.android.com/studio/publish/app-signing) for signer continuity.
