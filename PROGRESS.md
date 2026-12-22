# DOH MAZOOR — Saved Progress (v1.0.2)

Last saved: 2026-12-22

## App Identity
- **App Name**: `DOH MAZOOR`
- **Package / Application ID**: `com.kaushaliq.app`
- **Version**: `1.0.2` (`versionCode = 3`, `minSdk = 24`, `targetSdk = 35`)
- **Support Email**: `hanaanmeer78@gmail.com`
- **Support Phone**: `+919622470351`
- **Owner UPI ID (₹2 platform fee)**: `hanaanmeer78-1@okicici`

## What's Complete
- **Discover / Match (`DiscoverScreen.kt`)**: Natural-language smart matching supporting English + Hindi transliterated trade terms (`rajmistri`, `nai`, `bijli`, `nal`, `badhai`, `darzi`), budget filters (`under ₹900`), trade chips, bookmark hearts, and match % scores.
- **Create Profile / Helper Mode (`CreateProfileScreen.kt`)**: One-tap Magic AI Auto-Fill (`KaushalIqEngine.kt`), guided form for 8 trades, fair wage indicator in `₹`, Profile IQ ring (0–100), and "Creating for someone else" Community Helper badge.
- **Worker Digital ID & ₹2 UPI Checkout (`WorkerDetailDialog.kt`, `UpiPaymentHelper.kt`)**: Digital ID card, one-tap Call & Share intents, reviews, agreed job amount input, and ₹2 `upi://pay` checkout preferring GPay with fallback to other UPI apps.
- **IQ Stats (`InsightsScreen.kt`)**: Fair Wage Estimator slider, trade coverage bar chart, and Community Helper Leaderboard.
- **Saved (`SavedScreen.kt`)**: Profiles you created (with delete), booking requests with `₹2 Fee` status & UPI ref ID, and bookmarked workers.
- **Help (`HelpDialog.kt`)**: One-tap Email (`mailto:`), Call (`tel:`), Copy buttons, ₹2 fee info, and quick jump to create a profile.
- **Persistence (`WorkerRepository.kt`)**: Local JSON storage (`filesDir/kaushaliq_state.json`).
- **Tests**: `KaushalIqEngineTest.kt` and `UpiPaymentHelperTest.kt` — passing via `gradle testDebugUnitTest`.
- **CI**: `.github/workflows/build-apk.yml` uploads `doh-mazoor-debug-apk` on push.

## Suggested Next Updates
1. Connect Firebase Auth + Firestore (or Supabase) so worker profiles sync live across all phones.
2. Add a merchant UPI / payment gateway webhook (Razorpay, Cashfree, or PhonePe PG) for tamper-proof ₹2 fee verification.
3. Add worker photo uploads (compressed) and voice-to-text input for Magic Auto-Fill.
4. Generate a release keystore (`release.jks`) to build a signed Play Store AAB / release APK (`gradle bundleRelease`).
5. Optionally rename internal package `com.kaushaliq.app` to `com.dohmazoor.app` before publishing to the Play Store.

## How to Resume & Rebuild
```bash
cd /home/antigravity/kaushaliq-android
gradle testDebugUnitTest assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`
