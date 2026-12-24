# TimeCapsule — Native Android Application

**Tagline:** *Some places hold stories. Some stories deserve to be found.*

TimeCapsule is a native Java + XML Android application built with MVVM, Firebase (Auth, Firestore, Storage, Cloud Functions), Google Maps SDK, Fused Location Services, CameraX + ML Kit QR Scanning, ZXing QR Generation, and SQLite offline draft persistence.

---

## Setup Instructions

### 1. Android Studio & Secrets Configuration
1. Open the project root (`timecapsule-mad`) in **Android Studio** (JDK 17, AGP 8.5.2, compileSdk 34).
2. Create a Firebase project in the Firebase Console, register Android app `com.timecapsule.app` (and `com.timecapsule.app.debug` for debug builds), download `google-services.json`, and place it at `app/google-services.json` (see `app/google-services.json.template`).
3. Copy `local.properties.example` to `local.properties` and set your Google Maps Android API key:
   ```properties
   MAPS_API_KEY=YOUR_ACTUAL_GOOGLE_MAPS_API_KEY
   ```

### 2. Firebase Backend Deployment
1. Enable **Email/Password** in Firebase Authentication.
2. Create **Cloud Firestore** and **Firebase Storage** buckets.
3. Deploy rules, indexes, and Cloud Functions:
   ```bash
   cd functions && npm install && cd ..
   firebase deploy --only firestore:rules,firestore:indexes,storage:rules,functions
   ```
4. *(Optional)* Seed the fictional Mumbai demonstration memories and trails:
   ```bash
   GOOGLE_APPLICATION_CREDENTIALS=./serviceAccountKey.json node firebase/seed-mumbai-data.js
   ```

### 3. Build & Run Tests
- **Cloud Functions geo unit tests** (Node 18+):
  ```bash
  node --test functions/test/geo.test.js
  ```
- **Android unit tests & Debug APK** (in Android Studio or terminal with JDK/Android SDK):
  ```bash
  ./gradlew testDebugUnitTest assembleDebug
  ```

---

## Key Modules
- `presentation/splash`, `onboarding`, `auth`, `main` — Entry, 3-slide onboarding, Firebase Auth, and 5-tab navigation shell.
- `presentation/discover` — Editorial discovery feed with search, category chips, Memory Trails, and geohash + Haversine nearby queries.
- `presentation/map` — Google Maps SDK with locked/unlocked markers, list/map toggle, and capsule preview sheet.
- `presentation/create` — Multi-section capsule creation with CameraX/FileProvider, Gallery picker, GPS capture, and SQLite offline drafts.
- `presentation/memory` — Locked vs. Unlocked states, GPS proximity unlock, QR seal unlock, save, report, edit, and delete.
- `presentation/scanner` — CameraX + ML Kit QR scanner with flashlight toggle and ZXing QR seal display.
- `presentation/archive` & `profile` — Created/Saved/Unlocked tabs, offline draft retry/delete, and archivist settings.
