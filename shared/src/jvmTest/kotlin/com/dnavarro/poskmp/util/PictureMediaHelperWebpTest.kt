package com.dnavarro.poskmp.util

import org.jetbrains.skia.Image as SkiaImage
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PictureMediaHelperWebpTest {

    private fun assertIsWebp(bytes: ByteArray) {
        assertTrue(bytes.size >= 12, "WebP bytes should be at least 12 bytes long")
        assertEquals("RIFF", bytes.copyOfRange(0, 4).decodeToString())
        assertEquals("WEBP", bytes.copyOfRange(8, 12).decodeToString())
    }

    @Test
    fun largePngWithAlpha_isConvertedToWebpKeepingOriginalDimensions() {
        val tempDir = Files.createTempDirectory("webp_test_large").toFile()
        try {
            val image = BufferedImage(2400, 1600, BufferedImage.TYPE_INT_ARGB)
            val g2d = image.createGraphics()
            try {
                g2d.color = Color(0xCC, 0x33, 0x66, 0x80)
                g2d.fillRect(0, 0, 2400, 1600)
            } finally {
                g2d.dispose()
            }
            val file = File(tempDir, "large.png")
            assertTrue(ImageIO.write(image, "png", file))

            val result = processJvmImageFile(file).getOrThrow()
            assertEquals("image/webp", result.mimeType)
            assertEquals("large.webp", result.fileName)
            assertIsWebp(result.bytes)

            val decoded = SkiaImage.makeFromEncoded(result.bytes)
            assertNotNull(decoded)
            decoded.use {
                assertEquals(2400, it.width)
                assertEquals(1600, it.height)
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun smallJpeg_isAlwaysConvertedToWebpKeepingOriginalDimensions() {
        val tempDir = Files.createTempDirectory("webp_test_small").toFile()
        try {
            val image = BufferedImage(320, 200, BufferedImage.TYPE_INT_RGB)
            val g2d = image.createGraphics()
            try {
                g2d.color = Color(0x22, 0x88, 0xDD)
                g2d.fillRect(0, 0, 320, 200)
            } finally {
                g2d.dispose()
            }
            val file = File(tempDir, "small.jpg")
            assertTrue(ImageIO.write(image, "jpg", file))

            val result = processJvmImageFile(file).getOrThrow()
            assertEquals("image/webp", result.mimeType)
            assertEquals("small.webp", result.fileName)
            assertIsWebp(result.bytes)

            val decoded = SkiaImage.makeFromEncoded(result.bytes)
            assertNotNull(decoded)
            decoded.use {
                assertEquals(320, it.width)
                assertEquals(200, it.height)
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun jpegWithExifMetadata_wipesAllExifAndXmpChunksOnWebpConversion() {
        val tempDir = Files.createTempDirectory("webp_test_exif_jpeg").toFile()
        try {
            val image = BufferedImage(160, 120, BufferedImage.TYPE_INT_RGB)
            val g2d = image.createGraphics()
            try {
                g2d.color = Color(0x44, 0xAA, 0x66)
                g2d.fillRect(0, 0, 160, 120)
            } finally {
                g2d.dispose()
            }
            val rawJpeg = ByteArrayOutputStream().use { baos ->
                assertTrue(ImageIO.write(image, "jpg", baos))
                baos.toByteArray()
            }

            // Inject an APP1 EXIF segment immediately after SOI (FF D8)
            val exifPayload = "Exif\u0000\u0000SECRET_CAMERA_MAKE_GPS_LAT_19_4326".toByteArray(Charsets.ISO_8859_1)
            val segmentLength = exifPayload.size + 2
            val jpegWithExif = ByteArrayOutputStream().apply {
                write(rawJpeg, 0, 2) // FF D8
                write(0xFF)
                write(0xE1)
                write((segmentLength ushr 8) and 0xFF)
                write(segmentLength and 0xFF)
                write(exifPayload)
                write(rawJpeg, 2, rawJpeg.size - 2)
            }.toByteArray()

            val file = File(tempDir, "with_exif.jpg")
            file.writeBytes(jpegWithExif)

            val result = processJvmImageFile(file).getOrThrow()
            assertEquals("image/webp", result.mimeType)
            assertIsWebp(result.bytes)

            val fourCCs = parseWebpChunkFourCCs(result.bytes)
            assertFalse("EXIF" in fourCCs, "Converted WebP must not contain an EXIF chunk, found: $fourCCs")
            assertFalse("XMP " in fourCCs, "Converted WebP must not contain an XMP chunk, found: $fourCCs")

            val ascii = result.bytes.toString(Charsets.ISO_8859_1)
            assertFalse("SECRET_CAMERA_MAKE" in ascii)
            assertFalse("GPS_LAT_19_4326" in ascii)

            val decoded = SkiaImage.makeFromEncoded(result.bytes)
            assertNotNull(decoded)
            decoded.use {
                assertEquals(160, it.width)
                assertEquals(120, it.height)
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun webpWithExifChunk_wipesExifChunkOnReencoding() {
        val tempDir = Files.createTempDirectory("webp_test_exif_webp").toFile()
        try {
            val image = BufferedImage(160, 120, BufferedImage.TYPE_INT_RGB)
            val g2d = image.createGraphics()
            try {
                g2d.color = Color(0x88, 0x44, 0xCC)
                g2d.fillRect(0, 0, 160, 120)
            } finally {
                g2d.dispose()
            }
            val seedPng = File(tempDir, "seed.png")
            assertTrue(ImageIO.write(image, "png", seedPng))
            val baseWebp = processJvmImageFile(seedPng).getOrThrow().bytes

            // Extract first image frame chunk (e.g., VP8 / VP8L) and wrap in VP8X + EXIF
            val firstChunkSize = readLeInt32(baseWebp, 16)
            val firstChunkTotal = 8 + firstChunkSize + (firstChunkSize and 1)
            val firstChunkBytes = baseWebp.copyOfRange(12, 12 + firstChunkTotal)

            val vp8xPayload = ByteArray(10).apply {
                this[0] = 0x08 // EXIF flag
                val wMinus1 = 160 - 1
                val hMinus1 = 120 - 1
                this[4] = (wMinus1 and 0xFF).toByte()
                this[5] = ((wMinus1 ushr 8) and 0xFF).toByte()
                this[6] = ((wMinus1 ushr 16) and 0xFF).toByte()
                this[7] = (hMinus1 and 0xFF).toByte()
                this[8] = ((hMinus1 ushr 8) and 0xFF).toByte()
                this[9] = ((hMinus1 ushr 16) and 0xFF).toByte()
            }
            val exifPayload = "SECRET_WEBP_EXIF_GPS".toByteArray(Charsets.ISO_8859_1)

            val chunksStream = ByteArrayOutputStream().apply {
                writeChunk(this, "VP8X", vp8xPayload)
                write(firstChunkBytes)
                writeChunk(this, "EXIF", exifPayload)
            }
            val chunks = chunksStream.toByteArray()
            val webpWithExif = ByteArrayOutputStream().apply {
                write("RIFF".toByteArray(Charsets.ISO_8859_1))
                writeLeInt32(this, 4 + chunks.size)
                write("WEBP".toByteArray(Charsets.ISO_8859_1))
                write(chunks)
            }.toByteArray()

            assertTrue("EXIF" in parseWebpChunkFourCCs(webpWithExif), "Test fixture should contain EXIF chunk")

            val file = File(tempDir, "with_exif.webp")
            file.writeBytes(webpWithExif)

            val result = processJvmImageFile(file).getOrThrow()
            assertEquals("image/webp", result.mimeType)
            assertIsWebp(result.bytes)

            val fourCCs = parseWebpChunkFourCCs(result.bytes)
            assertFalse("EXIF" in fourCCs, "Re-encoded WebP must wipe EXIF chunk, found: $fourCCs")
            assertFalse("XMP " in fourCCs, "Re-encoded WebP must not contain XMP chunk, found: $fourCCs")
            assertFalse("SECRET_WEBP_EXIF_GPS" in result.bytes.toString(Charsets.ISO_8859_1))

            val decoded = SkiaImage.makeFromEncoded(result.bytes)
            assertNotNull(decoded)
            decoded.use {
                assertEquals(160, it.width)
                assertEquals(120, it.height)
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun parseWebpChunkFourCCs(bytes: ByteArray): List<String> {
        assertIsWebp(bytes)
        val chunks = mutableListOf<String>()
        var offset = 12
        while (offset + 8 <= bytes.size) {
            val fourCC = bytes.copyOfRange(offset, offset + 4).decodeToString()
            val size = readLeInt32(bytes, offset + 4)
            chunks.add(fourCC)
            val paddedSize = size + (size and 1)
            offset += 8 + paddedSize
        }
        return chunks
    }

    private fun readLeInt32(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }

    private fun writeLeInt32(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 24) and 0xFF)
    }

    private fun writeChunk(out: ByteArrayOutputStream, fourCC: String, payload: ByteArray) {
        out.write(fourCC.toByteArray(Charsets.ISO_8859_1))
        writeLeInt32(out, payload.size)
        out.write(payload)
        if ((payload.size and 1) != 0) {
            out.write(0)
        }
    }
}
