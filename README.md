# Bijli Alert Bihar (SBPDCL Smart Prepaid Meter Monitor)

A production-structured Android application built with **Kotlin, Jetpack Compose, Material 3, Room, DataStore, Android Keystore, WorkManager, TextToSpeech, NotificationManager, and hardened WebView** for monitoring Bihar **SBPDCL Smart Prepaid Electricity Meter** balances through the official consumer portal—without requiring any paid or third-party API key.

## Key Capabilities

- **Official Portal Integration (No API Bypass)**: Integrates `https://biharbijlismartmeter.edfeesl.com/portal/` and `https://www.sbpdcl.co.in/` via a domain-locked Android WebView. Users complete login, OTP, and CAPTCHA manually. Never reverse-engineers private APIs or fabricates balances.
- **Android Keystore Security**: Consumer numbers and account details are encrypted locally with hardware-backed AES-256-GCM (`KeystoreCryptoManager`). No consumer data is sent to any third-party server.
- **Smart Hindi Voice Alerts**: Announces negative balances in Hindi (`"सावधान! आपका बिजली बैलेंस माइनस में हो गया है। कृपया जल्द से जल्द रिचार्ज करें।"`) with configurable reminder intervals, Hindi voice selection, volume control, and duplicate-alert prevention.
- **Automatic Voice Stop**: Stops active TTS and cancels pending reminders **only** when a verified live non-negative (`POSITIVE` or `ZERO`) balance update is received, then displays `"आपका बिजली बैलेंस अपडेट हो गया है। अब कोई रिचार्ज अलर्ट नहीं है।"`. Never stops on network loss, expired session, or unknown status.
- **Emergency `CHUP KAREIN` Button**: Large dashboard button + Notification action that silences TTS immediately and persists a manual mute state without altering the true balance, paired with a dedicated `UNMUTE / VOICE ON` control.
- **Automatic Monitoring**: WorkManager periodic sync (15+ minutes, restored on reboot via `BootReceiver`) + cooldown-gated phone unlock trigger (`UnlockReceiver` for `ACTION_USER_PRESENT`) + single-flight deduplication.
- **History & Reports**: Room-backed recharge history and daily snapshots with date/type filters and native **PDF** & **CSV** export via `FileProvider`.

## Building Debug & Release APKs

### Option 1: GitHub Actions (Recommended — Zero Local SDK Setup)
1. Push this repository to GitHub.
2. Open the **Actions** tab and run **Build Bijli Alert Bihar APKs** (triggers automatically on push).
3. Download **BijliAlertBihar-Debug-APK**, **BijliAlertBihar-Release-APK**, and **unit-test-report** from the workflow artifacts.
4. For signed Release APKs, add repository secrets: `RELEASE_KEYSTORE_PATH`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD`.

### Option 2: Android Studio (JDK 17, Compile SDK 35)
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew assembleRelease
```

## Documentation Index
- [Hindi Installation & Usage Guide](docs/INSTALLATION_HINDI.md)
- [Official Portal Integration Documentation](docs/PORTAL_INTEGRATION.md)
- [Testing Report (18 Scenarios)](docs/TESTING_REPORT.md)
- [Known Limitations](docs/KNOWN_LIMITATIONS.md)
