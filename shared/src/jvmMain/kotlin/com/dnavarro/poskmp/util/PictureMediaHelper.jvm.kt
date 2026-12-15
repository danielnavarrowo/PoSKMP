package com.dnavarro.poskmp.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURES
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURE_BYTES
import com.dnavarro.poskmp.domain.model.aguinaldoPictureMimeTypeForExtension
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image as SkiaImage
import org.jetbrains.skia.Rect as SkiaRect
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.Surface as SkiaSurface
import java.awt.FileDialog
import java.awt.Frame
import java.awt.GraphicsEnvironment
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FilenameFilter
import javax.imageio.ImageIO
import javax.swing.SwingUtilities
import kotlin.math.roundToInt

private const val MAX_RAW_INPUT_BYTES = 50L * 1024L * 1024L // 50 MiB safety cap
private const val WEBP_QUALITY = 90
private val SUPPORTED_PICKER_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp")

@Suppress("SameReturnValue")
actual fun isPictureCameraAvailable(): Boolean = false

@Composable
actual fun rememberPicturePickerLauncher(
    maxSelection: Int,
    onPicturesPicked: (List<PickedPictureData>) -> Unit,
    onError: (String) -> Unit
): () -> Unit {
    val currentMaxSelection by rememberUpdatedState(maxSelection)
    val currentOnPicturesPicked by rememberUpdatedState(onPicturesPicked)
    val currentOnError by rememberUpdatedState(onError)
    val coroutineScope = rememberCoroutineScope()

    return {
        val allowed = currentMaxSelection
        if (GraphicsEnvironment.isHeadless()) {
            currentOnError("No se puede abrir el selector de imágenes en entorno sin interfaz gráfica.")
        } else if (allowed <= 0) {
            currentOnError("Máximo $MAX_AGUINALDO_PICTURES imágenes por aguinaldo.")
        } else {
            SwingUtilities.invokeLater {
                try {
                    val dialog = FileDialog(null as Frame?, "Seleccionar imágenes", FileDialog.LOAD).apply {
                        isMultipleMode = allowed > 1
                        filenameFilter = FilenameFilter { _, name ->
                            val ext = name.substringAfterLast('.', "").lowercase()
                            ext in SUPPORTED_PICKER_EXTENSIONS
                        }
                        isVisible = true
                    }

                    val selectedFiles = if (dialog.isMultipleMode) {
                        dialog.files?.toList().orEmpty()
                    } else {
                        val fileName = dialog.file
                        val directory = dialog.directory
                        if (fileName != null && directory != null) {
                            listOf(File(directory, fileName))
                        } else {
                            emptyList()
                        }
                    }

                    if (selectedFiles.isEmpty()) {
                        return@invokeLater
                    }

                    coroutineScope.launch(Dispatchers.IO) {
                        val accepted = mutableListOf<PickedPictureData>()
                        var firstError: String? = null
                        var exceededCount = false

                        for (file in selectedFiles) {
                            if (accepted.size >= allowed) {
                                exceededCount = true
                                break
                            }
                            val result = processJvmImageFile(file)
                            result.onSuccess { data ->
                                accepted.add(data)
                            }.onFailure { err ->
                                if (firstError == null) {
                                    firstError = err.message ?: "No se pudo cargar \"${file.name}\"."
                                }
                            }
                        }

                        withContext(Dispatchers.Main) {
                            if (accepted.isNotEmpty()) {
                                currentOnPicturesPicked(accepted)
                            }
                            if (exceededCount) {
                                currentOnError("Solo se agregaron $allowed imagen(es). Máximo $MAX_AGUINALDO_PICTURES imágenes por aguinaldo.")
                            } else if (firstError != null) {
                                currentOnError(firstError)
                            }
                        }
                    }
                } catch (e: Exception) {
                    currentOnError(e.message ?: "No se pudo abrir el selector de imágenes.")
                }
            }
        }
    }
}

@Composable
actual fun rememberPictureCameraLauncher(
    onPictureCaptured: (PickedPictureData) -> Unit,
    onError: (String) -> Unit
): (() -> Unit)? = null

actual fun decodePictureBitmap(bytes: ByteArray, maxDimension: Int): ImageBitmap? {
    if (bytes.isEmpty()) return null
    val target = maxDimension.coerceAtLeast(64)

    val skiaBitmap = runCatching {
        SkiaImage.makeFromEncoded(bytes).use { skiaImg ->
            val maxOrig = maxOf(skiaImg.width, skiaImg.height)
            if (maxOrig <= target || skiaImg.width <= 0 || skiaImg.height <= 0) {
                skiaImg.toComposeImageBitmap()
            } else {
                val scale = target.toFloat() / maxOrig.toFloat()
                val targetW = (skiaImg.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (skiaImg.height * scale).roundToInt().coerceAtLeast(1)
                SkiaSurface.makeRasterN32Premul(targetW, targetH).use { surface ->
                    surface.canvas.drawImageRect(
                        skiaImg,
                        SkiaRect.makeWH(skiaImg.width.toFloat(), skiaImg.height.toFloat()),
                        SkiaRect.makeWH(targetW.toFloat(), targetH.toFloat()),
                        SamplingMode.LINEAR,
                        null,
                        true
                    )
                    surface.makeImageSnapshot().use { snapshot ->
                        snapshot.toComposeImageBitmap()
                    }
                }
            }
        }
    }.getOrNull()

    if (skiaBitmap != null) return skiaBitmap

    return runCatching {
        val buffered = ImageIO.read(ByteArrayInputStream(bytes)) ?: return null
        val maxOrig = maxOf(buffered.width, buffered.height)
        if (maxOrig <= target || buffered.width <= 0 || buffered.height <= 0) {
            buffered.toComposeImageBitmap()
        } else {
            val scale = target.toDouble() / maxOrig.toDouble()
            val targetW = (buffered.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (buffered.height * scale).roundToInt().coerceAtLeast(1)
            resizeBufferedImage(buffered, targetW, targetH).toComposeImageBitmap()
        }
    }.getOrNull()
}

internal fun processJvmImageFile(file: File): Result<PickedPictureData> {
    return runCatching {
        if (!file.exists() || !file.isFile) {
            throw IllegalArgumentException("El archivo \"${file.name}\" no existe.")
        }
        val ext = file.extension.trim().lowercase()
        aguinaldoPictureMimeTypeForExtension(ext)
            ?: throw IllegalArgumentException("Formato no soportado en \"${file.name}\". Usa PNG, JPG o WEBP.")
        val fileLength = file.length()
        if (fileLength <= 0L) {
            throw IllegalArgumentException("El archivo \"${file.name}\" está vacío.")
        }
        if (fileLength > MAX_RAW_INPUT_BYTES) {
            throw IllegalArgumentException("El archivo \"${file.name}\" es demasiado grande para procesarse.")
        }

        val rawBytes = file.readBytes()

        val skiaDecoded = runCatching { SkiaImage.makeFromEncoded(rawBytes) }.getOrNull()
        val webpBytes = if (skiaDecoded != null) {
            skiaDecoded.use { skiaImg ->
                if (skiaImg.width <= 0 || skiaImg.height <= 0) {
                    throw IllegalArgumentException("La imagen \"${file.name}\" no es válida.")
                }
                encodeSkiaImageAsWebp(skiaImg)
            }
        } else {
            val buffered = runCatching { ImageIO.read(ByteArrayInputStream(rawBytes)) }.getOrNull()
                ?: throw IllegalArgumentException("El archivo \"${file.name}\" no es una imagen válida o está dañado.")

            if (buffered.width <= 0 || buffered.height <= 0) {
                throw IllegalArgumentException("La imagen \"${file.name}\" no es válida.")
            }

            val pngBaos = ByteArrayOutputStream()
            if (!ImageIO.write(buffered, "png", pngBaos)) {
                throw IllegalArgumentException("No se pudo convertir la imagen \"${file.name}\" a WebP.")
            }
            val pngSkia = runCatching { SkiaImage.makeFromEncoded(pngBaos.toByteArray()) }.getOrNull()
                ?: throw IllegalArgumentException("No se pudo convertir la imagen \"${file.name}\" a WebP.")
            pngSkia.use { skiaImg ->
                encodeSkiaImageAsWebp(skiaImg)
            }
        }?.takeIf { it.isNotEmpty() }
            ?: throw IllegalArgumentException("No se pudo convertir la imagen \"${file.name}\" a WebP.")

        if (webpBytes.size.toLong() > MAX_AGUINALDO_PICTURE_BYTES) {
            throw IllegalArgumentException("La imagen \"${file.name}\" supera el tamaño máximo de 5 MB.")
        }

        PickedPictureData(
            bytes = webpBytes,
            mimeType = "image/webp",
            fileName = replaceExtensionWithWebp(file.name)
        )
    }
}

private fun encodeSkiaImageAsWebp(skiaImg: SkiaImage): ByteArray? {
    // Always rasterize to a fresh surface so any source EXIF/XMP metadata is stripped
    return SkiaSurface.makeRasterN32Premul(skiaImg.width, skiaImg.height).use { surface ->
        surface.canvas.drawImage(skiaImg, 0f, 0f)
        surface.makeImageSnapshot().use { snapshot ->
            snapshot.encodeToData(EncodedImageFormat.WEBP, WEBP_QUALITY)?.bytes
        }
    }
}

private fun resizeBufferedImage(
    source: BufferedImage,
    targetW: Int,
    targetH: Int
): BufferedImage {
    val imageType = if (!source.colorModel.hasAlpha()) {
        BufferedImage.TYPE_INT_RGB
    } else {
        BufferedImage.TYPE_INT_ARGB
    }
    val dest = BufferedImage(targetW, targetH, imageType)
    val g2d = dest.createGraphics()
    try {
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2d.drawImage(source, 0, 0, targetW, targetH, null)
    } finally {
        g2d.dispose()
    }
    return dest
}

private fun replaceExtensionWithWebp(name: String): String {
    val clean = name.trim().ifEmpty { "imagen" }
    val dotIndex = clean.lastIndexOf('.')
    val base = if (dotIndex > 0) clean.substring(0, dotIndex) else clean
    return "$base.webp"
}
