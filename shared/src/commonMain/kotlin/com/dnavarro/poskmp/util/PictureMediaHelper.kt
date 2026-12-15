package com.dnavarro.poskmp.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

data class PickedPictureData(
    val bytes: ByteArray,
    val mimeType: String,
    val fileName: String
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as PickedPictureData

        if (!bytes.contentEquals(other.bytes)) return false
        if (mimeType != other.mimeType) return false
        if (fileName != other.fileName) return false

        return true
    }

    override fun hashCode(): Int {
        var result = bytes.contentHashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + fileName.hashCode()
        return result
    }
}

expect fun isPictureCameraAvailable(): Boolean

@Composable
expect fun rememberPicturePickerLauncher(
    maxSelection: Int,
    onPicturesPicked: (List<PickedPictureData>) -> Unit,
    onError: (String) -> Unit
): () -> Unit

@Composable
expect fun rememberPictureCameraLauncher(
    onPictureCaptured: (PickedPictureData) -> Unit,
    onError: (String) -> Unit
): (() -> Unit)?

expect fun decodePictureBitmap(bytes: ByteArray, maxDimension: Int = 1920): ImageBitmap?
