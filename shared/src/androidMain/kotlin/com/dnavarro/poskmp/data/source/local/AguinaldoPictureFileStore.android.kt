package com.dnavarro.poskmp.data.source.local

import com.dnavarro.poskmp.db.DatabaseDriverFactory
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class AndroidAguinaldoPictureFileStore(
    private val baseDirProvider: () -> File = {
        val context = DatabaseDriverFactory.appContext
            ?: throw IllegalStateException("DatabaseDriverFactory.appContext must be initialized on Android")
        File(context.filesDir, "aguinaldo_pictures")
    }
) : AguinaldoPictureFileStore {

    override suspend fun savePicture(storagePath: String, bytes: ByteArray): String = withContext(Dispatchers.IO) {
        require(bytes.isNotEmpty()) { "Picture bytes must not be empty" }
        val baseDir = baseDirProvider().canonicalFile
        val targetFile = resolveSafePath(baseDir, storagePath)
        targetFile.parentFile?.mkdirs()

        val tempFile = File(targetFile.parentFile, "${targetFile.name}.${System.nanoTime()}.tmp")
        try {
            tempFile.writeBytes(bytes)
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
        } finally {
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
        targetFile.absolutePath
    }

    override suspend fun readPicture(storagePath: String, localFilePath: String?): ByteArray? =
        withContext(Dispatchers.IO) {
            val baseDir = baseDirProvider().canonicalFile
            val candidate = resolveReadableFile(baseDir, storagePath, localFilePath) ?: return@withContext null
            try {
                candidate.readBytes()
            } catch (_: Exception) {
                null
            }
        }

    override suspend fun deletePicture(storagePath: String, localFilePath: String?) {
        withContext(Dispatchers.IO) {
            val baseDir = baseDirProvider().canonicalFile
            val basePrefix = canonicalPrefix(baseDir)

            if (!localFilePath.isNullOrBlank()) {
                val localFile = File(localFilePath).canonicalFile
                if (localFile.path.startsWith(basePrefix) && localFile.exists()) {
                    localFile.delete()
                    pruneEmptyParentDirs(localFile.parentFile, baseDir)
                }
            }

            if (storagePath.isNotBlank()) {
                val targetFile = resolveSafePath(baseDir, storagePath)
                if (targetFile.exists()) {
                    targetFile.delete()
                    pruneEmptyParentDirs(targetFile.parentFile, baseDir)
                }
            }
        }
    }

    override suspend fun exists(storagePath: String, localFilePath: String?): Boolean =
        withContext(Dispatchers.IO) {
            val baseDir = baseDirProvider().canonicalFile
            resolveReadableFile(baseDir, storagePath, localFilePath) != null
        }

    override suspend fun clearAll() {
        withContext(Dispatchers.IO) {
            val context = DatabaseDriverFactory.appContext ?: return@withContext
            val baseDir = File(context.filesDir, "aguinaldo_pictures")
            if (baseDir.exists()) {
                baseDir.deleteRecursively()
            }
        }
    }

    private fun resolveReadableFile(baseDir: File, storagePath: String, localFilePath: String?): File? {
        val basePrefix = canonicalPrefix(baseDir)
        if (!localFilePath.isNullOrBlank()) {
            val localFile = File(localFilePath).canonicalFile
            if (localFile.path.startsWith(basePrefix) && localFile.exists() && localFile.isFile) {
                return localFile
            }
        }
        if (storagePath.isBlank()) return null
        val targetFile = resolveSafePath(baseDir, storagePath)
        return targetFile.takeIf { it.exists() && it.isFile }
    }

    private fun resolveSafePath(baseDir: File, storagePath: String): File {
        val normalized = storagePath.replace('\\', '/').trim()
        require(normalized.isNotEmpty() && !normalized.contains('\u0000')) {
            "Invalid aguinaldo picture storage path"
        }
        val segments = normalized.split('/')
        require(segments.isNotEmpty() && segments.none { it.isBlank() || it == "." || it == ".." }) {
            "Unsafe aguinaldo picture storage path: $storagePath"
        }
        val targetFile = File(baseDir, segments.joinToString(File.separator)).canonicalFile
        val basePrefix = canonicalPrefix(baseDir)
        require(targetFile.path.startsWith(basePrefix)) {
            "Storage path escapes aguinaldo pictures directory: $storagePath"
        }
        return targetFile
    }

    private fun canonicalPrefix(baseDir: File): String {
        val path = baseDir.canonicalPath
        return if (path.endsWith(File.separator)) path else path + File.separator
    }

    private fun pruneEmptyParentDirs(startDir: File?, baseDir: File) {
        var current = startDir?.canonicalFile
        val baseCanonical = baseDir.canonicalFile
        while (current != null && current != baseCanonical && current.path.startsWith(canonicalPrefix(baseCanonical))) {
            val children = current.listFiles()
            if (children == null || children.isEmpty()) {
                current.delete()
                current = current.parentFile?.canonicalFile
            } else {
                break
            }
        }
    }
}

actual fun createAguinaldoPictureFileStore(): AguinaldoPictureFileStore = AndroidAguinaldoPictureFileStore()
