package com.example.data.local

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ParsedWorksheet(
    val name: String,
    val headers: List<String>,
    val rows: List<List<String>>
)

data class ParsedWorkbook(
    val sheets: List<ParsedWorksheet>,
    val sourceFormat: String
)

object ExcelWorkbookCodec {

    private const val MAX_FILE_BYTES = 12 * 1024 * 1024

    fun parseFromStream(input: InputStream, fileName: String? = null): ParsedWorkbook {
        val bytes = readBytesLimited(input)
        val isZip = bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte()
        return if (isZip || fileName.orEmpty().lowercase().endsWith(".xlsx")) {
            parseXlsx(bytes)
        } else {
            parseCsv(bytes, fileName ?: "Sheet1")
        }
    }

    private fun readBytesLimited(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val r = input.read(buf)
            if (r <= 0) break
            total += r
            require(total <= MAX_FILE_BYTES) { "حجم الملف يتجاوز الحد الأقصى (12 ميجابايت)" }
            out.write(buf, 0, r)
        }
        return out.toByteArray()
    }

    private fun parseCsv(bytes: ByteArray, title: String): ParsedWorkbook {
        var text = String(bytes, StandardCharsets.UTF_8)
        if (text.startsWith("\uFEFF")) text = text.substring(1)
        val lines = text.split(Regex("\\r?\\n")).filter { it.isNotBlank() }
        if (lines.isEmpty()) {
            return ParsedWorkbook(listOf(ParsedWorksheet(title.substringBeforeLast('.'), emptyList(), emptyList())), "CSV")
        }
        val first = lines.first()
        val delimiter = when {
            first.count { it == ';' } > first.count { it == ',' } -> ';'
            first.count { it == '\t' } > first.count { it == ',' } -> '\t'
            else -> ','
        }
        val parsedRows = lines.map { parseCsvLine(it, delimiter) }
        val maxCols = parsedRows.maxOfOrNull { it.size } ?: 0
        val padded = parsedRows.map { row ->
            if (row.size >= maxCols) row else row + List(maxCols - row.size) { "" }
        }
        val headers = normalizeHeaders(padded.firstOrNull().orEmpty(), maxCols)
        val body = if (padded.size > 1) padded.drop(1) else emptyList()
        return ParsedWorkbook(
            sheets = listOf(ParsedWorksheet(name = title.substringBeforeLast('.').ifBlank { "البيانات" }, headers = headers, rows = body)),
            sourceFormat = "CSV"
        )
    }

    private fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    sb.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (c == delimiter && !inQuotes) {
                result.add(sb.toString().trim())
                sb.clear()
            } else {
                sb.append(c)
            }
            i++
        }
        result.add(sb.toString().trim())
        return result
    }

    private fun parseXlsx(bytes: ByteArray): ParsedWorkbook {
        val entries = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (!entry.isDirectory) {
                    val key = entry.name.trimStart('/')
                    entries[key] = zis.readBytes()
                }
                zis.closeEntry()
            }
        }
        require(entries.isNotEmpty()) { "ملف الإكسل فارغ أو تالف" }

        val sharedStrings = entries["xl/sharedStrings.xml"]?.let(::parseSharedStrings) ?: emptyList()
        val relMap = entries["xl/_rels/workbook.xml.rels"]?.let(::parseRelationships) ?: emptyMap()
        val sheetDefs = entries["xl/workbook.xml"]?.let { parseWorkbookSheetList(it, relMap) }
            ?: entries.keys.filter { it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml") }
                .sorted()
                .mapIndexed { idx, path -> "ورقة ${idx + 1}" to path }

        val parsedSheets = sheetDefs.mapNotNull { (name, path) ->
            val rawXml = entries[path] ?: return@mapNotNull null
            parseSheetXml(name, rawXml, sharedStrings)
        }
        require(parsedSheets.isNotEmpty()) { "لم يتم العثور على أوراق عمل صالحة داخل ملف الإكسل" }
        return ParsedWorkbook(sheets = parsedSheets, sourceFormat = "XLSX")
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        var inSi = false
        val currentSi = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            inSi = true
                            currentSi.clear()
                        }
                        "t" -> if (inSi) {
                            currentSi.append(parser.nextText())
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "si") {
                        inSi = false
                        list.add(currentSi.toString())
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseRelationships(xmlBytes: ByteArray): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "Relationship") {
                val id = parser.getAttributeValue(null, "Id").orEmpty()
                val target = parser.getAttributeValue(null, "Target").orEmpty().trimStart('/')
                if (id.isNotBlank() && target.isNotBlank()) {
                    val normalized = if (target.startsWith("xl/")) target else "xl/$target"
                    map[id] = normalized
                }
            }
            event = parser.next()
        }
        return map
    }

    private fun parseWorkbookSheetList(
        xmlBytes: ByteArray,
        relMap: Map<String, String>
    ): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        var event = parser.eventType
        var idx = 1
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "sheet") {
                val name = parser.getAttributeValue(null, "name").orEmpty().ifBlank { "Sheet$idx" }
                val rId = parser.getAttributeValue(null, "r:id")
                    ?: parser.getAttributeValue(null, "id")
                    ?: ""
                val resolvedPath = relMap[rId] ?: "xl/worksheets/sheet$idx.xml"
                result.add(name to resolvedPath)
                idx++
            }
            event = parser.next()
        }
        return result
    }

    private fun parseSheetXml(
        sheetName: String,
        xmlBytes: ByteArray,
        sharedStrings: List<String>
    ): ParsedWorksheet {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        val rawRows = mutableListOf<Map<Int, String>>()
        var currentRow: MutableMap<Int, String>? = null
        var currentColIdx = 0
        var currentCellType = ""
        val inlineBuf = StringBuilder()
        var inInline = false

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> currentRow = mutableMapOf()
                        "c" -> {
                            val ref = parser.getAttributeValue(null, "r").orEmpty()
                            currentColIdx = columnIndexFromRef(ref) ?: ((currentRow?.keys?.maxOrNull() ?: -1) + 1)
                            currentCellType = parser.getAttributeValue(null, "t").orEmpty()
                            inlineBuf.clear()
                        }
                        "is" -> inInline = true
                        "t" -> if (inInline || currentCellType == "inlineStr") {
                            inlineBuf.append(parser.nextText())
                        }
                        "v" -> {
                            val vText = parser.nextText()
                            val decoded = when (currentCellType) {
                                "s" -> {
                                    val ssIdx = vText.trim().toIntOrNull()
                                    if (ssIdx != null && ssIdx in sharedStrings.indices) sharedStrings[ssIdx] else ""
                                }
                                "b" -> if (vText.trim() == "1") "true" else "false"
                                else -> cleanNumericText(vText)
                            }
                            currentRow?.put(currentColIdx, decoded.trim())
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "is" -> inInline = false
                        "c" -> {
                            if (currentCellType == "inlineStr" && inlineBuf.isNotEmpty()) {
                                currentRow?.put(currentColIdx, inlineBuf.toString().trim())
                            }
                        }
                        "row" -> {
                            val row = currentRow
                            if (row != null && row.values.any { it.isNotBlank() }) {
                                rawRows.add(row)
                            }
                            currentRow = null
                        }
                    }
                }
            }
            event = parser.next()
        }

        if (rawRows.isEmpty()) {
            return ParsedWorksheet(sheetName, emptyList(), emptyList())
        }
        val maxCols = (rawRows.flatMap { it.keys }.maxOrNull() ?: 0) + 1
        val normalizedRows = rawRows.map { r ->
            (0 until maxCols).map { col -> r[col] ?: "" }
        }
        val headers = normalizeHeaders(normalizedRows.first(), maxCols)
        val dataRows = if (normalizedRows.size > 1) normalizedRows.drop(1) else emptyList()
        return ParsedWorksheet(sheetName, headers, dataRows)
    }

    private fun columnIndexFromRef(ref: String): Int? {
        val letters = ref.takeWhile { it.isLetter() }
        if (letters.isEmpty()) return null
        var acc = 0
        for (ch in letters.uppercase()) {
            acc = acc * 26 + (ch - 'A' + 1)
        }
        return (acc - 1).coerceAtLeast(0)
    }

    private fun cleanNumericText(raw: String): String {
        val trimmed = raw.trim()
        val d = trimmed.toDoubleOrNull() ?: return trimmed
        return if (d % 1.0 == 0.0 && !trimmed.contains('e', true) && d in -1e12..1e12) {
            d.toLong().toString()
        } else {
            trimmed
        }
    }

    private fun normalizeHeaders(firstRow: List<String>, totalCols: Int): List<String> {
        val used = mutableSetOf<String>()
        return (0 until totalCols).map { idx ->
            val base = firstRow.getOrNull(idx)?.trim().orEmpty().ifBlank { "عمود ${idx + 1}" }
            var candidate = base
            var n = 2
            while (!used.add(candidate)) {
                candidate = "$base ($n)"
                n++
            }
            candidate
        }
    }

    fun writeCsv(output: OutputStream, headers: List<String>, rows: List<List<String>>) {
        val sb = StringBuilder("\uFEFF")
        sb.append(headers.joinToString(",") { escapeCsv(it) }).append("\r\n")
        for (row in rows) {
            sb.append(row.joinToString(",") { escapeCsv(it) }).append("\r\n")
        }
        output.write(sb.toString().toByteArray(StandardCharsets.UTF_8))
        output.flush()
    }

    private fun escapeCsv(value: String): String {
        val v = value.replace("\"", "\"\"")
        return if (v.contains(',') || v.contains('"') || v.contains('\n') || v.contains('\r')) "\"$v\"" else v
    }

    fun writeXlsx(
        output: OutputStream,
        sheetName: String,
        headers: List<String>,
        rows: List<List<String>>
    ) {
        val safeSheetName = sheetName
            .replace(Regex("[\\\\/*?:\\[\\]]"), " ")
            .trim()
            .ifBlank { "Sheet1" }
            .take(30)

        ZipOutputStream(output).use { zos ->
            putZipXml(
                zos,
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""
            )
            putZipXml(
                zos,
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )
            putZipXml(
                zos,
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
            )
            putZipXml(
                zos,
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="${escapeXml(safeSheetName)}" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""
            )
            putZipXml(
                zos,
                "xl/styles.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF1D4ED8"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""
            )
            putZipXml(zos, "xl/worksheets/sheet1.xml", buildSheetXml(headers, rows))
        }
    }

    private fun buildSheetXml(headers: List<String>, rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append(
            """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetViews><sheetView tabSelected="1" rightToLeft="1" workbookViewId="0"/></sheetViews>
  <sheetData>"""
        )
        // Header Row (row 1, style s="1")
        sb.append("<row r=\"1\">")
        headers.forEachIndexed { colIdx, text ->
            val ref = "${colLetter(colIdx)}1"
            sb.append("<c r=\"$ref\" s=\"1\" t=\"inlineStr\"><is><t>${escapeXml(text)}</t></is></c>")
        }
        sb.append("</row>")

        rows.forEachIndexed { rowIdx, row ->
            val rNum = rowIdx + 2
            sb.append("<row r=\"$rNum\">")
            headers.indices.forEach { colIdx ->
                val raw = row.getOrNull(colIdx).orEmpty()
                val ref = "${colLetter(colIdx)}$rNum"
                val num = raw.toDoubleOrNull()
                if (num != null && !raw.startsWith("0") || raw == "0") {
                    sb.append("<c r=\"$ref\"><v>$raw</v></c>")
                } else {
                    sb.append("<c r=\"$ref\" t=\"inlineStr\"><is><t>${escapeXml(raw)}</t></is></c>")
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun colLetter(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.insert(0, ('A' + rem))
            n = (n - 1) / 26
        }
        return sb.toString()
    }

    private fun putZipXml(zos: ZipOutputStream, path: String, content: String) {
        zos.putNextEntry(ZipEntry(path))
        zos.write(content.toByteArray(StandardCharsets.UTF_8))
        zos.closeEntry()
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
