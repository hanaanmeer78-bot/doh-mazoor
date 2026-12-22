# Google Play Store Publishing Guide — DOH MAZOOR

This project is ready to upload to the **Google Play Store** (`com.dohmazoor.app`, `v1.0.3`). Because Play Console requires **your own verified Google Play Developer account** (one-time \$25 USD fee) and identity checks, the final upload and submit click must be done inside your Play Console.

## Ready-to-Upload Store Assets
- **Package / Application ID**: `com.dohmazoor.app` (finalized — cannot be changed after first upload)
- **App Icon (512×512 PNG)**: `playstore-assets/play_store_icon_512.png`
- **Feature Graphic (1024×500 PNG)**: `playstore-assets/feature_graphic_1024x500.png`
- **Privacy Policy HTML Page**: `docs/privacy-policy.html`
  - Enable **GitHub Repo → Settings → Pages → Deploy from branch `main`, folder `/docs`**, then paste this URL in Play Console:
    `https://hanaanmeer78-bot.github.io/doh-mazoor/privacy-policy.html`
  - Fallback raw link: `https://raw.githubusercontent.com/hanaanmeer78-bot/doh-mazoor/main/PRIVACY_POLICY.md`

## Copy-Paste Store Listing
- **App name**: `DOH MAZOOR`
- **Short description** (max 80 chars):
  `Create & find trusted local masons, barbers, plumbers & skilled workers fast.`
- **Full description**:
  `DOH MAZOOR helps skilled workers — masons (राजमिस्त्री), barbers (नाई), electricians (बिजली मिस्त्री), plumbers, carpenters, painters, tailors (दर्जी), and mechanics — get discovered effortlessly.`

  `KEY FEATURES:`
  `• Magic AI Auto-Fill: Type one sentence in English or Hindi-transliterated words and build a complete, polished profile in seconds.`
  `• Community Helper Mode: Help a local worker who doesn't have a smartphone get a digital ID card.`
  `• Smart Match Search: Describe what you need (e.g., "mason for tiles under ₹1000" or "wedding haircut at home") and get ranked matches.`
  `• Fair Wage Benchmarks & Profile IQ Score: Transparent pricing guidance in ₹ based on trade and experience.`
  `• Gmail / Phone Login & Guest Mode: Sign in with your phone number or Gmail account, or browse freely as a guest.`
  `• Direct Call, Share & ₹2 UPI Booking Fee: Reach workers directly and confirm agreed jobs transparently via GPay or any UPI app.`

  `Support: hanaanmeer78@gmail.com | +919622470351`
- **Category**: `Lifestyle` or `Business`
- **Contact email**: `hanaanmeer78@gmail.com`
- **Contact phone**: `+919622470351`

## Exact Step-by-Step Play Store Checklist
1. **Register Play Console account**: https://play.google.com/console/signup (\$25 one-time fee, complete ID verification).
2. **Generate your Release Keystore** (keep this `.jks` file **secret & backed up forever** — never commit it to GitHub!):
   ```bash
   keytool -genkey -v -keystore dohmazoor-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias dohmazoor
   ```
3. **Add 4 GitHub Secrets** (Repo → Settings → Secrets and variables → Actions):
   - `KEYSTORE_BASE64` — output of `base64 -w0 dohmazoor-release.jks`
   - `KEYSTORE_PASSWORD` — your keystore password
   - `KEY_ALIAS` — `dohmazoor`
   - `KEY_PASSWORD` — your key password
4. **Build signed `.aab`**: Go to **Actions → Build DOH MAZOOR APK & AAB → Run workflow**, then download **`DOH-MAZOOR-v1.0.3-signed.aab`** from **Artifacts**.
5. **Create app in Play Console**:
   - Name: `DOH MAZOOR`
   - Default language: `English (United States)` or `English (India)`
   - App or Game: `App` · Free or Paid: `Free`
6. **Complete Play Console App Content forms**:
   - **Privacy Policy**: paste the GitHub Pages URL above.
   - **App access**: choose *"All functionality is available without special access"* (users can tap **Skip — Continue as Guest** or enter any demo OTP shown on screen).
   - **Ads**: `No, my app does not contain ads`.
   - **Data safety**: `No data collected or shared` on external servers in v1.0.3 (all data is stored locally on device).
   - **Target audience**: `18 and over` (for service hiring and UPI payments).
   - **Content rating**: Complete questionnaire (no violence/gambling/user-to-user public chat).
   - **Financial features**: App initiates external UPI intent (`upi://pay`) for real-world physical services (not a loan/wallet/crypto app).
7. **Upload Store Graphics**:
   - 512×512 icon + 1024×500 feature graphic + **2–8 phone screenshots** taken from `v1.0.3` (Login, Match, Create, Digital Worker ID, Help).
8. **Closed Testing → Production**:
   - Upload `DOH-MAZOOR-v1.0.3-signed.aab` to **Closed testing** first.
   - New **personal** Play accounts require **at least 12 testers opted in for 14 continuous days** before Google unlocks **Production** release.
9. **Pre-Production Upgrade Tip**:
   - Before scaling publicly, replace the local demo OTP/Gmail login with real **Firebase Auth**, and consider switching from a personal UPI ID (`hanaanmeer78-1@okicici`) to a verified **merchant UPI / payment gateway** (Razorpay, Cashfree, or PhonePe PG) so GPay accepts all intents reliably.
