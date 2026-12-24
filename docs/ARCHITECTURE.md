# TimeCapsule Architecture & Security Design

## 1. System Architecture (MVVM + Repository Pattern)

```mermaid
flowchart TD
    UI["Activities & Fragments (ViewBinding)"] --> VM["ViewModels (LiveData)"]
    VM --> REPO["Repositories (Auth, Memory, Draft)"]
    REPO --> LOCAL["SQLiteOpenHelper (DraftDao)"]
    REPO --> REMOTE["FirebaseDataSource"]
    REMOTE --> AUTH["Firebase Auth"]
    REMOTE --> FS["Cloud Firestore"]
    REMOTE --> ST["Firebase Storage"]
    REMOTE --> FN["Cloud Functions (Node.js)"]
    FN --> FS
```

## 2. Firestore Collections & Privacy Isolation

- `users/{userId}` — owner-only read/write.
- `memories/{memoryId}` — public metadata + geohash + coordinates. Private memories are only readable by `creatorId`.
- `memoryContent/{memoryId}` — protected story text and image paths. Never publicly readable; only readable by `creatorId` or users with a verified `memoryUnlocks/{uid}_{memoryId}` document.
- `memoryUnlocks/{uid}_{memoryId}` — written exclusively by Cloud Functions (`unlockMemoryByGps` / `unlockMemoryByQr`).
- `memoryQrTokens/{tokenHash}` — server-only SHA-256 hashes of opaque `TCQR:<token>` codes.
- `savedMemories/{uid}_{memoryId}` — user's bookmarked capsules.
- `memoryTrails/{trailId}` — curated ordered memory lists.
- `reports/{reportId}` — moderation reports.

## 3. Unlock Engine

1. **GPS Proximity Unlock (`unlockMemoryByGps`)**:
   - Client sends `memoryId`, `latitude`, `longitude`, `accuracyMeters`.
   - Server validates `accuracyMeters <= 150m` and Haversine `distance <= unlockRadius` (default 100m).
   - Note: Standard client GPS is prototype-level presence verification and cannot prevent OS-level location spoofing.
2. **QR Seal Unlock (`generateQrToken` & `unlockMemoryByQr`)**:
   - Creator generates an opaque random token (`TCQR:<48-char-hex>`).
   - Server stores only the SHA-256 hash in `memoryQrTokens`, enforces rate limiting (10 attempts/min/user), and checks `visibility` so QR cannot bypass private memory restrictions.
