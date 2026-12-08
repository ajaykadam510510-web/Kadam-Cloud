-- ============================================================================
-- Kadam Cloud - Supabase PostgreSQL Schema, RLS Policies & Private Storage
-- Run this script once in your Supabase Dashboard -> SQL Editor.
-- ============================================================================

-- 1. Extensions
create extension if not exists "pgcrypto";

-- 2. User Profiles & Quota
create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    email text not null,
    full_name text not null default '',
    avatar_url text,
    plan text not null default 'Free',
    storage_quota_bytes bigint not null default 21474836480, -- 20 GB
    created_at timestamptz not null default now()
);

alter table public.profiles enable row level security;

drop policy if exists "Users can view own profile" on public.profiles;
create policy "Users can view own profile"
    on public.profiles for select
    using (auth.uid() = id);

drop policy if exists "Users can update own profile" on public.profiles;
create policy "Users can update own profile"
    on public.profiles for update
    using (auth.uid() = id)
    with check (auth.uid() = id);

drop policy if exists "Users can insert own profile" on public.profiles;
create policy "Users can insert own profile"
    on public.profiles for insert
    with check (auth.uid() = id);

-- Auto-create profile row on user signup
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer set search_path = public
as $$
begin
    insert into public.profiles (id, email, full_name)
    values (
        new.id,
        coalesce(new.email, ''),
        coalesce(new.raw_user_meta_data->>'full_name', split_part(coalesce(new.email, 'User'), '@', 1))
    )
    on conflict (id) do nothing;
    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute procedure public.handle_new_user();

-- 3. Folders
create table if not exists public.folders (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    parent_id uuid references public.folders(id) on delete cascade,
    name text not null,
    is_favourite boolean not null default false,
    is_trashed boolean not null default false,
    trashed_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_folders_user_parent on public.folders(user_id, parent_id);
alter table public.folders enable row level security;

drop policy if exists "Users manage own folders" on public.folders;
create policy "Users manage own folders"
    on public.folders for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

-- 4. Files
create table if not exists public.files (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    folder_id uuid references public.folders(id) on delete cascade,
    name text not null,
    storage_path text not null unique,
    mime_type text not null default 'application/octet-stream',
    size_bytes bigint not null default 0,
    category text not null default 'other', -- image, video, audio, document, other
    duration_seconds integer,
    is_favourite boolean not null default false,
    is_offline boolean not null default false,
    is_trashed boolean not null default false,
    trashed_at timestamptz,
    last_opened_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_files_user_folder on public.files(user_id, folder_id);
create index if not exists idx_files_user_category on public.files(user_id, category);
alter table public.files enable row level security;

drop policy if exists "Users manage own files" on public.files;
create policy "Users manage own files"
    on public.files for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

-- 5. Shared Links (Private signed URL sharing metadata)
create table if not exists public.shared_links (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    file_id uuid references public.files(id) on delete cascade,
    folder_id uuid references public.folders(id) on delete cascade,
    item_name text not null,
    share_token text not null unique,
    signed_url text not null,
    expires_at timestamptz not null,
    allow_download boolean not null default true,
    created_at timestamptz not null default now()
);

alter table public.shared_links enable row level security;

drop policy if exists "Users manage own shared links" on public.shared_links;
create policy "Users manage own shared links"
    on public.shared_links for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

-- 6. Media Albums & Playlists
create table if not exists public.albums (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    name text not null,
    kind text not null default 'album', -- 'album' | 'playlist'
    created_at timestamptz not null default now()
);

alter table public.albums enable row level security;

drop policy if exists "Users manage own albums" on public.albums;
create policy "Users manage own albums"
    on public.albums for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

create table if not exists public.album_items (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    album_id uuid not null references public.albums(id) on delete cascade,
    file_id uuid not null references public.files(id) on delete cascade,
    created_at timestamptz not null default now(),
    unique (album_id, file_id)
);

alter table public.album_items enable row level security;

drop policy if exists "Users manage own album items" on public.album_items;
create policy "Users manage own album items"
    on public.album_items for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

-- 7. Contacts
create table if not exists public.contacts (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    contact_name text not null,
    contact_email text not null,
    created_at timestamptz not null default now()
);

alter table public.contacts enable row level security;

drop policy if exists "Users manage own contacts" on public.contacts;
create policy "Users manage own contacts"
    on public.contacts for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

-- 8. Sync Configurations
create table if not exists public.sync_configs (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    local_tree_uri text not null,
    local_folder_name text not null,
    remote_folder_id uuid references public.folders(id) on delete set null,
    remote_folder_name text not null,
    enabled boolean not null default true,
    last_synced_at timestamptz,
    created_at timestamptz not null default now()
);

alter table public.sync_configs enable row level security;

drop policy if exists "Users manage own sync configs" on public.sync_configs;
create policy "Users manage own sync configs"
    on public.sync_configs for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

-- 9. Private Storage Bucket & RLS Policies
insert into storage.buckets (id, name, public)
values ('kadam-cloud-files', 'kadam-cloud-files', false)
on conflict (id) do update set public = false;

drop policy if exists "Users can upload to own folder" on storage.objects;
create policy "Users can upload to own folder"
    on storage.objects for insert
    to authenticated
    with check (
        bucket_id = 'kadam-cloud-files'
        and (storage.foldername(name))[1] = auth.uid()::text
    );

drop policy if exists "Users can read own objects" on storage.objects;
create policy "Users can read own objects"
    on storage.objects for select
    to authenticated
    using (
        bucket_id = 'kadam-cloud-files'
        and (storage.foldername(name))[1] = auth.uid()::text
    );

drop policy if exists "Users can update own objects" on storage.objects;
create policy "Users can update own objects"
    on storage.objects for update
    to authenticated
    using (
        bucket_id = 'kadam-cloud-files'
        and (storage.foldername(name))[1] = auth.uid()::text
    )
    with check (
        bucket_id = 'kadam-cloud-files'
        and (storage.foldername(name))[1] = auth.uid()::text
    );

drop policy if exists "Users can delete own objects" on storage.objects;
create policy "Users can delete own objects"
    on storage.objects for delete
    to authenticated
    using (
        bucket_id = 'kadam-cloud-files'
        and (storage.foldername(name))[1] = auth.uid()::text
    );
