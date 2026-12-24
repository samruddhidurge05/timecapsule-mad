-- TimeCapsule Supabase Schema, RLS Policies, Storage & Unlock RPCs
-- Run this entire script in Supabase Dashboard -> SQL Editor -> New Query

create extension if not exists pgcrypto;

-- 1. Haversine distance helper (meters)
create or replace function public.haversine_meters(
  lat1 double precision,
  lon1 double precision,
  lat2 double precision,
  lon2 double precision
) returns double precision
language sql immutable as $$
  select 6371000.0 * 2.0 * atan2(
    sqrt(
      power(sin(radians(lat2 - lat1) / 2.0), 2) +
      cos(radians(lat1)) * cos(radians(lat2)) *
      power(sin(radians(lon2 - lon1) / 2.0), 2)
    ),
    sqrt(1.0 - least(1.0,
      power(sin(radians(lat2 - lat1) / 2.0), 2) +
      cos(radians(lat1)) * cos(radians(lat2)) *
      power(sin(radians(lon2 - lon1) / 2.0), 2)
    ))
  );
$$;

-- 2. Profiles table
create table if not exists public.profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null,
  email text not null,
  profile_image_path text default '',
  anonymous_display boolean not null default false,
  account_status text not null default 'ACTIVE',
  created_at timestamptz not null default now()
);

alter table public.profiles enable row level security;

create policy "Users can read own profile"
  on public.profiles for select
  using (auth.uid() = user_id);

create policy "Users can insert own profile"
  on public.profiles for insert
  with check (auth.uid() = user_id and account_status = 'ACTIVE');

create policy "Users can update own profile"
  on public.profiles for update
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id and account_status = 'ACTIVE');

-- 3. Memories metadata table (protected story stays in memory_content)
create table if not exists public.memories (
  memory_id uuid primary key default gen_random_uuid(),
  creator_id uuid references auth.users(id) on delete set null,
  creator_display_name text not null default 'Anonymous Explorer',
  title text not null check (char_length(title) between 3 and 120),
  category text not null,
  location_name text not null,
  latitude double precision not null check (latitude between -90 and 90),
  longitude double precision not null check (longitude between -180 and 180),
  visibility text not null check (visibility in ('PUBLIC', 'PRIVATE')),
  unlock_type text not null check (unlock_type in ('GPS', 'QR')),
  unlock_radius integer not null default 100 check (unlock_radius between 25 and 2000),
  cover_image_path text default '',
  is_active boolean not null default true,
  is_demo_data boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_memories_public_active on public.memories (visibility, is_active, created_at desc);
create index if not exists idx_memories_creator on public.memories (creator_id, is_active);

alter table public.memories enable row level security;

create policy "Read public active memories or own memories"
  on public.memories for select
  using (
    auth.uid() is not null and (
      (is_active = true and visibility = 'PUBLIC') or
      creator_id = auth.uid()
    )
  );

create policy "Create own memories"
  on public.memories for insert
  with check (auth.uid() = creator_id and is_active = true);

create policy "Update own memories"
  on public.memories for update
  using (auth.uid() = creator_id)
  with check (auth.uid() = creator_id);

create policy "Delete own memories"
  on public.memories for delete
  using (auth.uid() = creator_id);

-- 4. Protected memory content (never publicly readable)
create table if not exists public.memory_content (
  memory_id uuid primary key references public.memories(memory_id) on delete cascade,
  message text not null,
  image_paths text[] not null default '{}',
  additional_content text default '',
  created_at timestamptz not null default now()
);

alter table public.memory_content enable row level security;

-- 5. Unlock records (written only by SECURITY DEFINER RPCs)
create table if not exists public.memory_unlocks (
  unlock_id text primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  memory_id uuid not null references public.memories(memory_id) on delete cascade,
  unlock_method text not null check (unlock_method in ('GPS', 'QR')),
  unlocked_at timestamptz not null default now()
);

alter table public.memory_unlocks enable row level security;

create policy "Read own unlocks"
  on public.memory_unlocks for select
  using (auth.uid() = user_id);

-- Now add memory_content RLS policies referencing memory_unlocks
create policy "Read content if creator or unlocked"
  on public.memory_content for select
  using (
    exists (
      select 1 from public.memories m
      where m.memory_id = memory_content.memory_id and m.creator_id = auth.uid()
    )
    or exists (
      select 1 from public.memory_unlocks u
      where u.memory_id = memory_content.memory_id and u.user_id = auth.uid()
    )
  );

create policy "Creator manages own content"
  on public.memory_content for all
  using (
    exists (
      select 1 from public.memories m
      where m.memory_id = memory_content.memory_id and m.creator_id = auth.uid()
    )
  )
  with check (
    exists (
      select 1 from public.memories m
      where m.memory_id = memory_content.memory_id and m.creator_id = auth.uid()
    )
  );

-- 6. Server-only QR tokens and rate limits
create table if not exists public.memory_qr_tokens (
  token_hash text primary key,
  memory_id uuid not null references public.memories(memory_id) on delete cascade,
  creator_id uuid not null references auth.users(id) on delete cascade,
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);
alter table public.memory_qr_tokens enable row level security;

create table if not exists public.qr_rate_limits (
  user_id uuid primary key references auth.users(id) on delete cascade,
  attempt_count int not null default 0,
  window_start timestamptz not null default now()
);
alter table public.qr_rate_limits enable row level security;

-- 7. Saved memories
create table if not exists public.saved_memories (
  save_id text primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  memory_id uuid not null references public.memories(memory_id) on delete cascade,
  saved_at timestamptz not null default now()
);
alter table public.saved_memories enable row level security;

create policy "Manage own saved memories"
  on public.saved_memories for all
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

-- 8. Memory Trails
create table if not exists public.memory_trails (
  trail_id text primary key,
  title text not null,
  description text not null,
  creator_id uuid,
  cover_image_path text default '',
  memory_ids uuid[] not null default '{}',
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);
alter table public.memory_trails enable row level security;

create policy "Authenticated users read active trails"
  on public.memory_trails for select
  using (auth.uid() is not null and is_active = true);

-- 9. Reports
create table if not exists public.reports (
  report_id uuid primary key default gen_random_uuid(),
  memory_id uuid not null references public.memories(memory_id) on delete cascade,
  reporter_id uuid not null references auth.users(id) on delete cascade,
  reason text not null check (char_length(reason) >= 3),
  status text not null default 'PENDING',
  created_at timestamptz not null default now()
);
alter table public.reports enable row level security;

create policy "Users can create reports"
  on public.reports for insert
  with check (auth.uid() = reporter_id and status = 'PENDING');

-- 10. RPC: Nearby public memories with Haversine distance & user unlock/save state
create or replace function public.nearby_memories(
  user_lat double precision,
  user_lon double precision,
  radius_meters double precision default 25000.0
)
returns table (
  memory_id uuid,
  creator_id uuid,
  creator_display_name text,
  title text,
  category text,
  location_name text,
  latitude double precision,
  longitude double precision,
  visibility text,
  unlock_type text,
  unlock_radius integer,
  cover_image_path text,
  created_at timestamptz,
  is_active boolean,
  is_demo_data boolean,
  distance_meters double precision,
  unlocked boolean,
  saved boolean
)
language sql security definer set search_path = public as $$
  select
    m.memory_id,
    m.creator_id,
    m.creator_display_name,
    m.title,
    m.category,
    m.location_name,
    m.latitude,
    m.longitude,
    m.visibility,
    m.unlock_type,
    m.unlock_radius,
    m.cover_image_path,
    m.created_at,
    m.is_active,
    m.is_demo_data,
    public.haversine_meters(user_lat, user_lon, m.latitude, m.longitude) as distance_meters,
    (m.creator_id = auth.uid() or exists(
      select 1 from public.memory_unlocks u where u.user_id = auth.uid() and u.memory_id = m.memory_id
    )) as unlocked,
    exists(
      select 1 from public.saved_memories s where s.user_id = auth.uid() and s.memory_id = m.memory_id
    ) as saved
  from public.memories m
  where m.is_active = true
    and m.visibility = 'PUBLIC'
    and public.haversine_meters(user_lat, user_lon, m.latitude, m.longitude) <= radius_meters
  order by distance_meters asc
  limit 50;
$$;

-- 11. RPC: GPS proximity unlock
create or replace function public.unlock_memory_by_gps(
  p_memory_id uuid,
  p_lat double precision,
  p_lon double precision,
  p_accuracy double precision
)
returns jsonb
language plpgsql security definer set search_path = public as $$
declare
  v_uid uuid := auth.uid();
  v_mem public.memories%rowtype;
  v_content public.memory_content%rowtype;
  v_dist double precision;
  v_unlock_id text;
begin
  if v_uid is null then
    raise exception 'Authentication is required.';
  end if;
  if p_accuracy is null or p_accuracy < 0 or p_accuracy > 150 then
    raise exception 'GPS accuracy is too low (%m). Move outdoors for a clearer signal.', round(coalesce(p_accuracy, 0));
  end if;

  select * into v_mem from public.memories where memory_id = p_memory_id;
  if not found or not v_mem.is_active then
    raise exception 'Memory not found or inactive.';
  end if;
  if v_mem.visibility = 'PRIVATE' and v_mem.creator_id <> v_uid then
    raise exception 'Private memories cannot be unlocked by other users.';
  end if;
  if v_mem.unlock_type <> 'GPS' then
    raise exception 'This memory requires QR code unlocking.';
  end if;

  v_dist := public.haversine_meters(p_lat, p_lon, v_mem.latitude, v_mem.longitude);
  if v_dist > v_mem.unlock_radius then
    raise exception 'You are %m away. Move within %m to unlock.', round(v_dist), v_mem.unlock_radius;
  end if;

  v_unlock_id := v_uid::text || '_' || p_memory_id::text;
  insert into public.memory_unlocks (unlock_id, user_id, memory_id, unlock_method)
  values (v_unlock_id, v_uid, p_memory_id, 'GPS')
  on conflict (unlock_id) do nothing;

  select * into v_content from public.memory_content where memory_id = p_memory_id;
  return jsonb_build_object(
    'unlocked', true,
    'distance_meters', round(v_dist),
    'message', coalesce(v_content.message, ''),
    'image_paths', coalesce(to_jsonb(v_content.image_paths), '[]'::jsonb),
    'additional_content', coalesce(v_content.additional_content, '')
  );
end;
$$;

-- 12. RPC: Generate opaque QR token for creator
create or replace function public.generate_qr_token(p_memory_id uuid)
returns jsonb
language plpgsql security definer set search_path = public as $$
declare
  v_uid uuid := auth.uid();
  v_mem public.memories%rowtype;
  v_raw text;
  v_hash text;
begin
  if v_uid is null then
    raise exception 'Authentication required.';
  end if;

  select * into v_mem from public.memories where memory_id = p_memory_id;
  if not found or not v_mem.is_active then
    raise exception 'Memory not found.';
  end if;
  if v_mem.creator_id <> v_uid then
    raise exception 'Only the creator can generate a QR seal.';
  end if;

  v_raw := encode(gen_random_bytes(24), 'hex');
  v_hash := encode(digest(v_raw, 'sha256'), 'hex');

  insert into public.memory_qr_tokens (token_hash, memory_id, creator_id, is_active)
  values (v_hash, p_memory_id, v_uid, true);

  return jsonb_build_object(
    'memory_id', p_memory_id,
    'qr_payload', 'TCQR:' || v_raw
  );
end;
$$;

-- 13. RPC: Unlock memory via QR token with rate limiting
create or replace function public.unlock_memory_by_qr(p_qr_payload text)
returns jsonb
language plpgsql security definer set search_path = public as $$
declare
  v_uid uuid := auth.uid();
  v_rate public.qr_rate_limits%rowtype;
  v_raw text;
  v_hash text;
  v_tok public.memory_qr_tokens%rowtype;
  v_mem public.memories%rowtype;
  v_unlock_id text;
begin
  if v_uid is null then
    raise exception 'Authentication required.';
  end if;

  select * into v_rate from public.qr_rate_limits where user_id = v_uid;
  if not found or (now() - v_rate.window_start) > interval '1 minute' then
    insert into public.qr_rate_limits (user_id, attempt_count, window_start)
    values (v_uid, 1, now())
    on conflict (user_id) do update set attempt_count = 1, window_start = now();
  elsif v_rate.attempt_count >= 10 then
    raise exception 'Too many QR scan attempts. Please wait a minute.';
  else
    update public.qr_rate_limits set attempt_count = attempt_count + 1 where user_id = v_uid;
  end if;

  if p_qr_payload is null or left(p_qr_payload, 5) <> 'TCQR:' then
    raise exception 'Invalid TimeCapsule QR code.';
  end if;

  v_raw := trim(substring(p_qr_payload from 6));
  v_hash := encode(digest(v_raw, 'sha256'), 'hex');

  select * into v_tok from public.memory_qr_tokens where token_hash = v_hash and is_active = true;
  if not found then
    raise exception 'This QR seal is invalid or has been revoked.';
  end if;

  select * into v_mem from public.memories where memory_id = v_tok.memory_id and is_active = true;
  if not found then
    raise exception 'Associated memory is unavailable.';
  end if;
  if v_mem.visibility = 'PRIVATE' and v_mem.creator_id <> v_uid then
    raise exception 'This memory is private to its creator.';
  end if;

  v_unlock_id := v_uid::text || '_' || v_mem.memory_id::text;
  insert into public.memory_unlocks (unlock_id, user_id, memory_id, unlock_method)
  values (v_unlock_id, v_uid, v_mem.memory_id, 'QR')
  on conflict (unlock_id) do nothing;

  return jsonb_build_object(
    'unlocked', true,
    'memory_id', v_mem.memory_id,
    'memory_title', v_mem.title
  );
end;
$$;

-- 14. Storage Bucket for Memory Photographs (free tier, no credit card)
insert into storage.buckets (id, name, public)
values ('memory-photos', 'memory-photos', true)
on conflict (id) do nothing;

create policy "Authenticated users upload to own folder"
  on storage.objects for insert
  with check (
    bucket_id = 'memory-photos'
    and auth.uid() is not null
    and (storage.foldername(name))[1] = auth.uid()::text
  );

create policy "Public read for memory-photos"
  on storage.objects for select
  using (bucket_id = 'memory-photos');
