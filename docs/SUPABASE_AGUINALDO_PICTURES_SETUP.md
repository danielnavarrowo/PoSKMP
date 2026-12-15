# Supabase Setup Guide: Aguinaldo Picture Attachments

This guide explains how to configure your Supabase project so PoSKMP can upload, share across linked devices, and delete picture attachments for **Aguinaldos** (up to **5 pictures** per Aguinaldo, **5 MiB** max per image, formats `image/jpeg`, `image/png`, `image/webp`).

All table, column, bucket, path, and policy identifiers below match the PoSKMP application code (`SupabaseRemoteDataSource`, `AguinaldoPictureDto`, `SyncRepositoryImpl`) and [`supabase_schema.sql`](../supabase_schema.sql) 1:1.

---

## Architecture Overview

- **Metadata table (`public.aguinaldo_pictures`)**: Stores picture records (`id`, `aguinaldo_id`, `storage_path`, `mime_type`, `file_size_bytes`, `orden`, `activo`, `created_at`, `updated_at`) and uses soft-delete tombstones (`activo = false` + `updated_at`) with `prevent_stale_data_overwrite()` so all linked devices converge consistently.
- **Private Storage bucket (`aguinaldo-pictures`)**: Stores the binary image files at object path `<aguinaldo_id>/<picture_id>.<ext>` (where `<ext>` is `jpg`, `png`, or `webp`).
- **Deletion sync**: When a user removes an existing picture while editing an Aguinaldo and saves, PoSKMP deletes the binary object from `storage.objects` (`aguinaldo-pictures`) and updates the row in `public.aguinaldo_pictures` to `activo = false` with a newer `updated_at` so all linked devices remove the picture and clear their local cache on sync.

---

## Prerequisites

1. **An existing Supabase project** with the base PoSKMP database schema already applied from [`supabase_schema.sql`](../supabase_schema.sql) (in particular, `public.aguinaldos`, `public.fn_log_remote_audit()`, and `public.prevent_stale_data_overwrite()` must exist).
   - If you are setting up a brand-new Supabase project, you can run the main fresh-install script in [`supabase_schema.sql`](../supabase_schema.sql) directly — it already includes everything in Step 1 below.
   - If you already have an existing PoSKMP Supabase database, run the SQL in Step 1 below (also included at the bottom of `supabase_schema.sql` under `MIGRACIÓN IDEMPOTENTE: IMÁGENES DE AGUINALDOS (PoSKMP)`).
2. **PoSKMP device linking credentials**: Your Supabase **Project URL** (`supabaseUrl`) and **API Key** (`anon` or `service_role` key, `supabaseKey`), configured on each device under **Ajustes -> Sincronización en la Nube (Supabase)**.

---

## Step 1: Run the SQL Setup in Supabase SQL Editor

1. Open your Supabase Dashboard and go to **SQL Editor -> New query**.
2. Paste and run the following idempotent SQL script (or run [`supabase_schema.sql`](../supabase_schema.sql) for a fresh project):

```sql
-- =========================================================================
-- Aguinaldo Pictures: Table, Indexes, Triggers, RLS, Bucket & Storage RLS
-- =========================================================================

-- 1. Metadata table
CREATE TABLE IF NOT EXISTS public.aguinaldo_pictures (
    id              TEXT PRIMARY KEY,
    aguinaldo_id    TEXT NOT NULL REFERENCES public.aguinaldos(id) ON DELETE CASCADE,
    storage_path    TEXT NOT NULL,
    mime_type       TEXT NOT NULL DEFAULT 'image/jpeg',
    file_size_bytes BIGINT NOT NULL DEFAULT 0,
    orden           INTEGER NOT NULL DEFAULT 0,
    activo          BOOLEAN NOT NULL DEFAULT true,
    created_at      BIGINT NOT NULL DEFAULT (extract(epoch from now()) * 1000)::bigint,
    updated_at      BIGINT NOT NULL
);

-- 2. Indexes
CREATE INDEX IF NOT EXISTS idx_aguinaldo_pictures_aguinaldo_id
    ON public.aguinaldo_pictures(aguinaldo_id);
CREATE INDEX IF NOT EXISTS idx_aguinaldo_pictures_activo
    ON public.aguinaldo_pictures(activo);
CREATE INDEX IF NOT EXISTS idx_aguinaldo_pictures_updated_at
    ON public.aguinaldo_pictures(updated_at);

-- 3. Audit & Stale-Overwrite Protection Triggers
-- (Requires fn_log_remote_audit() and prevent_stale_data_overwrite() from supabase_schema.sql)
DROP TRIGGER IF EXISTS trg_audit_aguinaldo_pictures ON public.aguinaldo_pictures;
CREATE TRIGGER trg_audit_aguinaldo_pictures
AFTER INSERT OR UPDATE OR DELETE ON public.aguinaldo_pictures
FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

DROP TRIGGER IF EXISTS trg_prevent_stale_aguinaldo_pictures ON public.aguinaldo_pictures;
CREATE TRIGGER trg_prevent_stale_aguinaldo_pictures
BEFORE UPDATE ON public.aguinaldo_pictures
FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

-- 4. Table Grants & Row-Level Security (RLS)
GRANT SELECT, INSERT, UPDATE ON TABLE public.aguinaldo_pictures TO anon, authenticated;
GRANT ALL ON TABLE public.aguinaldo_pictures TO service_role;

ALTER TABLE public.aguinaldo_pictures ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "aguinaldo_pictures_select_anon" ON public.aguinaldo_pictures;
CREATE POLICY "aguinaldo_pictures_select_anon"
    ON public.aguinaldo_pictures FOR SELECT TO anon USING (true);

DROP POLICY IF EXISTS "aguinaldo_pictures_insert_anon" ON public.aguinaldo_pictures;
CREATE POLICY "aguinaldo_pictures_insert_anon"
    ON public.aguinaldo_pictures FOR INSERT TO anon WITH CHECK (true);

DROP POLICY IF EXISTS "aguinaldo_pictures_update_anon" ON public.aguinaldo_pictures;
CREATE POLICY "aguinaldo_pictures_update_anon"
    ON public.aguinaldo_pictures FOR UPDATE TO anon USING (true) WITH CHECK (true);

-- 5. Private Storage Bucket ("aguinaldo-pictures", 5 MiB limit, JPEG/PNG/WebP)
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
    'aguinaldo-pictures',
    'aguinaldo-pictures',
    false,
    5242880,
    ARRAY['image/jpeg', 'image/png', 'image/webp']
)
ON CONFLICT (id) DO UPDATE SET
    name = EXCLUDED.name,
    public = EXCLUDED.public,
    file_size_limit = EXCLUDED.file_size_limit,
    allowed_mime_types = EXCLUDED.allowed_mime_types;

-- 6. Guarded Storage RLS Policies on storage.objects
-- IMPORTANT: Do NOT run bare `ALTER TABLE storage.objects ENABLE ROW LEVEL SECURITY;`
-- Supabase enables RLS on storage.objects by default, and the SQL Editor role
-- (`postgres`) may not own `storage.objects`.
DO $$
BEGIN
    DROP POLICY IF EXISTS "aguinaldo_pictures_storage_select_anon" ON storage.objects;
    CREATE POLICY "aguinaldo_pictures_storage_select_anon"
        ON storage.objects FOR SELECT TO anon
        USING (bucket_id = 'aguinaldo-pictures');

    DROP POLICY IF EXISTS "aguinaldo_pictures_storage_insert_anon" ON storage.objects;
    CREATE POLICY "aguinaldo_pictures_storage_insert_anon"
        ON storage.objects FOR INSERT TO anon
        WITH CHECK (bucket_id = 'aguinaldo-pictures');

    DROP POLICY IF EXISTS "aguinaldo_pictures_storage_update_anon" ON storage.objects;
    CREATE POLICY "aguinaldo_pictures_storage_update_anon"
        ON storage.objects FOR UPDATE TO anon
        USING (bucket_id = 'aguinaldo-pictures')
        WITH CHECK (bucket_id = 'aguinaldo-pictures');

    DROP POLICY IF EXISTS "aguinaldo_pictures_storage_delete_anon" ON storage.objects;
    CREATE POLICY "aguinaldo_pictures_storage_delete_anon"
        ON storage.objects FOR DELETE TO anon
        USING (bucket_id = 'aguinaldo-pictures');
EXCEPTION
    WHEN insufficient_privilege THEN
        RAISE NOTICE 'Insufficient privilege on storage.objects (SQLSTATE 42501). Please create the 4 policies for bucket "aguinaldo-pictures" via Supabase Dashboard -> Storage -> Policies (Step 3 below).';
END $$;
```

> **Note:** Check the SQL Editor output messages after running the script. If you see the `NOTICE` about `insufficient_privilege` (`42501`) on `storage.objects`, continue to **Step 3** to create the 4 Storage policies through the Supabase Dashboard UI.

---

## Step 2: Verify or Configure the Storage Bucket in Supabase Dashboard

If you prefer to create or verify the bucket via the UI:

1. In the Supabase Dashboard, open **Storage -> Buckets**.
2. Confirm the bucket `aguinaldo-pictures` exists (or click **New bucket** / **Edit bucket** with the exact settings below):
   - **Name / ID**: `aguinaldo-pictures`
   - **Public bucket**: **OFF** (`public = false` — private bucket accessed using the project `apikey` and `Authorization: Bearer <key>` headers)
   - **File size limit**: **5 MiB** (`5242880` bytes)
   - **Allowed MIME types**: `image/jpeg`, `image/png`, `image/webp`
3. **Object Path Format**: PoSKMP uploads objects using the convention:
   ```text
   <aguinaldo_id>/<picture_id>.<ext>
   ```
   where `<ext>` is `jpg`, `png`, or `webp`. No manual subfolder creation is required.

---

## Step 3: Configure Storage RLS Policies via Supabase Dashboard UI

Complete this step **if Step 1 reported `insufficient_privilege` (`42501`) on `storage.objects`**, or to visually verify your Storage policies:

1. In the Supabase Dashboard, go to **Storage -> Policies** (or **Authentication -> Policies** and locate `storage.objects`).
2. Under the **`aguinaldo-pictures`** bucket (or `storage.objects`), click **New policy -> For full customization** and create the following **4 policies**:

| Policy Name | Allowed Operation | Target Role | `USING` Expression | `WITH CHECK` Expression |
|---|---|---|---|---|
| `aguinaldo_pictures_storage_select_anon` | `SELECT` | `anon` | `bucket_id = 'aguinaldo-pictures'` | *(N/A)* |
| `aguinaldo_pictures_storage_insert_anon` | `INSERT` | `anon` | *(N/A)* | `bucket_id = 'aguinaldo-pictures'` |
| `aguinaldo_pictures_storage_update_anon` | `UPDATE` | `anon` | `bucket_id = 'aguinaldo-pictures'` | `bucket_id = 'aguinaldo-pictures'` |
| `aguinaldo_pictures_storage_delete_anon` | `DELETE` | `anon` | `bucket_id = 'aguinaldo-pictures'` | *(N/A)* |

> **Why all 4 operations?**
> - `SELECT` lets linked devices download images for viewing.
> - `INSERT` and `UPDATE` allow new uploads and `x-upsert: true` idempotent retries.
> - `DELETE` allows removing deleted picture objects from the bucket when a user removes pictures while editing an Aguinaldo (or soft-deletes an Aguinaldo).
> - Note that `service_role` automatically bypasses RLS on both `public.aguinaldo_pictures` and `storage.objects`.

---

## Step 4: Link Devices & Verify Sync and Deletion

### 4.1 Link Each Device in PoSKMP

On every Android or Desktop device that belongs to the store/project:

1. Open PoSKMP and navigate to **Ajustes -> Sincronización en la Nube (Supabase)**.
2. Enter:
   - **URL del Proyecto Supabase** (`supabaseUrl`): e.g. `https://your-project-ref.supabase.co`
   - **API Key / Token Anónimo o Service** (`supabaseKey`): your project's `anon` key (or `service_role` key on trusted admin terminals).
3. Tap **Guardar y Probar Conexión** and confirm the connection succeeds.

### 4.2 Device Roles (`DeviceRole`)

PoSKMP respects the configured device role in **Ajustes**:

- **`ADMIN`** & **`POS_CLIENT`**: Aguinaldos management is enabled. Users can create/edit Aguinaldos, attach up to **5** pictures (pick from files/gallery, or take photos with the camera on Android devices that have a camera), remove existing pictures, and push changes + images to Supabase.
- **`CHECKER_ONLY`**: Aguinaldos editing is hidden in the UI; the device only pulls synced records and pictures from Supabase (read-only).

### 4.3 Verification Checklist

1. **Upload & Create/Edit (Device A)**:
   - Open **Ajustes -> Aguinaldos**, create or edit an Aguinaldo, and attach 1–5 pictures (the UI blocks adding a 6th picture).
   - Save the Aguinaldo.
   - In Supabase Dashboard:
     - **Table Editor -> `public.aguinaldo_pictures`**: verify active rows (`activo = true`) exist for that `aguinaldo_id` with matching `storage_path`.
     - **Storage -> `aguinaldo-pictures`**: verify the image files exist at `<aguinaldo_id>/<picture_id>.<ext>`.
2. **Cross-Device Visibility (Device B)**:
   - On a second linked device, trigger a sync (or wait for auto-sync).
   - Open **Ajustes -> Aguinaldos** (or the quote dialog) and confirm the attached picture thumbnails load and open in the full-screen viewer.
3. **Removal & Deletion Sync (Device A -> Device B)**:
   - On Device A, edit the same Aguinaldo, remove one of the existing pictures (`X` button), and tap **Guardar**.
   - In Supabase Dashboard:
     - **Storage -> `aguinaldo-pictures`**: verify the removed picture's file is deleted from the bucket.
     - **Table Editor -> `public.aguinaldo_pictures`**: verify the corresponding row now has `activo = false` and an incremented `updated_at`.
   - Sync Device B and confirm the removed picture no longer appears and its local cache is cleaned up.

---

## Security Considerations (`anon` vs `service_role` & Future Auth)

- **`service_role` vs `anon`**: Never distribute the `service_role` key to untrusted devices or public clients—`service_role` has full administrative access and bypasses all RLS policies. Use the `anon` key on secondary registers (`POS_CLIENT`) and checkers (`CHECKER_ONLY`).
- **Scope of `anon` policies**: Because PoSKMP authenticates devices using the project API key rather than per-user Supabase Auth JWT sessions, the `anon` policies above allow any client holding your `anon` key to read/write `public.aguinaldo_pictures` and objects inside `aguinaldo-pictures`.
- **Best practices**:
  - Keep `aguinaldo-pictures` **private** (`public = false`) so images are never exposed via unauthenticated public URLs without headers.
  - Keep the **5 MiB** (`5242880` bytes) limit and strict MIME type allowlist (`image/jpeg`, `image/png`, `image/webp`) enabled on the bucket to prevent arbitrary file uploads.
  - Rotate your Supabase API keys in **Project Settings -> API** if a device is lost or decommissioned.
  - If you later adopt Supabase Auth user logins, replace `TO anon` with `TO authenticated` and restrict `USING` / `WITH CHECK` expressions to your authenticated user/store claims.
