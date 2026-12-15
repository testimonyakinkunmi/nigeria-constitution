# Constitution NG

Offline-first Android civic utility for the **Constitution of the Federal Republic of Nigeria 1999 (as altered)** built with Kotlin, Jetpack Compose, Material Design 3, and Room FTS4.

## Content Scope & Legal Cutoff

- **Packaged Text:** All 8 Chapters, 328 non-schedule sections (`1–320` plus `16A`, `225A`, `254A–254F`), and 7 Schedules (`335` total units) verified through the **1st–5th Alterations (17 March 2023)**, plus 25 situational *Know Your Rights* cards and the Amendment Timeline. See [`CONTENT.md`](CONTENT.md).
- **Sixth Alteration (2026) Notice:** The State Police Alteration Act was assented on 8 December 2026, while the finalized Official Gazette PDF is pending publication. Affected sections show an inline cutoff banner in the Reader and `Gazette Pending` status in the Amendment Timeline.
- **Updates Model:** Content updates ship exclusively as signed app updates (Google Play and universal APK re-share). There is no background update polling or server push.

## Versioning Scheme

- `versionCode`: `MAJOR * 10000 + MINOR * 100 + PATCH` (e.g., `1.0.0` = `10000`, `1.0.1` = `10001`).
- `versionName`: Semantic version (`1.0.0`).

## Generating an Upload Keystore (Never Commit to Git)

Generate your release upload keystore locally outside the repository:

```bash
keytool -genkeypair -v \
  -keystore ~/constitution-ng-upload.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias upload
```

Export signing environment variables before running `./gradlew :app:assembleRelease`:

```bash
export KEYSTORE_PATH="$HOME/constitution-ng-upload.jks"
export STORE_PASSWORD="<your-store-password>"
export KEY_PASSWORD="<your-key-password>"
```

## AdMob Test-to-Production Workflow

Debug builds default to official Google AdMob test IDs (`ca-app-pub-3940256099942544~3347511713` and corresponding test unit IDs). Never ship a release build with test IDs.

Set the following environment variables (or GitHub Actions repository secrets / AI Studio Secrets panel) for release builds:

- `ADMOB_APP_ID`
- `ADMOB_INTERSTITIAL_ID`
- `ADMOB_REWARDED_ID`
- `ADMOB_REWARDED_INTERSTITIAL_ID`
- `ADMOB_NATIVE_ID`

Run `./gradlew :app:verifyReleaseAdIds` with `VERIFY_PROD_AD_IDS=true` (enforced automatically in `.github/workflows/android-release.yml`) before shipping.

## Pre-Play Release Checklist (Owner Action Required)

1. **AdMob Console:** Register production AdMob App ID and 4 ad unit IDs (Interstitial, Rewarded, Rewarded Interstitial, Native Advanced), plus configure UMP consent message and upload `app-ads.txt`.
2. **Privacy Policy URL:** Publish a public Privacy Policy covering AdMob / Google UMP disclosures and non-personalized ads toggle, and add its URL to the Play Console Store Listing and About screen.
3. **Human Legal Review:** Have a qualified Nigerian legal practitioner review and sign off on all 25 *Know Your Rights* plain-English cards in `core/data/src/main/assets/rights_cards.json` against the verbatim sections.
4. **Device & Offline QA:** Verify cold start `< 2s` and jank-free scrolling on a physical 2 GB RAM Android device in Airplane Mode, and test real Google test ad rendering + 24h ad-free reward flow online.
