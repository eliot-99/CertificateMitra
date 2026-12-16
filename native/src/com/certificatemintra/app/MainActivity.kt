package com.certificatemintra.app

import android.app.Activity
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.InputType
import android.view.*
import android.widget.*
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class MainActivity : Activity() {
    private val navy = 0xFF0B1F3A.toInt(); private val gold = 0xFFC9A227.toInt()
    private val bg = 0xFFF4F1E8.toInt(); private val cardBg = Color.WHITE; private val ink = 0xFF17202A.toInt(); private val muted = 0xFF6B7280.toInt()
    private var templateIdx = 0; private var fontStyle = 0; private var accent: Int? = null
    private var logo: Bitmap? = null; private var sig1: Bitmap? = null; private var sig2: Bitmap? = null
    private var badgeChoice: String? = null
    private var batchRows: List<Map<String, String>> = emptyList()
    private val fields = mutableMapOf<String, EditText>()
    private lateinit var preview: ImageView; private lateinit var status: TextView; private lateinit var batchStatus: TextView
    private var pendingSave: (() -> ByteArray)? = null
    private val templateViews = mutableListOf<ImageView>()

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun tv(s: String, size: Float, color: Int = ink, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color); if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(16), dp(18), dp(16))
        background = android.graphics.drawable.GradientDrawable().apply { setColor(cardBg); cornerRadius = dp(16).toFloat(); setStroke(1, 0xFFE5E0D0.toInt()) }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(16), dp(8), dp(16), dp(8)) }
    }
    private fun field(parent: LinearLayout, key: String, label: String, value: String, multi: Boolean = false) {
        parent.addView(tv(label, 12f, muted, true).apply { setPadding(0, dp(10), 0, dp(4)) })
        val et = EditText(this).apply {
            setText(value); textSize = 15f; setTextColor(ink); setPadding(dp(12), dp(10), dp(12), dp(10))
            background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFFF9F7F0.toInt()); cornerRadius = dp(10).toFloat(); setStroke(1, 0xFFDDD6C2.toInt()) }
            if (multi) { minLines = 3; gravity = Gravity.TOP }
            inputType = InputType.TYPE_CLASS_TEXT or if (multi) InputType.TYPE_TEXT_FLAG_MULTI_LINE else 0
            addTextChangedListener(object : android.text.TextWatcher {
                override fun afterTextChanged(s: android.text.Editable?) { refreshPreview() }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        fields[key] = et; parent.addView(et)
    }
    private fun btn(s: String, primary: Boolean = false, click: () -> Unit) = Button(this).apply {
        text = s; textSize = 14f; isAllCaps = false; setTypeface(typeface, Typeface.BOLD)
        setTextColor(if (primary) Color.WHITE else navy)
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(if (primary) navy else 0xFFF3EAD2.toInt()); cornerRadius = dp(12).toFloat()
            if (!primary) setStroke(1, gold)
        }
        setPadding(dp(14), dp(10), dp(14), dp(10))
        layoutParams = LinearLayout.LayoutParams(-2, -2).apply { setMargins(0, dp(6), dp(8), dp(6)) }
        setOnClickListener { click() }
    }
    private fun rowOf(vararg views: View) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        views.forEach { addView(it) }
    }
    private fun chip(s: String, selected: Boolean, click: () -> Unit) = Button(this).apply {
        text = s; textSize = 13f; isAllCaps = false
        setTextColor(if (selected) Color.WHITE else navy)
        background = android.graphics.drawable.GradientDrawable().apply { setColor(if (selected) navy else Color.WHITE); cornerRadius = dp(20).toFloat(); setStroke(1, gold) }
        layoutParams = LinearLayout.LayoutParams(-2, dp(40)).apply { setMargins(0, dp(4), dp(8), dp(4)) }
        setOnClickListener { click() }
    }

    private fun data(): CertData {
        fun f(k: String) = fields[k]?.text?.toString()?.trim() ?: ""
        return CertData(f("org"), f("title"), f("recipient"), f("course"), f("achievement"), f("body"), f("date"), f("certId"), f("sign1Name"), f("sign1Title"), f("sign2Name"), f("sign2Title"))
    }
    private fun badgeBitmap(): Bitmap? {
        val name = badgeChoice ?: when (templateIdx) { 0, 5, 6 -> "gold"; 1 -> "navy"; 2 -> "emerald"; 3 -> "red"; 7 -> "purple"; else -> "gold" }
        return try { BitmapFactory.decodeStream(assets.open("badge-$name.png")) } catch (e: Exception) { null }
    }
    private fun render(d: CertData = data(), w: Int = 1754, h: Int = 1240) =
        CertRenderer.render(d, Templates.all[templateIdx], logo, sig1, sig2, fontStyle, accent, w, h, badgeBitmap())
    private fun refreshPreview() { if (::preview.isInitialized) preview.setImageBitmap(render(w = 1052, h = 744)) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = navy; window.navigationBarColor = navy
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg) }
        // header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(navy); setPadding(dp(20), dp(22), dp(20), dp(18))
        }
        header.addView(tv("CertificateMitra  ·  v1.0", 24f, Color.WHITE, true))
        header.addView(tv("Professional certificates — single or batch, in minutes.", 14f, 0xFFD8C98A.toInt()))
        root.addView(header)
        val scroll = ScrollView(this); val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(8), 0, dp(28)) }
        scroll.addView(col); root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        // templates
        val tc = card(); tc.addView(tv("1 · Choose a template", 17f, navy, true))
        tc.addView(tv("8 original professional templates. Tap to apply — then edit every word, colour and font below.", 13f, muted))
        val tScroll = HorizontalScrollView(this); val tRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(10), 0, dp(4)) }
        val sample = CertData()
        Templates.all.forEachIndexed { i, t ->
            val holder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(dp(168), -2).apply { setMargins(0, 0, dp(10), 0) } }
            val iv = ImageView(this).apply {
                setImageBitmap(CertRenderer.render(sample, t, null, null, null, 0, null, 526, 372))
                layoutParams = LinearLayout.LayoutParams(dp(168), dp(119)); scaleType = ImageView.ScaleType.FIT_XY
                background = android.graphics.drawable.GradientDrawable().apply { setStroke(if (i == templateIdx) dp(3) else 1, if (i == templateIdx) gold else 0xFFDDD6C2.toInt()); cornerRadius = dp(8).toFloat() }
            }
            holder.addView(iv); holder.addView(tv(t.name, 12f, navy, i == templateIdx))
            templateViews.add(iv)
            holder.setOnClickListener { templateIdx = i; accent = null
                templateViews.forEachIndexed { j, v -> v.background = android.graphics.drawable.GradientDrawable().apply { setStroke(if (j == i) dp(3) else 1, if (j == i) gold else 0xFFDDD6C2.toInt()); cornerRadius = dp(8).toFloat() } }
                refreshPreview() }
            tRow.addView(holder)
        }
        tScroll.addView(tRow); tc.addView(tScroll)
        // font + accent
        tc.addView(tv("Font style", 12f, muted, true).apply { setPadding(0, dp(10), 0, 0) })
        val fRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Serif", "Sans", "Mono", "Script name").forEachIndexed { i, s -> fRow.addView(chip(s, i == fontStyle) { fontStyle = i; refreshPreview() }) }
        tc.addView(HorizontalScrollView(this).apply { addView(fRow) })
        tc.addView(tv("Accent colour", 12f, muted, true).apply { setPadding(0, dp(8), 0, 0) })
        val aRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Template" to null, "Gold" to 0xFFC9A227.toInt(), "Blue" to 0xFF2563EB.toInt(), "Green" to 0xFF059669.toInt(), "Red" to 0xFFDC2626.toInt(), "Violet" to 0xFF7C3AED.toInt(), "Black" to 0xFF111827.toInt())
            .forEach { (s, c) -> aRow.addView(chip(s, accent == c) { accent = c; refreshPreview() }) }
        tc.addView(HorizontalScrollView(this).apply { addView(aRow) })
        tc.addView(tv("Badge / seal colour", 12f, muted, true).apply { setPadding(0, dp(8), 0, 0) })
        val bRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Auto" to null, "Gold" to "gold", "Purple" to "purple", "Navy" to "navy", "Red" to "red", "Emerald" to "emerald")
            .forEach { (label, v) -> bRow.addView(chip(label, badgeChoice == v) { badgeChoice = v; refreshPreview() }) }
        tc.addView(HorizontalScrollView(this).apply { addView(bRow) })
        col.addView(tc)

        // details
        val dc = card(); dc.addView(tv("2 · Certificate details", 17f, navy, true))
        val d0 = CertData()
        field(dc, "org", "Organization name", d0.org); field(dc, "title", "Certificate title", d0.title)
        field(dc, "recipient", "Recipient name", d0.recipient); field(dc, "course", "Course / program", d0.course)
        field(dc, "achievement", "Achievement line", d0.achievement); field(dc, "body", "Body text", d0.body, true)
        field(dc, "date", "Date of issue", d0.date); field(dc, "certId", "Certificate ID", d0.certId)
        field(dc, "sign1Name", "Signatory 1 name", d0.sign1Name); field(dc, "sign1Title", "Signatory 1 title", d0.sign1Title)
        field(dc, "sign2Name", "Signatory 2 name (optional)", ""); field(dc, "sign2Title", "Signatory 2 title (optional)", "")
        col.addView(dc)

        // uploads
        val uc = card(); uc.addView(tv("3 · Logo & signatures", 17f, navy, true))
        uc.addView(tv("Organization logo: any image. Signatures: PNG only (transparent PNG looks best).", 13f, muted))
        status = tv("", 13f, 0xFF047857.toInt(), true)
        uc.addView(rowOf(btn("Upload logo") { pick(101, "image/*") }, btn("Signature 1 PNG") { pick(102, "image/png") }))
        uc.addView(rowOf(btn("Signature 2 PNG") { pick(103, "image/png") }, btn("Remove images") { logo = null; sig1 = null; sig2 = null; status.text = "Images removed"; refreshPreview() }))
        uc.addView(status); col.addView(uc)

        // preview + download
        val pc = card(); pc.addView(tv("4 · Preview & download", 17f, navy, true))
        preview = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(248)); scaleType = ImageView.ScaleType.FIT_CENTER
            background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFFEEE9DA.toInt()); cornerRadius = dp(10).toFloat() }
        }
        pc.addView(preview)
        pc.addView(rowOf(
            btn("Download PNG", true) { saveFile("${safe(data().recipient)}-certificate.png", "image/png") { pngBytes(render()) } },
            btn("Download PDF", true) { saveFile("${safe(data().recipient)}-certificate.pdf", "application/pdf") { pdfBytes(listOf(render())) } }
        ))
        col.addView(pc)

        // batch
        val bc = card(); bc.addView(tv("5 · Batch from Excel / CSV", 17f, navy, true))
        bc.addView(tv("Upload .xlsx or .csv. One row = one certificate. Columns (header row):\nname, course, achievement, date, certificate_id, signatory_name, signatory_title\n\n• name is required. Empty cells use the fields above.\n• Keep headers exactly as shown. Do not merge cells.\n• Download the demo file, fill it, then upload.", 13f, muted))
        batchStatus = tv("No batch file loaded yet.", 13f, navy, true).apply { setPadding(0, dp(8), 0, dp(4)) }
        bc.addView(rowOf(
            btn("Demo Excel") { saveAsset("CertificateMitra-demo-batch.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet") },
            btn("Demo CSV") { saveAsset("CertificateMitra-demo-batch.csv", "text/csv") }
        ))
        bc.addView(btn("Upload Excel / CSV", true) { pick(104, "*/*") })
        bc.addView(batchStatus)
        bc.addView(rowOf(
            btn("Batch ZIP (PNGs)", true) { batchZip() },
            btn("Batch PDF", true) { batchPdf() }
        ))
        col.addView(bc)
        col.addView(tv("CertificateMitra v1.0 · Templates are original designs · Your data stays on this device", 12f, muted).apply { gravity = Gravity.CENTER; setPadding(dp(16), dp(8), dp(16), 0) })
        setContentView(root)
        refreshPreview()
    }

    private fun safe(s: String) = s.ifBlank { "certificate" }.replace(Regex("[^A-Za-z0-9_-]+"), "-").trim('-')
    private fun pick(code: Int, type: String) {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); this.type = type
            if (code == 104) putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "text/csv", "text/comma-separated-values", "*/*"))
        }, code)
    }
    private fun fileName(uri: Uri): String {
        contentResolver.query(uri, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (i >= 0 && c.moveToFirst()) return c.getString(i) ?: "file"
        }; return "file"
    }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            when (requestCode) {
                101, 102, 103 -> {
                    val bytes = contentResolver.openInputStream(uri)!!.readBytes()
                    if (requestCode != 101) {
                        val isPng = bytes.size > 8 && bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte() && bytes[2] == 'N'.code.toByte() && bytes[3] == 'G'.code.toByte()
                        if (!isPng) { toast("Signature must be a PNG file only"); return }
                    }
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: run { toast("Could not read image"); return }
                    when (requestCode) { 101 -> logo = bmp; 102 -> sig1 = bmp; else -> sig2 = bmp }
                    status.text = "Loaded: ${fileName(uri)}"; refreshPreview()
                }
                104 -> {
                    val name = fileName(uri)
                    batchRows = contentResolver.openInputStream(uri)!!.use { BatchParser.parse(it, name) }
                    batchStatus.text = "Loaded $name — ${batchRows.size} certificates ready.\nFirst: ${batchRows.firstOrNull()?.get("name") ?: "-"}"
                    toast("${batchRows.size} rows loaded")
                }
                201 -> {
                    val producer = pendingSave ?: return; pendingSave = null
                    Thread {
                        try { contentResolver.openOutputStream(uri)!!.use { it.write(producer()) }
                            runOnUiThread { toast("Saved successfully") }
                        } catch (e: Exception) { runOnUiThread { toast("Save failed: ${e.message}") } }
                    }.start()
                }
            }
        } catch (e: Exception) { toast("Error: ${e.message}") }
    }
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    private fun saveFile(name: String, mime: String, producer: () -> ByteArray) {
        pendingSave = producer
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = mime; putExtra(Intent.EXTRA_TITLE, name)
        }, 201)
    }
    private fun saveAsset(name: String, mime: String) = saveFile(name, mime) { assets.open(name).readBytes() }
    private fun pngBytes(bmp: Bitmap): ByteArray { val o = ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.PNG, 100, o); return o.toByteArray() }
    private fun pdfBytes(bitmaps: List<Bitmap>): ByteArray {
        val doc = PdfDocument()
        bitmaps.forEachIndexed { i, bmp ->
            val page = doc.startPage(PdfDocument.PageInfo.Builder(842, 595, i + 1).create())
            page.canvas.drawBitmap(bmp, null, RectF(0f, 0f, 842f, 595f), Paint(Paint.FILTER_BITMAP_FLAG))
            doc.finishPage(page)
        }
        val o = ByteArrayOutputStream(); doc.writeTo(o); doc.close(); return o.toByteArray()
    }
    private fun batchData(row: Map<String, String>): CertData {
        val d = data()
        row["name"]?.takeIf { it.isNotBlank() }?.let { d.recipient = it }
        row["course"]?.takeIf { it.isNotBlank() }?.let { d.course = it }
        row["achievement"]?.takeIf { it.isNotBlank() }?.let { d.achievement = it }
        row["date"]?.takeIf { it.isNotBlank() }?.let { d.date = it }
        row["certificate_id"]?.takeIf { it.isNotBlank() }?.let { d.certId = it }
        row["signatory_name"]?.takeIf { it.isNotBlank() }?.let { d.sign1Name = it }
        row["signatory_title"]?.takeIf { it.isNotBlank() }?.let { d.sign1Title = it }
        return d
    }
    private fun batchZip() {
        if (batchRows.isEmpty()) { toast("Upload an Excel/CSV file first"); return }
        saveFile("CertificateMitra-batch.zip", "application/zip") {
            val o = ByteArrayOutputStream(); val zip = ZipOutputStream(o)
            val used = mutableSetOf<String>()
            batchRows.forEachIndexed { i, row ->
                val d = batchData(row); var name = "${safe(d.certId)}-${safe(d.recipient)}.png"
                if (!used.add(name)) name = "${i + 1}-$name"
                zip.putNextEntry(ZipEntry(name)); zip.write(pngBytes(render(d))); zip.closeEntry()
            }
            zip.close(); o.toByteArray()
        }
    }
    private fun batchPdf() {
        if (batchRows.isEmpty()) { toast("Upload an Excel/CSV file first"); return }
        saveFile("CertificateMitra-batch.pdf", "application/pdf") { pdfBytes(batchRows.map { render(batchData(it)) }) }
    }
}
