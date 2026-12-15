package com.dnavarro.poskmp.data.source.local

interface AguinaldoPictureFileStore {
    suspend fun savePicture(storagePath: String, bytes: ByteArray): String
    suspend fun readPicture(storagePath: String, localFilePath: String? = null): ByteArray?
    suspend fun deletePicture(storagePath: String, localFilePath: String? = null)
    suspend fun exists(storagePath: String, localFilePath: String? = null): Boolean
    suspend fun clearAll()
}

expect fun createAguinaldoPictureFileStore(): AguinaldoPictureFileStore
