# TimeCapsule Architecture & Security Design (Supabase Backend)

## 1. System Architecture (MVVM + Repository Pattern)

```mermaid
flowchart TD
    UI["Activities & Fragments (ViewBinding)"] --> VM["ViewModels (LiveData)"]
    VM --> REPO["Repositories (Auth, Memory, Draft)"]
    REPO --> LOCAL["SQLiteOpenHelper (DraftDao)"]
    REPO --> REMOTE["SupabaseClient (OkHttp + Gson)"]
    REMOTE --> AUTH["Supabase Auth (GoTrue JWT)"]
    REMOTE --> DB["PostgreSQL + RLS + RPCs"]
    REMOTE --> ST["Supabase Storage (memory-photos)"]
```

## 2. PostgreSQL Tables & Row-Level Security (RLS)

- `profiles` — owner-only read/write (`auth.uid() = user_id`).
- `memories` — public metadata + coordinates; `PRIVATE` memories are readable only by `creator_id`.
- `memory_content` — protected story text & image paths; readable only by `creator_id` or users with a row in `memory_unlocks`.
- `memory_unlocks` — written exclusively by `SECURITY DEFINER` RPCs (`unlock_memory_by_gps`, `unlock_memory_by_qr`).
- `memory_qr_tokens` & `qr_rate_limits` — server-only tables with RLS enabled and no client policies.
- `saved_memories`, `memory_trails`, `reports` — scoped via RLS.
