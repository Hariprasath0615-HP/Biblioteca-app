# Bibliotica QA remediation notes

## Changes applied

1. **Academy profile self-escalation closed.** A profile owner can no longer change their own role, approval status, or house assignment through `academy_profiles`. Owner updates are restricted to an explicit allowlist of profile/display and pet presentation fields.
2. **Public profile schema tightened.** `academy_profiles` rejects unknown keys, reducing the risk of accidentally exposing private data through the collection's signed-in read access. The currently used public `department` field remains supported.
3. **Bootstrap God protection centralized.** Admin/librarian marker and academy-profile mutations now protect both users with a `god_accounts` marker and the configured bootstrap God email stored in the user record.
4. **Security regression tests added.** Added tests for self-approval, self-house assignment, unexpected private fields, and bootstrap God protection.
5. **Firestore test automation added.** Added npm scripts/dependencies and CI steps to run Firestore rules tests through the emulator, followed by Android unit tests.
6. **CI signing-key behavior improved.** CI now accepts a stable debug keystore through the `BIBLIOTICA_DEBUG_KEYSTORE_BASE64` GitHub Actions secret. If it is absent, CI warns that the generated temporary key can cause Google Sign-In certificate fingerprint mismatch.
7. **Pet status control made actionable.** The Active chip now triggers the pet's happy reaction rather than having an empty click handler.

## Required GitHub configuration

Create a persistent debug keystore once, register its SHA-1 and SHA-256 fingerprints in the Firebase Android app and Google OAuth configuration, then store its Base64 content in the GitHub Actions secret named `BIBLIOTICA_DEBUG_KEYSTORE_BASE64`.

Do not commit the keystore or its passwords to the repository. The workflow's fallback temporary keystore is only for builds where the secret has not yet been configured; Google Sign-In is not guaranteed in that fallback case.

## Not verified in this environment

- Gradle compilation, APK/AAB assembly, Android unit tests, and device installation: Gradle distribution download was blocked by unavailable network access.
- Firestore emulator tests: npm dependency installation could not complete because package registry access timed out.
- Live Google Sign-In: requires the Firebase/OAuth certificate fingerprints and an actual device/network test.
- UI, accessibility, performance, Android-version compatibility, and all role workflows: require emulator/device testing and real Firebase data.

The fixes are source changes, not a claim that the application has passed release QA. Run the GitHub Actions workflow after pushing these changes and resolve any emulator/build failures before release.
