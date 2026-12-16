package com.certificatemintra.app

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

object BatchParser {
    val columns = listOf("name", "course", "achievement", "date", "certificate_id", "signatory_name", "signatory_title")

    fun parse(input: InputStream, fileName: String): List<Map<String, String>> {
        val bytes = input.readBytes()
        val rows = if (fileName.lowercase().endsWith(".xlsx") || (bytes.size > 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()))
            parseXlsx(bytes) else parseCsv(String(bytes, Charsets.UTF_8))
        if (rows.isEmpty()) throw IllegalArgumentException("File is empty")
        val header = rows.first().map { it.trim().lowercase().replace(" ", "_") }
        if (!header.contains("name")) throw IllegalArgumentException("Missing required column: name. Headers found: ${header.joinToString()}")
        return rows.drop(1).filter { r -> r.any { it.isNotBlank() } }.map { r ->
            header.mapIndexed { i, h -> h to (r.getOrNull(i)?.trim() ?: "") }.toMap()
        }.filter { !it["name"].isNullOrBlank() }
    }

    fun parseCsv(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>(); var row = mutableListOf<String>(); var cell = StringBuilder(); var quoted = false; var i = 0
        val s = text.replace("\r\n", "\n").replace('\r', '\n')
        while (i < s.length) {
            val ch = s[i]
            when {
                quoted && ch == '"' && i + 1 < s.length && s[i + 1] == '"' -> { cell.append('"'); i++ }
                ch == '"' -> quoted = !quoted
                !quoted && ch == ',' -> { row.add(cell.toString()); cell = StringBuilder() }
                !quoted && ch == '\n' -> { row.add(cell.toString()); cell = StringBuilder(); rows.add(row); row = mutableListOf() }
                else -> cell.append(ch)
            }; i++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) { row.add(cell.toString()); rows.add(row) }
        return rows
    }

    private fun parseXlsx(bytes: ByteArray): List<List<String>> {
        var shared = listOf<String>(); var sheetXml: ByteArray? = null
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var e = zip.nextEntry
            while (e != null) {
                when {
                    e.name == "xl/sharedStrings.xml" -> shared = parseShared(zip.readBytes())
                    e.name.matches(Regex("xl/worksheets/sheet\\d+\\.xml")) && sheetXml == null -> sheetXml = zip.readBytes()
                    else -> zip.readBytes()
                }
                e = zip.nextEntry
            }
        }
        val xml = sheetXml ?: throw IllegalArgumentException("No worksheet found in Excel file")
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(ByteArrayInputStream(xml), "UTF-8")
        val rows = mutableListOf<List<String>>(); var row = mutableMapOf<Int, String>()
        var cellRef = ""; var cellType = ""; var inValue = false; var inInline = false; val sb = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> row = mutableMapOf()
                    "c" -> { cellRef = parser.getAttributeValue(null, "r") ?: ""; cellType = parser.getAttributeValue(null, "t") ?: "" }
                    "v" -> { inValue = true; sb.setLength(0) }
                    "t" -> { inInline = true; sb.setLength(0) }
                }
                XmlPullParser.TEXT -> if (inValue || inInline) sb.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v", "t" -> {
                        val raw = sb.toString()
                        val value = if (cellType == "s") shared.getOrNull(raw.toIntOrNull() ?: -1) ?: raw else raw
                        row[colIndex(cellRef)] = value; inValue = false; inInline = false
                    }
                    "row" -> if (row.isNotEmpty()) {
                        val max = row.keys.maxOrNull() ?: -1
                        rows.add((0..max).map { row[it] ?: "" })
                    }
                }
            }
            event = parser.next()
        }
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

    private fun colIndex(ref: String): Int {
        var idx = 0; for (ch in ref) { if (ch.isLetter()) idx = idx * 26 + (ch.uppercaseChar() - 'A' + 1) else break }
        return maxOf(0, idx - 1)
    }
}
