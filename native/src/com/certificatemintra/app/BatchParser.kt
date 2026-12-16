package com.certificatemintra.app

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

object BatchParser {
    val columns = listOf("name", "course", "achievement", "date", "certificate_id",
        "signatory_name", "signatory_title", "email", "template", "logo", "expiry_date",
        "position", "badge")
    const val MAX_FILE_BYTES = 25 * 1024 * 1024
    /** Non-fatal problems from the last parse (formula cells, etc.). */
    @Volatile var lastWarnings: List<String> = emptyList()
        private set

    fun parse(input: InputStream, fileName: String): List<Map<String, String>> {
        val bytes = readCapped(input, MAX_FILE_BYTES)
        if (bytes.isEmpty()) throw IllegalArgumentException("File is empty")
        lastWarnings = emptyList()
        val rows = if (fileName.lowercase().endsWith(".xlsx") ||
            (bytes.size > 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()))
            parseXlsx(bytes) else parseCsv(decodeCsv(bytes))
        if (rows.isEmpty()) throw IllegalArgumentException("File is empty")
        // Excel exports may carry a BOM, title rows above the header, or
        // friendly header spellings. Find the real header row first.
        val headerIndex = rows.take(25).indexOfFirst { row ->
            row.any { normalizeHeader(it) == "name" }
        }
        if (headerIndex < 0) throw IllegalArgumentException(
            "Missing required column: name. Headers found: " +
            rows.firstOrNull().orEmpty().joinToString())
        val header = rows[headerIndex].map { normalizeHeader(it) }
        val out = rows.drop(headerIndex + 1)
            .filter { r -> r.any { it.isNotBlank() } }
            .map { r ->
                val m = linkedMapOf<String, String>()
                header.forEachIndexed { i, h ->
                    if (h.isNotBlank() && !m.containsKey(h))
                        m[h] = r.getOrNull(i)?.trim().orEmpty()
                }
                m
            }
            .filter { !it["name"].isNullOrBlank() }
        if (out.isEmpty()) throw IllegalArgumentException(
            if (lastWarnings.isNotEmpty())
                "No usable data rows. " + lastWarnings.joinToString(" ")
            else "No data rows found below the header")
        return out
    }

    private fun normalizeHeader(raw: String): String {
        val h = raw.replace("\uFEFF", "").trim().lowercase()
            .replace(Regex("[\\s-]+"), "_").replace(Regex("_+"), "_").trim('_')
        return when (h) {
            "full_name", "recipient", "recipient_name", "student", "student_name",
            "participant", "participant_name", "candidate", "candidate_name" -> "name"
            "certificateid", "certificate_no", "certificate_number", "cert_id", "id" -> "certificate_id"
            "signatory", "signer", "signer_name" -> "signatory_name"
            "signatory_designation", "signer_title" -> "signatory_title"
            "program", "programme", "course_name" -> "course"
            "issue_date", "date_of_issue" -> "date"
            "e_mail", "mail", "recipient_email" -> "email"
            "template_name", "design" -> "template"
            "logo_no", "logo_number", "logo_name" -> "logo"
            "expiry", "valid_until", "validity", "valid_till" -> "expiry_date"
            "place", "rank", "standing" -> "position"
            "badge_style", "medal", "medal_style" -> "badge"
            else -> h
        }
    }

    private fun decodeCsv(bytes: ByteArray): String = when {
        bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ->
            String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() ->
            String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte() ->
            String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        else -> try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                .decode(java.nio.ByteBuffer.wrap(bytes)).toString()
        } catch (e: Exception) {
            throw IllegalArgumentException(
                "File is not valid UTF-8 text. In Excel use Save As > CSV UTF-8, or upload the .xlsx file.")
        }
    }

    fun readCapped(input: InputStream, maxBytes: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(64 * 1024); var total = 0
        while (true) {
            val n = input.read(buf); if (n < 0) break
            total += n
            if (total > maxBytes) throw IllegalArgumentException(
                "File is too large (max ${maxBytes / 1024 / 1024} MB). Split it into smaller files.")
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    fun parseCsv(text: String): List<List<String>> {
        val clean = text.replace("\uFEFF", "")
        // Excel in many locales exports semicolon CSV; tabs also occur.
        // Pick the delimiter whose parse actually finds a "name" header
        // (a comma title row above a semicolon header must not fool us).
        val delimiter = listOf(',', ';', '\t').firstOrNull { d ->
            parseCsvWith(clean, d).take(25).any { row -> row.any { normalizeHeader(it) == "name" } }
        } ?: ','
        return parseCsvWith(clean, delimiter)
    }

    private fun parseCsvWith(clean: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>(); var row = mutableListOf<String>(); var cell = StringBuilder(); var quoted = false; var i = 0
        val s = clean.replace("\r\n", "\n").replace('\r', '\n')
        while (i < s.length) {
            val ch = s[i]
            when {
                quoted && ch == '"' && i + 1 < s.length && s[i + 1] == '"' -> { cell.append('"'); i++ }
                ch == '"' -> quoted = !quoted
                !quoted && ch == delimiter -> { row.add(cell.toString()); cell = StringBuilder() }
                !quoted && ch == '\n' -> { row.add(cell.toString()); cell = StringBuilder(); rows.add(row); row = mutableListOf() }
                else -> cell.append(ch)
            }; i++
        }
        if (quoted) throw IllegalArgumentException(
            "CSV has an unclosed quote (\") — check the file for a missing closing quote. " +
            "No certificates were generated from a broken file.")
        if (cell.isNotEmpty() || row.isNotEmpty()) { row.add(cell.toString()); rows.add(row) }
        return rows
    }

    private fun parseXlsx(bytes: ByteArray): List<List<String>> {
        var shared = listOf<String>(); var stylesXml: ByteArray? = null
        var workbookXml: ByteArray? = null; var relsXml: ByteArray? = null
        val sheets = linkedMapOf<String, ByteArray>()
        var totalUnzipped = 0L
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var e = zip.nextEntry
            while (e != null) {
                // Zip-bomb guard: cap every entry and the unzipped total.
                val entryBytes = readCapped(zip, 32 * 1024 * 1024)
                totalUnzipped += entryBytes.size
                if (totalUnzipped > 64L * 1024 * 1024)
                    throw IllegalArgumentException("Excel file expands too large — refusing to open it.")
                when {
                    e.name == "xl/sharedStrings.xml" -> shared = parseShared(entryBytes)
                    e.name == "xl/styles.xml" -> stylesXml = entryBytes
                    e.name == "xl/workbook.xml" -> workbookXml = entryBytes
                    e.name == "xl/_rels/workbook.xml.rels" -> relsXml = entryBytes
                    e.name.matches(Regex("xl/worksheets/sheet\\d+\\.xml")) ->
                        sheets[e.name] = entryBytes
                }
                e = zip.nextEntry
            }
        }
        val date1904 = workbookXml?.let {
            String(it, Charsets.UTF_8).contains("date1904=\"1\"") ||
            String(it, Charsets.UTF_8).contains("date1904=\"true\"")
        } ?: false
        // Honour workbook sheet order, not zip-entry order (demo file has
        // an instructions sheet after the data sheet).
        val sheetXml = firstSheetXml(workbookXml, relsXml, sheets)
            ?: sheets.values.firstOrNull()
        // A real Excel date cell stores a serial number (e.g. 46372), not text.
        // Without the style table that serial would print on the certificate.
        val dateStyles = stylesXml?.let { parseDateStyleIndexes(it) } ?: emptySet()
        val xml = sheetXml ?: throw IllegalArgumentException("No worksheet found in Excel file")
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(ByteArrayInputStream(xml), "UTF-8")
        val rows = mutableListOf<List<String>>(); var row = mutableMapOf<Int, String>()
        var cellRef = ""; var cellType = ""; var cellStyle = -1; var inValue = false; var inInline = false; var inFormula = false; var formulaNoCache = 0; val sb = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> row = mutableMapOf()
                    "c" -> { cellRef = parser.getAttributeValue(null, "r") ?: ""; cellType = parser.getAttributeValue(null, "t") ?: ""
                        cellStyle = parser.getAttributeValue(null, "s")?.toIntOrNull() ?: -1; sb.setLength(0); inFormula = false }
                    "v" -> inValue = true
                    "t" -> inInline = true
                    "f" -> inFormula = true
                }
                XmlPullParser.TEXT -> if (inValue || inInline) sb.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "f" -> Unit
                    "v", "t" -> {
                        val raw = sb.toString()
                        val value = when {
                            cellType == "s" -> shared.getOrNull(raw.toIntOrNull() ?: -1) ?: raw
                            cellStyle in dateStyles -> raw.toDoubleOrNull()?.let { excelSerialToDate(it, date1904) } ?: raw
                            cellType == "e" -> ""
                            cellType == "b" -> if (raw == "1") "TRUE" else "FALSE"
                            cellType == "inlineStr" || cellType == "str" -> raw
                            else -> cleanNumber(raw)
                        }
                        row[colIndex(cellRef)] = value; inValue = false; inInline = false
                    }
                    "c" -> if (inFormula && !row.containsKey(colIndex(cellRef))) {
                        formulaNoCache++; row[colIndex(cellRef)] = ""
                    }
                    "row" -> if (row.isNotEmpty()) {
                        val max = row.keys.maxOrNull() ?: -1
                        rows.add((0..max).map { row[it] ?: "" })
                    }
                }
            }
            event = parser.next()
        }
        if (formulaNoCache > 0) lastWarnings = lastWarnings + listOf(
            "$formulaNoCache formula cell(s) had no saved value and were left blank. " +
            "Open the file in Excel, press Save, then upload again so formula results are stored.")
        return rows
    }

    private fun parseShared(bytes: ByteArray): List<String> {
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        val out = mutableListOf<String>(); val sb = StringBuilder(); var inT = false; var inSi = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) { "si" -> { inSi = true; sb.setLength(0) }; "t" -> inT = true }
                XmlPullParser.TEXT -> if (inSi && inT) sb.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) { "t" -> inT = false; "si" -> { out.add(sb.toString()); inSi = false } }
            }
            event = parser.next()
        }
        return out
    }

    /** Indexes into cellXfs whose number format is a date/time format. */
    private fun parseDateStyleIndexes(bytes: ByteArray): Set<Int> {
        val builtinDate = (14..22) + (27..36) + (45..47) + listOf(50, 57)
        val custom = mutableMapOf<Int, String>()
        val xfNumFmts = mutableListOf<Int>()
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        var inCellXfs = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "numFmt" -> {
                        val id = parser.getAttributeValue(null, "numFmtId")?.toIntOrNull()
                        val code = parser.getAttributeValue(null, "formatCode") ?: ""
                        if (id != null) custom[id] = code
                    }
                    "cellXfs" -> inCellXfs = true
                    "xf" -> if (inCellXfs) xfNumFmts.add(parser.getAttributeValue(null, "numFmtId")?.toIntOrNull() ?: 0)
                }
                XmlPullParser.END_TAG -> if (parser.name == "cellXfs") inCellXfs = false
            }
            event = parser.next()
        }
        return xfNumFmts.mapIndexedNotNull { i, fmtId ->
            val isDate = fmtId in builtinDate || custom[fmtId]?.let { isDateFormatCode(it) } == true
            if (isDate) i else null
        }.toSet()
    }

    private fun isDateFormatCode(code: String): Boolean {
        // Ignore quoted literals and [$-409]-style locale/colour sections.
        val bare = code.replace(Regex("\"[^\"]*\""), "").replace(Regex("\\[[^]]*]"), "").lowercase()
        return bare.contains('y') || bare.contains('d') ||
            (bare.contains('m') && (bare.contains('/') || bare.contains('-') || bare.contains(':')))
    }

    /** Excel serial day -> "16 December 2026" (the demo format's style). */
    @JvmOverloads fun excelSerialToDate(serial: Double, date1904: Boolean = false): String {
        if (serial < 1.0 || serial.isNaN()) return ""
        if (serial > 2958465.0) throw IllegalArgumentException(
            "Excel date value is out of range — check the date column.")
        // 1899-12-30 epoch absorbs Excel's fictitious 1900-02-29 for modern dates.
        val epoch = if (date1904) java.time.LocalDate.of(1904, 1, 1)
                    else java.time.LocalDate.of(1899, 12, 30)
        val date = epoch.plusDays(serial.toLong())
        return date.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale.ENGLISH))
    }

    private fun cleanNumber(raw: String): String {
        val n = raw.toDoubleOrNull() ?: return raw
        return if (n == n.toLong().toDouble() && kotlin.math.abs(n) < 1e15)
            n.toLong().toString() else raw
    }

    private fun firstSheetXml(workbook: ByteArray?, rels: ByteArray?,
                              sheets: Map<String, ByteArray>): ByteArray? {
        if (workbook == null || rels == null) return null
        val wb = String(workbook, Charsets.UTF_8)
        val rid = Regex("<sheet[^>]*r:id=\"([^\"]+)\"").find(wb)?.groupValues?.get(1)
            ?: return null
        val relText = String(rels, Charsets.UTF_8)
        val target = Regex("<Relationship[^>]*Id=\"" + Regex.escape(rid) +
            "\"[^>]*Target=\"([^\"]+)\"").find(relText)?.groupValues?.get(1)
            ?: Regex("<Relationship[^>]*Target=\"([^\"]+)\"[^>]*Id=\"" +
                Regex.escape(rid) + "\"").find(relText)?.groupValues?.get(1)
            ?: return null
        val path = when {
            target.startsWith("/") -> target.trimStart('/')
            target.startsWith("xl/") -> target
            else -> "xl/" + target.removePrefix("./")
        }
        return sheets[path]
    }

    private fun colIndex(ref: String): Int {
        var idx = 0; for (ch in ref) { if (ch.isLetter()) idx = idx * 26 + (ch.uppercaseChar() - 'A' + 1) else break }
        return maxOf(0, idx - 1)
    }
}
