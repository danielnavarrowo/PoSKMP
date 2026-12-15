-- =========================================================================
-- PoSKMP - ESQUEMA DE BASE DE DATOS PARA SUPABASE (POSTGRESQL)
-- =========================================================================
-- Ejecuta este script en el Editor SQL de tu proyecto en Supabase (SQL Editor).

-- 1. TABLA: products (Catálogo de Productos)
CREATE TABLE IF NOT EXISTS public.products (
    id             TEXT PRIMARY KEY,
    codigos        TEXT NOT NULL DEFAULT '[]',
    nombre         TEXT NOT NULL,
    precio         NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    costo          NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    categoria      TEXT DEFAULT 'Sin categoría',
    activo         BOOLEAN NOT NULL DEFAULT true,
    por_peso       BOOLEAN NOT NULL DEFAULT false,
    precio_mayoreo NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    precio_delivery NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    es_favorito    BOOLEAN NOT NULL DEFAULT false,
    piezas         NUMERIC(10, 3) NOT NULL DEFAULT 1.000,
    updated_at     BIGINT NOT NULL,
    created_at     BIGINT NOT NULL DEFAULT (extract(epoch from now()) * 1000)::bigint,
    CONSTRAINT uq_products_nombre UNIQUE (nombre)
);

-- Asegurar constraint en tablas existentes
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'uq_products_nombre'
    ) THEN
        ALTER TABLE public.products ADD CONSTRAINT uq_products_nombre UNIQUE (nombre);
    END IF;
EXCEPTION
    WHEN OTHERS THEN NULL;
END $$;

CREATE INDEX IF NOT EXISTS idx_products_updated_at ON public.products(updated_at);
CREATE INDEX IF NOT EXISTS idx_products_activo ON public.products(activo);
CREATE UNIQUE INDEX IF NOT EXISTS idx_products_nombre_unique ON public.products(LOWER(TRIM(nombre)));
DROP INDEX IF EXISTS public.idx_products_codigos;
CREATE UNIQUE INDEX IF NOT EXISTS idx_products_codigos ON public.products(codigos) WHERE codigos IS NOT NULL AND codigos <> '[]' AND codigos <> '';

-- 1.1 TABLA: product_barcodes (Indexación Relacional B-Tree de Códigos de Barra)
CREATE TABLE IF NOT EXISTS public.product_barcodes (
    barcode    TEXT PRIMARY KEY,
    product_id TEXT NOT NULL REFERENCES public.products(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_product_barcodes_product_id ON public.product_barcodes(product_id);

-- 2. TABLA: customers (Directorio de Clientes)
CREATE TABLE IF NOT EXISTS public.customers (
    id              TEXT PRIMARY KEY,
    nombre          TEXT NOT NULL,
    telefono        TEXT NOT NULL DEFAULT '',
    direccion       TEXT NOT NULL DEFAULT '',
    notas           TEXT NOT NULL DEFAULT '',
    limite_credito  NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    siempre_mayoreo BOOLEAN NOT NULL DEFAULT false,
    activo          BOOLEAN NOT NULL DEFAULT true,
    created_at           BIGINT NOT NULL,
    updated_at           BIGINT NOT NULL,
    tipo_descuento       TEXT NOT NULL DEFAULT 'NONE',
    porcentaje_descuento NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    CONSTRAINT check_customer_tipo_descuento CHECK (tipo_descuento IN ('NONE', 'WHOLESALE', 'COST_PLUS_PERCENTAGE', 'RETAIL_MINUS_PERCENTAGE'))
);

CREATE INDEX IF NOT EXISTS idx_customers_updated_at ON public.customers(updated_at);

-- 3. TABLA: customer_payments (Abonos a Deuda de Clientes)
CREATE TABLE IF NOT EXISTS public.customer_payments (
    id          TEXT PRIMARY KEY,
    customer_id TEXT NOT NULL REFERENCES public.customers(id) ON DELETE CASCADE,
    monto       NUMERIC(12, 2) NOT NULL,
    metodo_pago TEXT NOT NULL DEFAULT 'EFECTIVO',
    notas       TEXT NOT NULL DEFAULT '',
    created_at  BIGINT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_customer_payments_created_at ON public.customer_payments(created_at);
CREATE INDEX IF NOT EXISTS idx_customer_payments_customer_id ON public.customer_payments(customer_id);

-- 4. TABLA: cashiers (Directorio de Cajeros)
CREATE TABLE IF NOT EXISTS public.cashiers (
    id         TEXT PRIMARY KEY,
    nombre     TEXT NOT NULL,
    pin        TEXT NOT NULL DEFAULT '0000',
    activo     BOOLEAN NOT NULL DEFAULT true,
    created_at BIGINT NOT NULL,
    updated_at BIGINT NOT NULL,
    device_id  TEXT
);

CREATE INDEX IF NOT EXISTS idx_cashiers_activo ON public.cashiers(activo);

-- 5. TABLA: shifts (Turnos de Caja y Cortes)
CREATE TABLE IF NOT EXISTS public.shifts (
    id                  TEXT PRIMARY KEY,
    cashier_id          TEXT NOT NULL REFERENCES public.cashiers(id) ON DELETE RESTRICT,
    cashier_name        TEXT NOT NULL,
    start_time          BIGINT NOT NULL,
    end_time            BIGINT,
    initial_cash        NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    final_cash_expected NUMERIC(12, 2),
    final_cash_counted  NUMERIC(12, 2),
    difference          NUMERIC(12, 2),
    notes               TEXT,
    is_closed           BOOLEAN NOT NULL DEFAULT false,
    updated_at          BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_shifts_is_closed ON public.shifts(is_closed);
CREATE INDEX IF NOT EXISTS idx_shifts_start_time ON public.shifts(start_time);
CREATE INDEX IF NOT EXISTS idx_shifts_updated_at ON public.shifts(updated_at);

-- 6. TABLA: cash_movements (Entradas y Salidas de Efectivo de Caja)
CREATE TABLE IF NOT EXISTS public.cash_movements (
    id         TEXT PRIMARY KEY,
    shift_id   TEXT NOT NULL REFERENCES public.shifts(id) ON DELETE CASCADE,
    cashier_id TEXT NOT NULL REFERENCES public.cashiers(id) ON DELETE RESTRICT,
    tipo       TEXT NOT NULL, -- 'ENTRADA', 'SALIDA'
    monto      NUMERIC(12, 2) NOT NULL,
    motivo     TEXT NOT NULL,
    created_at BIGINT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_cash_movements_shift_id ON public.cash_movements(shift_id);

-- 7. TABLA: sales (Cabecera de Ventas / Tickets)
CREATE TABLE IF NOT EXISTS public.sales (
    id             TEXT PRIMARY KEY,
    folio          BIGINT NOT NULL,
    total          NUMERIC(12, 2) NOT NULL,
    total_original NUMERIC(12, 2) NOT NULL,
    total_costo    NUMERIC(12, 2) NOT NULL,
    ganancia       NUMERIC(12, 2) NOT NULL,
    pago_con       NUMERIC(12, 2) NOT NULL,
    cambio         NUMERIC(12, 2) NOT NULL,
    metodo_pago    TEXT NOT NULL DEFAULT 'EFECTIVO',
    total_items    NUMERIC(10, 3) NOT NULL DEFAULT 0.000,
    customer_id    TEXT REFERENCES public.customers(id) ON DELETE SET NULL,
    created_at     BIGINT NOT NULL,
    shift_id       TEXT,
    cashier_id     TEXT,
    cashier_name   TEXT,
    estado         TEXT NOT NULL DEFAULT 'COMPLETADA',
    es_foranea     BOOLEAN NOT NULL DEFAULT false,
    monto_efectivo NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    monto_tarjeta  NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    monto_transferencia NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    monto_credito  NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    updated_at     BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_sales_created_at ON public.sales(created_at);
CREATE INDEX IF NOT EXISTS idx_sales_updated_at ON public.sales(updated_at);
CREATE INDEX IF NOT EXISTS idx_sales_cashier_id ON public.sales(cashier_id);
CREATE INDEX IF NOT EXISTS idx_sales_customer_id ON public.sales(customer_id);
CREATE INDEX IF NOT EXISTS idx_sales_shift_id ON public.sales(shift_id);
CREATE INDEX IF NOT EXISTS idx_sales_estado ON public.sales(estado);
CREATE INDEX IF NOT EXISTS idx_sales_es_foranea ON public.sales(es_foranea);

-- 8. TABLA: sale_items (Partidas / Renglones de Ventas)
CREATE TABLE IF NOT EXISTS public.sale_items (
    id              TEXT PRIMARY KEY,
    sale_id         TEXT NOT NULL REFERENCES public.sales(id) ON DELETE CASCADE,
    product_id      TEXT, -- Sin FK rígida para admitir artículos libres / no registrados ("UNREG-...")
    product_nombre  TEXT NOT NULL,
    cantidad        NUMERIC(10, 3) NOT NULL,
    precio_unitario NUMERIC(12, 2) NOT NULL,
    costo_unitario  NUMERIC(12, 2) NOT NULL,
    subtotal        NUMERIC(12, 2) NOT NULL,
    ganancia        NUMERIC(12, 2) NOT NULL,
    es_mayoreo      BOOLEAN NOT NULL DEFAULT false,
    es_delivery     BOOLEAN NOT NULL DEFAULT false,
    es_descuento    BOOLEAN NOT NULL DEFAULT false,
    created_at      BIGINT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_sale_items_sale_id ON public.sale_items(sale_id);

-- 9. TABLA: store_settings (Ajustes de Negocio, Datos de la Tienda y Reglas)
CREATE TABLE IF NOT EXISTS public.store_settings (
    id                                 TEXT PRIMARY KEY DEFAULT 'default',
    store_name                         TEXT NOT NULL DEFAULT '',
    store_address                      TEXT NOT NULL DEFAULT '',
    store_phone                        TEXT NOT NULL DEFAULT '',
    transfer_clabe                     TEXT NOT NULL DEFAULT '',
    transfer_beneficiary               TEXT NOT NULL DEFAULT '',
    receipt_footer                     TEXT NOT NULL DEFAULT '',
    default_retail_margin              NUMERIC(10, 4) NOT NULL DEFAULT 0.0,
    default_wholesale_margin           NUMERIC(10, 4) NOT NULL DEFAULT 0.0,
    default_delivery_margin            NUMERIC(10, 4) NOT NULL DEFAULT 0.0,
    round_retail_price                 BOOLEAN NOT NULL DEFAULT false,
    round_wholesale_price              BOOLEAN NOT NULL DEFAULT false,
    round_delivery_price               BOOLEAN NOT NULL DEFAULT false,
    round_ticket_total                 BOOLEAN NOT NULL DEFAULT false,
    disallow_card_payment_on_wholesale BOOLEAN NOT NULL DEFAULT false,
    prioritize_delivery_price          BOOLEAN NOT NULL DEFAULT false,
    auto_wholesale_by_quantity         BOOLEAN NOT NULL DEFAULT false,
    auto_wholesale_quantity_threshold  INTEGER NOT NULL DEFAULT 3,
    auto_wholesale_by_ticket_total     BOOLEAN NOT NULL DEFAULT false,
    auto_wholesale_ticket_total_threshold NUMERIC(12, 2) NOT NULL DEFAULT 500.00,
    updated_at                         BIGINT NOT NULL
);

-- 9.1 TABLA: aguinaldos (Configuración de Aguinaldos)
CREATE TABLE IF NOT EXISTS public.aguinaldos (
    id         TEXT PRIMARY KEY,
    nombre     TEXT NOT NULL,
    mano_obra  NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    activo     BOOLEAN NOT NULL DEFAULT true,
    created_at BIGINT NOT NULL DEFAULT (extract(epoch from now()) * 1000)::bigint,
    updated_at BIGINT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_aguinaldos_updated_at ON public.aguinaldos(updated_at);
CREATE INDEX IF NOT EXISTS idx_aguinaldos_activo ON public.aguinaldos(activo);

-- 9.2 TABLA: aguinaldo_items (Productos que componen cada Aguinaldo)
CREATE TABLE IF NOT EXISTS public.aguinaldo_items (
    id           TEXT PRIMARY KEY,
    aguinaldo_id TEXT NOT NULL REFERENCES public.aguinaldos(id) ON DELETE CASCADE,
    product_id   TEXT NOT NULL, -- Sin FK rígida para tolerar sincronización y bajas en catálogo
    piezas       NUMERIC(10, 3) NOT NULL DEFAULT 1.000,
    tipo_precio  TEXT NOT NULL DEFAULT 'REGULAR',
    orden        INTEGER NOT NULL DEFAULT 0,
    activo       BOOLEAN NOT NULL DEFAULT true,
    created_at   BIGINT NOT NULL DEFAULT (extract(epoch from now()) * 1000)::bigint,
    updated_at   BIGINT NOT NULL,
    CONSTRAINT check_aguinaldo_item_tipo_precio CHECK (tipo_precio IN ('REGULAR', 'WHOLESALE', 'DELIVERY'))
);

CREATE INDEX IF NOT EXISTS idx_aguinaldo_items_aguinaldo_id ON public.aguinaldo_items(aguinaldo_id);
CREATE INDEX IF NOT EXISTS idx_aguinaldo_items_product_id ON public.aguinaldo_items(product_id);
CREATE INDEX IF NOT EXISTS idx_aguinaldo_items_activo ON public.aguinaldo_items(activo);
CREATE INDEX IF NOT EXISTS idx_aguinaldo_items_updated_at ON public.aguinaldo_items(updated_at);

-- 9.3 TABLA: aguinaldo_pictures (Imágenes Adjuntas de Aguinaldos)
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

CREATE INDEX IF NOT EXISTS idx_aguinaldo_pictures_aguinaldo_id ON public.aguinaldo_pictures(aguinaldo_id);
CREATE INDEX IF NOT EXISTS idx_aguinaldo_pictures_activo ON public.aguinaldo_pictures(activo);
CREATE INDEX IF NOT EXISTS idx_aguinaldo_pictures_updated_at ON public.aguinaldo_pictures(updated_at);

-- 10. TABLA: deleted_records (Registro de Eliminaciones / Tombstones para Sincronización)
CREATE TABLE IF NOT EXISTS public.deleted_records (
    id          TEXT PRIMARY KEY,
    entity_type TEXT NOT NULL, -- 'PRODUCT', 'CUSTOMER', 'PAYMENT', 'CASHIER'
    deleted_at  BIGINT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_deleted_records_deleted_at ON public.deleted_records(deleted_at);

-- 11. TABLA: remote_audit_logs (Bitácora de Operaciones de Escritura/Actualización Remotas)
CREATE TABLE IF NOT EXISTS public.remote_audit_logs (
    id          BIGSERIAL PRIMARY KEY,
    table_name  TEXT NOT NULL,
    operation   TEXT NOT NULL, -- 'INSERT', 'UPDATE', 'DELETE'
    record_id   TEXT NOT NULL,
    summary     TEXT,
    device_id   TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now())
);

CREATE INDEX IF NOT EXISTS idx_remote_audit_logs_created_at ON public.remote_audit_logs(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_remote_audit_logs_table ON public.remote_audit_logs(table_name);

-- Función de Trigger para registrar operaciones de escritura y actualización automáticamente
CREATE OR REPLACE FUNCTION public.fn_log_remote_audit()
RETURNS TRIGGER AS $$
DECLARE
    v_table_name TEXT := TG_TABLE_NAME;
    v_op TEXT := TG_OP;
    v_record_id TEXT;
    v_summary TEXT;
BEGIN
    IF (v_op = 'DELETE') THEN
        v_record_id := OLD.id::text;
        IF v_table_name = 'products' THEN
            v_summary := 'Producto eliminado: ' || COALESCE(OLD.nombre, OLD.id);
        ELSIF v_table_name = 'customers' THEN
            v_summary := 'Cliente eliminado: ' || COALESCE(OLD.nombre, OLD.id);
        ELSIF v_table_name = 'customer_payments' THEN
            v_summary := 'Abono eliminado: $' || COALESCE(OLD.monto::text, '0');
        ELSIF v_table_name = 'cashiers' THEN
            v_summary := 'Cajero eliminado: ' || COALESCE(OLD.nombre, OLD.id);
        ELSIF v_table_name = 'sales' THEN
            v_summary := 'Venta eliminada: Folio #' || COALESCE(OLD.folio::text, OLD.id) || ' ($' || COALESCE(OLD.total::text, '0') || ')';
        ELSIF v_table_name = 'aguinaldos' THEN
            v_summary := 'Aguinaldo eliminado: ' || COALESCE(OLD.nombre, OLD.id);
        ELSIF v_table_name = 'aguinaldo_pictures' THEN
            v_summary := 'Imagen de aguinaldo eliminada: ' || COALESCE(OLD.storage_path, OLD.id);
        ELSE
            v_summary := 'Registro eliminado en ' || v_table_name;
        END IF;
    ELSIF (v_op = 'INSERT') THEN
        v_record_id := NEW.id::text;
        IF v_table_name = 'products' THEN
            v_summary := 'Producto creado: ' || NEW.nombre || ' ($' || NEW.precio || ')';
        ELSIF v_table_name = 'customers' THEN
            v_summary := 'Cliente registrado: ' || NEW.nombre;
        ELSIF v_table_name = 'customer_payments' THEN
            v_summary := 'Abono registrado: $' || NEW.monto || ' (' || NEW.metodo_pago || ')';
        ELSIF v_table_name = 'cashiers' THEN
            v_summary := 'Cajero registrado: ' || NEW.nombre;
        ELSIF v_table_name = 'sales' THEN
            v_summary := 'Venta creada: Folio #' || NEW.folio || ' ($' || NEW.total || ' - ' || NEW.metodo_pago || ')' || CASE WHEN NEW.cashier_name IS NOT NULL AND NEW.cashier_name != '' THEN ' • ' || NEW.cashier_name ELSE '' END;
        ELSIF v_table_name = 'store_settings' THEN
            v_summary := 'Ajustes de tienda guardados';
        ELSIF v_table_name = 'deleted_records' THEN
            v_summary := 'Baja registrada: ' || NEW.entity_type || ' (' || NEW.id || ')';
        ELSIF v_table_name = 'aguinaldos' THEN
            v_summary := 'Aguinaldo creado: ' || NEW.nombre || ' (Mano de obra: $' || NEW.mano_obra || ')';
        ELSIF v_table_name = 'aguinaldo_pictures' THEN
            v_summary := 'Imagen de aguinaldo agregada: ' || NEW.storage_path;
        ELSE
            v_summary := 'Nuevo registro en ' || v_table_name;
        END IF;
    ELSIF (v_op = 'UPDATE') THEN
        v_record_id := NEW.id::text;
        IF v_table_name = 'products' THEN
            v_summary := 'Producto modificado: ' || NEW.nombre || ' ($' || NEW.precio || ', stock: ' || NEW.piezas || ')';
        ELSIF v_table_name = 'customers' THEN
            v_summary := 'Cliente modificado: ' || NEW.nombre || ' (Límite: $' || NEW.limite_credito || ')';
        ELSIF v_table_name = 'customer_payments' THEN
            v_summary := 'Abono modificado: $' || NEW.monto;
        ELSIF v_table_name = 'cashiers' THEN
            v_summary := 'Cajero modificado: ' || NEW.nombre || ' (Activo: ' || CASE WHEN NEW.activo THEN 'Sí' ELSE 'No' END || ')';
        ELSIF v_table_name = 'sales' THEN
            v_summary := 'Venta modificada: Folio #' || NEW.folio || ' (Estado: ' || NEW.estado || ')';
        ELSIF v_table_name = 'store_settings' THEN
            v_summary := 'Ajustes de tienda actualizados';
        ELSIF v_table_name = 'aguinaldos' THEN
            v_summary := 'Aguinaldo modificado: ' || NEW.nombre || ' (Activo: ' || CASE WHEN NEW.activo THEN 'Sí' ELSE 'No' END || ')';
        ELSIF v_table_name = 'aguinaldo_pictures' THEN
            v_summary := 'Imagen de aguinaldo modificada: ' || NEW.storage_path || ' (Activo: ' || CASE WHEN NEW.activo THEN 'Sí' ELSE 'No' END || ')';
        ELSE
            v_summary := 'Registro actualizado en ' || v_table_name;
        END IF;
    END IF;

    INSERT INTO public.remote_audit_logs (table_name, operation, record_id, summary, created_at)
    VALUES (v_table_name, v_op, v_record_id, v_summary, now());

    RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- Triggers automáticos
DROP TRIGGER IF EXISTS trg_audit_products ON public.products;
CREATE TRIGGER trg_audit_products
AFTER INSERT OR UPDATE OR DELETE ON public.products
FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

DROP TRIGGER IF EXISTS trg_audit_customers ON public.customers;
CREATE TRIGGER trg_audit_customers
AFTER INSERT OR UPDATE OR DELETE ON public.customers
FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

DROP TRIGGER IF EXISTS trg_audit_customer_payments ON public.customer_payments;
CREATE TRIGGER trg_audit_customer_payments
AFTER INSERT OR UPDATE OR DELETE ON public.customer_payments
FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

DROP TRIGGER IF EXISTS trg_audit_cashiers ON public.cashiers;
CREATE TRIGGER trg_audit_cashiers
AFTER INSERT OR UPDATE OR DELETE ON public.cashiers
FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

DROP TRIGGER IF EXISTS trg_audit_sales ON public.sales;
CREATE TRIGGER trg_audit_sales
AFTER INSERT OR UPDATE OR DELETE ON public.sales
FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

DROP TRIGGER IF EXISTS trg_audit_store_settings ON public.store_settings;
CREATE TRIGGER trg_audit_store_settings
AFTER INSERT OR UPDATE OR DELETE ON public.store_settings
FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

DROP TRIGGER IF EXISTS trg_audit_aguinaldos ON public.aguinaldos;
CREATE TRIGGER trg_audit_aguinaldos
AFTER INSERT OR UPDATE OR DELETE ON public.aguinaldos
FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

DROP TRIGGER IF EXISTS trg_audit_aguinaldo_pictures ON public.aguinaldo_pictures;
CREATE TRIGGER trg_audit_aguinaldo_pictures
AFTER INSERT OR UPDATE OR DELETE ON public.aguinaldo_pictures
FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

-- =========================================================================
-- 12. CONTROL DE CONCURRENCIA: Prevenir sobreescritura de datos obsoletos
-- =========================================================================
-- Si un cliente sin conexión o desactualizado envía datos antiguos, este trigger
-- rechaza la sobreescritura manteniendo el registro más reciente en la nube.
CREATE OR REPLACE FUNCTION public.prevent_stale_data_overwrite()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.updated_at <= OLD.updated_at THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_prevent_stale_products ON public.products;
CREATE TRIGGER trg_prevent_stale_products
BEFORE UPDATE ON public.products
FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

DROP TRIGGER IF EXISTS trg_prevent_stale_customers ON public.customers;
CREATE TRIGGER trg_prevent_stale_customers
BEFORE UPDATE ON public.customers
FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

DROP TRIGGER IF EXISTS trg_prevent_stale_cashiers ON public.cashiers;
CREATE TRIGGER trg_prevent_stale_cashiers
BEFORE UPDATE ON public.cashiers
FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

DROP TRIGGER IF EXISTS trg_prevent_stale_store_settings ON public.store_settings;
CREATE TRIGGER trg_prevent_stale_store_settings
BEFORE UPDATE ON public.store_settings
FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

DROP TRIGGER IF EXISTS trg_prevent_stale_sales ON public.sales;
CREATE TRIGGER trg_prevent_stale_sales
BEFORE UPDATE ON public.sales
FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

DROP TRIGGER IF EXISTS trg_prevent_stale_shifts ON public.shifts;
CREATE TRIGGER trg_prevent_stale_shifts
BEFORE UPDATE ON public.shifts
FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

DROP TRIGGER IF EXISTS trg_prevent_stale_aguinaldos ON public.aguinaldos;
CREATE TRIGGER trg_prevent_stale_aguinaldos
BEFORE UPDATE ON public.aguinaldos
FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

DROP TRIGGER IF EXISTS trg_prevent_stale_aguinaldo_items ON public.aguinaldo_items;
CREATE TRIGGER trg_prevent_stale_aguinaldo_items
BEFORE UPDATE ON public.aguinaldo_items
FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

DROP TRIGGER IF EXISTS trg_prevent_stale_aguinaldo_pictures ON public.aguinaldo_pictures;
CREATE TRIGGER trg_prevent_stale_aguinaldo_pictures
BEFORE UPDATE ON public.aguinaldo_pictures
FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

-- =========================================================================
-- 13. INTEGRIDAD DE DATOS: Prevenir duplicidad de códigos de barras activos
-- =========================================================================
CREATE OR REPLACE FUNCTION public.fn_check_duplicate_barcode()
RETURNS TRIGGER AS $$
DECLARE
    v_code TEXT;
    v_dup_id TEXT;
    v_dup_name TEXT;
BEGIN
    IF NEW.activo AND NEW.codigos IS NOT NULL AND NEW.codigos != '[]' AND NEW.codigos != '' THEN
        BEGIN
            FOR v_code IN SELECT json_array_elements_text(NEW.codigos::json)
            LOOP
                IF v_code IS NOT NULL AND TRIM(v_code) != '' THEN
                    SELECT p.id, p.nombre INTO v_dup_id, v_dup_name
                    FROM public.product_barcodes pb
                    JOIN public.products p ON p.id = pb.product_id
                    WHERE pb.barcode = TRIM(v_code)
                      AND pb.product_id != NEW.id
                      AND p.activo = true
                    LIMIT 1;

                    IF v_dup_id IS NOT NULL THEN
                        RAISE EXCEPTION 'Código de barras duplicado: "%" ya está asignado al producto activo "%" (ID: %)', TRIM(v_code), v_dup_name, v_dup_id;
                    END IF;
                END IF;
            END LOOP;
        EXCEPTION
            WHEN invalid_text_representation THEN
                NULL;
        END;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_check_duplicate_barcode ON public.products;
CREATE TRIGGER trg_check_duplicate_barcode
BEFORE INSERT OR UPDATE ON public.products
FOR EACH ROW EXECUTE FUNCTION public.fn_check_duplicate_barcode();

-- Sincronización automática de tabla relacional product_barcodes desde products.codigos
CREATE OR REPLACE FUNCTION public.sync_product_barcodes_trigger()
RETURNS TRIGGER AS $$
DECLARE
    v_code text;
    v_json json;
BEGIN
    DELETE FROM public.product_barcodes WHERE product_id = NEW.id;
    IF NEW.codigos IS NOT NULL AND NEW.codigos <> '' AND NEW.codigos <> '[]' THEN
        BEGIN
            v_json := NEW.codigos::json;
            FOR v_code IN SELECT json_array_elements_text(v_json)
            LOOP
                IF v_code IS NOT NULL AND TRIM(v_code) <> '' THEN
                    INSERT INTO public.product_barcodes (barcode, product_id)
                    VALUES (TRIM(v_code), NEW.id)
                    ON CONFLICT (barcode) DO UPDATE SET product_id = EXCLUDED.product_id;
                END IF;
            END LOOP;
        EXCEPTION WHEN OTHERS THEN
            NULL;
        END;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_sync_product_barcodes ON public.products;
CREATE TRIGGER trg_sync_product_barcodes
AFTER INSERT OR UPDATE OF codigos ON public.products
FOR EACH ROW EXECUTE FUNCTION public.sync_product_barcodes_trigger();

-- =========================================================================
-- 14. ROW LEVEL SECURITY (RLS) - SEGURIDAD Y CONTROL DE ACCESO POR LLAVES (anon vs service_role)
-- =========================================================================
-- En Supabase:
-- - La llave 'service_role' (Admin / Caja Principal) tiene privilegios de superusuario y salta (BYPASS) RLS automáticamente.
-- - La llave 'anon' (Cajas Secundarias y Checadores) queda restringida por las siguientes políticas:
--   * products, store_settings: Solo lectura (SELECT). No pueden alterar catálogo ni ajustes.
--   * deleted_records, remote_audit_logs: Solo lectura (SELECT).
--   * sales, sale_items: Lectura e Inserción/Actualización (SELECT, INSERT, UPDATE) para registrar ventas,
--     pero eliminación bloqueada (sin DELETE para anon).
--   * cashiers, customers, customer_payments, shifts, cash_movements: Operación completa (SELECT, INSERT, UPDATE).

-- A) products (Catálogo de Productos - Solo lectura para cajas secundarias y checadores)
ALTER TABLE public.products ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "products_select_anon" ON public.products;
CREATE POLICY "products_select_anon" ON public.products FOR SELECT TO anon USING (true);

-- A1) product_barcodes (Códigos de Barra Relacionales - Solo lectura para cajas secundarias y checadores)
ALTER TABLE public.product_barcodes ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "product_barcodes_select_anon" ON public.product_barcodes;
CREATE POLICY "product_barcodes_select_anon" ON public.product_barcodes FOR SELECT TO anon USING (true);

-- B) store_settings (Ajustes de Negocio y Reglas - Solo lectura para terminales)
ALTER TABLE public.store_settings ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "store_settings_select_anon" ON public.store_settings;
CREATE POLICY "store_settings_select_anon" ON public.store_settings FOR SELECT TO anon USING (true);

-- C) cashiers (Directorio de Cajeros - Lectura, inserción y actualización para terminales)
ALTER TABLE public.cashiers ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "cashiers_select_anon" ON public.cashiers;
CREATE POLICY "cashiers_select_anon" ON public.cashiers FOR SELECT TO anon USING (true);

DROP POLICY IF EXISTS "cashiers_insert_anon" ON public.cashiers;
CREATE POLICY "cashiers_insert_anon" ON public.cashiers FOR INSERT TO anon WITH CHECK (true);

DROP POLICY IF EXISTS "cashiers_update_anon" ON public.cashiers;
CREATE POLICY "cashiers_update_anon" ON public.cashiers FOR UPDATE TO anon USING (true) WITH CHECK (true);

-- D) deleted_records (Bajas / Tombstones - Solo lectura para que terminales apliquen bajas locales)
ALTER TABLE public.deleted_records ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "deleted_records_select_anon" ON public.deleted_records;
CREATE POLICY "deleted_records_select_anon" ON public.deleted_records FOR SELECT TO anon USING (true);

-- E) remote_audit_logs (Bitácora de Auditoría Remota - Solo lectura)
ALTER TABLE public.remote_audit_logs ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "remote_audit_logs_select_anon" ON public.remote_audit_logs;
CREATE POLICY "remote_audit_logs_select_anon" ON public.remote_audit_logs FOR SELECT TO anon USING (true);

-- F) sales (Ventas / Tickets - Inserción y actualización para upsert, sin eliminación)
ALTER TABLE public.sales ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "sales_select_anon" ON public.sales;
CREATE POLICY "sales_select_anon" ON public.sales FOR SELECT TO anon USING (true);

DROP POLICY IF EXISTS "sales_insert_anon" ON public.sales;
CREATE POLICY "sales_insert_anon" ON public.sales FOR INSERT TO anon WITH CHECK (true);

DROP POLICY IF EXISTS "sales_update_anon" ON public.sales;
CREATE POLICY "sales_update_anon" ON public.sales FOR UPDATE TO anon USING (true) WITH CHECK (true);

-- G) sale_items (Partidas de Venta - Inserción y actualización para upsert, sin eliminación)
ALTER TABLE public.sale_items ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "sale_items_select_anon" ON public.sale_items;
CREATE POLICY "sale_items_select_anon" ON public.sale_items FOR SELECT TO anon USING (true);

DROP POLICY IF EXISTS "sale_items_insert_anon" ON public.sale_items;
CREATE POLICY "sale_items_insert_anon" ON public.sale_items FOR INSERT TO anon WITH CHECK (true);

DROP POLICY IF EXISTS "sale_items_update_anon" ON public.sale_items;
CREATE POLICY "sale_items_update_anon" ON public.sale_items FOR UPDATE TO anon USING (true) WITH CHECK (true);

-- H) customers (Directorio de Clientes)
ALTER TABLE public.customers ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "customers_select_anon" ON public.customers;
CREATE POLICY "customers_select_anon" ON public.customers FOR SELECT TO anon USING (true);

DROP POLICY IF EXISTS "customers_insert_anon" ON public.customers;
CREATE POLICY "customers_insert_anon" ON public.customers FOR INSERT TO anon WITH CHECK (true);

DROP POLICY IF EXISTS "customers_update_anon" ON public.customers;
CREATE POLICY "customers_update_anon" ON public.customers FOR UPDATE TO anon USING (true) WITH CHECK (true);

-- I) customer_payments (Abonos a Deuda)
ALTER TABLE public.customer_payments ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "customer_payments_select_anon" ON public.customer_payments;
CREATE POLICY "customer_payments_select_anon" ON public.customer_payments FOR SELECT TO anon USING (true);

DROP POLICY IF EXISTS "customer_payments_insert_anon" ON public.customer_payments;
CREATE POLICY "customer_payments_insert_anon" ON public.customer_payments FOR INSERT TO anon WITH CHECK (true);

DROP POLICY IF EXISTS "customer_payments_update_anon" ON public.customer_payments;
CREATE POLICY "customer_payments_update_anon" ON public.customer_payments FOR UPDATE TO anon USING (true) WITH CHECK (true);

-- J) shifts (Turnos de Caja y Cortes)
ALTER TABLE public.shifts ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "shifts_select_anon" ON public.shifts;
CREATE POLICY "shifts_select_anon" ON public.shifts FOR SELECT TO anon USING (true);

DROP POLICY IF EXISTS "shifts_insert_anon" ON public.shifts;
CREATE POLICY "shifts_insert_anon" ON public.shifts FOR INSERT TO anon WITH CHECK (true);

DROP POLICY IF EXISTS "shifts_update_anon" ON public.shifts;
CREATE POLICY "shifts_update_anon" ON public.shifts FOR UPDATE TO anon USING (true) WITH CHECK (true);

-- K) cash_movements (Movimientos de Caja)
ALTER TABLE public.cash_movements ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "cash_movements_select_anon" ON public.cash_movements;
CREATE POLICY "cash_movements_select_anon" ON public.cash_movements FOR SELECT TO anon USING (true);

DROP POLICY IF EXISTS "cash_movements_insert_anon" ON public.cash_movements;
CREATE POLICY "cash_movements_insert_anon" ON public.cash_movements FOR INSERT TO anon WITH CHECK (true);

DROP POLICY IF EXISTS "cash_movements_update_anon" ON public.cash_movements;
CREATE POLICY "cash_movements_update_anon" ON public.cash_movements FOR UPDATE TO anon USING (true) WITH CHECK (true);

-- L) aguinaldos (Configuración de Aguinaldos - SELECT, INSERT, UPDATE para anon; service_role salta RLS)
ALTER TABLE public.aguinaldos ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "aguinaldos_select_anon" ON public.aguinaldos;
CREATE POLICY "aguinaldos_select_anon" ON public.aguinaldos FOR SELECT TO anon USING (true);

DROP POLICY IF EXISTS "aguinaldos_insert_anon" ON public.aguinaldos;
CREATE POLICY "aguinaldos_insert_anon" ON public.aguinaldos FOR INSERT TO anon WITH CHECK (true);

DROP POLICY IF EXISTS "aguinaldos_update_anon" ON public.aguinaldos;
CREATE POLICY "aguinaldos_update_anon" ON public.aguinaldos FOR UPDATE TO anon USING (true) WITH CHECK (true);

-- M) aguinaldo_items (Partidas de Aguinaldos - SELECT, INSERT, UPDATE para anon; service_role salta RLS)
ALTER TABLE public.aguinaldo_items ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "aguinaldo_items_select_anon" ON public.aguinaldo_items;
CREATE POLICY "aguinaldo_items_select_anon" ON public.aguinaldo_items FOR SELECT TO anon USING (true);

DROP POLICY IF EXISTS "aguinaldo_items_insert_anon" ON public.aguinaldo_items;
CREATE POLICY "aguinaldo_items_insert_anon" ON public.aguinaldo_items FOR INSERT TO anon WITH CHECK (true);

DROP POLICY IF EXISTS "aguinaldo_items_update_anon" ON public.aguinaldo_items;
CREATE POLICY "aguinaldo_items_update_anon" ON public.aguinaldo_items FOR UPDATE TO anon USING (true) WITH CHECK (true);

-- N) aguinaldo_pictures (Imágenes Adjuntas de Aguinaldos - SELECT, INSERT, UPDATE para anon; service_role salta RLS)
GRANT SELECT, INSERT, UPDATE ON TABLE public.aguinaldo_pictures TO anon, authenticated;
GRANT ALL ON TABLE public.aguinaldo_pictures TO service_role;

ALTER TABLE public.aguinaldo_pictures ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "aguinaldo_pictures_select_anon" ON public.aguinaldo_pictures;
CREATE POLICY "aguinaldo_pictures_select_anon" ON public.aguinaldo_pictures FOR SELECT TO anon USING (true);

DROP POLICY IF EXISTS "aguinaldo_pictures_insert_anon" ON public.aguinaldo_pictures;
CREATE POLICY "aguinaldo_pictures_insert_anon" ON public.aguinaldo_pictures FOR INSERT TO anon WITH CHECK (true);

DROP POLICY IF EXISTS "aguinaldo_pictures_update_anon" ON public.aguinaldo_pictures;
CREATE POLICY "aguinaldo_pictures_update_anon" ON public.aguinaldo_pictures FOR UPDATE TO anon USING (true) WITH CHECK (true);

-- =========================================================================
-- 15. SUPABASE STORAGE: BUCKET Y POLÍTICAS RLS PARA IMÁGENES DE AGUINALDOS
-- =========================================================================
-- Bucket privado "aguinaldo-pictures" (máx. 5 MiB por archivo, MIME JPEG/PNG/WebP).
-- Ruta de objetos: <aguinaldo_id>/<picture_id>.<ext>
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

-- Políticas RLS sobre storage.objects (sin ejecutar ALTER TABLE storage.objects ENABLE ROW LEVEL SECURITY,
-- ya que Supabase lo habilita por defecto y el rol postgres puede no ser propietario de storage.objects).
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
        RAISE NOTICE 'Sin privilegios suficientes sobre storage.objects (42501). Configura las políticas del bucket "aguinaldo-pictures" manualmente desde Supabase Dashboard -> Storage -> Policies (ver docs/SUPABASE_AGUINALDO_PICTURES_SETUP.md).';
END $$;

-- =========================================================================
-- SCRIPT DE MIGRACIÓN PARA BASES DE DATOS SUPABASE EXISTENTES
-- =========================================================================
-- Si ya tenías creada tu base de datos en Supabase, ejecuta este bloque para actualizarla:
/*
CREATE TABLE IF NOT EXISTS public.cashiers (
    id         TEXT PRIMARY KEY,
    nombre     TEXT NOT NULL,
    pin        TEXT NOT NULL DEFAULT '0000',
    activo     BOOLEAN NOT NULL DEFAULT true,
    created_at BIGINT NOT NULL,
    updated_at BIGINT NOT NULL,
    device_id  TEXT
);
ALTER TABLE public.cashiers ADD COLUMN IF NOT EXISTS device_id TEXT;
CREATE INDEX IF NOT EXISTS idx_cashiers_activo ON public.cashiers(activo);

CREATE TABLE IF NOT EXISTS public.shifts (
    id                  TEXT PRIMARY KEY,
    cashier_id          TEXT NOT NULL REFERENCES public.cashiers(id) ON DELETE RESTRICT,
    cashier_name        TEXT NOT NULL,
    start_time          BIGINT NOT NULL,
    end_time            BIGINT,
    initial_cash        NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    final_cash_expected NUMERIC(12, 2),
    final_cash_counted  NUMERIC(12, 2),
    difference          NUMERIC(12, 2),
    notes               TEXT,
    is_closed           BOOLEAN NOT NULL DEFAULT false
);
CREATE INDEX IF NOT EXISTS idx_shifts_is_closed ON public.shifts(is_closed);
CREATE INDEX IF NOT EXISTS idx_shifts_start_time ON public.shifts(start_time);

CREATE TABLE IF NOT EXISTS public.cash_movements (
    id         TEXT PRIMARY KEY,
    shift_id   TEXT NOT NULL REFERENCES public.shifts(id) ON DELETE CASCADE,
    cashier_id TEXT NOT NULL REFERENCES public.cashiers(id) ON DELETE RESTRICT,
    tipo       TEXT NOT NULL,
    monto      NUMERIC(12, 2) NOT NULL,
    motivo     TEXT NOT NULL,
    created_at BIGINT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_cash_movements_shift_id ON public.cash_movements(shift_id);

ALTER TABLE public.sales ADD COLUMN IF NOT EXISTS shift_id TEXT REFERENCES public.shifts(id) ON DELETE SET NULL;
ALTER TABLE public.sales ADD COLUMN IF NOT EXISTS cashier_id TEXT REFERENCES public.cashiers(id) ON DELETE SET NULL;
ALTER TABLE public.sales ADD COLUMN IF NOT EXISTS cashier_name TEXT;
ALTER TABLE public.sales ADD COLUMN IF NOT EXISTS estado TEXT NOT NULL DEFAULT 'COMPLETADA';
ALTER TABLE public.sales ADD COLUMN IF NOT EXISTS es_foranea BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE public.sales ADD COLUMN IF NOT EXISTS monto_efectivo NUMERIC(12, 2) NOT NULL DEFAULT 0.00;
ALTER TABLE public.sales ADD COLUMN IF NOT EXISTS monto_tarjeta NUMERIC(12, 2) NOT NULL DEFAULT 0.00;
ALTER TABLE public.sales ADD COLUMN IF NOT EXISTS monto_transferencia NUMERIC(12, 2) NOT NULL DEFAULT 0.00;
ALTER TABLE public.sales ADD COLUMN IF NOT EXISTS monto_credito NUMERIC(12, 2) NOT NULL DEFAULT 0.00;
ALTER TABLE public.sales ADD COLUMN IF NOT EXISTS updated_at BIGINT;
UPDATE public.sales SET updated_at = created_at WHERE updated_at IS NULL OR updated_at = 0;
ALTER TABLE public.sales ALTER COLUMN updated_at SET DEFAULT 0;
ALTER TABLE public.sales ALTER COLUMN updated_at SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_sales_shift_id ON public.sales(shift_id);
CREATE INDEX IF NOT EXISTS idx_sales_cashier_id ON public.sales(cashier_id);
CREATE INDEX IF NOT EXISTS idx_sales_estado ON public.sales(estado);
CREATE INDEX IF NOT EXISTS idx_sales_es_foranea ON public.sales(es_foranea);
CREATE INDEX IF NOT EXISTS idx_sales_updated_at ON public.sales(updated_at);

ALTER TABLE public.shifts ADD COLUMN IF NOT EXISTS updated_at BIGINT;
UPDATE public.shifts SET updated_at = COALESCE(end_time, start_time) WHERE updated_at IS NULL OR updated_at = 0;
ALTER TABLE public.shifts ALTER COLUMN updated_at SET DEFAULT 0;
ALTER TABLE public.shifts ALTER COLUMN updated_at SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_shifts_updated_at ON public.shifts(updated_at);

-- Migración segura para rellenar montos en ventas existentes (backfill)
UPDATE public.sales
SET 
    monto_efectivo = CASE 
        WHEN metodo_pago = 'EFECTIVO' THEN total
        WHEN metodo_pago = 'MIXTO' THEN COALESCE(pago_con - cambio, total)
        ELSE 0.00 
    END,
    monto_tarjeta = CASE WHEN metodo_pago = 'TARJETA' THEN total ELSE 0.00 END,
    monto_transferencia = CASE WHEN metodo_pago = 'TRANSFERENCIA' THEN total ELSE 0.00 END,
    monto_credito = CASE 
        WHEN metodo_pago = 'CREDITO' THEN total
        WHEN metodo_pago = 'MIXTO' AND total > pago_con THEN (total - pago_con)
        ELSE 0.00 
    END
WHERE monto_efectivo = 0.00 AND monto_tarjeta = 0.00 AND monto_transferencia = 0.00 AND monto_credito = 0.00 AND total > 0.00;

ALTER TABLE public.customers ADD COLUMN IF NOT EXISTS siempre_mayoreo BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE public.customers ADD COLUMN IF NOT EXISTS tipo_descuento TEXT NOT NULL DEFAULT 'NONE';
ALTER TABLE public.customers ADD COLUMN IF NOT EXISTS porcentaje_descuento NUMERIC(10, 2) NOT NULL DEFAULT 0.00;

UPDATE public.customers
SET tipo_descuento = 'WHOLESALE'
WHERE siempre_mayoreo = true AND (tipo_descuento IS NULL OR tipo_descuento = 'NONE');

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'check_customer_tipo_descuento'
    ) THEN
        ALTER TABLE public.customers
        ADD CONSTRAINT check_customer_tipo_descuento
        CHECK (tipo_descuento IN ('NONE', 'WHOLESALE', 'COST_PLUS_PERCENTAGE', 'RETAIL_MINUS_PERCENTAGE'));
    END IF;
END $$;

-- Convert products.created_at from legacy TIMESTAMPTZ to BIGINT milliseconds:
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'products' 
          AND column_name = 'created_at' AND data_type = 'timestamp with time zone'
    ) THEN
        ALTER TABLE public.products 
        ALTER COLUMN created_at DROP DEFAULT;
        ALTER TABLE public.products 
        ALTER COLUMN created_at TYPE BIGINT 
        USING COALESCE((extract(epoch from created_at) * 1000)::bigint, updated_at, 0);
        ALTER TABLE public.products 
        ALTER COLUMN created_at SET DEFAULT (extract(epoch from now()) * 1000)::bigint;
    END IF;
END $$;

ALTER TABLE public.products ADD COLUMN IF NOT EXISTS precio_delivery NUMERIC(12, 2) NOT NULL DEFAULT 0.00;
ALTER TABLE public.sale_items ADD COLUMN IF NOT EXISTS es_delivery BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE public.sale_items ADD COLUMN IF NOT EXISTS es_descuento BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE public.sale_items DROP CONSTRAINT IF EXISTS sale_items_product_id_fkey;

ALTER TABLE public.store_settings ADD COLUMN IF NOT EXISTS store_name TEXT NOT NULL DEFAULT '';
ALTER TABLE public.store_settings ADD COLUMN IF NOT EXISTS store_address TEXT NOT NULL DEFAULT '';
ALTER TABLE public.store_settings ADD COLUMN IF NOT EXISTS store_phone TEXT NOT NULL DEFAULT '';
ALTER TABLE public.store_settings ADD COLUMN IF NOT EXISTS receipt_footer TEXT NOT NULL DEFAULT '';
ALTER TABLE public.store_settings ADD COLUMN IF NOT EXISTS default_delivery_margin NUMERIC(10, 4) NOT NULL DEFAULT 0.0;
ALTER TABLE public.store_settings ADD COLUMN IF NOT EXISTS round_retail_price BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE public.store_settings ADD COLUMN IF NOT EXISTS round_wholesale_price BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE public.store_settings ADD COLUMN IF NOT EXISTS round_delivery_price BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE public.store_settings ADD COLUMN IF NOT EXISTS round_ticket_total BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE public.store_settings ADD COLUMN IF NOT EXISTS disallow_card_payment_on_wholesale BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE public.store_settings ADD COLUMN IF NOT EXISTS prioritize_delivery_price BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE public.store_settings ADD COLUMN IF NOT EXISTS auto_wholesale_by_quantity BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE public.store_settings ADD COLUMN IF NOT EXISTS auto_wholesale_quantity_threshold INTEGER NOT NULL DEFAULT 3;
ALTER TABLE public.store_settings ADD COLUMN IF NOT EXISTS auto_wholesale_by_ticket_total BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE public.store_settings ADD COLUMN IF NOT EXISTS auto_wholesale_ticket_total_threshold NUMERIC(12, 2) NOT NULL DEFAULT 500.00;

-- Si existían las columnas antiguas (is_rounding_enabled / round_product_prices), migrar su estado efectivo y eliminarlas:
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_schema = 'public' AND table_name = 'store_settings' AND column_name = 'round_product_prices'
    ) THEN
        IF EXISTS (
            SELECT 1 FROM information_schema.columns 
            WHERE table_schema = 'public' AND table_name = 'store_settings' AND column_name = 'is_rounding_enabled'
        ) THEN
            UPDATE public.store_settings 
            SET round_retail_price    = COALESCE(is_rounding_enabled, false) AND COALESCE(round_product_prices, false),
                round_wholesale_price = COALESCE(is_rounding_enabled, false) AND COALESCE(round_product_prices, false),
                round_delivery_price  = COALESCE(is_rounding_enabled, false) AND COALESCE(round_product_prices, false),
                round_ticket_total    = COALESCE(is_rounding_enabled, false) AND COALESCE(round_ticket_total, false);
        ELSE
            UPDATE public.store_settings 
            SET round_retail_price    = COALESCE(round_product_prices, false),
                round_wholesale_price = COALESCE(round_product_prices, false),
                round_delivery_price  = COALESCE(round_product_prices, false);
        END IF;

        ALTER TABLE public.store_settings DROP COLUMN IF EXISTS round_product_prices;
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_schema = 'public' AND table_name = 'store_settings' AND column_name = 'is_rounding_enabled'
    ) THEN
        ALTER TABLE public.store_settings DROP COLUMN IF EXISTS is_rounding_enabled;
    END IF;
END $$;

-- Bitácora de operaciones remotas y triggers:
CREATE TABLE IF NOT EXISTS public.remote_audit_logs (
    id          BIGSERIAL PRIMARY KEY,
    table_name  TEXT NOT NULL,
    operation   TEXT NOT NULL,
    record_id   TEXT NOT NULL,
    summary     TEXT,
    device_id   TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now())
);
CREATE INDEX IF NOT EXISTS idx_remote_audit_logs_created_at ON public.remote_audit_logs(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_remote_audit_logs_table ON public.remote_audit_logs(table_name);

CREATE OR REPLACE FUNCTION public.fn_log_remote_audit()
RETURNS TRIGGER AS $$
DECLARE
    v_table_name TEXT := TG_TABLE_NAME;
    v_op TEXT := TG_OP;
    v_record_id TEXT;
    v_summary TEXT;
BEGIN
    IF (v_op = 'DELETE') THEN
        v_record_id := OLD.id::text;
        IF v_table_name = 'products' THEN
            v_summary := 'Producto eliminado: ' || COALESCE(OLD.nombre, OLD.id);
        ELSIF v_table_name = 'customers' THEN
            v_summary := 'Cliente eliminado: ' || COALESCE(OLD.nombre, OLD.id);
        ELSIF v_table_name = 'customer_payments' THEN
            v_summary := 'Abono eliminado: $' || COALESCE(OLD.monto::text, '0');
        ELSIF v_table_name = 'cashiers' THEN
            v_summary := 'Cajero eliminado: ' || COALESCE(OLD.nombre, OLD.id);
        ELSIF v_table_name = 'sales' THEN
            v_summary := 'Venta eliminada: Folio #' || COALESCE(OLD.folio::text, OLD.id) || ' ($' || COALESCE(OLD.total::text, '0') || ')';
        ELSIF v_table_name = 'aguinaldos' THEN
            v_summary := 'Aguinaldo eliminado: ' || COALESCE(OLD.nombre, OLD.id);
        ELSIF v_table_name = 'aguinaldo_pictures' THEN
            v_summary := 'Imagen de aguinaldo eliminada: ' || COALESCE(OLD.storage_path, OLD.id);
        ELSE
            v_summary := 'Registro eliminado en ' || v_table_name;
        END IF;
    ELSIF (v_op = 'INSERT') THEN
        v_record_id := NEW.id::text;
        IF v_table_name = 'products' THEN
            v_summary := 'Producto creado: ' || NEW.nombre || ' ($' || NEW.precio || ')';
        ELSIF v_table_name = 'customers' THEN
            v_summary := 'Cliente registrado: ' || NEW.nombre;
        ELSIF v_table_name = 'customer_payments' THEN
            v_summary := 'Abono registrado: $' || NEW.monto || ' (' || NEW.metodo_pago || ')';
        ELSIF v_table_name = 'cashiers' THEN
            v_summary := 'Cajero registrado: ' || NEW.nombre;
        ELSIF v_table_name = 'sales' THEN
            v_summary := 'Venta creada: Folio #' || NEW.folio || ' ($' || NEW.total || ' - ' || NEW.metodo_pago || ')' || CASE WHEN NEW.cashier_name IS NOT NULL AND NEW.cashier_name != '' THEN ' • ' || NEW.cashier_name ELSE '' END;
        ELSIF v_table_name = 'store_settings' THEN
            v_summary := 'Ajustes de tienda guardados';
        ELSIF v_table_name = 'deleted_records' THEN
            v_summary := 'Baja registrada: ' || NEW.entity_type || ' (' || NEW.id || ')';
        ELSIF v_table_name = 'aguinaldos' THEN
            v_summary := 'Aguinaldo creado: ' || NEW.nombre || ' (Mano de obra: $' || NEW.mano_obra || ')';
        ELSIF v_table_name = 'aguinaldo_pictures' THEN
            v_summary := 'Imagen de aguinaldo agregada: ' || NEW.storage_path;
        ELSE
            v_summary := 'Nuevo registro en ' || v_table_name;
        END IF;
    ELSIF (v_op = 'UPDATE') THEN
        v_record_id := NEW.id::text;
        IF v_table_name = 'products' THEN
            v_summary := 'Producto modificado: ' || NEW.nombre || ' ($' || NEW.precio || ', stock: ' || NEW.piezas || ')';
        ELSIF v_table_name = 'customers' THEN
            v_summary := 'Cliente modificado: ' || NEW.nombre || ' (Límite: $' || NEW.limite_credito || ')';
        ELSIF v_table_name = 'customer_payments' THEN
            v_summary := 'Abono modificado: $' || NEW.monto;
        ELSIF v_table_name = 'cashiers' THEN
            v_summary := 'Cajero modificado: ' || NEW.nombre || ' (Activo: ' || CASE WHEN NEW.activo THEN 'Sí' ELSE 'No' END || ')';
        ELSIF v_table_name = 'sales' THEN
            v_summary := 'Venta modificada: Folio #' || NEW.folio || ' (Estado: ' || NEW.estado || ')';
        ELSIF v_table_name = 'store_settings' THEN
            v_summary := 'Ajustes de tienda actualizados';
        ELSIF v_table_name = 'aguinaldos' THEN
            v_summary := 'Aguinaldo modificado: ' || NEW.nombre || ' (Activo: ' || CASE WHEN NEW.activo THEN 'Sí' ELSE 'No' END || ')';
        ELSIF v_table_name = 'aguinaldo_pictures' THEN
            v_summary := 'Imagen de aguinaldo modificada: ' || NEW.storage_path || ' (Activo: ' || CASE WHEN NEW.activo THEN 'Sí' ELSE 'No' END || ')';
        ELSE
            v_summary := 'Registro actualizado en ' || v_table_name;
        END IF;
    END IF;

    INSERT INTO public.remote_audit_logs (table_name, operation, record_id, summary, created_at)
    VALUES (v_table_name, v_op, v_record_id, v_summary, now());

    RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

DROP TRIGGER IF EXISTS trg_audit_products ON public.products;
CREATE TRIGGER trg_audit_products AFTER INSERT OR UPDATE OR DELETE ON public.products FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

DROP TRIGGER IF EXISTS trg_audit_customers ON public.customers;
CREATE TRIGGER trg_audit_customers AFTER INSERT OR UPDATE OR DELETE ON public.customers FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

DROP TRIGGER IF EXISTS trg_audit_customer_payments ON public.customer_payments;
CREATE TRIGGER trg_audit_customer_payments AFTER INSERT OR UPDATE OR DELETE ON public.customer_payments FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

DROP TRIGGER IF EXISTS trg_audit_cashiers ON public.cashiers;
CREATE TRIGGER trg_audit_cashiers AFTER INSERT OR UPDATE OR DELETE ON public.cashiers FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

DROP TRIGGER IF EXISTS trg_audit_sales ON public.sales;
CREATE TRIGGER trg_audit_sales AFTER INSERT OR UPDATE OR DELETE ON public.sales FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

DROP TRIGGER IF EXISTS trg_audit_store_settings ON public.store_settings;
CREATE TRIGGER trg_audit_store_settings AFTER INSERT OR UPDATE OR DELETE ON public.store_settings FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

-- Control de concurrencia (evitar sobreescritura de datos obsoletos en sincronización):
CREATE OR REPLACE FUNCTION public.prevent_stale_data_overwrite()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.updated_at <= OLD.updated_at THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_prevent_stale_products ON public.products;
CREATE TRIGGER trg_prevent_stale_products BEFORE UPDATE ON public.products FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

DROP TRIGGER IF EXISTS trg_prevent_stale_customers ON public.customers;
CREATE TRIGGER trg_prevent_stale_customers BEFORE UPDATE ON public.customers FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

DROP TRIGGER IF EXISTS trg_prevent_stale_cashiers ON public.cashiers;
CREATE TRIGGER trg_prevent_stale_cashiers BEFORE UPDATE ON public.cashiers FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

DROP TRIGGER IF EXISTS trg_prevent_stale_store_settings ON public.store_settings;
CREATE TRIGGER trg_prevent_stale_store_settings BEFORE UPDATE ON public.store_settings FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

DROP TRIGGER IF EXISTS trg_prevent_stale_sales ON public.sales;
CREATE TRIGGER trg_prevent_stale_sales BEFORE UPDATE ON public.sales FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

DROP TRIGGER IF EXISTS trg_prevent_stale_shifts ON public.shifts;
CREATE TRIGGER trg_prevent_stale_shifts BEFORE UPDATE ON public.shifts FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

-- Integridad de nombres y códigos de barras (índices y prevención de duplicados):
DROP INDEX IF EXISTS public.idx_products_codigos;
CREATE UNIQUE INDEX IF NOT EXISTS idx_products_codigos ON public.products(codigos) WHERE codigos IS NOT NULL AND codigos <> '[]' AND codigos <> '';

CREATE OR REPLACE FUNCTION public.fn_check_duplicate_product_name()
RETURNS TRIGGER AS $$
DECLARE
    v_dup_id TEXT;
BEGIN
    IF NEW.nombre IS NOT NULL AND TRIM(NEW.nombre) != '' THEN
        SELECT id INTO v_dup_id
        FROM public.products
        WHERE id != NEW.id
          AND LOWER(TRIM(nombre)) = LOWER(TRIM(NEW.nombre))
        LIMIT 1;

        IF v_dup_id IS NOT NULL THEN
            RAISE EXCEPTION 'Nombre de producto duplicado: "%" ya existe (ID: %)', NEW.nombre, v_dup_id;
        END IF;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_check_duplicate_product_name ON public.products;
CREATE TRIGGER trg_check_duplicate_product_name BEFORE INSERT OR UPDATE ON public.products FOR EACH ROW EXECUTE FUNCTION public.fn_check_duplicate_product_name();

CREATE OR REPLACE FUNCTION public.fn_check_duplicate_barcode()
RETURNS TRIGGER AS $$
DECLARE
    v_code TEXT;
    v_dup_id TEXT;
    v_dup_name TEXT;
BEGIN
    IF NEW.activo AND NEW.codigos IS NOT NULL AND NEW.codigos != '[]' AND NEW.codigos != '' THEN
        BEGIN
            FOR v_code IN SELECT json_array_elements_text(NEW.codigos::json)
            LOOP
                IF v_code IS NOT NULL AND TRIM(v_code) != '' THEN
                    SELECT id, nombre INTO v_dup_id, v_dup_name
                    FROM public.products
                    WHERE id != NEW.id
                      AND activo = true
                      AND codigos::jsonb ? v_code
                    LIMIT 1;

                    IF v_dup_id IS NOT NULL THEN
                        RAISE EXCEPTION 'Código de barras duplicado: "%" ya está asignado al producto activo "%" (ID: %)', v_code, v_dup_name, v_dup_id;
                    END IF;
                END IF;
            END LOOP;
        EXCEPTION
            WHEN invalid_text_representation THEN
                NULL;
        END;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_check_duplicate_barcode ON public.products;
CREATE TRIGGER trg_check_duplicate_barcode BEFORE INSERT OR UPDATE ON public.products FOR EACH ROW EXECUTE FUNCTION public.fn_check_duplicate_barcode();

-- Habilitar Row Level Security (RLS) y Políticas para anon / service_role:
ALTER TABLE public.products ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "products_select_anon" ON public.products;
CREATE POLICY "products_select_anon" ON public.products FOR SELECT TO anon USING (true);

ALTER TABLE public.store_settings ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "store_settings_select_anon" ON public.store_settings;
CREATE POLICY "store_settings_select_anon" ON public.store_settings FOR SELECT TO anon USING (true);

ALTER TABLE public.cashiers ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "cashiers_select_anon" ON public.cashiers;
CREATE POLICY "cashiers_select_anon" ON public.cashiers FOR SELECT TO anon USING (true);
DROP POLICY IF EXISTS "cashiers_insert_anon" ON public.cashiers;
CREATE POLICY "cashiers_insert_anon" ON public.cashiers FOR INSERT TO anon WITH CHECK (true);
DROP POLICY IF EXISTS "cashiers_update_anon" ON public.cashiers;
CREATE POLICY "cashiers_update_anon" ON public.cashiers FOR UPDATE TO anon USING (true) WITH CHECK (true);

ALTER TABLE public.deleted_records ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "deleted_records_select_anon" ON public.deleted_records;
CREATE POLICY "deleted_records_select_anon" ON public.deleted_records FOR SELECT TO anon USING (true);

ALTER TABLE public.remote_audit_logs ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "remote_audit_logs_select_anon" ON public.remote_audit_logs;
CREATE POLICY "remote_audit_logs_select_anon" ON public.remote_audit_logs FOR SELECT TO anon USING (true);

ALTER TABLE public.sales ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "sales_select_anon" ON public.sales;
CREATE POLICY "sales_select_anon" ON public.sales FOR SELECT TO anon USING (true);
DROP POLICY IF EXISTS "sales_insert_anon" ON public.sales;
CREATE POLICY "sales_insert_anon" ON public.sales FOR INSERT TO anon WITH CHECK (true);
DROP POLICY IF EXISTS "sales_update_anon" ON public.sales;
CREATE POLICY "sales_update_anon" ON public.sales FOR UPDATE TO anon USING (true) WITH CHECK (true);

ALTER TABLE public.sale_items ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "sale_items_select_anon" ON public.sale_items;
CREATE POLICY "sale_items_select_anon" ON public.sale_items FOR SELECT TO anon USING (true);
DROP POLICY IF EXISTS "sale_items_insert_anon" ON public.sale_items;
CREATE POLICY "sale_items_insert_anon" ON public.sale_items FOR INSERT TO anon WITH CHECK (true);
DROP POLICY IF EXISTS "sale_items_update_anon" ON public.sale_items;
CREATE POLICY "sale_items_update_anon" ON public.sale_items FOR UPDATE TO anon USING (true) WITH CHECK (true);

ALTER TABLE public.customers ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "customers_select_anon" ON public.customers;
CREATE POLICY "customers_select_anon" ON public.customers FOR SELECT TO anon USING (true);
DROP POLICY IF EXISTS "customers_insert_anon" ON public.customers;
CREATE POLICY "customers_insert_anon" ON public.customers FOR INSERT TO anon WITH CHECK (true);
DROP POLICY IF EXISTS "customers_update_anon" ON public.customers;
CREATE POLICY "customers_update_anon" ON public.customers FOR UPDATE TO anon USING (true) WITH CHECK (true);

ALTER TABLE public.customer_payments ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "customer_payments_select_anon" ON public.customer_payments;
CREATE POLICY "customer_payments_select_anon" ON public.customer_payments FOR SELECT TO anon USING (true);
DROP POLICY IF EXISTS "customer_payments_insert_anon" ON public.customer_payments;
CREATE POLICY "customer_payments_insert_anon" ON public.customer_payments FOR INSERT TO anon WITH CHECK (true);
DROP POLICY IF EXISTS "customer_payments_update_anon" ON public.customer_payments;
CREATE POLICY "customer_payments_update_anon" ON public.customer_payments FOR UPDATE TO anon USING (true) WITH CHECK (true);

ALTER TABLE public.shifts ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "shifts_select_anon" ON public.shifts;
CREATE POLICY "shifts_select_anon" ON public.shifts FOR SELECT TO anon USING (true);
DROP POLICY IF EXISTS "shifts_insert_anon" ON public.shifts;
CREATE POLICY "shifts_insert_anon" ON public.shifts FOR INSERT TO anon WITH CHECK (true);
DROP POLICY IF EXISTS "shifts_update_anon" ON public.shifts;
CREATE POLICY "shifts_update_anon" ON public.shifts FOR UPDATE TO anon USING (true) WITH CHECK (true);

ALTER TABLE public.cash_movements ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "cash_movements_select_anon" ON public.cash_movements;
CREATE POLICY "cash_movements_select_anon" ON public.cash_movements FOR SELECT TO anon USING (true);
DROP POLICY IF EXISTS "cash_movements_insert_anon" ON public.cash_movements;
CREATE POLICY "cash_movements_insert_anon" ON public.cash_movements FOR INSERT TO anon WITH CHECK (true);
DROP POLICY IF EXISTS "cash_movements_update_anon" ON public.cash_movements;
CREATE POLICY "cash_movements_update_anon" ON public.cash_movements FOR UPDATE TO anon USING (true) WITH CHECK (true);

-- =========================================================================
-- MIGRACIÓN IDEMPOTENTE: MÓDULO DE AGUINALDOS (PoSKMP)
-- =========================================================================
CREATE TABLE IF NOT EXISTS public.aguinaldos (
    id         TEXT PRIMARY KEY,
    nombre     TEXT NOT NULL,
    mano_obra  NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    activo     BOOLEAN NOT NULL DEFAULT true,
    created_at BIGINT NOT NULL DEFAULT (extract(epoch from now()) * 1000)::bigint,
    updated_at BIGINT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_aguinaldos_updated_at ON public.aguinaldos(updated_at);
CREATE INDEX IF NOT EXISTS idx_aguinaldos_activo ON public.aguinaldos(activo);

CREATE TABLE IF NOT EXISTS public.aguinaldo_items (
    id           TEXT PRIMARY KEY,
    aguinaldo_id TEXT NOT NULL REFERENCES public.aguinaldos(id) ON DELETE CASCADE,
    product_id   TEXT NOT NULL,
    piezas       NUMERIC(10, 3) NOT NULL DEFAULT 1.000,
    tipo_precio  TEXT NOT NULL DEFAULT 'REGULAR',
    orden        INTEGER NOT NULL DEFAULT 0,
    activo       BOOLEAN NOT NULL DEFAULT true,
    created_at   BIGINT NOT NULL DEFAULT (extract(epoch from now()) * 1000)::bigint,
    updated_at   BIGINT NOT NULL,
    CONSTRAINT check_aguinaldo_item_tipo_precio CHECK (tipo_precio IN ('REGULAR', 'WHOLESALE', 'DELIVERY'))
);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'check_aguinaldo_item_tipo_precio'
    ) THEN
        ALTER TABLE public.aguinaldo_items
            ADD CONSTRAINT check_aguinaldo_item_tipo_precio
            CHECK (tipo_precio IN ('REGULAR', 'WHOLESALE', 'DELIVERY'));
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_aguinaldo_items_aguinaldo_id ON public.aguinaldo_items(aguinaldo_id);
CREATE INDEX IF NOT EXISTS idx_aguinaldo_items_product_id ON public.aguinaldo_items(product_id);
CREATE INDEX IF NOT EXISTS idx_aguinaldo_items_activo ON public.aguinaldo_items(activo);
CREATE INDEX IF NOT EXISTS idx_aguinaldo_items_updated_at ON public.aguinaldo_items(updated_at);

DROP TRIGGER IF EXISTS trg_audit_aguinaldos ON public.aguinaldos;
CREATE TRIGGER trg_audit_aguinaldos AFTER INSERT OR UPDATE OR DELETE ON public.aguinaldos FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

DROP TRIGGER IF EXISTS trg_prevent_stale_aguinaldos ON public.aguinaldos;
CREATE TRIGGER trg_prevent_stale_aguinaldos BEFORE UPDATE ON public.aguinaldos FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

DROP TRIGGER IF EXISTS trg_prevent_stale_aguinaldo_items ON public.aguinaldo_items;
CREATE TRIGGER trg_prevent_stale_aguinaldo_items BEFORE UPDATE ON public.aguinaldo_items FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

ALTER TABLE public.aguinaldos ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "aguinaldos_select_anon" ON public.aguinaldos;
CREATE POLICY "aguinaldos_select_anon" ON public.aguinaldos FOR SELECT TO anon USING (true);
DROP POLICY IF EXISTS "aguinaldos_insert_anon" ON public.aguinaldos;
CREATE POLICY "aguinaldos_insert_anon" ON public.aguinaldos FOR INSERT TO anon WITH CHECK (true);
DROP POLICY IF EXISTS "aguinaldos_update_anon" ON public.aguinaldos;
CREATE POLICY "aguinaldos_update_anon" ON public.aguinaldos FOR UPDATE TO anon USING (true) WITH CHECK (true);

ALTER TABLE public.aguinaldo_items ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "aguinaldo_items_select_anon" ON public.aguinaldo_items;
CREATE POLICY "aguinaldo_items_select_anon" ON public.aguinaldo_items FOR SELECT TO anon USING (true);
DROP POLICY IF EXISTS "aguinaldo_items_insert_anon" ON public.aguinaldo_items;
CREATE POLICY "aguinaldo_items_insert_anon" ON public.aguinaldo_items FOR INSERT TO anon WITH CHECK (true);
DROP POLICY IF EXISTS "aguinaldo_items_update_anon" ON public.aguinaldo_items;
CREATE POLICY "aguinaldo_items_update_anon" ON public.aguinaldo_items FOR UPDATE TO anon USING (true) WITH CHECK (true);

-- =========================================================================
-- MIGRACIÓN IDEMPOTENTE: IMÁGENES DE AGUINALDOS (PoSKMP)
-- =========================================================================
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

CREATE INDEX IF NOT EXISTS idx_aguinaldo_pictures_aguinaldo_id ON public.aguinaldo_pictures(aguinaldo_id);
CREATE INDEX IF NOT EXISTS idx_aguinaldo_pictures_activo ON public.aguinaldo_pictures(activo);
CREATE INDEX IF NOT EXISTS idx_aguinaldo_pictures_updated_at ON public.aguinaldo_pictures(updated_at);

DROP TRIGGER IF EXISTS trg_audit_aguinaldo_pictures ON public.aguinaldo_pictures;
CREATE TRIGGER trg_audit_aguinaldo_pictures AFTER INSERT OR UPDATE OR DELETE ON public.aguinaldo_pictures FOR EACH ROW EXECUTE FUNCTION public.fn_log_remote_audit();

DROP TRIGGER IF EXISTS trg_prevent_stale_aguinaldo_pictures ON public.aguinaldo_pictures;
CREATE TRIGGER trg_prevent_stale_aguinaldo_pictures BEFORE UPDATE ON public.aguinaldo_pictures FOR EACH ROW EXECUTE FUNCTION public.prevent_stale_data_overwrite();

GRANT SELECT, INSERT, UPDATE ON TABLE public.aguinaldo_pictures TO anon, authenticated;
GRANT ALL ON TABLE public.aguinaldo_pictures TO service_role;

ALTER TABLE public.aguinaldo_pictures ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "aguinaldo_pictures_select_anon" ON public.aguinaldo_pictures;
CREATE POLICY "aguinaldo_pictures_select_anon" ON public.aguinaldo_pictures FOR SELECT TO anon USING (true);
DROP POLICY IF EXISTS "aguinaldo_pictures_insert_anon" ON public.aguinaldo_pictures;
CREATE POLICY "aguinaldo_pictures_insert_anon" ON public.aguinaldo_pictures FOR INSERT TO anon WITH CHECK (true);
DROP POLICY IF EXISTS "aguinaldo_pictures_update_anon" ON public.aguinaldo_pictures;
CREATE POLICY "aguinaldo_pictures_update_anon" ON public.aguinaldo_pictures FOR UPDATE TO anon USING (true) WITH CHECK (true);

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
        RAISE NOTICE 'Sin privilegios suficientes sobre storage.objects (42501). Configura las políticas del bucket "aguinaldo-pictures" manualmente desde Supabase Dashboard -> Storage -> Policies (ver docs/SUPABASE_AGUINALDO_PICTURES_SETUP.md).';
END $$;
*/
