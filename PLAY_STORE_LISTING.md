# Google Play Store Publishing Guide — DOH MAZOOR

This project includes everything you need to submit **DOH MAZOOR** to the Google Play Store. Because Play Console requires **your own verified Google Play Developer account** (one-time \$25 USD registration) and legal identity checks, the final upload and submit click must be done inside your Play Console.

## Ready-to-Upload Store Assets
All assets were generated from your official logo in `playstore-assets/`:
- **App Icon (512×512 PNG)**: `playstore-assets/play_store_icon_512.png`
- **Feature Graphic (1024×500 PNG)**: `playstore-assets/feature_graphic_1024x500.png`
- **Privacy Policy**: `PRIVACY_POLICY.md`
  - Direct public URL (works once GitHub repo is public):
    `https://raw.githubusercontent.com/hanaanmeer78-bot/doh-mazoor/main/PRIVACY_POLICY.md`
    *(Tip: In GitHub → Settings → Pages, you can also enable GitHub Pages for a clean webpage URL.)*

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
  `• Direct Call, Share & ₹2 UPI Booking Fee: Reach workers directly and confirm agreed jobs transparently via GPay or any UPI app.`

  `Support: hanaanmeer78@gmail.com | +919622470351`
- **Category**: `Lifestyle` or `Business`
- **Contact email**: `hanaanmeer78@gmail.com`
- **Contact phone**: `+919622470351`

## Important Pre-Launch Checklist
1. **Register Play Console account**: Go to https://play.google.com/console/signup (\$25 one-time fee, verify your identity).
2. **Generate your Release Keystore** (keep this file **secret and backed up forever** — never commit it to GitHub!):
   ```bash
   keytool -genkey -v -keystore dohmazoor-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias dohmazoor
   ```
3. **Add GitHub Secrets** (Repo → Settings → Secrets and variables → Actions) so GitHub Actions automatically builds a **signed `.aab` bundle** for Play Store:
   - `KEYSTORE_BASE64` — output of `base64 -w0 dohmazoor-release.jks`
   - `KEYSTORE_PASSWORD` — your keystore password
   - `KEY_ALIAS` — `dohmazoor`
   - `KEY_PASSWORD` — your key password
4. **Download `DOH-MAZOOR-vX.Y.Z-release.aab`** from GitHub Actions → Artifacts (or Releases).
5. **Take 2–4 phone screenshots** on your Android device (Match, Create, Worker Digital ID, Help).
6. **Complete Play Console forms**:
   - **Data safety**: No data collected or shared on external servers in v1.0.1 (stored locally on device).
   - **App access**: All features work without login.
   - **Target audience / Content rating**: General (18+ for hiring/UPI).
   - **Application ID check**: Currently `com.kaushaliq.app` — this **cannot be changed** after your first Play Store upload. Ask if you want it renamed to `com.dohmazoor.app` before uploading!
7. **Closed testing (new personal Play accounts)**: Invite at least **12 testers opted in for 14 continuous days** before Google unlocks Production release.
8. **UPI compliance note**: Real-world physical services (mason/barber bookings) can use UPI outside Play Billing. Before high-volume launch, consider switching from a personal VPA (`hanaanmeer78-1@okicici`) to a verified **merchant UPI / payment gateway** (Razorpay, Cashfree, or PhonePe PG) so GPay accepts all intents reliably.
