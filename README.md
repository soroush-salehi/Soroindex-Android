# Soroindex Android 1.1

Copy app/ and gradle.properties into the repository root. Keep the working GitHub Actions workflow or use the one included here. Build with JDK 17, Gradle 8.9 and SDK 35. Debug builds are for testing. Use the same signing key to install updates over existing builds. Back up local data before removing any installation.

Deploy the companion web patch at https://app.sorodev.ir/ first. The trusted origin comes from MainActivity.home. Keep trusted() in sync if moving domains. Requires an up-to-date Android System WebView with WEB_MESSAGE_LISTENER. Admin notices are delivered while the app is visible. Price alerts and market reports have a separate toggle. No background push service.

Check the first launch prompt, deny once, reopen, open the bell, enable notifications and send a test. Test Android 8–12 and 13+ separately.
