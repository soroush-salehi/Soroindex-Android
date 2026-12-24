# SoroIndex Android 2.0.3

Android 8+ (minSdk 26), targetSdk 36. Application ID: `ir.soroindex.app` (unchanged). Launcher name: `SoroIndex`. Release APK: `SoroIndex.apk`.

## Build on GitHub

1. Extract this archive into the existing repository root, replacing the existing files. Include `.github/workflows/build.yml` and `scripts/`. Do not upload a keystore or password.
2. Keep the **same release signing key** and the four existing GitHub Actions secrets: `SORO_KEYSTORE_BASE64`, `SORO_STORE_PASSWORD`, `SORO_KEY_ALIAS`, `SORO_KEY_PASSWORD`. Do not regenerate a key for every build. If you have never made a release key, create it locally using `keytool -genkeypair -v -keystore "$HOME/soroindex-release.jks" -storetype PKCS12 -alias soroindex -keyalg RSA -keysize 2048 -validity 10000`, and keep an encrypted backup. The Base64 content (`base64 -w 0 "$HOME/soroindex-release.jks"` on Linux) is a secret, not a public key.
3. Optional but strongly recommended: GitHub Settings > Secrets and variables > Actions > Variables: create `SORO_CERT_SHA256` with the **confirmed existing release certificate** SHA-256 fingerprint (not the APK file hash). Obtain it from a known good previous signed release using `apksigner verify --print-certs previous.apk`. On the first release, compare the fingerprint with your local key before setting the variable. The build rejects mismatches when this variable is configured.
4. Actions > Build Android > Run workflow > main. Leave `smoke_test` enabled to test clean install and launch. The automatic push check only builds debug internally; it never publishes a debug artifact.
5. Download artifact `SoroIndex-2.0.3-Release`, extract it, and use `SoroIndex.apk`. `SIGNATURE.txt`, `APK-INFO.txt`, `PERMISSIONS.txt`, and `SHA256SUMS.txt` are diagnostic evidence. The AAB is separate, for store submissions, not direct installation.
6. Download `SoroIndex-Install-Diagnostics` if the emulator job fails. The emulator test checks installation and launch, not Play Protect reputation, upgrading over every previous APK, or all in-app features.

## Existing installations

Android requires compatible signing certificates for updates. The application ID is intentionally unchanged. If the previous install was debug-signed, or signed with a different key, the new release cannot update it directly. Prefer rebuilding with the original release key when available. Otherwise back up/export any data and confirm account credentials before uninstalling the old app and trying a clean installation; uninstalling deletes local app data. Never uninstall an existing copy without checking that data is recoverable.

On an authorized test device, `adb install -r SoroIndex.apk` can reveal the installation error, e.g. `INSTALL_FAILED_UPDATE_INCOMPATIBLE` (signatures), `INSTALL_FAILED_VERSION_DOWNGRADE` (version), or `INSTALL_FAILED_OLDER_SDK` (OS below minimum). Keep Play Protect enabled; ADB is for diagnosis, not for evading protection. A fresh AOSP/Google APIs emulator is not equivalent to a phone with Play Protect.

## Google Play Protect

The screenshot warning about a developer not seen before is not proof of malware, nor proof of safety. A release signature does not guarantee removal. Submit the exact signed release for review if incorrectly flagged: https://support.google.com/googleplay/android-developer/contact/protectappeals . Official developer verification: https://developer.android.com/developer-verification . Do not rotate signing keys to avoid warnings or ask users to disable scanning.

## Security and behavior

Only Internet, network status and notifications permissions are explicitly declared; AndroidX may add its own signature-only receiver permission. WebView only accepts the trusted HTTPS site for main-frame navigation, cancels SSL errors, disables file/content access and debugging, and uses an origin-restricted notification bridge. Notifications are generated during use; no background push service is included. The UI stays without a native top menu. Android 15+ system bar, cutout and keyboard insets are accounted for. The signed release build, lint and emulator test must actually run in GitHub; no Android SDK is installed in the editing environment.
