# TimeCapsule — Native Android Application

**Tagline:** *Some places hold stories. Some stories deserve to be found.*

TimeCapsule is a native Java + XML Android application built with MVVM, **Supabase** (Auth, PostgreSQL, Row-Level Security, Storage, and server-side RPCs on the **$0 free tier with no credit card**), Google Maps SDK, Fused Location Services, CameraX + ML Kit QR Scanning, ZXing QR Generation, and SQLite offline draft persistence.

---

## Setup Instructions (100% Free Tier — No Credit Card)

### 1. Create Your Supabase Project
1. Go to [supabase.com](https://supabase.com/) → **Start your project** (free tier, no credit card required).
2. Create a new project (e.g. `TimeCapsule`).
3. In **Authentication → Providers → Email**, make sure **Email** is enabled. *(Tip: For faster student/demo testing, you can turn off "Confirm email" under Authentication → Providers → Email.)*
4. Open **SQL Editor → New Query**, paste the entire contents of [supabase/schema.sql](supabase/schema.sql), and click **Run**.
5. *(Optional)* Open another **New Query**, paste [supabase/seed_mumbai.sql](supabase/seed_mumbai.sql), and click **Run** to seed the 12 fictional Mumbai/Borivali/Mira Road/Uttan capsules and 4 Memory Trails.

### 2. Configure `local.properties`
Copy `local.properties.example` to `local.properties` in the project root (`d:\timecapusle\timecapsule-mad\local.properties`) and fill in:
1. From **Supabase Dashboard → Project Settings → API**:
   - `SUPABASE_URL` (Project URL, e.g. `https://xyzcompany.supabase.co`)
   - `SUPABASE_ANON_KEY` (`anon` / `public` key)
2. From **Google Cloud Console** (with **Maps SDK for Android** enabled):
   - `MAPS_API_KEY`

```properties
MAPS_API_KEY=YOUR_GOOGLE_MAPS_ANDROID_API_KEY
SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
SUPABASE_ANON_KEY=YOUR_SUPABASE_ANON_KEY
```

### 3. Build & Run in Android Studio
1. Open `d:\timecapusle\timecapsule-mad` in **Android Studio** (JDK 17, AGP 8.5.2, compileSdk 34).
2. Wait for **Gradle Sync** to finish.
3. Select an Android Emulator (API 24+) or physical Android device and click **Run ▶**.
