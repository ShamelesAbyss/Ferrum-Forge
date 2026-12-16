# Ascendancy release qualification and recovery

The Ascendancy workflow is manually dispatched from the exact qualified main commit, with publication disabled unless explicitly selected. Merge or squash normally: commit text is not part of qualification. Enter the full 40-character main SHA, which must match both the dispatch event SHA and the current remote main tip. The exact commit needs successful main-push Android CI and reproducibility runs, v1.2.0/code 4, and matching release notes. A PR build uses a fixture certificate; green PR checks do not qualify the production signer or prove a signed upgrade. Run qualification first. Check the owner-signed emulator gate against the published Quicksilver APK and inspect the same run's APK/checksum. Do not describe the gate as passed until it actually runs and passes.

Normal publication refuses an existing tag, release or draft. To recover an interrupted publication, do not delete or retarget a tag, overwrite an asset, or rebuild a candidate and pretend it was the exact verified APK:

1. Identify the exact qualified SHA and same attempt's owner-signed artifact. Verify there was a successful signed emulator job, then verify the artifact's checksum, package/version and pinned owner signer.
2. Verify the annotated tag peels to that SHA. If the tag points elsewhere, stop. If it does not exist and publication never began, use the normal qualification-and-publish workflow. If it exists with the correct SHA, check for a matching release including drafts.
3. If the tag is correct and no release record exists, create a draft against that existing tag with `gh release create --verify-tag --draft` and notes from the exact SHA. Otherwise reuse the matching draft. Verify any assets already uploaded, upload only missing ones and stop if any byte differs. If already public, perform readback only.
4. Download both draft assets, compare with the exact qualified artifact, then publish the same draft and verify anonymous APK/checksum, signer and tag again. If qualified evidence has expired or conflicts, keep the release on hold.

The pinned Quicksilver APK SHA-256 matches GitHub's v1.1.0 release asset digest and the published checksum manifest.
