package com.dnavarro.poskmp.util

import com.dnavarro.poskmp.domain.model.ReceiptDocument

data class SharedQuoteAttachment(
    val bytes: ByteArray,
    val mimeType: String,
    val fileName: String
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as SharedQuoteAttachment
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

/**
 * Cross-platform helper for rendering, copying, saving, and sharing aguinaldo quote receipts.
 */
expect object QuoteShareHelper {
    /**
     * Shares a quote receipt using the platform share flow (image, optional attachments, and plain-text summary).
     *
     * @param onSuccess Invoked with a human-readable Spanish status message suitable for direct UI display.
     * @param onError Invoked with a human-readable Spanish error message if sharing fails.
     */
    fun shareQuoteReceipt(
        document: ReceiptDocument,
        plainTextSummary: String,
        title: String,
        attachments: List<SharedQuoteAttachment> = emptyList(),
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    )

    /**
     * Copies the plain-text quote summary to the system clipboard.
     */
    fun copyQuoteText(
        plainTextSummary: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    )

    /**
     * Renders and exports the quote receipt as a PNG image via the platform save picker.
     *
     * @param onSuccess Invoked with the saved file name or absolute path (without prefix) so UI callers
     *   can format it consistently (e.g., via `aguinaldo_quote_saved_image_fmt`).
     *   On Desktop/JVM, cancelling the save dialog returns silently without invoking [onSuccess] or [onError].
     * @param onError Invoked with a human-readable Spanish error message on failure (or SAF cancellation on Android).
     */
    fun saveQuoteImage(
        document: ReceiptDocument,
        defaultFileName: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    )

    /**
     * Shares a single encoded image using the platform share flow
     * (Android share sheet; Desktop save dialog).
     *
     * @param bytes Raw encoded image bytes (e.g., WebP, PNG, JPEG).
     * @param mimeType MIME type of the image (e.g., `image/webp`).
     * @param defaultFileName Suggested file name (with or without extension).
     * @param title Title for the platform share chooser or save dialog.
     * @param onSuccess Invoked with a human-readable Spanish status message suitable for UI display.
     * @param onError Invoked with a human-readable Spanish error message if sharing fails.
     */
    fun shareImage(
        bytes: ByteArray,
        mimeType: String,
        defaultFileName: String,
        title: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    )
}
