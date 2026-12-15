package com.dnavarro.poskmp.data

import com.dnavarro.poskmp.data.source.local.AguinaldoPictureFileStore
import com.dnavarro.poskmp.data.source.local.createAguinaldoPictureFileStore
import com.dnavarro.poskmp.data.source.remote.SupabaseRemoteDataSource
import com.dnavarro.poskmp.db.AppDatabase
import com.dnavarro.poskmp.domain.model.AguinaldoPicture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class AguinaldoPictureLoader(
    private val database: AppDatabase,
    private val remoteDataSource: SupabaseRemoteDataSource,
    private val settingsRepository: SettingsRepository,
    private val pictureFileStore: AguinaldoPictureFileStore = createAguinaldoPictureFileStore()
) {
    companion object {
        const val MAX_MEMORY_CACHE_BYTES: Long = 16L * 1024L * 1024L // 16 MiB
    }

    private class KeyLock(
        val mutex: Mutex = Mutex(),
        var waiters: Int = 0
    )

    private val cacheMutex = Mutex()
    private val memoryCache = LinkedHashMap<String, ByteArray>()
    private var currentCacheBytes: Long = 0L

    private val locksMapMutex = Mutex()
    private val locksByPath = HashMap<String, KeyLock>()

    suspend fun loadPictureBytes(picture: AguinaldoPicture): ByteArray? {
        val storagePath = picture.storagePath.trim()
        if (storagePath.isBlank()) return null

        getFromCache(storagePath)?.let { return it }

        return withStoragePathLock(storagePath) {
            getFromCache(storagePath)?.let { return@withStoragePathLock it }

            val diskBytes = withContext(Dispatchers.IO) {
                try {
                    pictureFileStore.readPicture(storagePath, picture.localFilePath)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
            if (diskBytes != null && diskBytes.isNotEmpty()) {
                putInCache(storagePath, diskBytes)
                return@withStoragePathLock diskBytes
            }

            val url = settingsRepository.supabaseUrlFlow.first()
            val key = settingsRepository.supabaseKeyFlow.first()
            if (url.isBlank() || key.isBlank()) {
                return@withStoragePathLock null
            }

            val downloadResult = remoteDataSource.downloadAguinaldoPictureObject(
                url = url,
                key = key,
                storagePath = storagePath
            )
            val downloadedBytes = downloadResult.getOrNull()?.takeIf { it.isNotEmpty() }
                ?: return@withStoragePathLock null

            withContext(Dispatchers.IO) {
                try {
                    val savedPath = pictureFileStore.savePicture(storagePath, downloadedBytes)
                    database.appDatabaseQueries.updateAguinaldoPictureLocalPath(
                        local_file_path = savedPath,
                        id = picture.id
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Display downloaded bytes even if local cache write fails
                }
            }

            putInCache(storagePath, downloadedBytes)
            downloadedBytes
        }
    }

    suspend fun evict(storagePath: String) {
        val key = storagePath.trim()
        if (key.isBlank()) return
        cacheMutex.withLock {
            val removed = memoryCache.remove(key)
            if (removed != null) {
                currentCacheBytes = (currentCacheBytes - removed.size.toLong()).coerceAtLeast(0L)
            }
        }
    }

    suspend fun clearMemoryCache() {
        cacheMutex.withLock {
            memoryCache.clear()
            currentCacheBytes = 0L
        }
    }

    private suspend fun getFromCache(storagePath: String): ByteArray? = cacheMutex.withLock {
        val existing = memoryCache.remove(storagePath) ?: return@withLock null
        memoryCache[storagePath] = existing
        existing
    }

    private suspend fun putInCache(storagePath: String, bytes: ByteArray) {
        val entrySize = bytes.size.toLong()
        if (entrySize !in 1..MAX_MEMORY_CACHE_BYTES) return

        cacheMutex.withLock {
            memoryCache.remove(storagePath)?.let { previous ->
                currentCacheBytes = (currentCacheBytes - previous.size.toLong()).coerceAtLeast(0L)
            }
            val iterator = memoryCache.entries.iterator()
            while (currentCacheBytes + entrySize > MAX_MEMORY_CACHE_BYTES && iterator.hasNext()) {
                val eldest = iterator.next()
                currentCacheBytes = (currentCacheBytes - eldest.value.size.toLong()).coerceAtLeast(0L)
                iterator.remove()
            }
            memoryCache[storagePath] = bytes
            currentCacheBytes += entrySize
        }
    }

    private suspend fun <T> withStoragePathLock(storagePath: String, block: suspend () -> T): T {
        val keyLock = locksMapMutex.withLock {
            val existing = locksByPath[storagePath]
            if (existing != null) {
                existing.waiters++
                existing
            } else {
                KeyLock(waiters = 1).also { locksByPath[storagePath] = it }
            }
        }
        return try {
            keyLock.mutex.withLock {
                block()
            }
        } finally {
            locksMapMutex.withLock {
                keyLock.waiters--
                if (keyLock.waiters <= 0) {
                    locksByPath.remove(storagePath)
                }
            }
        }
    }
}
