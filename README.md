# Soroindex Android 2.0.1

Android 8+ native Kotlin application for https://web.soroindex.ir/.
Based on version 1.1 from commit 2aad9c3 of soroush-salehi/Soroindex-Android.
The application ID remains `ir.soroindex.app`. Version code is 4.

## امکانات
- نمایش تمام فضای اپ به وب‌اپ؛ نوار تنظیمات، دکمه رفرش، وضعیت آنلاین و تست اعلان بومی نسخه ۲.۰ حذف شدند.
- پنجره اختصاصی رضایت اعلان با رنگ‌بندی تیره و فیروزه‌ای، دکمه فعال‌سازی و گزینه فعلاً نه.
- اندروید ۱۳ به بعد پس از تأیید کاربر دیالوگ مجوز سیستم‌عامل را باز می‌کند؛ ظاهر آن در اختیار اندروید است.
- تلاش خودکار پس از بازگشت شبکه و نمایش دکمه تلاش دوباره فقط هنگام خطا.
- حفظ امنیت WebView، دامنه HTTPS، شناسه و کانال اعلان نسخه قبلی.
- در نصب‌های قبلی، انتخاب اعلان حفظ می‌شود. در صورت غیرفعال بودن اعلان، دکمه موجود اعلان در وب‌اپ (اگر با SoroAlerts یکپارچه شده باشد) می‌تواند پنجره جدید را باز کند.

## Build
Use JDK 17, Android SDK 35, Gradle 8.9.
The GitHub Actions workflow runs lint and builds a debug APK on main and PRs.
Open the Actions run, then download the artifact named Soroindex-Android-2.0.1.
Locally: `gradle lintDebug assembleDebug`. Output:
`app/build/outputs/apk/debug/app-debug.apk`.

A debug APK uses a debug signing key. An update to an already installed copy
requires the same signing certificate; otherwise Android requires uninstalling
the old copy (back up local data first). For production, create a release signing
configuration using the existing release key and GitHub encrypted secrets, not
tracked credentials. This source archive does not include signing keys.

## Website notification integration

The bridge from v1.1 is still called `SoroAlerts`. It accepts messages only from
the main frame of https://web.soroindex.ir. The website needs to explicitly
integrate it; Android WebView does not implement browser Web Push in the
same way as Chrome. The app does not pretend a Web Push subscription succeeded.

Example for the website's real existing notification button:
```js
if (window.SoroAlerts) {
  window.SoroAlerts.onmessage = event => {
    // Update the actual settings UI from event.data ("on" / "off").
  };
  window.SoroAlerts.postMessage(JSON.stringify({action: "status"}));
}
```
On a click to activate notifications:
```js
if (window.SoroAlerts) {
  window.SoroAlerts.postMessage(JSON.stringify({action: "settings"}));
}
```
On receiving an actual alert from the existing authorized application API,
while the WebView is active, use:
```js
window.SoroAlerts?.postMessage(JSON.stringify({
  action: "show", body: alert.body, tag: String(alert.id)
}));
```
The web app should listen for `soro-refresh` and recheck status on return
from Android settings. Browser users should continue using the existing web
push flow, not this Android-only bridge. Real background push while the app is
closed requires server integration (e.g. Firebase Cloud Messaging with the
Android package configuration, backend token registration and sending).
No Firebase configuration, background push, or server changes are included.

## Device and CI checklist (not yet run)
- Android 8–12: decline the consent dialog, request again from the integrated website button,
  send a real test notification from the web app, disable the Android channel.
- Android 13+: deny then enable OS notification permission, test again.
- Confirm successful login, dashboard, real web alerts after integration;
  note cookies from the old domain are not transferable.
- Airplane mode and reconnection, TLS certificate errors, HTTP 5xx,
  hardware back, rotate the screen, return from Android settings.
- Verify the full web content area is visible with no Android toolbar.
- Verify branded consent and the system permission confirmation are both readable;
  test the secondary button, back, rotation, and returning from settings.
- Verify external links open only outside the app with user intent.
- Verify notification handling on a physical Android device.
