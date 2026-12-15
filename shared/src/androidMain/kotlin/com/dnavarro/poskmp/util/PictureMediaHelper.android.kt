package com.dnavarro.poskmp.util

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.core.graphics.scale
import com.dnavarro.poskmp.db.DatabaseDriverFactory
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURES
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURE_BYTES
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import kotlin.math.roundToInt

private const val MAX_RAW_INPUT_BYTES = 50L * 1024L * 1024L // 50 MiB safety cap
private const val WEBP_QUALITY = 90

actual fun isPictureCameraAvailable(): Boolean {
    return DatabaseDriverFactory.appContext
        ?.packageManager
        ?.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) == true
}

@Composable
actual fun rememberPicturePickerLauncher(
    maxSelection: Int,
    onPicturesPicked: (List<PickedPictureData>) -> Unit,
    onError: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val currentMaxSelection by rememberUpdatedState(maxSelection)
    val currentOnPicturesPicked by rememberUpdatedState(onPicturesPicked)
    val currentOnError by rememberUpdatedState(onError)
    val coroutineScope = rememberCoroutineScope()

    fun handleUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        coroutineScope.launch(Dispatchers.IO) {
            val accepted = mutableListOf<PickedPictureData>()
            var firstError: String? = null
            for (uri in uris) {
                val result = processAndroidImageUri(context, uri)
                result.onSuccess { data ->
                    accepted.add(data)
                }.onFailure { err ->
                    if (firstError == null) {
                        firstError = err.message ?: "No se pudo cargar una de las imágenes seleccionadas."
                    }
                }
            }
            withContext(Dispatchers.Main) {
                if (accepted.isNotEmpty()) {
                    currentOnPicturesPicked(accepted)
                }
                if (firstError != null) {
                    currentOnError(firstError)
                }
            }
        }
    }

    val singleContract = remember { ActivityResultContracts.PickVisualMedia() }
    val multiMaxItems = maxSelection.coerceIn(2, MAX_AGUINALDO_PICTURES)
    val multiContract = remember(multiMaxItems) {
        ActivityResultContracts.PickMultipleVisualMedia(multiMaxItems)
    }

    val singleLauncher = rememberLauncherForActivityResult(singleContract) { uri ->
        if (uri != null) {
            handleUris(listOf(uri))
        }
    }

    val multiLauncher = rememberLauncherForActivityResult(multiContract) { uris ->
        if (uris.isNotEmpty()) {
            handleUris(uris)
        }
    }

    return {
        val allowed = currentMaxSelection
        if (allowed <= 0) {
            currentOnError("Máximo $MAX_AGUINALDO_PICTURES imágenes por aguinaldo.")
        } else {
            try {
                val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                if (allowed <= 1) {
                    singleLauncher.launch(request)
                } else {
                    multiLauncher.launch(request)
                }
            } catch (_: ActivityNotFoundException) {
                currentOnError("No se encontró un selector de imágenes disponible en este dispositivo.")
            } catch (e: Exception) {
                currentOnError(e.message ?: "No se pudo abrir el selector de imágenes.")
            }
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
actual fun rememberPictureCameraLauncher(
    onPictureCaptured: (PickedPictureData) -> Unit,
    onError: (String) -> Unit
): (() -> Unit)? {
    val context = LocalContext.current
    val hasCamera = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }
    if (!hasCamera) return null

    val currentOnPictureCaptured by rememberUpdatedState(onPictureCaptured)
    val currentOnError by rememberUpdatedState(onError)
    val coroutineScope = rememberCoroutineScope()
    val pendingCameraPhotoPathState = rememberSaveable { mutableStateOf<String?>(null) }

    val takePictureContract = remember { ActivityResultContracts.TakePicture() }
    val takePictureLauncher = rememberLauncherForActivityResult(takePictureContract) { success ->
        val path = pendingCameraPhotoPathState.value
        pendingCameraPhotoPathState.value = null
        if (path.isNullOrBlank()) return@rememberLauncherForActivityResult

        coroutineScope.launch(Dispatchers.IO) {
            val file = File(path)
            try {
                if (!success) {
                    return@launch
                }
                if (!file.exists() || file.length() <= 0L) {
                    withContext(Dispatchers.Main) {
                        currentOnError("No se pudo capturar la fotografía.")
                    }
                    return@launch
                }
                val result = processAndroidCameraFile(file)
                withContext(Dispatchers.Main) {
                    result.onSuccess { data ->
                        currentOnPictureCaptured(data)
                    }.onFailure { err ->
                        currentOnError(err.message ?: "No se pudo procesar la fotografía.")
                    }
                }
            } finally {
                try {
                    file.delete()
                } catch (_: Exception) {}
            }
        }
    }

    val launchCamera = remember(context, takePictureLauncher) {
        {
            var photoFile: File? = null
            try {
                val cameraDir = File(context.cacheDir, "aguinaldo_camera").apply { mkdirs() }
                photoFile = File.createTempFile("aguinaldo_cam_", ".jpg", cameraDir)
                pendingCameraPhotoPathState.value = photoFile.absolutePath
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    photoFile
                )
                takePictureLauncher.launch(uri)
            } catch (_: ActivityNotFoundException) {
                pendingCameraPhotoPathState.value = null
                try {
                    photoFile?.delete()
                } catch (_: Exception) {}
                currentOnError("No se encontró una aplicación de cámara disponible.")
            } catch (e: Exception) {
                pendingCameraPhotoPathState.value = null
                try {
                    photoFile?.delete()
                } catch (_: Exception) {}
                currentOnError(e.message ?: "No se pudo iniciar la cámara.")
            }
        }
    }

    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA) { isGranted ->
        if (isGranted) {
            launchCamera()
        } else {
            currentOnError("Se requiere permiso de cámara para tomar fotografías.")
        }
    }

    return {
        if (cameraPermissionState.status.isGranted) {
            launchCamera()
        } else {
            cameraPermissionState.launchPermissionRequest()
        }
    }
}

actual fun decodePictureBitmap(bytes: ByteArray, maxDimension: Int): ImageBitmap? {
    if (bytes.isEmpty()) return null
    return try {
        val target = maxDimension.coerceAtLeast(64)
        val boundsOpts = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)

        val decoded = if (boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
            var inSampleSize = 1
            val halfW = boundsOpts.outWidth / 2
            val halfH = boundsOpts.outHeight / 2
            while (halfW / inSampleSize >= target && halfH / inSampleSize >= target) {
                inSampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
            }
            val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                ?: return null
            val orientation = readExifOrientation(bytes)
            val rotated = applyExifOrientation(raw, orientation)
            if (rotated !== raw) {
                raw.recycle()
            }
            downscaleBitmapIfNeeded(rotated, target)
        } else {
            val source = ImageDecoder.createSource(ByteBuffer.wrap(bytes))
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val origW = info.size.width
                val origH = info.size.height
                val maxOrig = maxOf(origW, origH)
                if (maxOrig > target && origW > 0 && origH > 0) {
                    val scale = target.toFloat() / maxOrig.toFloat()
                    decoder.setTargetSize(
                        (origW * scale).roundToInt().coerceAtLeast(1),
                        (origH * scale).roundToInt().coerceAtLeast(1)
                    )
                }
            }
        }
        decoded.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}

private fun processAndroidImageUri(context: Context, uri: Uri): Result<PickedPictureData> {
    return runCatching {
        val resolver = context.contentResolver
        val displayName = queryDisplayName(context, uri) ?: "imagen.jpg"
        val rawBytes = resolver.openInputStream(uri)?.use { stream ->
            readStreamBounded(stream, MAX_RAW_INPUT_BYTES)
        } ?: throw IllegalArgumentException("No se pudo abrir la imagen seleccionada.")

        processRawImageBytes(
            rawBytes = rawBytes,
            originalFileName = displayName
        )
    }
}

private fun processAndroidCameraFile(file: File): Result<PickedPictureData> {
    return runCatching {
        if (file.length() > MAX_RAW_INPUT_BYTES) {
            throw IllegalArgumentException("La fotografía excede el límite máximo permitido.")
        }
        val rawBytes = file.readBytes()
        processRawImageBytes(
            rawBytes = rawBytes,
            originalFileName = file.name.ifBlank { "foto.jpg" }
        )
    }
}

private fun processRawImageBytes(
    rawBytes: ByteArray,
    originalFileName: String
): PickedPictureData {
    if (rawBytes.isEmpty()) {
        throw IllegalArgumentException("La imagen seleccionada está vacía.")
    }

    val exifOrientation = readExifOrientation(rawBytes)

    val bitmap: Bitmap = try {
        val source = ImageDecoder.createSource(ByteBuffer.wrap(rawBytes))
        ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } catch (_: Throwable) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalArgumentException("El archivo \"$originalFileName\" no es una imagen válida.")
        }

        val rawBitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: throw IllegalArgumentException("No se pudo decodificar la imagen \"$originalFileName\".")
        val oriented = applyExifOrientation(rawBitmap, exifOrientation)
        if (oriented !== rawBitmap) {
            rawBitmap.recycle()
        }
        oriented
    }

    try {
        val webpBytes = compressBitmapToWebp(bitmap)?.takeIf { it.isNotEmpty() }
            ?: throw IllegalArgumentException("No se pudo convertir la imagen \"$originalFileName\" a WebP.")
        if (webpBytes.size.toLong() > MAX_AGUINALDO_PICTURE_BYTES) {
            throw IllegalArgumentException("La imagen \"$originalFileName\" excede el límite máximo de 5 MB.")
        }

        return PickedPictureData(
            bytes = webpBytes,
            mimeType = "image/webp",
            fileName = normalizeFileNameWithExtension(originalFileName, "webp")
        )
    } finally {
        try {
            bitmap.recycle()
        } catch (_: Exception) {}
    }
}

private fun readStreamBounded(stream: InputStream, maxBytes: Long): ByteArray {
    val buffer = ByteArray(16 * 1024)
    val output = ByteArrayOutputStream()
    var total = 0L
    while (true) {
        val read = stream.read(buffer)
        if (read <= 0) break
        total += read
        if (total > maxBytes) {
            throw IllegalArgumentException("La imagen es demasiado grande para procesarse.")
        }
        output.write(buffer, 0, read)
    }
    return output.toByteArray()
}

private fun readExifOrientation(bytes: ByteArray): Int {
    return runCatching {
        ByteArrayInputStream(bytes).use { input ->
            ExifInterface(input).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
}

private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.setRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.setRotate(-90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270f)
        else -> return bitmap
    }
    return runCatching {
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }.getOrDefault(bitmap)
}

private fun downscaleBitmapIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
    val maxCurrent = maxOf(bitmap.width, bitmap.height)
    if (maxCurrent <= maxDimension || maxCurrent <= 0) return bitmap
    val scale = maxDimension.toFloat() / maxCurrent.toFloat()
    val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
    val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
    return bitmap.scale(targetW, targetH)
}

private fun compressBitmapToWebp(bitmap: Bitmap): ByteArray? {
    val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Bitmap.CompressFormat.WEBP_LOSSY
    } else {
        @Suppress("DEPRECATION")
        Bitmap.CompressFormat.WEBP
    }
    val baos = ByteArrayOutputStream()
    if (!bitmap.compress(format, WEBP_QUALITY, baos)) {
        return null
    }
    return baos.toByteArray()
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
    }.getOrNull()?.takeIf { it.isNotBlank() }
}

private fun normalizeFileNameWithExtension(name: String, extension: String): String {
    val clean = name.trim().ifEmpty { "imagen" }
    val dotIndex = clean.lastIndexOf('.')
    val base = if (dotIndex > 0) clean.substring(0, dotIndex) else clean
    return "$base.$extension"
}
