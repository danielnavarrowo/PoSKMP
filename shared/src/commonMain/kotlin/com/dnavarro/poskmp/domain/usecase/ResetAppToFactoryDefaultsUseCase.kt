package com.dnavarro.poskmp.domain.usecase

import com.dnavarro.poskmp.data.SettingsRepository
import com.dnavarro.poskmp.data.source.local.AguinaldoPictureFileStore
import com.dnavarro.poskmp.data.source.local.createAguinaldoPictureFileStore
import com.dnavarro.poskmp.db.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ResetAppToFactoryDefaultsUseCase(
    private val settingsRepository: SettingsRepository,
    private val database: AppDatabase,
    private val pictureFileStore: AguinaldoPictureFileStore = createAguinaldoPictureFileStore()
) {
    suspend operator fun invoke(preserveSupabaseCredentials: Boolean = false): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // 1. Wipe all database tables within a transaction
            database.transaction {
                val queries = database.appDatabaseQueries
                queries.deleteAllAguinaldoPictures()
                queries.deleteAllAguinaldoItems()
                queries.deleteAllAguinaldos()
                queries.deleteAllCashMovements()
                queries.deleteAllShifts()
                queries.deleteAllCashiers()
                queries.deleteAllSaleItems()
                queries.deleteAllSales()
                queries.deleteAllCustomerPayments()
                queries.deleteAllCustomers()
                try {
                    queries.deleteAllProductBarcodes()
                } catch (_: Exception) {}
                queries.deleteAllProducts()
                queries.deleteAllDeletedSyncRecords()
            }

            // 2. Clear cached aguinaldo picture files
            pictureFileStore.clearAll()

            // 3. Clear all user preferences in DataStore back to defaults
            settingsRepository.clearAllSettings(preserveSupabaseCredentials)

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
