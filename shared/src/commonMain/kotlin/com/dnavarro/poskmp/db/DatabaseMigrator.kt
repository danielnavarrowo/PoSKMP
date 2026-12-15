package com.dnavarro.poskmp.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver

object DatabaseMigrator {
    fun migrate(driver: SqlDriver) {
        val createTableStatements = listOf(
            """
            CREATE TABLE IF NOT EXISTS products (
                id             TEXT    PRIMARY KEY NOT NULL,
                codigos        TEXT    NOT NULL DEFAULT '[]',
                nombre         TEXT    NOT NULL COLLATE NOCASE,
                precio         REAL    NOT NULL DEFAULT 0,
                costo          REAL    NOT NULL DEFAULT 0,
                categoria      TEXT    DEFAULT 'Sin categoría',
                activo         INTEGER NOT NULL DEFAULT 1,
                por_peso       INTEGER NOT NULL DEFAULT 0,
                precio_mayoreo REAL    NOT NULL DEFAULT 0,
                es_favorito    INTEGER NOT NULL DEFAULT 0,
                piezas         REAL    NOT NULL DEFAULT 1.0,
                precio_delivery REAL   NOT NULL DEFAULT 0,
                created_at     INTEGER NOT NULL DEFAULT 0,
                updated_at     INTEGER NOT NULL DEFAULT 0,
                sync_state     TEXT    NOT NULL DEFAULT 'PENDING_INSERT'
            );
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS customers (
                id              TEXT    PRIMARY KEY NOT NULL,
                nombre          TEXT    NOT NULL,
                telefono        TEXT    NOT NULL DEFAULT '',
                direccion       TEXT    NOT NULL DEFAULT '',
                notas           TEXT    NOT NULL DEFAULT '',
                limite_credito  REAL    NOT NULL DEFAULT 0.0,
                siempre_mayoreo INTEGER NOT NULL DEFAULT 0,
                activo          INTEGER NOT NULL DEFAULT 1,
                created_at      INTEGER NOT NULL DEFAULT 0,
                updated_at      INTEGER NOT NULL DEFAULT 0,
                sync_state      TEXT    NOT NULL DEFAULT 'PENDING_INSERT',
                tipo_descuento  TEXT    NOT NULL DEFAULT 'NONE',
                porcentaje_descuento REAL NOT NULL DEFAULT 0.0
            );
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS customer_payments (
                id          TEXT    PRIMARY KEY NOT NULL,
                customer_id TEXT    NOT NULL,
                monto       REAL    NOT NULL,
                metodo_pago TEXT    NOT NULL DEFAULT 'EFECTIVO',
                notas       TEXT    NOT NULL DEFAULT '',
                created_at  INTEGER NOT NULL,
                sync_state  TEXT    NOT NULL DEFAULT 'PENDING_INSERT',
                FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE
            );
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS sales (
                id             TEXT    PRIMARY KEY NOT NULL,
                folio          INTEGER NOT NULL,
                total          REAL    NOT NULL,
                total_original REAL    NOT NULL DEFAULT 0,
                total_costo    REAL    NOT NULL DEFAULT 0,
                ganancia       REAL    NOT NULL DEFAULT 0,
                pago_con       REAL    NOT NULL DEFAULT 0,
                cambio         REAL    NOT NULL DEFAULT 0,
                metodo_pago    TEXT    NOT NULL DEFAULT 'EFECTIVO',
                total_items    REAL    NOT NULL DEFAULT 0,
                customer_id    TEXT    DEFAULT NULL,
                created_at     INTEGER NOT NULL,
                sync_state     TEXT    NOT NULL DEFAULT 'PENDING_INSERT',
                shift_id       TEXT    DEFAULT NULL,
                cashier_id     TEXT    DEFAULT NULL,
                cashier_name   TEXT    DEFAULT NULL,
                estado         TEXT    NOT NULL DEFAULT 'COMPLETADA',
                es_foranea     INTEGER NOT NULL DEFAULT 0,
                monto_efectivo REAL    NOT NULL DEFAULT 0.0,
                monto_tarjeta  REAL    NOT NULL DEFAULT 0.0,
                monto_transferencia REAL NOT NULL DEFAULT 0.0,
                monto_credito  REAL    NOT NULL DEFAULT 0.0,
                updated_at     INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE SET NULL
            );
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS sale_items (
                id              TEXT    PRIMARY KEY NOT NULL,
                sale_id         TEXT    NOT NULL,
                product_id      TEXT,
                product_nombre  TEXT    NOT NULL,
                cantidad        REAL    NOT NULL,
                precio_unitario REAL    NOT NULL,
                costo_unitario  REAL    NOT NULL,
                subtotal        REAL    NOT NULL,
                ganancia        REAL    NOT NULL,
                es_mayoreo      INTEGER NOT NULL DEFAULT 0,
                es_delivery     INTEGER NOT NULL DEFAULT 0,
                es_descuento    INTEGER NOT NULL DEFAULT 0,
                created_at      INTEGER NOT NULL,
                FOREIGN KEY (sale_id) REFERENCES sales(id) ON DELETE CASCADE
            );
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS deleted_sync_records (
                id          TEXT    PRIMARY KEY NOT NULL,
                entity_type TEXT    NOT NULL,
                deleted_at  INTEGER NOT NULL
            );
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS cashiers (
                id         TEXT    PRIMARY KEY NOT NULL,
                nombre     TEXT    NOT NULL,
                pin        TEXT    NOT NULL DEFAULT '0000',
                activo     INTEGER NOT NULL DEFAULT 1,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                sync_state TEXT    NOT NULL DEFAULT 'PENDING_INSERT',
                device_id  TEXT    DEFAULT NULL
            );
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS shifts (
                id                   TEXT    PRIMARY KEY NOT NULL,
                cashier_id           TEXT    NOT NULL,
                cashier_name         TEXT    NOT NULL,
                start_time           INTEGER NOT NULL,
                end_time             INTEGER DEFAULT NULL,
                initial_cash         REAL    NOT NULL DEFAULT 0.0,
                final_cash_expected  REAL    DEFAULT NULL,
                final_cash_counted   REAL    DEFAULT NULL,
                difference           REAL    DEFAULT NULL,
                notes                TEXT    DEFAULT NULL,
                is_closed            INTEGER NOT NULL DEFAULT 0,
                sync_state           TEXT    NOT NULL DEFAULT 'PENDING_INSERT',
                updated_at           INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY (cashier_id) REFERENCES cashiers(id) ON DELETE RESTRICT
            );
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS cash_movements (
                id          TEXT    PRIMARY KEY NOT NULL,
                shift_id    TEXT    NOT NULL,
                cashier_id  TEXT    NOT NULL,
                tipo        TEXT    NOT NULL,
                monto       REAL    NOT NULL,
                motivo      TEXT    NOT NULL DEFAULT '',
                created_at  INTEGER NOT NULL,
                sync_state  TEXT    NOT NULL DEFAULT 'PENDING_INSERT',
                FOREIGN KEY (shift_id) REFERENCES shifts(id) ON DELETE CASCADE,
                FOREIGN KEY (cashier_id) REFERENCES cashiers(id) ON DELETE RESTRICT
            );
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS product_barcodes (
                barcode    TEXT PRIMARY KEY NOT NULL,
                product_id TEXT NOT NULL REFERENCES products(id) ON DELETE CASCADE
            );
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS aguinaldos (
                id         TEXT    PRIMARY KEY NOT NULL,
                nombre     TEXT    NOT NULL COLLATE NOCASE,
                mano_obra  REAL    NOT NULL DEFAULT 0.0,
                activo     INTEGER NOT NULL DEFAULT 1,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                sync_state TEXT    NOT NULL DEFAULT 'PENDING_INSERT'
            );
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS aguinaldo_items (
                id           TEXT    PRIMARY KEY NOT NULL,
                aguinaldo_id TEXT    NOT NULL,
                product_id   TEXT    NOT NULL,
                piezas       REAL    NOT NULL DEFAULT 1.0,
                tipo_precio  TEXT    NOT NULL DEFAULT 'REGULAR',
                orden        INTEGER NOT NULL DEFAULT 0,
                activo       INTEGER NOT NULL DEFAULT 1,
                created_at   INTEGER NOT NULL,
                updated_at   INTEGER NOT NULL,
                sync_state   TEXT    NOT NULL DEFAULT 'PENDING_INSERT',
                FOREIGN KEY (aguinaldo_id) REFERENCES aguinaldos(id) ON DELETE CASCADE
            );
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS aguinaldo_pictures (
                id              TEXT    PRIMARY KEY NOT NULL,
                aguinaldo_id    TEXT    NOT NULL,
                storage_path    TEXT    NOT NULL,
                mime_type       TEXT    NOT NULL DEFAULT 'image/jpeg',
                file_size_bytes INTEGER NOT NULL DEFAULT 0,
                orden           INTEGER NOT NULL DEFAULT 0,
                activo          INTEGER NOT NULL DEFAULT 1,
                created_at      INTEGER NOT NULL,
                updated_at      INTEGER NOT NULL,
                local_file_path TEXT    DEFAULT NULL,
                sync_state      TEXT    NOT NULL DEFAULT 'PENDING_INSERT',
                FOREIGN KEY (aguinaldo_id) REFERENCES aguinaldos(id) ON DELETE CASCADE
            );
            """.trimIndent()
        )

        for (sql in createTableStatements) {
            try {
                driver.execute(null, sql, 0)
            } catch (_: Exception) {}
        }

        // Migrate products columns
        ensureColumnExists(driver, "products", "piezas", "REAL NOT NULL DEFAULT 1.0")
        ensureColumnExists(driver, "products", "precio_mayoreo", "REAL NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "products", "precio_delivery", "REAL NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "products", "es_favorito", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "products", "por_peso", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "products", "categoria", "TEXT DEFAULT 'Sin categoría'")
        ensureColumnExists(driver, "products", "created_at", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "products", "updated_at", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "products", "sync_state", "TEXT NOT NULL DEFAULT 'SYNCED'")

        try {
            driver.execute(null, "UPDATE products SET created_at = updated_at WHERE created_at = 0 AND updated_at > 0;", 0)
        } catch (_: Exception) {}

        // Migrate customers columns
        ensureColumnExists(driver, "customers", "siempre_mayoreo", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "customers", "limite_credito", "REAL NOT NULL DEFAULT 0.0")
        ensureColumnExists(driver, "customers", "activo", "INTEGER NOT NULL DEFAULT 1")
        ensureColumnExists(driver, "customers", "telefono", "TEXT NOT NULL DEFAULT ''")
        ensureColumnExists(driver, "customers", "direccion", "TEXT NOT NULL DEFAULT ''")
        ensureColumnExists(driver, "customers", "notas", "TEXT NOT NULL DEFAULT ''")
        ensureColumnExists(driver, "customers", "created_at", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "customers", "updated_at", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "customers", "sync_state", "TEXT NOT NULL DEFAULT 'PENDING_INSERT'")
        ensureColumnExists(driver, "customers", "tipo_descuento", "TEXT NOT NULL DEFAULT 'NONE'")
        ensureColumnExists(driver, "customers", "porcentaje_descuento", "REAL NOT NULL DEFAULT 0.0")

        try {
            driver.execute(null, "UPDATE customers SET tipo_descuento = 'WHOLESALE' WHERE siempre_mayoreo = 1 AND (tipo_descuento IS NULL OR tipo_descuento = 'NONE');", 0)
        } catch (_: Exception) {}

        // Migrate sales columns
        ensureColumnExists(driver, "sales", "shift_id", "TEXT DEFAULT NULL")
        ensureColumnExists(driver, "sales", "cashier_id", "TEXT DEFAULT NULL")
        ensureColumnExists(driver, "sales", "cashier_name", "TEXT DEFAULT NULL")
        ensureColumnExists(driver, "sales", "customer_id", "TEXT DEFAULT NULL")
        ensureColumnExists(driver, "sales", "estado", "TEXT NOT NULL DEFAULT 'COMPLETADA'")
        ensureColumnExists(driver, "sales", "sync_state", "TEXT NOT NULL DEFAULT 'PENDING_INSERT'")
        ensureColumnExists(driver, "sales", "es_foranea", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "sales", "monto_efectivo", "REAL NOT NULL DEFAULT 0.0")
        ensureColumnExists(driver, "sales", "monto_tarjeta", "REAL NOT NULL DEFAULT 0.0")
        ensureColumnExists(driver, "sales", "monto_transferencia", "REAL NOT NULL DEFAULT 0.0")
        ensureColumnExists(driver, "sales", "monto_credito", "REAL NOT NULL DEFAULT 0.0")
        ensureColumnExists(driver, "sales", "updated_at", "INTEGER NOT NULL DEFAULT 0")

        try {
            driver.execute(null, "UPDATE sales SET updated_at = created_at WHERE updated_at = 0;", 0)
        } catch (_: Exception) {}

        try {
            driver.execute(null, """
                UPDATE sales
                SET 
                    monto_efectivo = CASE 
                        WHEN metodo_pago = 'EFECTIVO' THEN total
                        WHEN metodo_pago = 'MIXTO' THEN COALESCE(pago_con - cambio, total)
                        ELSE 0.0 
                    END,
                    monto_tarjeta = CASE WHEN metodo_pago = 'TARJETA' THEN total ELSE 0.0 END,
                    monto_transferencia = CASE WHEN metodo_pago = 'TRANSFERENCIA' THEN total ELSE 0.0 END,
                    monto_credito = CASE 
                        WHEN metodo_pago = 'CREDITO' THEN total
                        WHEN metodo_pago = 'MIXTO' AND total > pago_con THEN (total - pago_con)
                        ELSE 0.0 
                    END
                WHERE monto_efectivo = 0.0 AND monto_tarjeta = 0.0 AND monto_transferencia = 0.0 AND monto_credito = 0.0 AND total > 0.0;
            """.trimIndent(), 0)
        } catch (_: Exception) {}

        // Migrate sale_items columns
        ensureColumnExists(driver, "sale_items", "es_delivery", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "sale_items", "es_descuento", "INTEGER NOT NULL DEFAULT 0")

        // Migrate cashiers columns
        ensureColumnExists(driver, "cashiers", "device_id", "TEXT DEFAULT NULL")

        // Migrate shifts columns
        ensureColumnExists(driver, "shifts", "updated_at", "INTEGER NOT NULL DEFAULT 0")

        try {
            driver.execute(null, "UPDATE shifts SET updated_at = COALESCE(end_time, start_time) WHERE updated_at = 0;", 0)
        } catch (_: Exception) {}

        // Migrate aguinaldos columns
        ensureColumnExists(driver, "aguinaldos", "mano_obra", "REAL NOT NULL DEFAULT 0.0")
        ensureColumnExists(driver, "aguinaldos", "activo", "INTEGER NOT NULL DEFAULT 1")
        ensureColumnExists(driver, "aguinaldos", "created_at", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "aguinaldos", "updated_at", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "aguinaldos", "sync_state", "TEXT NOT NULL DEFAULT 'PENDING_INSERT'")

        // Migrate aguinaldo_items columns
        ensureColumnExists(driver, "aguinaldo_items", "piezas", "REAL NOT NULL DEFAULT 1.0")
        ensureColumnExists(driver, "aguinaldo_items", "tipo_precio", "TEXT NOT NULL DEFAULT 'REGULAR'")
        ensureColumnExists(driver, "aguinaldo_items", "orden", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "aguinaldo_items", "activo", "INTEGER NOT NULL DEFAULT 1")
        ensureColumnExists(driver, "aguinaldo_items", "created_at", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "aguinaldo_items", "updated_at", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "aguinaldo_items", "sync_state", "TEXT NOT NULL DEFAULT 'PENDING_INSERT'")

        // Migrate aguinaldo_pictures columns
        ensureColumnExists(driver, "aguinaldo_pictures", "storage_path", "TEXT NOT NULL DEFAULT ''")
        ensureColumnExists(driver, "aguinaldo_pictures", "mime_type", "TEXT NOT NULL DEFAULT 'image/jpeg'")
        ensureColumnExists(driver, "aguinaldo_pictures", "file_size_bytes", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "aguinaldo_pictures", "orden", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "aguinaldo_pictures", "activo", "INTEGER NOT NULL DEFAULT 1")
        ensureColumnExists(driver, "aguinaldo_pictures", "created_at", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "aguinaldo_pictures", "updated_at", "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(driver, "aguinaldo_pictures", "local_file_path", "TEXT DEFAULT NULL")
        ensureColumnExists(driver, "aguinaldo_pictures", "sync_state", "TEXT NOT NULL DEFAULT 'PENDING_INSERT'")

        // Deduplicate duplicate names or non-empty barcodes if any before creating unique indexes
        try {
            driver.execute(null, """
                UPDATE products 
                SET nombre = nombre || ' (' || SUBSTR(id, 1, 4) || ')'
                WHERE id NOT IN (
                    SELECT MIN(id) FROM products GROUP BY LOWER(TRIM(nombre))
                );
            """.trimIndent(), 0)
        } catch (_: Exception) {}

        try {
            driver.execute(null, """
                UPDATE products 
                SET codigos = '[]'
                WHERE codigos != '[]' AND codigos != '' AND id NOT IN (
                    SELECT MIN(id) FROM products WHERE codigos != '[]' AND codigos != '' GROUP BY codigos
                );
            """.trimIndent(), 0)
        } catch (_: Exception) {}

        // Indexes
        val indexStatements = listOf(
            "CREATE UNIQUE INDEX IF NOT EXISTS idx_products_nombre ON products(nombre COLLATE NOCASE)",
            "CREATE UNIQUE INDEX IF NOT EXISTS idx_products_codigos ON products(codigos) WHERE codigos IS NOT NULL AND codigos != '[]' AND codigos != ''",
            "CREATE INDEX IF NOT EXISTS idx_products_activo ON products(activo)",
            "CREATE INDEX IF NOT EXISTS idx_products_es_favorito ON products(es_favorito)",
            "CREATE INDEX IF NOT EXISTS idx_products_categoria ON products(categoria)",
            "CREATE INDEX IF NOT EXISTS idx_products_created_at ON products(created_at)",
            "CREATE INDEX IF NOT EXISTS idx_products_updated_at ON products(updated_at)",
            "CREATE INDEX IF NOT EXISTS idx_customers_activo ON customers(activo)",
            "CREATE INDEX IF NOT EXISTS idx_customers_nombre ON customers(nombre)",
            "CREATE INDEX IF NOT EXISTS idx_customer_payments_customer_id ON customer_payments(customer_id)",
            "CREATE INDEX IF NOT EXISTS idx_customer_payments_created_at ON customer_payments(created_at)",
            "CREATE INDEX IF NOT EXISTS idx_sales_created_at ON sales(created_at)",
            "CREATE INDEX IF NOT EXISTS idx_sales_updated_at ON sales(updated_at)",
            "CREATE INDEX IF NOT EXISTS idx_sales_cashier_id ON sales(cashier_id)",
            "CREATE INDEX IF NOT EXISTS idx_sales_customer_id ON sales(customer_id)",
            "CREATE INDEX IF NOT EXISTS idx_sales_shift_id ON sales(shift_id)",
            "CREATE INDEX IF NOT EXISTS idx_sales_estado ON sales(estado)",
            "CREATE INDEX IF NOT EXISTS idx_sales_es_foranea ON sales(es_foranea)",
            "CREATE INDEX IF NOT EXISTS idx_sale_items_sale_id ON sale_items(sale_id)",
            "CREATE INDEX IF NOT EXISTS idx_sale_items_product_id ON sale_items(product_id)",
            "CREATE INDEX IF NOT EXISTS idx_sale_items_created_at ON sale_items(created_at)",
            "CREATE INDEX IF NOT EXISTS idx_cashiers_activo ON cashiers(activo)",
            "CREATE INDEX IF NOT EXISTS idx_shifts_is_closed ON shifts(is_closed)",
            "CREATE INDEX IF NOT EXISTS idx_shifts_start_time ON shifts(start_time)",
            "CREATE INDEX IF NOT EXISTS idx_shifts_updated_at ON shifts(updated_at)",
            "CREATE INDEX IF NOT EXISTS idx_cash_movements_shift_id ON cash_movements(shift_id)",
            "CREATE INDEX IF NOT EXISTS idx_product_barcodes_product_id ON product_barcodes(product_id)",
            "CREATE INDEX IF NOT EXISTS idx_aguinaldos_activo ON aguinaldos(activo)",
            "CREATE INDEX IF NOT EXISTS idx_aguinaldos_updated_at ON aguinaldos(updated_at)",
            "CREATE INDEX IF NOT EXISTS idx_aguinaldos_nombre ON aguinaldos(nombre COLLATE NOCASE)",
            "CREATE INDEX IF NOT EXISTS idx_aguinaldo_items_aguinaldo_id ON aguinaldo_items(aguinaldo_id)",
            "CREATE INDEX IF NOT EXISTS idx_aguinaldo_items_product_id ON aguinaldo_items(product_id)",
            "CREATE INDEX IF NOT EXISTS idx_aguinaldo_items_activo ON aguinaldo_items(activo)",
            "CREATE INDEX IF NOT EXISTS idx_aguinaldo_items_updated_at ON aguinaldo_items(updated_at)",
            "CREATE INDEX IF NOT EXISTS idx_aguinaldo_pictures_aguinaldo_id ON aguinaldo_pictures(aguinaldo_id)",
            "CREATE INDEX IF NOT EXISTS idx_aguinaldo_pictures_activo ON aguinaldo_pictures(activo)",
            "CREATE INDEX IF NOT EXISTS idx_aguinaldo_pictures_updated_at ON aguinaldo_pictures(updated_at)"
        )

        for (sql in indexStatements) {
            try {
                driver.execute(null, sql, 0)
            } catch (_: Exception) {}
        }

        // Backfill product_barcodes if empty and products exist
        try {
            val countResult = driver.executeQuery(
                identifier = null,
                sql = "SELECT count(*) FROM product_barcodes;",
                mapper = { cursor ->
                    if (cursor.next().value) QueryResult.Value(cursor.getLong(0) ?: 0L)
                    else QueryResult.Value(0L)
                },
                parameters = 0
            )
            if (countResult.value == 0L) {
                val productsWithCodes = driver.executeQuery(
                    identifier = null,
                    sql = "SELECT id, codigos FROM products WHERE codigos IS NOT NULL AND codigos != '[]' AND codigos != '';",
                    mapper = { cursor ->
                        val list = mutableListOf<Pair<String, String>>()
                        while (cursor.next().value) {
                            val id = cursor.getString(0)
                            val codigos = cursor.getString(1)
                            if (id != null && codigos != null) {
                                list.add(id to codigos)
                            }
                        }
                        QueryResult.Value(list)
                    },
                    parameters = 0
                ).value

                for ((id, codigos) in productsWithCodes) {
                    val codes = com.dnavarro.poskmp.util.parseBarcodes(codigos)
                    for (code in codes) {
                        val trimmed = code.trim()
                        if (trimmed.isNotEmpty()) {
                            val escapedBarcode = trimmed.replace("'", "''")
                            val escapedId = id.replace("'", "''")
                            driver.execute(null, "INSERT OR IGNORE INTO product_barcodes (barcode, product_id) VALUES ('$escapedBarcode', '$escapedId');", 0)
                            val norm = com.dnavarro.poskmp.util.normalizeBarcode(trimmed)
                            if (norm.isNotEmpty() && norm != trimmed) {
                                val escapedNorm = norm.replace("'", "''")
                                driver.execute(null, "INSERT OR IGNORE INTO product_barcodes (barcode, product_id) VALUES ('$escapedNorm', '$escapedId');", 0)
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {}
    }

    private fun getTableColumns(driver: SqlDriver, tableName: String): Set<String> {
        return try {
            val queryResult = driver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info($tableName);",
                mapper = { cursor ->
                    val columns = mutableSetOf<String>()
                    while (cursor.next().value) {
                        val colName = cursor.getString(1)
                        if (colName != null) {
                            columns.add(colName.lowercase())
                        }
                    }
                    QueryResult.Value(columns)
                },
                parameters = 0
            )
            queryResult.value
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun ensureColumnExists(
        driver: SqlDriver,
        tableName: String,
        columnName: String,
        columnDefinition: String
    ) {
        val existingColumns = getTableColumns(driver, tableName)
        if (existingColumns.isNotEmpty() && !existingColumns.contains(columnName.lowercase())) {
            try {
                driver.execute(null, "ALTER TABLE $tableName ADD COLUMN $columnName $columnDefinition;", 0)
            } catch (_: Exception) {}
        }
    }
}
