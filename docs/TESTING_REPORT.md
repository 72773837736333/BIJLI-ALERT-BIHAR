# Testing Report — Bijli Alert Bihar (18 Scenarios)

## Automated Unit Test Coverage (`app/src/test/java/com/bijlialert/bihar/BijliAlertScenariosTest.kt`)

| # | Scenario | Automated Test Method | Verification Scope |
|---|---|---|---|
| 1 | New Consumer Number registration | `scenario01_newConsumerNumberRegistration` | Format validation (8–16 digits), save, masking (`XXXXXX4756`) |
| 2 | Consumer Number editing | `scenario02_consumerNumberEditing` | In-place account update & nickname edit |
| 3 | Successful portal login & extraction | `scenario03_successfulPortalLoginExtraction` | Mock portal DOM JSON -> `VerifiedPortalData` (balance, consumption, recharge row) |
| 4 | Negative balance detection | `scenario04_negativeBalanceDetection` | `< 0.0` live -> `NEGATIVE`; unverified -> `UNKNOWN` |
| 5 | Positive balance detection | `scenario05_positiveBalanceDetection` | `> 0.0` live -> `POSITIVE` |
| 6 | Zero balance | `scenario06_zeroBalanceDetection` | `0.0` live -> `ZERO` |
| 7 | Automatic Hindi voice alert | `scenario07_automaticHindiVoiceAlert` | Triggers TTS, schedules reminder, fires negative notification |
| 8 | Automatic voice stop after recharge | `scenario08_automaticVoiceStopAfterVerifiedRecharge` | Stops TTS, cancels reminders, clears alert, fires cleared notification |
| 9 | Manual CHUP KAREIN | `scenario09_and_10_manualChupKareinAndNotificationSilence` | Stops TTS, persists mute, preserves true negative status |
| 10 | Notification silence action | `scenario09_and_10_manualChupKareinAndNotificationSilence` | Routes via `NotificationActionReceiver` -> `onEmergencySilence()` |
| 11 | Manual unmute | `scenario11_manualUnmuteReenablesVoice` | Clears manual mute and resumes Hindi alert when still negative |
| 12 | Phone unlock refresh | `scenario12_phoneUnlockRefreshAndCooldown` | Triggers sync on unlock and enforces cooldown window |
| 13 | Background monitoring | `scenario13_backgroundMonitoringSchedule` | Enforces Android 15-min minimum interval |
| 14 | Internet disconnection | `scenario14_internetDisconnectionPreservesAlert` | Retains active negative alert; never stops voice on offline error |
| 15 | Expired portal session | `scenario15_expiredPortalSessionDetected` | Detects login form (`LoginRequired`) and retains active negative alert |
| 16 | Device restart | `scenario16_deviceRestartRestoresSchedule` | `onDeviceBootCompleted()` restores WorkManager periodic sync |
| 17 | Duplicate alert prevention | `scenario17_duplicateAlertPrevention` | Suppresses repeated announcements inside reminder interval |
| 18 | Historical report generation | `scenario18_historicalReportGeneration` | CSV export with masked CA number and zero fabricated fields |

## Execution Environment Note
The authoring sandbox contains OpenJDK 17 without the Android SDK or Maven internet access, so `./gradlew testDebugUnitTest`, `assembleDebug`, and `assembleRelease` have **not** been executed in the sandbox. Run them via **Android Studio** or the included **GitHub Actions workflow (`.github/workflows/build-apk.yml`)** to generate the live JUnit HTML test report and compiled APKs.
