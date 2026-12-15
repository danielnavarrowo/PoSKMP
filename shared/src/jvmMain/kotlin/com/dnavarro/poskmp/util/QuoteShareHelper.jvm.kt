package com.dnavarro.poskmp.util

import com.dnavarro.poskmp.domain.model.ReceiptAlignment
import com.dnavarro.poskmp.domain.model.ReceiptDocument
import com.dnavarro.poskmp.domain.model.ReceiptFontFamily
import com.dnavarro.poskmp.domain.model.ReceiptLine
import com.dnavarro.poskmp.domain.model.aguinaldoPictureExtensionForMimeType
import java.awt.BasicStroke
import java.awt.Color
import java.awt.FileDialog
import java.awt.Font
import java.awt.FontMetrics
import java.awt.Frame
import java.awt.GraphicsEnvironment
import java.awt.RenderingHints
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.awt.font.TextAttribute
import java.awt.geom.Line2D
import java.awt.image.BufferedImage
import java.io.File
import java.io.FilenameFilter
import javax.imageio.ImageIO
import javax.swing.SwingUtilities
import kotlin.math.ceil

private const val GOOGLE_SANS_FLEX_RESOURCE_PATH =
    "composeResources/poskmp.shared.generated.resources/font/GoogleSansFlex.ttf"

actual object QuoteShareHelper {

    @Volatile
    private var cachedGoogleFlexBase: Font? = null

    actual fun shareQuoteReceipt(
        document: ReceiptDocument,
        plainTextSummary: String,
        title: String,
        attachments: List<SharedQuoteAttachment>,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val clipboardCopied = copyTextInternal(plainTextSummary).isSuccess

        val renderedImage = runCatching { renderReceiptImage(document) }
        if (renderedImage.isFailure) {
            if (clipboardCopied) {
                onSuccess("Cotización copiada al portapapeles.")
            } else {
                val err = renderedImage.exceptionOrNull()?.message ?: "error desconocido"
                onError("No se pudo compartir la cotización: $err")
            }
            return
        }
        val image = renderedImage.getOrThrow()

        if (GraphicsEnvironment.isHeadless()) {
            if (clipboardCopied) {
                onSuccess("Cotización copiada al portapapeles.")
            } else {
                onError("No se pudo compartir la cotización en entorno sin interfaz gráfica.")
            }
            return
        }

        SwingUtilities.invokeLater {
            try {
                val dialogTitle = title.trim().ifEmpty { "Guardar imagen de cotización" }
                val dialog = FileDialog(null as Frame?, dialogTitle, FileDialog.SAVE).apply {
                    file = "cotizacion_aguinaldo.png"
                    filenameFilter = FilenameFilter { _, name ->
                        name.endsWith(".png", ignoreCase = true)
                    }
                    isVisible = true
                }
                val file = dialog.file
                val directory = dialog.directory
                if (file != null && directory != null) {
                    val normalized = normalizePngFileName(file)
                    val destFile = File(directory, normalized)
                    val savedFiles = writeSharedQuoteFiles(image, destFile, attachments)
                    val attachmentCount = (savedFiles.size - 1).coerceAtLeast(0)
                    val location = destFile.parentFile?.absolutePath ?: destFile.absolutePath
                    if (attachmentCount > 0) {
                        if (clipboardCopied) {
                            onSuccess("Cotización copiada al portapapeles; recibo y $attachmentCount foto(s) guardados en: $location")
                        } else {
                            onSuccess("Recibo y $attachmentCount foto(s) guardados en: $location")
                        }
                    } else {
                        if (clipboardCopied) {
                            onSuccess("Cotización copiada al portapapeles y guardada en: ${destFile.absolutePath}")
                        } else {
                            onSuccess("Imagen guardada en: ${destFile.absolutePath}")
                        }
                    }
                } else {
                    if (clipboardCopied) {
                        onSuccess("Cotización copiada al portapapeles.")
                    } else {
                        onError("No se pudo copiar al portapapeles y el guardado fue cancelado.")
                    }
                }
            } catch (e: Exception) {
                if (clipboardCopied) {
                    onSuccess("Cotización copiada al portapapeles.")
                } else {
                    onError("No se pudo compartir la cotización: ${e.message ?: "error desconocido"}")
                }
            }
        }
    }

    internal fun writeSharedQuoteFiles(
        receiptImage: BufferedImage,
        destFile: File,
        attachments: List<SharedQuoteAttachment>
    ): List<File> {
        destFile.parentFile?.mkdirs()
        if (!ImageIO.write(receiptImage, "png", destFile)) {
            throw IllegalStateException("Formato PNG no soportado.")
        }
        val savedFiles = mutableListOf(destFile)
        val baseName = destFile.name.substringBeforeLast('.', destFile.name)
            .ifBlank { "cotizacion_aguinaldo" }
        val parentDir = destFile.parentFile

        attachments.filter { it.bytes.isNotEmpty() }.forEachIndexed { index, attachment ->
            val ext = aguinaldoPictureExtensionForMimeType(attachment.mimeType) ?: "webp"
            val attachmentFile = File(parentDir, "${baseName}_foto_${index + 1}.$ext")
            attachmentFile.writeBytes(attachment.bytes)
            savedFiles.add(attachmentFile)
        }
        return savedFiles
    }

    actual fun copyQuoteText(
        plainTextSummary: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val result = copyTextInternal(plainTextSummary)
        if (result.isSuccess) {
            onSuccess()
        } else {
            val message = result.exceptionOrNull()?.message ?: "entorno no gráfico"
            onError("No se pudo copiar al portapapeles: $message")
        }
    }

    actual fun saveQuoteImage(
        document: ReceiptDocument,
        defaultFileName: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val rendered = runCatching { renderReceiptImage(document) }
        if (rendered.isFailure) {
            onError("No se pudo generar la imagen PNG: ${rendered.exceptionOrNull()?.message ?: "error desconocido"}")
            return
        }
        val image = rendered.getOrThrow()

        if (GraphicsEnvironment.isHeadless()) {
            onError("No se puede abrir el diálogo de guardado en entorno sin interfaz gráfica.")
            return
        }

        val normalizedDefault = normalizePngFileName(defaultFileName)
        SwingUtilities.invokeLater {
            try {
                val dialog = FileDialog(null as Frame?, "Guardar imagen de cotización", FileDialog.SAVE).apply {
                    file = normalizedDefault
                    filenameFilter = FilenameFilter { _, name ->
                        name.endsWith(".png", ignoreCase = true)
                    }
                    isVisible = true
                }
                val file = dialog.file
                val directory = dialog.directory
                if (file != null && directory != null) {
                    val destFile = File(directory, normalizePngFileName(file))
                    if (!ImageIO.write(image, "png", destFile)) {
                        throw IllegalStateException("No se pudo escribir el archivo PNG.")
                    }
                    onSuccess(destFile.absolutePath)
                }
            } catch (e: Exception) {
                onError("Error al guardar imagen: ${e.message ?: "error desconocido"}")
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
        if (bytes.isEmpty()) {
            onError("La imagen está vacía y no se puede compartir.")
            return
        }
        if (GraphicsEnvironment.isHeadless()) {
            onError("No se puede abrir el diálogo de guardado en entorno sin interfaz gráfica.")
            return
        }

        val ext = aguinaldoPictureExtensionForMimeType(mimeType) ?: "webp"
        val normalizedDefault = normalizeImageFileName(defaultFileName, ext)
        val dialogTitle = title.trim().ifEmpty { "Compartir imagen" }

        SwingUtilities.invokeLater {
            try {
                val dialog = FileDialog(null as Frame?, dialogTitle, FileDialog.SAVE).apply {
                    file = normalizedDefault
                    filenameFilter = FilenameFilter { _, name ->
                        name.endsWith(".$ext", ignoreCase = true)
                    }
                    isVisible = true
                }
                val file = dialog.file
                val directory = dialog.directory
                if (file != null && directory != null) {
                    val destFile = File(directory, normalizeImageFileName(file, ext))
                    destFile.parentFile?.mkdirs()
                    destFile.writeBytes(bytes)
                    onSuccess("Imagen guardada en: ${destFile.absolutePath}")
                }
            } catch (e: Exception) {
                onError("No se pudo guardar la imagen: ${e.message ?: "error desconocido"}")
            }
        }
    }

    private fun normalizeImageFileName(defaultFileName: String, extension: String): String {
        val base = defaultFileName.trim().ifEmpty { "imagen_aguinaldo" }
        val suffix = ".$extension"
        return if (base.endsWith(suffix, ignoreCase = true)) base else "$base$suffix"
    }

    private fun copyTextInternal(text: String): Result<Unit> = runCatching {
        if (GraphicsEnvironment.isHeadless()) {
            throw IllegalStateException("entorno sin interfaz gráfica")
        }
        val clipboard = Toolkit.getDefaultToolkit().systemClipboard
        clipboard.setContents(StringSelection(text), null)
    }

    private fun getGoogleFlexBaseFont(): Font? {
        cachedGoogleFlexBase?.let { return it }
        val loaded = runCatching {
            val stream = Thread.currentThread().contextClassLoader?.getResourceAsStream(GOOGLE_SANS_FLEX_RESOURCE_PATH)
                ?: QuoteShareHelper::class.java.classLoader?.getResourceAsStream(GOOGLE_SANS_FLEX_RESOURCE_PATH)
                ?: QuoteShareHelper::class.java.getResourceAsStream("/$GOOGLE_SANS_FLEX_RESOURCE_PATH")
            stream?.use { input ->
                Font.createFont(Font.TRUETYPE_FONT, input).also { font ->
                    try {
                        GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font)
                    } catch (_: Exception) {
                    }
                }
            }
        }.getOrNull()
        if (loaded != null) {
            cachedGoogleFlexBase = loaded
        }
        return loaded
    }

    private fun resolveAwtFont(
        fontFamily: ReceiptFontFamily,
        emphasized: Boolean,
        sizePt: Float
    ): Font {
        if (fontFamily == ReceiptFontFamily.MONOSPACE) {
            val style = if (emphasized) Font.BOLD else Font.PLAIN
            return Font(Font.MONOSPACED, style, sizePt.toInt().coerceAtLeast(6)).deriveFont(sizePt)
        }

        val base = getGoogleFlexBaseFont()
        if (base != null) {
            val attrs = mapOf(
                TextAttribute.SIZE to sizePt,
                TextAttribute.WEIGHT to if (emphasized) TextAttribute.WEIGHT_BOLD else TextAttribute.WEIGHT_MEDIUM
            )
            return base.deriveFont(attrs)
        }

        val fallbackStyle = if (emphasized) Font.BOLD else Font.PLAIN
        return Font(Font.SANS_SERIF, fallbackStyle, sizePt.toInt().coerceAtLeast(6)).deriveFont(sizePt)
    }

    private fun renderReceiptImage(document: ReceiptDocument): BufferedImage {
        val trimmedLines = trimTrailingBlankLines(document.lines)
        val imageWidth = (document.paperWidthMm.coerceIn(55, 105) * 10)
        val paddingX = 36f
        val paddingY = 32f
        val usableWidth = (imageWidth - paddingX * 2f).coerceAtLeast(100f)

        var pixelFontSize = (document.fontSize * 2.2f).coerceIn(20f, 64f)

        // Probe MONOSPACE width on a 1x1 Graphics2D before computing final image height
        if (document.fontFamily == ReceiptFontFamily.MONOSPACE) {
            val probeImage = BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB)
            val probeG2d = probeImage.createGraphics()
            try {
                probeG2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
                probeG2d.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON)
                val probeFont = resolveAwtFont(ReceiptFontFamily.MONOSPACE, emphasized = true, sizePt = pixelFontSize)
                val probeMetrics = probeG2d.getFontMetrics(probeFont)
                val widestLine = trimmedLines.maxOfOrNull { line ->
                    if (line.isSeparator) 0 else probeMetrics.stringWidth(line.text)
                } ?: 0
                if (widestLine > usableWidth && widestLine > 0) {
                    pixelFontSize = (pixelFontSize * (usableWidth / widestLine)).coerceAtLeast(12f)
                }
            } finally {
                probeG2d.dispose()
            }
        }

        val lineHeight = ceil(pixelFontSize * 1.45f).toInt().coerceAtLeast(24)
        val separatorHeight = ceil(pixelFontSize * 0.95f).toInt().coerceAtLeast(16)
        val totalHeight = (trimmedLines.sumOf { line ->
            if (line.isSeparator) separatorHeight else lineHeight
        } + (paddingY * 2f).toInt()).coerceAtLeast(64)

        val image = BufferedImage(imageWidth, totalHeight, BufferedImage.TYPE_INT_RGB)
        val g2d = image.createGraphics()
        try {
            g2d.color = Color.WHITE
            g2d.fillRect(0, 0, imageWidth, totalHeight)
            g2d.color = Color.BLACK
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
            g2d.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON)
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)

            val dashedStroke = BasicStroke(
                2f,
                BasicStroke.CAP_BUTT,
                BasicStroke.JOIN_MITER,
                10f,
                floatArrayOf(10f, 6f),
                0f
            )

            val rightMargin = imageWidth - paddingX
            var currentTop = paddingY

            for ((text, alignment, emphasized, leftCol, rightCol, isSeparator) in trimmedLines) {
                if (isSeparator && document.fontFamily == ReceiptFontFamily.GOOGLE_SANS_FLEX) {
                    val oldStroke = g2d.stroke
                    g2d.stroke = dashedStroke
                    val centerY = currentTop + separatorHeight / 2f
                    g2d.draw(Line2D.Float(paddingX, centerY, rightMargin, centerY))
                    g2d.stroke = oldStroke
                    currentTop += separatorHeight
                    continue
                }

                g2d.font = resolveAwtFont(document.fontFamily, emphasized, pixelFontSize)
                val fm = g2d.fontMetrics
                val baselineY = currentTop + fm.ascent

                if (leftCol != null && rightCol != null) {
                    val rightWidth = fm.stringWidth(rightCol).toFloat()
                    val rightX = (rightMargin - rightWidth).coerceAtLeast(paddingX)
                    g2d.drawString(rightCol, rightX, baselineY)

                    val maxLeftWidth = (rightX - paddingX - 12f).coerceAtLeast(0f)
                    if (maxLeftWidth > 0f) {
                        val fittedLeft = fitTextToWidth(leftCol, fm, maxLeftWidth)
                        g2d.drawString(fittedLeft, paddingX, baselineY)
                    }
                } else if (text.isNotEmpty()) {
                    val fitted = fitTextToWidth(text, fm, usableWidth)
                    val textWidth = fm.stringWidth(fitted).toFloat()
                    val x = when (alignment) {
                        ReceiptAlignment.CENTER -> paddingX + (usableWidth - textWidth) / 2f
                        ReceiptAlignment.RIGHT -> rightMargin - textWidth
                        ReceiptAlignment.LEFT -> paddingX
                    }.coerceAtLeast(paddingX)
                    g2d.drawString(fitted, x, baselineY)
                }

                currentTop += if (isSeparator) separatorHeight else lineHeight
            }
        } finally {
            g2d.dispose()
        }

        return image
    }

    private fun trimTrailingBlankLines(lines: List<ReceiptLine>): List<ReceiptLine> {
        val trimmed = lines.dropLastWhile {
            !it.isSeparator && it.text.isBlank() && it.leftText == null && it.rightText == null
        }
        return trimmed.ifEmpty { listOf(ReceiptLine(" ")) }
    }

    private fun fitTextToWidth(text: String, fm: FontMetrics, maxWidth: Float): String {
        if (fm.stringWidth(text) <= maxWidth) return text
        val ellipsis = "…"
        val ellipsisWidth = fm.stringWidth(ellipsis)
        if (maxWidth <= ellipsisWidth) return ""
        val targetWidth = maxWidth - ellipsisWidth
        var end = text.length
        while (end > 0 && fm.stringWidth(text.substring(0, end)) > targetWidth) {
            end--
        }
        return if (end <= 0) "" else text.substring(0, end).trimEnd() + ellipsis
    }

    private fun normalizePngFileName(defaultFileName: String): String {
        val base = defaultFileName.trim().ifEmpty { "cotizacion_aguinaldo" }
        return if (base.endsWith(".png", ignoreCase = true)) base else "$base.png"
    }
}
