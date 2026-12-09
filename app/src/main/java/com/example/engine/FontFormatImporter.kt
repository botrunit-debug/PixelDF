package com.example.engine

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.Inflater
import java.util.zip.ZipInputStream

data class ImportedFontBatchResult(
    val importedFiles: List<File>,
    val unsupportedFormats: List<String> = emptyList()
)

object FontFormatImporter {

    private const val MAGIC_TTF = 0x00010000
    private const val MAGIC_OTTO = 0x4F54544F // "OTTO"
    private const val MAGIC_TRUE = 0x74727565 // "true"
    private const val MAGIC_TYP1 = 0x74797031 // "typ1"
    private const val MAGIC_TTCF = 0x74746366 // "ttcf"
    private const val MAGIC_WOFF = 0x774F4646 // "wOFF"
    private const val MAGIC_WOFF2 = 0x774F4632 // "wOF2"
    private const val MAGIC_ZIP = 0x504B0304 // "PK\x03\x04"

    val SUPPORTED_EXTENSIONS = setOf("ttf", "otf", "ttc", "otc", "woff", "dfont", "zip")

    fun fontDirectory(context: Context): File = File(context.filesDir, "fonts").apply { mkdirs() }

    fun importFromUri(context: Context, uri: Uri): ImportedFontBatchResult {
        val rawName = queryDisplayName(context, uri) ?: "CustomFont_${System.currentTimeMillis()}"
        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return ImportedFontBatchResult(emptyList(), listOf(rawName))

        return importFromBytes(context, rawName, bytes)
    }

    fun importFromFolderTree(context: Context, treeUri: Uri): ImportedFontBatchResult {
        val fontFiles = mutableListOf<File>()
        val unsupported = mutableListOf<String>()
        val resolver = context.contentResolver

        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return ImportedFontBatchResult(emptyList(), listOf("Folder"))

        val queue = ArrayDeque<String>()
        queue.add(rootDocId)
        var visited = 0

        while (queue.isNotEmpty() && visited < 200) {
            val docId = queue.removeFirst()
            visited++
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )
            runCatching {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val childId = cursor.getString(0) ?: continue
                        val name = cursor.getString(1) ?: childId
                        val mime = cursor.getString(2) ?: ""
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            queue.add(childId)
                        } else {
                            val ext = name.substringAfterLast('.', "").lowercase()
                            val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                            val bytes = runCatching {
                                resolver.openInputStream(childUri)?.use { it.readBytes() }
                            }.getOrNull()
                            if (bytes != null && (ext in SUPPORTED_EXTENSIONS || sniffFontExtension(bytes) != null)) {
                                val res = importFromBytes(context, name, bytes)
                                fontFiles.addAll(res.importedFiles)
                                unsupported.addAll(res.unsupportedFormats)
                            }
                        }
                    }
                }
            }
        }
        return ImportedFontBatchResult(fontFiles, unsupported)
    }

    fun importFromBytes(
        context: Context,
        displayName: String,
        bytes: ByteArray
    ): ImportedFontBatchResult {
        if (bytes.size < 16) {
            return ImportedFontBatchResult(emptyList(), listOf(displayName))
        }

        val folder = fontDirectory(context)
        val cleanBaseName = displayName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .let {
                val dot = it.lastIndexOf('.')
                if (dot > 0) it.substring(0, dot) else it
            }
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .ifBlank { "Font_${System.currentTimeMillis()}" }

        val extHint = displayName.substringAfterLast('.', "").lowercase()
        val magic = readIntBE(bytes, 0)

        // 1) ZIP font archive -> unpack all fonts recursively
        if (magic == MAGIC_ZIP || extHint == "zip") {
            val out = mutableListOf<File>()
            val unsupported = mutableListOf<String>()
            runCatching {
                ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val entryName = entry.name.substringAfterLast('/')
                        if (!entry.isDirectory &&
                            !entry.name.contains("__MACOSX", ignoreCase = true) &&
                            !entryName.startsWith("._") &&
                            entryName.isNotBlank()
                        ) {
                            val entryBytes = zis.readBytes()
                            val entryExt = entryName.substringAfterLast('.', "").lowercase()
                            if (entryBytes.size >= 16 &&
                                (entryExt in SUPPORTED_EXTENSIONS || sniffFontExtension(entryBytes) != null)
                            ) {
                                val sub = importFromBytes(context, entryName, entryBytes)
                                out.addAll(sub.importedFiles)
                                unsupported.addAll(sub.unsupportedFormats)
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }
            return ImportedFontBatchResult(out, unsupported)
        }

        // 2) WOFF 1.0 -> decode to raw TTF or OTF
        if (magic == MAGIC_WOFF || extHint == "woff") {
            val decoded = decodeWoff1ToSfnt(bytes)
            if (decoded != null) {
                val outFile = uniqueTargetFile(folder, cleanBaseName, decoded.extension)
                FileOutputStream(outFile).use { it.write(decoded.sfntBytes) }
                if (verifyFontFileLoads(outFile)) {
                    return ImportedFontBatchResult(listOf(outFile))
                } else {
                    outFile.delete()
                }
            }
            return ImportedFontBatchResult(emptyList(), listOf("$displayName (invalid WOFF)"))
        }

        // 3) WOFF 2.0 -> not natively supported by Android Skia without Brotli+glyf transform
        if (magic == MAGIC_WOFF2 || extHint == "woff2") {
            // Try direct native fallback in case device/vendor ROM supports it, otherwise report clearly
            val probe = uniqueTargetFile(folder, cleanBaseName, "ttf")
            FileOutputStream(probe).use { it.write(bytes) }
            if (verifyFontFileLoadsStrictSfnt(bytes) && verifyFontFileLoads(probe)) {
                return ImportedFontBatchResult(listOf(probe))
            }
            probe.delete()
            return ImportedFontBatchResult(emptyList(), listOf("$displayName (WOFF2 requires TTF/OTF/WOFF)"))
        }

        // 4) TTC / OTC Font Collection -> save directly (.ttc / .otc)
        if (magic == MAGIC_TTCF || extHint == "ttc" || extHint == "otc") {
            val targetExt = if (extHint == "otc") "otc" else "ttc"
            val outFile = uniqueTargetFile(folder, cleanBaseName, targetExt)
            FileOutputStream(outFile).use { it.write(bytes) }
            if (verifyFontFileLoads(outFile)) {
                return ImportedFontBatchResult(listOf(outFile))
            }
            outFile.delete()
            return ImportedFontBatchResult(emptyList(), listOf(displayName))
        }

        // 5) Direct SFNT TTF / OTF (sniffed by magic or extension)
        if (isSupportedSfnt(bytes)) {
            val targetExt = if (magic == MAGIC_OTTO || extHint == "otf") "otf" else "ttf"
            val outFile = uniqueTargetFile(folder, cleanBaseName, targetExt)
            FileOutputStream(outFile).use { it.write(bytes) }
            if (verifyFontFileLoads(outFile)) {
                return ImportedFontBatchResult(listOf(outFile))
            }
            outFile.delete()
            return ImportedFontBatchResult(emptyList(), listOf(displayName))
        }

        // 6) Mac .dfont or wrapped container -> scan for embedded SFNT payload
        if (extHint == "dfont" || extHint == "bin" || extHint == "suit") {
            val extracted = extractEmbeddedSfnt(bytes)
            if (extracted != null) {
                val outFile = uniqueTargetFile(folder, cleanBaseName, extracted.extension)
                FileOutputStream(outFile).use { it.write(extracted.sfntBytes) }
                if (verifyFontFileLoads(outFile)) {
                    return ImportedFontBatchResult(listOf(outFile))
                }
                outFile.delete()
            }
        }

        return ImportedFontBatchResult(emptyList(), listOf(displayName))
    }

    data class DecodedSfnt(
        val sfntBytes: ByteArray,
        val extension: String
    )

    fun isSupportedSfnt(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        val magic = readIntBE(bytes, 0)
        if (magic != MAGIC_TTF && magic != MAGIC_OTTO && magic != MAGIC_TRUE && magic != MAGIC_TYP1) {
            return false
        }
        val numTables = readUShortBE(bytes, 4)
        if (numTables !in 1..128) return false
        val expectedDirEnd = 12 + numTables * 16
        return expectedDirEnd <= bytes.size
    }

    private fun verifyFontFileLoadsStrictSfnt(bytes: ByteArray): Boolean =
        isSupportedSfnt(bytes) || (bytes.size >= 12 && readIntBE(bytes, 0) == MAGIC_TTCF)

    private fun verifyFontFileLoads(file: File): Boolean {
        if (!file.exists() || file.length() < 16L) return false
        return runCatching {
            Typeface.createFromFile(file) != null
        }.getOrDefault(false)
    }

    /**
     * Pure-Kotlin WOFF 1.0 -> OpenType/TrueType (SFNT) decoder.
     * Supports zlib-compressed and uncompressed WOFF table directories cleanly.
     */
    fun decodeWoff1ToSfnt(woff: ByteArray): DecodedSfnt? {
        if (woff.size < 44) return null
        if (readIntBE(woff, 0) != MAGIC_WOFF) return null

        val flavor = readIntBE(woff, 4)
        val numTables = readUShortBE(woff, 12)
        if (numTables !in 1..128) return null
        val dirStart = 44
        val dirSize = numTables * 20
        if (dirStart + dirSize > woff.size) return null

        data class WoffTable(
            val tagBytes: ByteArray,
            val tagInt: Long,
            val data: ByteArray,
            val checksum: Int
        )

        val tables = ArrayList<WoffTable>(numTables)
        for (i in 0 until numTables) {
            val rec = dirStart + i * 20
            val tagBytes = woff.copyOfRange(rec, rec + 4)
            val tagInt = readIntBE(woff, rec).toLong() and 0xFFFFFFFFL
            val offset = readIntBE(woff, rec + 4)
            val compLength = readIntBE(woff, rec + 8)
            val origLength = readIntBE(woff, rec + 12)
            val origChecksum = readIntBE(woff, rec + 16)

            if (offset < 44 || compLength < 0 || origLength < 0 || offset + compLength > woff.size) {
                return null
            }

            val rawTable = if (compLength < origLength) {
                val inflater = Inflater()
                try {
                    inflater.setInput(woff, offset, compLength)
                    val out = ByteArray(origLength)
                    var filled = 0
                    while (!inflater.finished() && filled < origLength) {
                        val n = inflater.inflate(out, filled, origLength - filled)
                        if (n == 0) {
                            if (inflater.needsInput() || inflater.needsDictionary()) break
                        }
                        filled += n
                    }
                    if (filled != origLength) return null
                    out
                } finally {
                    inflater.end()
                }
            } else {
                if (origLength > compLength || offset + origLength > woff.size) return null
                woff.copyOfRange(offset, offset + origLength)
            }

            tables.add(WoffTable(tagBytes, tagInt, rawTable, origChecksum))
        }

        // OpenType spec expects SFNT directory sorted by tag ascending
        tables.sortBy { it.tagInt }

        var maxPowerOf2 = 1
        var entrySelector = 0
        while (maxPowerOf2 * 2 <= numTables) {
            maxPowerOf2 *= 2
            entrySelector++
        }
        val searchRange = maxPowerOf2 * 16
        val rangeShift = numTables * 16 - searchRange

        val sfntHeaderSize = 12 + numTables * 16
        var totalSize = sfntHeaderSize
        for (t in tables) {
            val padded = (t.data.size + 3) and 3.inv()
            totalSize += padded
        }

        val outBuf = ByteBuffer.allocate(totalSize).order(ByteOrder.BIG_ENDIAN)
        outBuf.putInt(flavor)
        outBuf.putShort(numTables.toShort())
        outBuf.putShort(searchRange.toShort())
        outBuf.putShort(entrySelector.toShort())
        outBuf.putShort(rangeShift.toShort())

        var currentOffset = sfntHeaderSize
        for (t in tables) {
            outBuf.put(t.tagBytes)
            outBuf.putInt(t.checksum)
            outBuf.putInt(currentOffset)
            outBuf.putInt(t.data.size)
            val padded = (t.data.size + 3) and 3.inv()
            currentOffset += padded
        }

        for (t in tables) {
            outBuf.put(t.data)
            val pad = ((t.data.size + 3) and 3.inv()) - t.data.size
            repeat(pad) { outBuf.put(0) }
        }

        val ext = if (flavor == MAGIC_OTTO) "otf" else "ttf"
        return DecodedSfnt(outBuf.array(), ext)
    }

    private fun extractEmbeddedSfnt(bytes: ByteArray): DecodedSfnt? {
        var i = 0
        val limit = bytes.size - 32
        while (i < limit) {
            val candidate = readIntBE(bytes, i)
            if (candidate == MAGIC_TTF || candidate == MAGIC_OTTO) {
                val numTables = readUShortBE(bytes, i + 4)
                val searchRange = readUShortBE(bytes, i + 6)
                if (numTables in 4..64 && searchRange > 0 && searchRange % 16 == 0) {
                    val dirEnd = i + 12 + numTables * 16
                    if (dirEnd < bytes.size) {
                        var maxEnd = dirEnd
                        var valid = true
                        for (t in 0 until numTables) {
                            val rec = i + 12 + t * 16
                            val off = readIntBE(bytes, rec + 8)
                            val len = readIntBE(bytes, rec + 12)
                            if (off < 12 + numTables * 16 || len <= 0 || i + off + len > bytes.size) {
                                valid = false
                                break
                            }
                            if (i + off + len > maxEnd) maxEnd = i + off + len
                        }
                        if (valid && maxEnd <= bytes.size) {
                            val slice = bytes.copyOfRange(i, maxEnd)
                            val ext = if (candidate == MAGIC_OTTO) "otf" else "ttf"
                            return DecodedSfnt(slice, ext)
                        }
                    }
                }
            }
            i++
        }
        return null
    }

    fun sniffFontExtension(bytes: ByteArray): String? {
        if (bytes.size < 12) return null
        return when (readIntBE(bytes, 0)) {
            MAGIC_TTF, MAGIC_TRUE, MAGIC_TYP1 -> "ttf"
            MAGIC_OTTO -> "otf"
            MAGIC_TTCF -> "ttc"
            MAGIC_WOFF -> "woff"
            MAGIC_WOFF2 -> "woff2"
            MAGIC_ZIP -> "zip"
            else -> null
        }
    }

    private fun uniqueTargetFile(folder: File, baseName: String, ext: String): File {
        var candidate = File(folder, "$baseName.$ext")
        if (!candidate.exists()) return candidate
        var idx = 2
        while (candidate.exists()) {
            candidate = File(folder, "${baseName}_$idx.$ext")
            idx++
        }
        return candidate
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun readIntBE(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)
    }

    private fun readUShortBE(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0xFF) shl 8) or
            (bytes[offset + 1].toInt() and 0xFF)
    }
}
