package com.dnavarro.poskmp.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import com.dnavarro.poskmp.db.DatabaseDriverFactory
import com.dnavarro.poskmp.domain.model.ReceiptAlignment
import com.dnavarro.poskmp.domain.model.ReceiptDocument
import com.dnavarro.poskmp.domain.model.ReceiptFontFamily
import com.dnavarro.poskmp.domain.model.ReceiptLine
import com.dnavarro.poskmp.domain.model.aguinaldoPictureExtensionForMimeType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.ceil

private const val GOOGLE_SANS_FLEX_ASSET_PATH =
    "composeResources/poskmp.shared.generated.resources/font/GoogleSansFlex.ttf"
private const val QUOTES_CACHE_DIR = "quotes"
private const val MAX_CACHED_QUOTE_FILES = 30
private const val QUOTE_CACHE_TTL_MS = 60L * 60L * 1000L

actual object QuoteShareHelper {

    private val shareScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val shareFileSequence = java.util.concurrent.atomic.AtomicLong(0L)

    @Volatile
    private var cachedGoogleFlexRegular: Typeface? = null

    @Volatile
    private var cachedGoogleFlexBold: Typeface? = null

    actual fun shareQuoteReceipt(
        document: ReceiptDocument,
        plainTextSummary: String,
        title: String,
        attachments: List<SharedQuoteAttachment>,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val context = DatabaseDriverFactory.appContext
        if (context == null) {
            onError("Contexto de Android no inicializado.")
            return
        }

        shareScope.launch {
            var bitmap: Bitmap? = null
            try {
                bitmap = renderReceiptBitmap(context, document)
                val quotesDir = File(context.cacheDir, QUOTES_CACHE_DIR).apply { mkdirs() }
                val now = System.currentTimeMillis()
                pruneQuotesCache(quotesDir, now)

                val seq = shareFileSequence.incrementAndGet()
                val pngFile = File(
                    quotesDir,
                    "cotizacion_${now}_${seq}.png"
                )
                FileOutputStream(pngFile).use { output ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                        throw IllegalStateException("No se pudo comprimir la imagen PNG.")
                    }
                    output.flush()
                }

                val authority = "${context.packageName}.fileprovider"
                val receiptUri = FileProvider.getUriForFile(context, authority, pngFile)

                val attachmentUris = mutableListOf<Uri>()
                attachments.filter { it.bytes.isNotEmpty() }.forEachIndexed { index, attachment ->
                    val ext = aguinaldoPictureExtensionForMimeType(attachment.mimeType) ?: "webp"
                    val attachmentFile = File(
                        quotesDir,
                        "cotizacion_${now}_${seq}_foto_${index + 1}.$ext"
                    )
                    FileOutputStream(attachmentFile).use { output ->
                        output.write(attachment.bytes)
                        output.flush()
                    }
                    attachmentUris.add(FileProvider.getUriForFile(context, authority, attachmentFile))
                }

                val shareIntent = if (attachmentUris.isEmpty()) {
                    Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, receiptUri)
                        putExtra(Intent.EXTRA_SUBJECT, title)
                        clipData = ClipData.newRawUri("", receiptUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                } else {
                    val uris = ArrayList<Uri>(1 + attachmentUris.size).apply {
                        add(receiptUri)
                        addAll(attachmentUris)
                    }
                    val clip = ClipData.newRawUri("", uris.first()).apply {
                        for (i in 1 until uris.size) {
                            addItem(ClipData.Item(uris[i]))
                        }
                    }
                    Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                        type = "image/*"
                        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                        putExtra(Intent.EXTRA_SUBJECT, title)
                        clipData = clip
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                }
                val chooser = Intent.createChooser(shareIntent, title).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }

                withContext(Dispatchers.Main) {
                    context.startActivity(chooser)
                    onSuccess("Cotización lista para compartir.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError("No se pudo compartir la cotización: ${e.message ?: "error desconocido"}")
                }
            } finally {
                bitmap?.recycle()
            }
        }
    }

    actual fun copyQuoteText(
        plainTextSummary: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val context = DatabaseDriverFactory.appContext
        if (context == null) {
            onError("Contexto de Android no inicializado.")
            return
        }

        val action = {
            try {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    ?: throw IllegalStateException("El portapapeles no está disponible.")
                val clip = ClipData.newPlainText("Cotización de aguinaldos", plainTextSummary)
                clipboard.setPrimaryClip(clip)
                onSuccess()
            } catch (e: Exception) {
                onError("No se pudo copiar al portapapeles: ${e.message ?: "error desconocido"}")
            }
        }

        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            Handler(Looper.getMainLooper()).post { action() }
        }
    }

    actual fun saveQuoteImage(
        document: ReceiptDocument,
        defaultFileName: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val context = DatabaseDriverFactory.appContext
        if (context == null) {
            onError("Contexto de Android no inicializado.")
            return
        }

        val safeFileName = normalizePngFileName(defaultFileName)

        shareScope.launch {
            var bitmap: Bitmap? = null
            try {
                bitmap = renderReceiptBitmap(context, document)
                val pngBytes = ByteArrayOutputStream().use { baos ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)) {
                        throw IllegalStateException("No se pudo generar la imagen PNG.")
                    }
                    baos.toByteArray()
                }

                withContext(Dispatchers.Main) {
                    val requestId = AndroidSaveFileHandler.enqueue(
                        AndroidSaveFileHandler.SaveRequest(
                            binaryContent = pngBytes,
                            mimeType = "image/png",
                            defaultFileName = safeFileName,
                            onSuccess = {
                                onSuccess(safeFileName)
                            },
                            onError = onError
                        )
                    )

                    val intent = Intent(context, SaveFileHelperActivity::class.java).apply {
                        putExtra(SaveFileHelperActivity.EXTRA_REQUEST_ID, requestId)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        AndroidSaveFileHandler.remove(requestId)
                        throw e
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError("No se pudo guardar la imagen: ${e.message ?: "error desconocido"}")
                }
            } finally {
                bitmap?.recycle()
            }
        }
    }

    actual fun shareImage(
        bytes: ByteArray,
        mimeType: String,
        defaultFileName: String,
        title: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val context = DatabaseDriverFactory.appContext
        if (context == null) {
            onError("Contexto de Android no inicializado.")
            return
        }
        if (bytes.isEmpty()) {
            onError("La imagen está vacía y no se puede compartir.")
            return
        }

        shareScope.launch {
            try {
                val quotesDir = File(context.cacheDir, QUOTES_CACHE_DIR).apply { mkdirs() }
                val now = System.currentTimeMillis()
                pruneQuotesCache(quotesDir, now)

                val ext = aguinaldoPictureExtensionForMimeType(mimeType) ?: "webp"
                val resolvedMime = mimeType.trim().ifEmpty { "image/$ext" }
                val seq = shareFileSequence.incrementAndGet()
                val sanitizedBase = defaultFileName
                    .substringBeforeLast('.')
                    .trim()
                    .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
                    .trim('_')
                    .ifEmpty { "aguinaldo" }
                val imageFile = File(quotesDir, "imagen_${sanitizedBase}_${now}_${seq}.$ext")
                FileOutputStream(imageFile).use { output ->
                    output.write(bytes)
                    output.flush()
                }

                val authority = "${context.packageName}.fileprovider"
                val imageUri = FileProvider.getUriForFile(context, authority, imageFile)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = resolvedMime
                    putExtra(Intent.EXTRA_STREAM, imageUri)
                    putExtra(Intent.EXTRA_SUBJECT, title)
                    clipData = ClipData.newRawUri("", imageUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, title).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }

                withContext(Dispatchers.Main) {
                    context.startActivity(chooser)
                    onSuccess("Imagen lista para compartir.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError("No se pudo compartir la imagen: ${e.message ?: "error desconocido"}")
                }
            }
        }
    }

    private fun pruneQuotesCache(quotesDir: File, now: Long) {
        val existingFiles = quotesDir.listFiles { file ->
            file.isFile && (file.name.startsWith("cotizacion_") || file.name.startsWith("imagen_"))
        }?.sortedByDescending { it.lastModified() }.orEmpty()
        existingFiles.forEachIndexed { index, candidate ->
            val isTooOld = (now - candidate.lastModified()) > QUOTE_CACHE_TTL_MS
            val exceedsCap = index >= MAX_CACHED_QUOTE_FILES
            if (isTooOld || exceedsCap) {
                try {
                    candidate.delete()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun resolveTypeface(
        context: Context,
        fontFamily: ReceiptFontFamily,
        emphasized: Boolean
    ): Typeface {
        if (fontFamily == ReceiptFontFamily.MONOSPACE) {
            return Typeface.create(
                Typeface.MONOSPACE,
                if (emphasized) Typeface.BOLD else Typeface.NORMAL
            )
        }
        if (emphasized) {
            cachedGoogleFlexBold?.let { return it }
        } else {
            cachedGoogleFlexRegular?.let { return it }
        }

        val loaded = runCatching {
            Typeface.Builder(context.assets, GOOGLE_SANS_FLEX_ASSET_PATH)
                .setFontVariationSettings(
                    if (emphasized) "'wght' 700, 'wdth' 104, 'ROND' 45, 'opsz' 18"
                    else "'wght' 500, 'wdth' 100, 'ROND' 25, 'opsz' 14"
                )
                .build()
        }.getOrNull() ?: Typeface.create(
            Typeface.SANS_SERIF,
            if (emphasized) Typeface.BOLD else Typeface.NORMAL
        )

        if (emphasized) {
            cachedGoogleFlexBold = loaded
        } else {
            cachedGoogleFlexRegular = loaded
        }
        return loaded
    }

    private fun renderReceiptBitmap(context: Context, document: ReceiptDocument): Bitmap {
        val trimmedLines = trimTrailingBlankLines(document.lines)
        val imageWidth = (document.paperWidthMm.coerceIn(55, 105) * 10)
        val paddingX = 36f
        val paddingY = 32f
        val usableWidth = (imageWidth - paddingX * 2f).coerceAtLeast(100f)

        var pixelFontSize = (document.fontSize * 2.2f).coerceIn(20f, 64f)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = android.graphics.Color.BLACK
            textSize = pixelFontSize
        }

        if (document.fontFamily == ReceiptFontFamily.MONOSPACE) {
            textPaint.typeface = resolveTypeface(context, ReceiptFontFamily.MONOSPACE, emphasized = true)
            textPaint.isFakeBoldText = true
            val widestLine = trimmedLines.maxOfOrNull { line ->
                if (line.isSeparator) 0f else textPaint.measureText(line.text)
            } ?: 0f
            if (widestLine > usableWidth && widestLine > 0f) {
                pixelFontSize = (pixelFontSize * (usableWidth / widestLine)).coerceAtLeast(12f)
                textPaint.textSize = pixelFontSize
            }
        }

        val lineHeight = ceil(pixelFontSize * 1.45f).toInt().coerceAtLeast(24)
        val separatorHeight = ceil(pixelFontSize * 0.95f).toInt().coerceAtLeast(16)
        val totalHeight = (trimmedLines.sumOf { line ->
            if (line.isSeparator) separatorHeight else lineHeight
        } + (paddingY * 2f).toInt()).coerceAtLeast(64)

        val bitmap = createBitmap(imageWidth, totalHeight)
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)

        val separatorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 2f
            pathEffect = DashPathEffect(floatArrayOf(10f, 6f), 0f)
        }

        val rightMargin = imageWidth - paddingX
        var currentTop = paddingY

        for ((text, alignment, emphasized, leftCol, rightCol, isSeparator) in trimmedLines) {
            if (isSeparator && document.fontFamily == ReceiptFontFamily.GOOGLE_SANS_FLEX) {
                val centerY = currentTop + separatorHeight / 2f
                canvas.drawLine(paddingX, centerY, rightMargin, centerY, separatorPaint)
                currentTop += separatorHeight
                continue
            }

            textPaint.typeface = resolveTypeface(context, document.fontFamily, emphasized)
            textPaint.isFakeBoldText = emphasized
            val fm = textPaint.fontMetrics
            val baselineY = currentTop - fm.ascent

            if (leftCol != null && rightCol != null) {
                val rightWidth = textPaint.measureText(rightCol)
                val rightX = (rightMargin - rightWidth).coerceAtLeast(paddingX)
                canvas.drawText(rightCol, rightX, baselineY, textPaint)

                val maxLeftWidth = (rightX - paddingX - 12f).coerceAtLeast(0f)
                if (maxLeftWidth > 0f) {
                    val fittedLeft = fitTextToWidth(leftCol, textPaint, maxLeftWidth)
                    canvas.drawText(fittedLeft, paddingX, baselineY, textPaint)
                }
            } else if (text.isNotEmpty()) {
                val fitted = fitTextToWidth(text, textPaint, usableWidth)
                val textWidth = textPaint.measureText(fitted)
                val x = when (alignment) {
                    ReceiptAlignment.CENTER -> paddingX + (usableWidth - textWidth) / 2f
                    ReceiptAlignment.RIGHT -> rightMargin - textWidth
                    ReceiptAlignment.LEFT -> paddingX
                }.coerceAtLeast(paddingX)
                canvas.drawText(fitted, x, baselineY, textPaint)
            }

            currentTop += if (isSeparator) separatorHeight else lineHeight
        }

        return bitmap
    }

    private fun trimTrailingBlankLines(lines: List<ReceiptLine>): List<ReceiptLine> {
        val trimmed = lines.dropLastWhile {
            !it.isSeparator && it.text.isBlank() && it.leftText == null && it.rightText == null
        }
        return trimmed.ifEmpty { listOf(ReceiptLine(" ")) }
    }

    private fun fitTextToWidth(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        val ellipsisWidth = paint.measureText(ellipsis)
        if (maxWidth <= ellipsisWidth) return ""
        val count = paint.breakText(text, true, maxWidth - ellipsisWidth, null)
        return if (count <= 0) "" else text.substring(0, count).trimEnd() + ellipsis
    }

    private fun normalizePngFileName(defaultFileName: String): String {
        val base = defaultFileName.trim().ifEmpty { "cotizacion_aguinaldo" }
        return if (base.endsWith(".png", ignoreCase = true)) base else "$base.png"
    }
}
