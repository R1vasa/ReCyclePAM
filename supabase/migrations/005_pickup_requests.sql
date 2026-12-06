-- 005_pickup_requests.sql  (Pemilik: Anggota 1)
-- Tabel pickup_requests, aturan status, RLS, dan bucket Storage pickup-photos.
-- Jalankan di Supabase Dashboard > SQL Editor SETELAH 001 (profiles + is_pengelola),
-- 002 (waste_categories), dan 003 (drop_points). Aman dijalankan ulang.

-- 1. Tabel ------------------------------------------------------------------
create table if not exists public.pickup_requests (
  id               uuid primary key default gen_random_uuid(),
  user_id          uuid not null references public.profiles (id) on delete cascade,
  category_id      uuid not null,
  drop_point_id    uuid,
  estimated_weight float8 not null,
  pickup_address   text not null,
  notes            text,
  photo_url        text not null,
  status           text not null default 'menunggu',
  created_at       timestamptz not null default now(),
  updated_at       timestamptz not null default now()
);

-- Untuk tabel yang terlanjur dibuat dengan skema v1.0.
alter table public.pickup_requests add column if not exists category_id   uuid;
alter table public.pickup_requests add column if not exists drop_point_id uuid;
alter table public.pickup_requests add column if not exists notes         text;
alter table public.pickup_requests add column if not exists updated_at    timestamptz not null default now();

-- Samakan default & bersihkan sisa skema lama (bila tabel sudah pernah dibuat sebelumnya).
alter table public.pickup_requests alter column status set default 'menunggu';
-- Kolom relasi tidak boleh punya default (mis. gen_random_uuid() dari skema lama).
alter table public.pickup_requests alter column category_id drop default;
alter table public.pickup_requests alter column drop_point_id drop default;
update public.pickup_requests set status = lower(status) where status <> lower(status);
alter table public.pickup_requests drop constraint if exists pickup_status_check;
drop trigger if exists trg_pickup_before_insert on public.pickup_requests;
drop trigger if exists trg_pickup_before_update on public.pickup_requests;
drop function if exists public.pickup_before_insert();
drop function if exists public.pickup_before_update();

-- Buang SEMUA batasan CHECK lama yang menyangkut status (nama apa pun),
-- misalnya yang belum mengenal 'dibatalkan', lalu pasang yang sesuai PRD.
do $$
declare r record;
begin
  for r in
    select conname from pg_constraint
    where conrelid = 'public.pickup_requests'::regclass
      and contype = 'c'
      and pg_get_constraintdef(oid) ilike '%status%'
  loop
    execute format('alter table public.pickup_requests drop constraint %I', r.conname);
  end loop;
end $$;

alter table public.pickup_requests add constraint pickup_requests_status_check
  check (status in ('menunggu', 'dijemput', 'selesai', 'dibatalkan'));

alter table public.pickup_requests drop constraint if exists pickup_requests_weight_check;
alter table public.pickup_requests add constraint pickup_requests_weight_check
  check (estimated_weight > 0);

alter table public.pickup_requests drop constraint if exists pickup_requests_notes_check;
alter table public.pickup_requests add constraint pickup_requests_notes_check
  check (notes is null or char_length(notes) <= 200);

-- Buang relasi lama bawaan tabel versi sebelumnya (bisa menunjuk ke tabel yang salah).
alter table public.pickup_requests drop constraint if exists pickup_requests_drop_point_id_fkey;
alter table public.pickup_requests drop constraint if exists pickup_requests_category_id_fkey;

-- Relasi ke tabel Anggota 3 & 2 (PRD: RESTRICT ke kategori, SET NULL ke bank sampah).
-- Dipasang hanya jika tabelnya sudah ada; jalankan ulang file ini setelah 002/003 dibuat.
do $$
begin
  if to_regclass('public.waste_categories') is not null
     and not exists (select 1 from pg_constraint where conname = 'pickup_requests_category_fk') then
    alter table public.pickup_requests
      add constraint pickup_requests_category_fk foreign key (category_id)
      references public.waste_categories (id) on delete restrict;
  end if;

  if to_regclass('public.drop_points') is not null
     and not exists (select 1 from pg_constraint where conname = 'pickup_requests_drop_point_fk') then
    alter table public.pickup_requests
      add constraint pickup_requests_drop_point_fk foreign key (drop_point_id)
      references public.drop_points (id) on delete set null;
  end if;
end $$;

create index if not exists pickup_requests_user_created_idx
  on public.pickup_requests (user_id, created_at desc);

-- 2. Aturan perubahan data (ditegakkan di database, bukan hanya di UI) ------
-- Warga  : hanya boleh mengubah status menunggu -> dibatalkan, kolom lain tetap.
-- Pengelola: menunggu -> dijemput -> selesai, atau membatalkan selama menunggu; kolom lain tetap.
create or replace function public.pickup_requests_guard()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  if (new.user_id, new.category_id, new.drop_point_id, new.estimated_weight,
      new.pickup_address, new.notes, new.photo_url, new.created_at)
     is distinct from
     (old.user_id, old.category_id, old.drop_point_id, old.estimated_weight,
      old.pickup_address, old.notes, old.photo_url, old.created_at) then
    raise exception 'Hanya status pengajuan yang dapat diubah.';
  end if;

  if new.status is distinct from old.status then
    if public.is_pengelola() then
      if not ((old.status = 'menunggu' and new.status = 'dijemput')
           or (old.status = 'menunggu' and new.status = 'dibatalkan')
           or (old.status = 'dijemput' and new.status = 'selesai')) then
        raise exception 'Status harus berurutan: menunggu, dijemput, lalu selesai (atau dibatalkan selama menunggu).';
      end if;
    else
      if not (old.status = 'menunggu' and new.status = 'dibatalkan' and old.user_id = auth.uid()) then
        raise exception 'Pengajuan hanya dapat dibatalkan selama status masih menunggu.';
      end if;
    end if;
  end if;

  new.updated_at := now();
  return new;
end;
$$;

-- Buang trigger lama buatan versi sebelumnya (selain trigger internal Postgres).
do $$
declare r record;
begin
  for r in
    select tgname from pg_trigger
    where tgrelid = 'public.pickup_requests'::regclass and not tgisinternal
  loop
    execute format('drop trigger %I on public.pickup_requests', r.tgname);
  end loop;
end $$;
create trigger pickup_requests_guard
  before update on public.pickup_requests
  for each row execute procedure public.pickup_requests_guard();

-- 3. Row Level Security (PRD 5.3) ------------------------------------------
alter table public.pickup_requests enable row level security;

-- Buang SEMUA policy lama di tabel ini (termasuk yang RESTRICTIVE), lalu buat ulang di bawah.
do $$
declare r record;
begin
  for r in select policyname from pg_policies where schemaname = 'public' and tablename = 'pickup_requests'
  loop
    execute format('drop policy %I on public.pickup_requests', r.policyname);
  end loop;
end $$;

drop policy if exists "pickup_select_own_or_pengelola" on public.pickup_requests;
create policy "pickup_select_own_or_pengelola"
  on public.pickup_requests for select
  to authenticated
  using (user_id = auth.uid() or public.is_pengelola());

drop policy if exists "pickup_insert_own" on public.pickup_requests;
create policy "pickup_insert_own"
  on public.pickup_requests for insert
  to authenticated
  with check (user_id = auth.uid() and status = 'menunggu');

drop policy if exists "pickup_update_own_or_pengelola" on public.pickup_requests;
create policy "pickup_update_own_or_pengelola"
  on public.pickup_requests for update
  to authenticated
  using (user_id = auth.uid() or public.is_pengelola())
  with check (user_id = auth.uid() or public.is_pengelola());

-- Tidak ada policy DELETE: pembatalan mengubah status, data riwayat tidak dihapus.

-- 4. Storage: bucket pickup-photos (PRD 5.2) -------------------------------
-- Bagian ini boleh dipindah ke 006_storage.sql (Bersama) bila tim sudah membuatnya.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('pickup-photos', 'pickup-photos', true, 2097152, array['image/jpeg', 'image/png', 'image/webp'])
on conflict (id) do update
  set public = true,
      file_size_limit = excluded.file_size_limit,
      allowed_mime_types = excluded.allowed_mime_types;

drop policy if exists "pickup_photos_public_read" on storage.objects;
create policy "pickup_photos_public_read"
  on storage.objects for select
  using (bucket_id = 'pickup-photos');

-- Upload hanya ke folder milik sendiri: pickup-photos/{user_id}/{uuid}.jpg
drop policy if exists "pickup_photos_insert_own" on storage.objects;
create policy "pickup_photos_insert_own"
  on storage.objects for insert
  to authenticated
  with check (bucket_id = 'pickup-photos' and (storage.foldername(name))[1] = auth.uid()::text);

-- Hapus foto milik sendiri (foto yang batal dipakai saat form ditutup / foto diganti).
drop policy if exists "pickup_photos_delete_own" on storage.objects;
create policy "pickup_photos_delete_own"
  on storage.objects for delete
  to authenticated
  using (bucket_id = 'pickup-photos' and (storage.foldername(name))[1] = auth.uid()::text);
