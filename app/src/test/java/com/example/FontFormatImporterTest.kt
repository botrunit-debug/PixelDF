package com.example

import com.example.engine.FontFormatImporter
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.Deflater

class FontFormatImporterTest {

    @Test
    fun sniffFontExtension_detectsAllSupportedHeaders() {
        fun header(vararg bytes: Int): ByteArray =
            ByteArray(16) { idx -> if (idx < bytes.size) bytes[idx].toByte() else 0 }

        assertEquals("ttf", FontFormatImporter.sniffFontExtension(header(0x00, 0x01, 0x00, 0x00)))
        assertEquals("otf", FontFormatImporter.sniffFontExtension(header('O'.code, 'T'.code, 'T'.code, 'O'.code)))
        assertEquals("ttc", FontFormatImporter.sniffFontExtension(header('t'.code, 't'.code, 'c'.code, 'f'.code)))
        assertEquals("woff", FontFormatImporter.sniffFontExtension(header('w'.code, 'O'.code, 'F'.code, 'F'.code)))
        assertEquals("woff2", FontFormatImporter.sniffFontExtension(header('w'.code, 'O'.code, 'F'.code, '2'.code)))
        assertEquals("zip", FontFormatImporter.sniffFontExtension(header(0x50, 0x4B, 0x03, 0x04)))
    }

    @Test
    fun decodeWoff1ToSfnt_reconstructsCompressedTrueTypeTable() {
        val rawPayload = "GLYF_TEST_PIXELDF_FONT_TABLE_DATA_".repeat(8).toByteArray(Charsets.UTF_8)
        val compressedOut = ByteArrayOutputStream()
        val deflater = Deflater()
        deflater.setInput(rawPayload)
        deflater.finish()
        val buf = ByteArray(128)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            compressedOut.write(buf, 0, n)
        }
        deflater.end()
        val compBytes = compressedOut.toByteArray()
        assertTrue(compBytes.size < rawPayload.size)

        val tableOffset = 44 + 20
        val paddedComp = (compBytes.size + 3) and 3.inv()
        val woff = ByteBuffer.allocate(tableOffset + paddedComp).order(ByteOrder.BIG_ENDIAN)
        // WOFF Header (44 bytes)
        woff.putInt(0x774F4646) // wOFF
        woff.putInt(0x00010000) // flavor TTF
        woff.putInt(tableOffset + paddedComp)
        woff.putShort(1) // numTables
        woff.putShort(0) // reserved
        woff.putInt(12 + 16 + ((rawPayload.size + 3) and 3.inv()))
        woff.putShort(1)
        woff.putShort(0)
        woff.putInt(0); woff.putInt(0); woff.putInt(0) // meta
        woff.putInt(0); woff.putInt(0) // priv
        // Table directory entry (20 bytes)
        woff.put("head".toByteArray(Charsets.US_ASCII))
        woff.putInt(tableOffset)
        woff.putInt(compBytes.size)
        woff.putInt(rawPayload.size)
        woff.putInt(0x12345678)
        woff.put(compBytes)

        val decoded = FontFormatImporter.decodeWoff1ToSfnt(woff.array())
        assertNotNull(decoded)
        assertEquals("ttf", decoded!!.extension)
        assertTrue(FontFormatImporter.isSupportedSfnt(decoded.sfntBytes))

        // Verify SFNT header + extracted payload bytes
        val sfntBuf = ByteBuffer.wrap(decoded.sfntBytes).order(ByteOrder.BIG_ENDIAN)
        assertEquals(0x00010000, sfntBuf.getInt(0))
        assertEquals(1, sfntBuf.getShort(4).toInt())
        val outOffset = sfntBuf.getInt(12 + 8)
        val outLen = sfntBuf.getInt(12 + 12)
        assertEquals(rawPayload.size, outLen)
        val actualPayload = decoded.sfntBytes.copyOfRange(outOffset, outOffset + outLen)
        assertArrayEquals(rawPayload, actualPayload)
    }

    @Test
    fun decodeWoff1ToSfnt_rejectsInvalidMagic() {
        val bad = "NOT_A_WOFF_FONT_AT_ALL_01234567890123456789012345".toByteArray()
        assertNull(FontFormatImporter.decodeWoff1ToSfnt(bad))
    }

    @Test
    fun builtInFonts_containsExactly60BanglaAnd40EnglishUniqueFonts() {
        val english = com.example.engine.StudioAssetCache.builtInEnglishFonts()
        val bangla = com.example.engine.StudioAssetCache.builtInBanglaFonts()
        val all = com.example.engine.StudioAssetCache.builtInFonts()

        assertEquals(40, english.size)
        assertEquals(60, bangla.size)
        assertEquals(100, all.size)

        assertEquals(100, all.map { it.id }.toSet().size)
        assertEquals(100, all.map { it.assetFontPath ?: it.id }.toSet().size)
        assertTrue(english.all { it.resFontId != null && !it.category.startsWith("Bangla") })
        assertTrue(bangla.all { it.category.startsWith("Bangla") && (it.resFontId != null || it.assetFontPath?.startsWith("asset:fonts/bangla/") == true) })
    }
}
