-- 002_waste_categories.sql  (Pemilik: Anggota 3)
-- Kolom tambahan waste_categories + bucket foto, untuk form Tambah/Edit sesuai Figma
-- (dropdown "Kelompok sampah" dan "Foto kategori").
--
-- HANYA MENAMBAH. Tidak mengubah atau menghapus baris yang ada, tidak menyisipkan data,
-- dan tidak menyentuh policy tabel yang sudah dibuat. Aman dijalankan ulang.
-- Baris lama: waste_group dan image_url kosong (null); aplikasi menebak kelompoknya dari
-- nama sampai pengelola menyimpannya lewat form Edit.
-- Jalankan di Supabase Dashboard > SQL Editor SETELAH disetujui kelompok.

begin;

-- 1. Kolom baru (boleh kosong, tanpa nilai default) ----------------------------
alter table public.waste_categories add column if not exists waste_group text;
alter table public.waste_categories add column if not exists image_url text;

-- Isi waste_group dibatasi ke daftar kelompok di aplikasi (WasteGroup).
-- NOT VALID: hanya berlaku untuk data baru/yang diubah; baris lama tidak diperiksa.
alter table public.waste_categories drop constraint if exists waste_categories_group_check;
alter table public.waste_categories add constraint waste_categories_group_check
  check (waste_group in ('Plastik', 'Kertas', 'Logam', 'Kaca', 'Elektronik', 'Organik', 'Lainnya')) not valid;

-- Nama kategori unik (PRD 5.1), tidak peka huruf besar/kecil & spasi tepi.
-- Gagal dibuat jika masih ada nama kembar: rapikan dulu datanya.
create unique index if not exists waste_categories_name_key
  on public.waste_categories (lower(trim(category_name)));

-- 2. Bucket foto kategori --------------------------------------------------------
-- Publik: foto bisa dibaca lewat URL. Hanya pengelola yang boleh unggah/ganti/hapus.
insert into storage.buckets (id, name, public)
values ('catalog-images', 'catalog-images', true)
on conflict (id) do nothing;

drop policy if exists "catalog_images_insert_pengelola" on storage.objects;
create policy "catalog_images_insert_pengelola"
  on storage.objects for insert
  to authenticated
  with check (bucket_id = 'catalog-images' and public.is_pengelola());

drop policy if exists "catalog_images_update_pengelola" on storage.objects;
create policy "catalog_images_update_pengelola"
  on storage.objects for update
  to authenticated
  using (bucket_id = 'catalog-images' and public.is_pengelola());

drop policy if exists "catalog_images_delete_pengelola" on storage.objects;
create policy "catalog_images_delete_pengelola"
  on storage.objects for delete
  to authenticated
  using (bucket_id = 'catalog-images' and public.is_pengelola());

commit;

-- Membatalkan (jika perlu):
--   alter table public.waste_categories drop column if exists waste_group;
--   alter table public.waste_categories drop column if exists image_url;
--   drop index if exists public.waste_categories_name_key;
--   drop policy if exists "catalog_images_insert_pengelola" on storage.objects;
--   drop policy if exists "catalog_images_update_pengelola" on storage.objects;
--   drop policy if exists "catalog_images_delete_pengelola" on storage.objects;
--   lalu hapus bucket catalog-images lewat menu Storage.
