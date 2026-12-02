# Play Qwink (Android User App)

Native Android app (`com.playqwink.free`) built with Kotlin, Jetpack Compose, Material 3, Hilt, and Firebase (Auth + Realtime Database on the Spark free plan).

## Stack & Versions
- **Gradle:** 8.11.1 (via `gradle/actions/setup-gradle` in CI)
- **JDK:** 17
- **AGP:** 8.7.3 (`minSdk = 33`, `targetSdk = 35`, `compileSdk = 35`)
- **Kotlin / Compose Compiler:** 2.1.0 (`org.jetbrains.kotlin.plugin.compose`)
- **KSP:** 2.1.0-1.0.29
- **Compose BOM:** 2025.02.00
- **Firebase BOM:** 33.9.0 (`firebase-auth`, `firebase-database`)
- **Hilt:** 2.54 | **Navigation Compose:** 2.8.8 | **Coil:** 2.7.0 | **OkHttp:** 4.12.0

## Firebase Setup (Spark Plan)
1. Enable **Google** and **Email/Password** providers in Firebase Authentication.
2. Add your release keystore **SHA-1** and **SHA-256** fingerprints in **Project Settings → Your Apps → Play Qwink**.
3. Download the updated `google-services.json` and place it at `app/google-services.json` (this file is gitignored; do not commit it to a public repo, or add it locally before pushing/releasing).
4. Create a **Realtime Database** (`https://playqwink-default-rtdb.firebaseio.com`) and publish `database.rules.json`.
5. Seed `/adminWhitelist/{adminUid}: true` for `officialshahid156@gmail.com` (`7iB7TJMNyINCuLYW16vGK5rNnwq2`).

## Spark Plan Security Note
Because Firebase Spark does not include Cloud Functions, balance updates are protected using RTDB transactions, immutable ledger writes, one-time claim nodes (`/promoUse`, `/quizProgress`), device locks (`/deviceLocks`), and strict `database.rules.json` validation. Client-side anti-cheat (device lock, root/emulator/VPN checks) complements these rules, though true server-side verification requires Cloud Functions on Blaze.

## Adding HTML Games
1. Place game files at `app/src/main/assets/games/<gameId>/index.html`.
2. Add the game metadata under `/games/<gameId>` in RTDB (`name`, `iconUrl`, `assetPath`, `rewardCoins`, `dailyCap`, `enabled`).
3. Enable `/config/features/games = true` from the Qwink Panel admin dashboard.
4. Games communicate scores via `window.QwinkBridge.reportScore(score)` and `window.QwinkBridge.gameOver(score)`.

## Publishing App Updates
1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Commit, tag (`git tag v1.0.1`), and push (`git push origin v1.0.1`).
3. Copy the GitHub Release `.apk` asset URL into `/config/update` (`latestVersionCode`, `latestVersionName`, `apkUrl`, `releaseNotes`, `forceUpdate`).
