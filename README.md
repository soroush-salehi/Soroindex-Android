# SoroIndex Android 1.3.0

A minimal native Android WebView for https://web.soroindex.ir/ with optional native notifications while the app is active. No new native menu or unnecessary permissions.

- Application ID: `ir.soroindex.app`
- Version name: `1.3.0`; version code: `7` (higher than 2.0.3's code 6)
- Min SDK: 26; compile/target SDK: 35
- Java 17, Gradle 8.9, AGP 8.7.3, Kotlin 2.0.21

## Build a signed APK in GitHub Actions

1. Replace the previous project files in the repository root, including `.github/workflows/build.yml`. Remove obsolete alternative Android build workflows if present. Keep the existing repository secrets; do not commit a signing key.
2. In Settings → Secrets and variables → Actions, confirm the four repository secrets exist: `SORO_KEYSTORE_BASE64`, `SORO_STORE_PASSWORD`, `SORO_KEY_ALIAS`, `SORO_KEY_PASSWORD`.
3. Open Actions → Build Android → Run workflow → main. The workflow runs manually on main only. The first build checks the key and builds a release APK, then verifies its signature, package, version, and permissions. It uploads the signed APK and SHA-256 checksum, then runs lint and uploads its report. If lint fails, review and resolve the report before public release.
4. Download `SoroIndex-1.3.0-Release` from Artifacts and extract `SoroIndex.apk`.
5. Test the APK on a real device; never distribute an untested build. To preserve update compatibility, always reuse the same release signing key. If desired, set repository variable `SORO_CERT_SHA256` to your confirmed release certificate SHA-256 digest from SIGNATURE.txt to prevent accidentally changing the key in future builds.

If you have never created a release key, use Java `keytool -genkeypair -v -keystore "$HOME/soroindex-release.jks" -storetype PKCS12 -alias soroindex -keyalg RSA -keysize 2048 -validity 10000`. Save the key and password offline. On Linux, `base64 -w 0 "$HOME/soroindex-release.jks"` generates the value for SORO_KEYSTORE_BASE64. Do not paste the key or passwords into source, chat, or public logs. For a PKCS12 key created this way, store and key passwords are the same. If a release key already exists, do NOT generate a new one.

## Installation / Google Play Protect

A signed release is not a guarantee of acceptance by Play Protect. Submit the verified release for review if Google incorrectly blocks it: https://support.google.com/googleplay/android-developer/contact/protectappeals . Do not disable protection. A previously installed debug APK or differently signed release may prevent updating. Back up local data before considering removing an incompatible test installation. Do not change package ID or signing key to circumvent warnings. The actual cause of a failed install is determined by the full Android installer error.

If GitHub reports exit code 1, expand the red step and copy the first actual error (e.g. `What went wrong`, compiler `e:`, or `::error::`), not just the last line. Never share secret values.

The current package was statically reviewed; Android compilation and real device testing must be completed in GitHub/on-device. Background push while the app is closed is not implemented.
