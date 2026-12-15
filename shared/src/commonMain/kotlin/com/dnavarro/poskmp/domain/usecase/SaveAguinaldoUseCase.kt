package com.dnavarro.poskmp.domain.usecase

import com.dnavarro.poskmp.data.AguinaldoRepository
import com.dnavarro.poskmp.domain.model.ALLOWED_AGUINALDO_PICTURE_MIME_TYPES
import com.dnavarro.poskmp.domain.model.Aguinaldo
import com.dnavarro.poskmp.domain.model.AguinaldoItem
import com.dnavarro.poskmp.domain.model.AguinaldoPicture
import com.dnavarro.poskmp.domain.model.AguinaldoPriceTier
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURES
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURE_BYTES
import com.dnavarro.poskmp.domain.model.aguinaldoPictureExtensionForMimeType
import com.dnavarro.poskmp.util.generateUUID

data class AguinaldoItemInput(
    val id: String? = null,
    val productId: String,
    val pieces: Double = 1.0,
    val priceTier: AguinaldoPriceTier = AguinaldoPriceTier.REGULAR
)

data class AguinaldoPictureInput(
    val id: String? = null,
    val storagePath: String? = null,
    val mimeType: String = "image/jpeg",
    val fileSizeBytes: Long = 0L,
    val localBytes: ByteArray? = null,
    val localFilePath: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as AguinaldoPictureInput

        if (id != other.id) return false
        if (storagePath != other.storagePath) return false
        if (mimeType != other.mimeType) return false
        if (fileSizeBytes != other.fileSizeBytes) return false
        if (!localBytes.contentEquals(other.localBytes)) return false
        if (localFilePath != other.localFilePath) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + storagePath.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + fileSizeBytes.hashCode()
        result = 31 * result + (localBytes?.contentHashCode() ?: 0)
        result = 31 * result + localFilePath.hashCode()
        return result
    }
}

class SaveAguinaldoUseCase(
    private val aguinaldoRepository: AguinaldoRepository
) {
    suspend operator fun invoke(
        id: String? = null,
        name: String,
        laborCost: Double,
        items: List<AguinaldoItemInput>,
        pictures: List<AguinaldoPictureInput> = emptyList()
    ): Result<Aguinaldo> {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("El nombre del aguinaldo es obligatorio"))
        }
        if (!laborCost.isFinite() || laborCost < 0.0) {
            return Result.failure(IllegalArgumentException("La mano de obra debe ser mayor o igual a 0"))
        }
        if (items.isEmpty()) {
            return Result.failure(IllegalArgumentException("Agrega al menos un producto al aguinaldo"))
        }
        if (pictures.size > MAX_AGUINALDO_PICTURES) {
            return Result.failure(IllegalArgumentException("Máximo $MAX_AGUINALDO_PICTURES imágenes por aguinaldo"))
        }

        val aguinaldoId = id?.takeIf { it.isNotBlank() } ?: generateUUID()
        val domainItems = mutableListOf<AguinaldoItem>()

        for ((index, itemInput) in items.withIndex()) {
            if (itemInput.productId.isBlank()) {
                return Result.failure(IllegalArgumentException("Todos los productos seleccionados deben ser válidos"))
            }
            if (!itemInput.pieces.isFinite() || itemInput.pieces <= 0.0) {
                return Result.failure(IllegalArgumentException("La cantidad de piezas debe ser mayor a 0"))
            }
            val itemId = itemInput.id?.takeIf { it.isNotBlank() } ?: generateUUID()
            domainItems.add(
                AguinaldoItem(
                    id = itemId,
                    aguinaldoId = aguinaldoId,
                    productId = itemInput.productId,
                    pieces = itemInput.pieces,
                    priceTier = itemInput.priceTier,
                    sortOrder = index,
                    isActive = true
                )
            )
        }

        val domainPictures = mutableListOf<AguinaldoPicture>()
        val pendingPictureBytes = LinkedHashMap<String, ByteArray>()
        val seenPictureIds = HashSet<String>()

        for ((index, picInput) in pictures.withIndex()) {
            val normalizedMimeType = picInput.mimeType.trim().lowercase()
            val extension = if (normalizedMimeType in ALLOWED_AGUINALDO_PICTURE_MIME_TYPES) {
                aguinaldoPictureExtensionForMimeType(normalizedMimeType)
            } else {
                null
            }
            if (extension == null) {
                return Result.failure(IllegalArgumentException("Formato de imagen no soportado: ${picInput.mimeType}"))
            }

            if (picInput.id.isNullOrBlank()) {
                val bytes = picInput.localBytes
                if (bytes == null || bytes.isEmpty()) {
                    return Result.failure(IllegalArgumentException("La imagen seleccionada está vacía o no es válida"))
                }
                if (bytes.size.toLong() > MAX_AGUINALDO_PICTURE_BYTES) {
                    return Result.failure(IllegalArgumentException("La imagen excede el tamaño máximo de 5 MB"))
                }
                val pictureId = generateUUID()
                seenPictureIds.add(pictureId)
                val storagePath = "$aguinaldoId/$pictureId.$extension"
                pendingPictureBytes[pictureId] = bytes
                domainPictures.add(
                    AguinaldoPicture(
                        id = pictureId,
                        aguinaldoId = aguinaldoId,
                        storagePath = storagePath,
                        mimeType = normalizedMimeType,
                        fileSizeBytes = bytes.size.toLong(),
                        sortOrder = index,
                        isActive = true,
                        localFilePath = null
                    )
                )
            } else {
                val pictureId = picInput.id.trim()
                if (!seenPictureIds.add(pictureId)) {
                    return Result.failure(IllegalArgumentException("Imagen duplicada en el aguinaldo"))
                }
                val storagePath = picInput.storagePath?.trim().orEmpty()
                if (storagePath.isBlank()) {
                    return Result.failure(IllegalArgumentException("La imagen existente no tiene una ruta válida"))
                }
                domainPictures.add(
                    AguinaldoPicture(
                        id = pictureId,
                        aguinaldoId = aguinaldoId,
                        storagePath = storagePath,
                        mimeType = normalizedMimeType,
                        fileSizeBytes = picInput.fileSizeBytes.coerceAtLeast(0L),
                        sortOrder = index,
                        isActive = true,
                        localFilePath = picInput.localFilePath
                    )
                )
            }
        }

        return try {
            val saved = aguinaldoRepository.saveAguinaldo(
                aguinaldo = Aguinaldo(
                    id = aguinaldoId,
                    name = cleanName,
                    laborCost = laborCost,
                    isActive = true,
                    items = domainItems,
                    pictures = domainPictures
                ),
                pendingPictureBytes = pendingPictureBytes
            )
            Result.success(saved)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
