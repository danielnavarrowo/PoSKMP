package com.dnavarro.poskmp.data.source.local

class FakeAguinaldoPictureFileStore : AguinaldoPictureFileStore {

    private val filesByStoragePath = LinkedHashMap<String, ByteArray>()

    var saveError: Throwable? = null
    var readError: Throwable? = null
    var deleteError: Throwable? = null

    val savedPaths = mutableListOf<String>()
    val deletedPaths = mutableListOf<String>()

    override suspend fun savePicture(storagePath: String, bytes: ByteArray): String {
        saveError?.let { throw it }
        require(bytes.isNotEmpty()) { "Picture bytes must not be empty" }
        val normalized = normalizePath(storagePath)
        synchronized(this) {
            filesByStoragePath[normalized] = bytes.copyOf()
            savedPaths.add(normalized)
        }
        return "$FAKE_PATH_PREFIX$normalized"
    }

    override suspend fun readPicture(storagePath: String, localFilePath: String?): ByteArray? {
        readError?.let { throw it }
        val keys = resolveCandidateKeys(storagePath, localFilePath)
        synchronized(this) {
            for (key in keys) {
                val found = filesByStoragePath[key]
                if (found != null) {
                    return found.copyOf()
                }
            }
            return null
        }
    }

    override suspend fun deletePicture(storagePath: String, localFilePath: String?) {
        deleteError?.let { throw it }
        val keys = resolveCandidateKeys(storagePath, localFilePath)
        synchronized(this) {
            for (key in keys) {
                if (filesByStoragePath.remove(key) != null) {
                    deletedPaths.add(key)
                }
            }
        }
    }

    override suspend fun exists(storagePath: String, localFilePath: String?): Boolean {
        val keys = resolveCandidateKeys(storagePath, localFilePath)
        synchronized(this) {
            return keys.any { filesByStoragePath.containsKey(it) }
        }
    }

    override suspend fun clearAll() {
        synchronized(this) {
            filesByStoragePath.clear()
        }
    }

    fun simulateMissingFileOnDisk(storagePath: String) {
        val normalized = normalizePath(storagePath)
        synchronized(this) {
            filesByStoragePath.remove(normalized)
        }
    }

    fun storedFileCount(): Int = synchronized(this) { filesByStoragePath.size }

    fun getStoredBytes(storagePath: String): ByteArray? = synchronized(this) {
        filesByStoragePath[normalizePath(storagePath)]?.copyOf()
    }

    private fun resolveCandidateKeys(storagePath: String, localFilePath: String?): List<String> {
        val keys = mutableListOf<String>()
        if (!localFilePath.isNullOrBlank()) {
            val fromLocal = localFilePath.trim()
                .removePrefix(FAKE_PATH_PREFIX)
                .replace('\\', '/')
                .trimStart('/')
            if (fromLocal.isNotBlank()) {
                keys.add(fromLocal)
            }
        }
        if (storagePath.isNotBlank()) {
            val normalized = normalizePath(storagePath)
            if (!keys.contains(normalized)) {
                keys.add(normalized)
            }
        }
        return keys
    }

    private fun normalizePath(storagePath: String): String {
        val normalized = storagePath.replace('\\', '/').trim().trimStart('/')
        require(normalized.isNotEmpty() && !normalized.contains('\u0000')) {
            "Invalid aguinaldo picture storage path: $storagePath"
        }
        val segments = normalized.split('/')
        require(segments.none { it.isBlank() || it == "." || it == ".." }) {
            "Unsafe aguinaldo picture storage path: $storagePath"
        }
        return normalized
    }

    companion object {
        const val FAKE_PATH_PREFIX = "fake://aguinaldo_pictures/"
    }
}
