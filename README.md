# DOH MAZOOR — Smart Skilled-Worker Profile & Matching Android App

**DOH MAZOOR** is a native **Kotlin + Jetpack Compose (Material 3)** Android app designed to help skilled workers — **masons (राजमिस्त्री), barbers (नाई), electricians (बिजली मिस्त्री), plumbers, carpenters, painters, tailors (दर्जी), and mechanics** — get discovered by letting anyone build a polished, fair-priced digital profile for them in seconds.

**Help & Support Contact**
- Email: `hanaanmeer78@gmail.com`
- Phone: `+919622470351`

## Highlights

- **Magic AI Auto-Fill (`KaushalIqEngine`)**: Type or speak one sentence in English or Hindi-transliterated words (e.g., *"Ramesh, rajmistri in Jaipur, 12 yrs exp, ₹900/day, tile plaster, 9829012345"*). The offline engine extracts name, trade, city, experience, fair rate, phone, skills, and writes a crisp bio.
- **Smart Match Ranking**: Search naturally like *"mason for bathroom tiles under ₹1000"* or *"wedding haircut barber"* — workers are ranked by match score with clear reasoning chips.
- **Helper Mode**: Flag profiles created on behalf of someone without a smartphone to award a Community Helper verification badge and track contributions on the leaderboard.
- **Fair Wage Benchmarks & Profile IQ Ring**: Guides fair daily/visit rates in `₹` based on trade and years of experience, plus tips to reach 100/100 profile strength.
- **Digital Worker ID Card**: One-tap Call (`ACTION_DIAL`), Share (`ACTION_SEND`), Booking Requests, and Community Reviews.
- **Offline-First Storage**: Profiles, bookmarks, bookings, and reviews persist locally in app storage (`filesDir/kaushaliq_state.json`).

## Project Structure

- `app/src/main/java/com/kaushaliq/app/model/Models.kt` — Trades, profiles, reviews, and sample data
- `app/src/main/java/com/kaushaliq/app/intelligence/KaushalIqEngine.kt` — Offline NLP parser, ranking, fair wages, and IQ scorer
- `app/src/main/java/com/kaushaliq/app/data/WorkerRepository.kt` — `StateFlow` + local JSON persistence
- `app/src/main/java/com/kaushaliq/app/ui/` — Material 3 Compose theme, components, and 4 screens (`Match`, `Create`, `IQ Stats`, `Saved`) + `WorkerDetailDialog`
- `app/src/test/java/com/kaushaliq/app/intelligence/KaushalIqEngineTest.kt` — Unit tests for the IQ engine
- `.github/workflows/build-apk.yml` — Automated debug APK build workflow

## Build & Run

### Option 1: Android Studio
1. Open `/home/antigravity/kaushaliq-android` in Android Studio (Koala or newer).
2. Let Gradle sync (JDK 17, Android SDK 35).
3. Run on a connected Android device or emulator.

### Option 2: Command Line (Gradle)
```bash
gradle testDebugUnitTest
gradle assembleDebug
```
The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

### Option 3: GitHub Actions (No local Android Studio needed)
Push this folder to a GitHub repository — the included `.github/workflows/build-apk.yml` workflow automatically runs tests and uploads `kaushaliq-debug-apk` as a downloadable artifact.
