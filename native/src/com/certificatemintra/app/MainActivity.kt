package com.certificatemintra.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.text.InputType
import android.view.*
import android.widget.*
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * CertificateMitra v6.0 — premium programmatic UI (no Compose).
 * Four screens behind a bottom navigation bar: Home / Templates / Editor / Batch.
 * All v1 behaviour is preserved: fields, PNG-only signatures, logo, single
 * PNG/PDF download, Excel/CSV batch (demo + upload + ZIP/PDF), badge, font, accent.
 * Template count is never assumed; a future Template.category is read
 * reflectively so this file compiles against both the old and new model.
 */
class MainActivity : Activity() {

    // ---- design tokens ----
    private var navy = 0xFF0B1F3A.toInt()
    private var navy2 = 0xFF16305A.toInt()
    private var gold = 0xFFC9A227.toInt()
    private var goldDeep = 0xFF7A5C00.toInt() // 5.4:1 on goldTint
    private var goldTint = 0xFFF6EED6.toInt()
    private var bg = 0xFFF6F3EC.toInt()
    private var cardBg = Color.WHITE
    private var ink = 0xFF17202A.toInt()
    private var muted = 0xFF475467.toInt() // 7.7:1 on white
    private var faint = 0xFF667085.toInt() // 5.0:1 on white (was 2.6:1)
    private var border = 0xFFD9D0B8.toInt()
    private var fieldBg = 0xFFFBFAF5.toInt()
    private val green = 0xFF047857.toInt()
    private val red = 0xFFB42318.toInt()

    // ---- state (v1 semantics preserved) ----
    private var templateIdx = 0
    private var fontStyle = 0
    private var accent: Int? = null
    private data class LogoItem(val bitmap: Bitmap, val name: String,
        var x: Float, var y: Float, var size: Float, var plate: Boolean = false)
    private val logos = mutableListOf<LogoItem>()
    private var sig1: Bitmap? = null
    private var sig2: Bitmap? = null
    private var sig1Name = ""; private var sig2Name = ""
    private var badgeChoice: String? = null
    private var placeBadgeStyle = "rosette" // rosette|medal|shield|laurel
    private var bgImage: Bitmap? = null
    private var bgName = ""
    private var bgOpacity = 0.28f
    private var bgFocalX = 0.5f; private var bgFocalY = 0.5f; private var bgZoom = 1f
    private var batchRows: List<Map<String, String>> = emptyList()
    private var batchFileName = ""
    private val fields = mutableMapOf<String, EditText>()
    private var pendingSave: ((OutputStream, (Int, Int) -> Unit, () -> Boolean) -> Unit)? = null
    private var pendingHistory: List<BatchItem> = emptyList()
    // ---- v4 state ----
    private var qrEnabled = true
    private var watermarkText = ""
    private var watermarkImage: Bitmap? = null
    private var watermarkName = ""
    private var watermarkOpacity = 0.14f
    private var customFont: Typeface? = null
    private var customFontName = ""
    private val adjusts = mutableMapOf<String, FieldAdjust>()
    private var adjustField = "recipient"
    private var dragTextMode = false
    private var printReady = false
    private var autoId = true
    private var batchWarnings: List<String> = emptyList()
    private val undoStack = mutableListOf<String>()
    private val redoStack = mutableListOf<String>()
    private var applyingState = false
    private var lastCapturedState = ""
    private val exportCancelled = AtomicBoolean(false)
    private var progressDialog: AlertDialog? = null
    private var progressLabel: TextView? = null
    private var progressBar: ProgressBar? = null
    private val renderExecutor = Executors.newSingleThreadExecutor()
    private val previewGeneration = AtomicInteger(0)
    private lateinit var moreCol: LinearLayout
    private lateinit var v4Col: LinearLayout
    private var screen = 0
    private var searchQuery = ""
    private var categoryFilter = "All"

    // ---- view refs ----
    private val screens = mutableListOf<View>()
    private val navItems = mutableListOf<LinearLayout>()
    private val navIcons = mutableListOf<IconView>()
    private val navLabels = mutableListOf<TextView>()
    private val navDots = mutableListOf<View>()
    private lateinit var preview: ImageView
    private lateinit var editorTemplateChip: TextView
    private lateinit var featuredRow: LinearLayout
    private lateinit var continueSub: TextView
    private lateinit var templateGrid: LinearLayout
    private lateinit var categoryRow: LinearLayout
    private lateinit var templateCountLabel: TextView
    private lateinit var fontRow: LinearLayout
    private lateinit var accentRow: LinearLayout
    private lateinit var badgeRow: LinearLayout
    private lateinit var positionRow: LinearLayout
    private lateinit var placeBadgeRow: LinearLayout
    private lateinit var uploadCol: LinearLayout
    private lateinit var bgCol: LinearLayout
    private lateinit var uploadStatus: TextView
    private lateinit var batchListCol: LinearLayout
    private lateinit var batchSummary: LinearLayout
    private lateinit var batchDesignLabel: TextView
    private lateinit var batchDesignThumb: ImageView
    private lateinit var batchActions: LinearLayout

    private val thumbCache = arrayOfNulls<Bitmap>(Templates.all.size)
    private val badgeCache = mutableMapOf<String, Bitmap?>()
    private val assetCache = mutableMapOf<String, Bitmap?>()
    private val handler = Handler(Looper.getMainLooper())
    private var previewJob: Runnable? = null

    // ================= small builders =================
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun screenWidthDp() = (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radiusDp: Int, strokeColor: Int = 0, strokeDp: Int = 1) =
        GradientDrawable().apply {
            setColor(color); cornerRadius = dp(radiusDp).toFloat()
            if (strokeColor != 0) setStroke(dp(strokeDp), strokeColor)
        }

    private fun oval(color: Int, strokeColor: Int = 0, strokeDp: Int = 1) =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL; setColor(color)
            if (strokeColor != 0) setStroke(dp(strokeDp), strokeColor)
        }

    private fun lp(w: Int, h: Int, weight: Float = 0f, l: Int = 0, t: Int = 0, r: Int = 0, b: Int = 0) =
        LinearLayout.LayoutParams(w, h, weight).apply { setMargins(dp(l), dp(t), dp(r), dp(b)) }

    private fun tv(s: String, size: Float, color: Int = ink, bold: Boolean = false,
                   spacing: Float = 0f, lineMul: Float = 1f) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
        if (spacing != 0f) letterSpacing = spacing
        if (lineMul != 1f) setLineSpacing(0f, lineMul)
        includeFontPadding = false
    }

    private fun eyebrow(s: String, color: Int = goldDeep) =
        tv(s.uppercase(), 11f, color, true, spacing = 0.14f)

    private fun card(padH: Int = 18, padV: Int = 18, radius: Int = 20) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(padH), dp(padV), dp(padH), dp(padV))
        background = rounded(cardBg, radius, border)
        elevation = dp(1).toFloat()
        layoutParams = lp(-1, -2, l = 16, t = 8, r = 16, b = 8)
    }

    private fun hRow(gravity: Int = Gravity.CENTER_VERTICAL) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; this.gravity = gravity
    }

    private fun vCol() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun clipRounded(v: View, radiusDp: Int): View {
        v.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, dp(radiusDp).toFloat())
            }
        }
        v.clipToOutline = true
        return v
    }

    private fun spacer(h: Int) = View(this).apply { layoutParams = lp(-1, dp(h)) }

    private fun divider() = View(this).apply {
        setBackgroundColor(border); layoutParams = lp(-1, 1, t = 14, b = 14)
    }

    private fun pill(s: String, bgColor: Int, fg: Int) = tv(s, 11f, fg, true).apply {
        background = rounded(bgColor, 20)
        setPadding(dp(9), dp(4), dp(9), dp(4))
    }

    // ---- v3.0 button system: one component, WCAG AA contrast pairs ----
    // Primary navy/white 16.5:1 · Gold/navy 6.8:1 · Secondary navy/white 16.5:1
    // Tonal #5C4700/goldTint 7.7:1 · Danger red/white 6.6:1 · Disabled #475467/#EAECF0 7.0:1
    private enum class BtnStyle { PRIMARY, GOLD, SECONDARY, TONAL, DANGER, ON_DARK }

    private fun appBtn(s: String, icon: String? = null, style: BtnStyle = BtnStyle.PRIMARY,
                       enabled: Boolean = true, small: Boolean = false,
                       click: () -> Unit): LinearLayout {
        val (bgColors, fg, stroke) = when {
            !enabled -> Triple(intArrayOf(0xFFEAECF0.toInt(), 0xFFEAECF0.toInt()), 0xFF475467.toInt(), 0xFFD0D5DD.toInt())
            style == BtnStyle.PRIMARY -> Triple(intArrayOf(navy2, navy), Color.WHITE, navy)
            style == BtnStyle.GOLD -> Triple(intArrayOf(0xFFE3C766.toInt(), gold), 0xFF0B1F3A.toInt(), 0xFF8A6D10.toInt())
            style == BtnStyle.SECONDARY -> Triple(intArrayOf(Color.WHITE, Color.WHITE), navy, 0xFF98A2B3.toInt())
            style == BtnStyle.TONAL -> Triple(intArrayOf(goldTint, goldTint), 0xFF5C4700.toInt(), gold)
            style == BtnStyle.DANGER -> Triple(intArrayOf(Color.WHITE, 0xFFFDECEA.toInt()), red, red)
            else -> Triple(intArrayOf(0xFF1D3A63.toInt(), 0xFF16305A.toInt()), Color.WHITE, 0xFF8AA0BE.toInt())
        }
        val shape = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, bgColors).apply {
            cornerRadius = dp(14).toFloat(); setStroke(dp(1), stroke)
        }
        val row = hRow(Gravity.CENTER).apply {
            background = shape
            if (enabled) foreground = RippleDrawable(
                ColorStateList.valueOf(if (style == BtnStyle.GOLD || style == BtnStyle.TONAL)
                    0x330B1F3A else 0x33FFFFFF),
                null, GradientDrawable().apply {
                    setColor(Color.WHITE); cornerRadius = dp(14).toFloat()
                })
            minimumHeight = dp(if (small) 48 else 54)
            setPadding(dp(if (small) 12 else 18), dp(8), dp(if (small) 12 else 18), dp(8))
            elevation = dp(if (enabled && (style == BtnStyle.PRIMARY || style == BtnStyle.GOLD)) 3 else 1).toFloat()
            isClickable = enabled; isFocusable = enabled; isEnabled = enabled
            contentDescription = s
            if (enabled) setOnClickListener { click() }
        }
        if (icon != null) row.addView(IconView(this, icon, fg, dp(20)).apply {
            layoutParams = lp(dp(20), dp(20), r = 9)
        })
        row.addView(tv(s, 15f, fg, true, spacing = 0.01f).apply { gravity = Gravity.CENTER; maxLines = 1 })
        return row
    }

    private fun primaryBtn(s: String, icon: String? = null, goldBtn: Boolean = false,
                           enabled: Boolean = true, click: () -> Unit) =
        appBtn(s, icon, if (goldBtn) BtnStyle.GOLD else BtnStyle.PRIMARY, enabled, click = click)

    private fun ghostBtn(s: String, icon: String? = null, click: () -> Unit) =
        appBtn(s, icon, BtnStyle.SECONDARY, click = click)

    private fun iconCircle(icon: String, tintBg: Int, tintFg: Int, sizeDp: Int = 44, iconDp: Int = 22): FrameLayout {
        val f = FrameLayout(this).apply {
            background = oval(tintBg)
            layoutParams = lp(dp(sizeDp), dp(sizeDp))
        }
        f.addView(IconView(this, icon, tintFg, dp(iconDp)).apply {
            layoutParams = FrameLayout.LayoutParams(dp(iconDp), dp(iconDp), Gravity.CENTER)
        })
        return f
    }

    private fun sectionHead(parent: LinearLayout, eyebrowText: String, title: String, sub: String? = null) {
        parent.addView(eyebrow(eyebrowText))
        parent.addView(tv(title, 19f, navy, true).apply { setPadding(0, dp(4), 0, 0) })
        if (sub != null) parent.addView(tv(sub, 13.5f, muted, lineMul = 1.35f).apply { setPadding(0, dp(5), 0, 0) })
    }

    private fun screenTitle(parent: LinearLayout, eyebrowText: String, title: String, sub: String) {
        val col = vCol().apply { setPadding(dp(16), dp(18), dp(16), dp(4)) }
        col.addView(eyebrow(eyebrowText))
        col.addView(tv(title, 27f, navy, true).apply { setPadding(0, dp(5), 0, 0) })
        col.addView(tv(sub, 14f, muted, lineMul = 1.4f).apply { setPadding(0, dp(6), 0, 0) })
        parent.addView(col)
    }

    // ================= data / rendering (v1) =================
    private fun data(): CertData {
        fun f(k: String) = fields[k]?.text?.toString()?.trim() ?: ""
        return CertData(f("org"), f("title"), f("recipient"), f("course"), f("achievement"),
            f("body"), f("date"), f("certId"), f("sign1Name"), f("sign1Title"),
            f("sign2Name"), f("sign2Title"), f("position"))
    }

    /** v1 auto-badge mapping for the first 8 templates; any later template
     *  falls back to the badge colour nearest its accent hue. Never crashes. */
    private fun autoBadgeName(idx: Int): String {
        val known = listOf("gold", "navy", "emerald", "red", "gold", "gold", "gold", "purple")
        if (idx in known.indices) return known[idx]
        val t = Templates.all.getOrNull(idx) ?: return "gold"
        val options = listOf(
            "gold" to 0xFFC9A227.toInt(), "navy" to 0xFF1D4ED8.toInt(),
            "emerald" to 0xFF059669.toInt(), "red" to 0xFFDC2626.toInt(),
            "purple" to 0xFF7C3AED.toInt())
        fun hue(c: Int): Float { val hsv = FloatArray(3); Color.colorToHSV(c, hsv); return hsv[0] }
        val target = hue(t.accent)
        return options.minByOrNull { (_, c) ->
            val d = abs(hue(c) - target); minOf(d, 360f - d)
        }?.first ?: "gold"
    }

    private fun badgeBitmapFor(name: String): Bitmap? {
        if (badgeCache.containsKey(name)) return badgeCache[name]
        val asset = if (name.startsWith("place-")) "$name.png" else "badge-$name.png"
        val bmp = try { BitmapFactory.decodeStream(assets.open(asset)) }
                  catch (e: Exception) { null }
        badgeCache[name] = bmp
        return bmp
    }

    /** Place badge (gold/silver/bronze) replaces the seal when a position is set. */
    private fun placeBadgeName(position: String, style: String = placeBadgeStyle): String? {
        val rank = CertRenderer.positionRank(position)
        return if (rank in 1..3) "place-$rank-${style.lowercase()}" else null
    }
    private fun badgeBitmap(): Bitmap? =
        placeBadgeName(fields["position"]?.text?.toString() ?: "")?.let { badgeBitmapFor(it) }
            ?: badgeBitmapFor(badgeChoice ?: autoBadgeName(templateIdx))

    private fun logoPlacements() = logos.map { LogoPlacement(it.bitmap, it.x, it.y, it.size, it.plate) }
    private fun bgTransform() = BgTransform(bgFocalX, bgFocalY, bgZoom)

    private fun checksum(d: CertData): String {
        val raw = listOf(d.certId, d.recipient, d.org, d.course, d.date).joinToString("|")
        return MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
            .take(4).joinToString("") { "%02X".format(it) }
    }
    private fun qrPayload(d: CertData): String = listOf(
        "CERTIFICATEMITRA VERIFY",
        "ID: ${d.certId.take(60)}",
        "Name: ${d.recipient.take(60)}",
        "Org: ${d.org.take(60)}",
        "Course: ${d.course.take(60)}",
        "Date: ${d.date.take(40)}",
        "Check: ${checksum(d)}").joinToString("\n")

    private fun renderOpts(d: CertData, expiryOverride: String? = null) = RenderOptions(
        qrPayload = if (qrEnabled) qrPayload(d) else null,
        watermarkText = watermarkText, watermarkImage = watermarkImage,
        watermarkOpacity = watermarkOpacity, customFont = customFont,
        adjusts = adjusts.toMap(),
        expiry = expiryOverride ?: (fields["expiry"]?.text?.toString()?.trim() ?: ""))

    private fun render(d: CertData = data(), w: Int = 1754, h: Int = 1240) =
        CertRenderer.render(d, Templates.all[templateIdx], null, sig1, sig2,
            fontStyle, accent, w, h, badgeBitmap(), bgImage, bgOpacity,
            logoPlacements(), bgTransform(), renderOpts(d))

    /** One certificate to export/share (per-row template/logo/email/expiry). */
    data class BatchItem(val data: CertData, val templateIdx: Int,
        val logos: List<LogoPlacement>, val email: String = "", val expiry: String? = null,
        val badgeStyle: String? = null)

    /** Immutable-at-click renderer with per-item template/logo overrides. */
    inner class RenderSnap(
        private val fs: Int, private val acc: Int?, private val s1: Bitmap?,
        private val s2: Bitmap?, private val bgImg: Bitmap?, private val bgOp: Float,
        private val bgTr: BgTransform, private val baseOpts: RenderOptions,
        private val qr: Boolean, private val badgeChoiceSnap: String?,
        private val defaultIdx: Int, private val defaultLogos: List<LogoPlacement>
    ) {
        operator fun invoke(d: CertData, w: Int, h: Int): Bitmap =
            invoke(BatchItem(d, defaultIdx, defaultLogos), w, h)
        operator fun invoke(item: BatchItem, w: Int, h: Int): Bitmap {
            val idx = item.templateIdx.coerceIn(0, Templates.all.lastIndex)
            val opts = baseOpts.copy(
                qrPayload = if (qr) qrPayload(item.data) else null,
                expiry = item.expiry ?: baseOpts.expiry)
            val placeBadge = placeBadgeName(item.data.position, item.badgeStyle ?: placeBadgeStyle)
            return CertRenderer.render(item.data, Templates.all[idx], null, s1, s2,
                fs, acc, w, h, badgeBitmapFor(placeBadge ?: badgeChoiceSnap ?: autoBadgeName(idx)),
                bgImg, bgOp, item.logos, bgTr, opts)
        }
    }

    /** Immutable-at-click render inputs, so editing while the system save
     *  picker is open cannot change the file being saved. */
    private fun snapshotRenderer() = RenderSnap(fontStyle, accent, sig1, sig2,
        bgImage, bgOpacity, bgTransform(), renderOpts(data()), qrEnabled,
        badgeChoice, templateIdx, logoPlacements())

    private fun sampleData() = CertData().apply {
        org = "Institute of Excellence"; recipient = "Aarav Sharma"
        course = "Advanced Python Programming"; achievement = "Completed with Distinction"
        sign1Name = "Dr. Priya Sen"; sign1Title = "Director"
    }

    private fun thumb(idx: Int): Bitmap {
        thumbCache[idx]?.let { return it }
        val bmp = CertRenderer.render(sampleData(), Templates.all[idx], null, null, null,
            0, null, 394, 279, badgeBitmapFor(autoBadgeName(idx)))
        thumbCache[idx] = bmp
        return bmp
    }

    /** Reads Template.category if the model gains one; otherwise derives a
     *  sensible category from style/name so filters work at any count. */
    private fun categoryOf(t: Template): String {
        try {
            val v = t.javaClass.getMethod("getCategory").invoke(t)
            val s = v?.toString()?.trim().orEmpty()
            if (s.isNotBlank()) return s.replace('_', ' ').lowercase()
                .replaceFirstChar { it.uppercase() }
        } catch (e: Exception) { /* model has no category yet */ }
        val n = t.name.lowercase()
        return when {
            "classic" in n || "vintage" in n || "heritage" in n || "gold" in n -> "Classic"
            "corporate" in n || "royal" in n || "executive" in n || "business" in n -> "Corporate"
            "minimal" in n || "modern" in n || "clean" in n || "simple" in n -> "Modern"
            "emerald" in n || "crimson" in n || "violet" in n || "azure" in n ||
                "rose" in n || "teal" in n || "colour" in n || "color" in n -> "Colour"
            else -> when (t.style) {
                0, 6 -> "Classic"; 1, 5 -> "Corporate"; 4, 7 -> "Modern"; 2, 3 -> "Colour"
                else -> "More"
            }
        }
    }

    private fun refreshPreview() {
        if (!::preview.isInitialized) return
        // Render off the UI thread; drop stale frames (no jank while typing).
        val gen = previewGeneration.incrementAndGet()
        val d = data(); val snap = snapshotRenderer()
        renderExecutor.execute {
            val bmp = try { snap(d, 1052, 744) } catch (e: Exception) { null }
            if (bmp != null) runOnUiThread {
                if (gen == previewGeneration.get() && ::preview.isInitialized)
                    preview.setImageBitmap(bmp)
            }
        }
        captureUndoDebounced()
        if (::editorTemplateChip.isInitialized)
            editorTemplateChip.text = Templates.all[templateIdx].name
        if (::continueSub.isInitialized) {
            val d = data()
            continueSub.text = "${Templates.all[templateIdx].name} · " +
                d.recipient.ifBlank { "Recipient Name" }
        }
        if (::batchDesignLabel.isInitialized) {
            batchDesignLabel.text = Templates.all[templateIdx].name +
                " · " + categoryOf(Templates.all[templateIdx])
            batchDesignThumb.setImageBitmap(thumb(templateIdx))
        }
    }

    private fun refreshPreviewDebounced() {
        previewJob?.let { handler.removeCallbacks(it) }
        val job = Runnable { refreshPreview() }
        previewJob = job
        handler.postDelayed(job, 140)
    }

    private fun assetBitmap(name: String): Bitmap? {
        if (assetCache.containsKey(name)) return assetCache[name]
        val bmp = try { BitmapFactory.decodeStream(assets.open(name)) } catch (e: Exception) { null }
        assetCache[name] = bmp; return bmp
    }

    /** Splash on app open: supplied logomark + wordmark, then fades to Home. */
    private fun splashView(): FrameLayout {
        val splash = FrameLayout(this).apply {
            setBackgroundColor(bg); contentDescription = "splash"
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }
        val col = vCol().apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(36), 0, dp(36), 0)
            layoutParams = FrameLayout.LayoutParams(-1, -2, Gravity.CENTER)
        }
        assetBitmap("logo-mark.png")?.let { bmp ->
            col.addView(ImageView(this).apply {
                setImageBitmap(bmp); scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = "splash-logomark"
                layoutParams = lp(dp(132), dp(153)).apply { gravity = Gravity.CENTER_HORIZONTAL }
            })
        }
        assetBitmap("logo-wordmark.png")?.let { bmp ->
            col.addView(ImageView(this).apply {
                setImageBitmap(bmp); scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = "splash-wordmark"
                layoutParams = lp(-1, dp(46), t = 26)
            })
        }
        col.addView(tv("Professional certificates, on-device", 14f, muted, true).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(16), 0, 0)
        })
        col.addView(View(this).apply {
            background = rounded(gold, 3); layoutParams = lp(dp(56), dp(4), t = 22)
                .apply { gravity = Gravity.CENTER_HORIZONTAL }
        })
        splash.addView(col)
        splash.addView(tv("v6.0", 12f, faint, true).apply {
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM)
                .apply { setMargins(0, 0, 0, dp(28)) }
        })
        return splash
    }

    // ================= scaffold =================
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs().edit().remove("dark").apply() // v5: dark mode removed
        loadCustomFontFromDisk()
        window.statusBarColor = bg
        window.navigationBarColor = Color.WHITE
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val root = vCol().apply { setBackgroundColor(bg) }
        root.addView(topBar())

        val content = FrameLayout(this)
        val home = buildHome(); val templates = buildTemplates()
        val editor = buildEditor(); val batch = buildBatch(); val more = buildMore()
        listOf(home, templates, editor, batch, more).forEach { content.addView(it); screens.add(it) }
        root.addView(content, lp(-1, 0, weight = 1f))
        root.addView(bottomNav())
        val rootWrap = FrameLayout(this)
        rootWrap.addView(root, FrameLayout.LayoutParams(-1, -1))
        val splash = splashView()
        rootWrap.addView(splash)
        setContentView(rootWrap)
        handler.postDelayed({
            splash.animate().alpha(0f).setDuration(350).withEndAction {
                rootWrap.removeView(splash)
            }.start()
        }, 1250)
        // Restore after process death: saved instance first, else autosaved draft.
        val restored = savedInstanceState?.getString("state")
            ?: prefs().getString("draft", null)
        if (restored != null) try { applyStateJson(restored) } catch (e: Exception) { }
        savedInstanceState?.getString("batch")?.let { raw ->
            try {
                val arr = JSONArray(raw)
                batchRows = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    o.keys().asSequence().associateWith { k -> o.optString(k) }
                }
                batchFileName = savedInstanceState.getString("batchName") ?: ""
                rebuildBatch()
            } catch (e: Exception) { }
        }
        showScreen(savedInstanceState?.getInt("screen", 0) ?: 0)
        refreshPreview()
        lastCapturedState = captureStateJson()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        try {
            outState.putString("state", captureStateJson())
            outState.putInt("screen", screen)
            val arr = JSONArray()
            batchRows.take(2000).forEach { row ->
                val o = JSONObject(); row.forEach { (k, v) -> o.put(k, v) }; arr.put(o)
            }
            outState.putString("batch", arr.toString())
            outState.putString("batchName", batchFileName)
        } catch (e: Exception) { }
    }

    override fun onPause() {
        super.onPause()
        try { prefs().edit().putString("draft", captureStateJson()).apply() }
        catch (e: Exception) { }
    }

    private fun prefs() = getSharedPreferences("certificatemintra", MODE_PRIVATE)

    private fun topBar(): LinearLayout {
        val bar = hRow().apply {
            setPadding(dp(16), dp(14), dp(16), dp(10))
            setBackgroundColor(bg)
        }
        val names = vCol().apply { layoutParams = lp(0, -2, weight = 1f) }
        val wordmark = assetBitmap("logo-wordmark.png")
        if (wordmark != null) {
            names.addView(ImageView(this).apply {
                setImageBitmap(wordmark); scaleType = ImageView.ScaleType.FIT_START
                contentDescription = "CertificateMitra"
                layoutParams = lp(dp(198), dp(31))
            })
        } else {
            names.addView(tv("CertificateMitra", 17.5f, navy, true))
        }
        names.addView(tv("Professional certificates, on-device", 11.5f, muted).apply {
            setPadding(dp(2), dp(3), 0, 0)
        })
        bar.addView(names)
        bar.addView(pill("v6.0", goldTint, goldDeep))
        return bar
    }

    private fun bottomNav(): LinearLayout {
        val wrap = vCol().apply { setBackgroundColor(cardBg) }
        wrap.addView(View(this).apply {
            setBackgroundColor(border); layoutParams = lp(-1, 1)
        })
        val bar = hRow().apply {
            setPadding(dp(8), dp(6), dp(8), dp(6))
            elevation = dp(8).toFloat()
        }
        val items = listOf(
            Triple("home", "Home", "nav-home"),
            Triple("grid", "Templates", "nav-templates"),
            Triple("edit", "Editor", "nav-editor"),
            Triple("layers", "Batch", "nav-batch"),
            Triple("grid", "More", "nav-more"))
        items.forEachIndexed { i, (icon, label, desc) ->
            val item = vCol().apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(0, dp(5), 0, dp(3))
                layoutParams = lp(0, -2, weight = 1f)
                isClickable = true; isFocusable = true
                contentDescription = desc
                setOnClickListener { showScreen(i) }
            }
            val dot = View(this).apply {
                background = oval(gold); layoutParams = lp(dp(5), dp(5), b = 3)
            }
            val iv = IconView(this, icon, faint, dp(23)).apply {
                layoutParams = lp(dp(23), dp(23))
            }
            val lb = tv(label, 11.5f, faint, true).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(3), 0, 0)
                layoutParams = LinearLayout.LayoutParams(-2, -2)
                    .apply { gravity = Gravity.CENTER_HORIZONTAL }
            }
            item.addView(dot); item.addView(iv); item.addView(lb)
            navItems.add(item); navIcons.add(iv); navLabels.add(lb); navDots.add(dot)
            bar.addView(item)
        }
        wrap.addView(bar)
        return wrap
    }

    private fun showScreen(i: Int) {
        screen = i
        screens.forEachIndexed { j, v -> v.visibility = if (j == i) View.VISIBLE else View.GONE }
        navIcons.forEachIndexed { j, iv -> iv.setColor(if (j == i) navy else faint) }
        navLabels.forEachIndexed { j, lb -> lb.setTextColor(if (j == i) navy else faint) }
        navDots.forEachIndexed { j, d -> d.visibility = if (j == i) View.VISIBLE else View.INVISIBLE }
        navItems.forEachIndexed { j, item ->
            item.background = if (j == i) rounded(goldTint, 16) else null
        }
        if (i == 2) refreshPreview()
        if (i == 3) refreshPreview()
        if (i == 4) rebuildMore()
    }

    private fun scrollScreen(col: LinearLayout): ScrollView {
        val sv = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        sv.addView(col)
        return sv
    }

    // ================= HOME =================
    private fun buildHome(): View {
        val col = vCol().apply { setPadding(0, dp(4), 0, dp(26)) }

        // ---- hero ----
        val hero = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(navy2, navy, 0xFF071426.toInt())).apply { cornerRadius = dp(24).toFloat() }
            layoutParams = lp(-1, -2, l = 16, t = 6, r = 16, b = 8)
            elevation = dp(3).toFloat()
            clipToOutline = true
        }
        hero.addView(HeroDecorView(this).apply {
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        })
        val heroCol = vCol().apply { setPadding(dp(22), dp(22), dp(22), dp(20)) }
        heroCol.addView(eyebrow("Certificate studio", 0xFFE3C766.toInt()))
        heroCol.addView(tv("Certificates that\nlook earned.", 30f, Color.WHITE, true, lineMul = 1.12f)
            .apply { setPadding(0, dp(8), 0, 0) })
        heroCol.addView(tv(
            "Pick a template, type the names, download print-ready PNG or PDF. " +
            "One certificate or a whole class from Excel — free and offline.",
            14f, 0xFFC7D2E4.toInt(), lineMul = 1.45f).apply { setPadding(0, dp(10), 0, 0) })

        // live mini preview of the selected template inside the hero
        val heroPreview = ImageView(this).apply {
            setImageBitmap(thumb(templateIdx))
            scaleType = ImageView.ScaleType.FIT_XY
            background = rounded(Color.WHITE, 10, gold, 2)
            clipRounded(this, 10)
            val w = screenWidthDp() - 32 - 44
            layoutParams = lp(-1, dp((w / 1.414f).toInt()), t = 18)
            contentDescription = "hero-preview"
            isClickable = true
            setOnClickListener { showScreen(2) }
        }
        heroCol.addView(heroPreview)

        val ctaRow = hRow().apply { setPadding(0, dp(18), 0, 0) }
        ctaRow.addView(primaryBtn("Create", "edit", goldBtn = true) { showScreen(2) }
            .apply { layoutParams = lp(0, dp(54), weight = 1f, r = 6) })
        val batchCta = appBtn("Batch Excel", "layers", BtnStyle.ON_DARK) { showScreen(3) }
            .apply { layoutParams = lp(0, dp(54), weight = 1f, l = 6) }
        ctaRow.addView(batchCta)
        heroCol.addView(ctaRow)

        val trust = hRow().apply { setPadding(0, dp(16), 0, 0) }
        listOf("No watermark", "Works offline", "PNG + PDF").forEachIndexed { i, s ->
            if (i > 0) trust.addView(View(this).apply {
                background = oval(gold); layoutParams = lp(dp(4), dp(4), l = 10, r = 10)
            })
            trust.addView(IconView(this, "check", gold, dp(14)).apply {
                layoutParams = lp(dp(14), dp(14), r = 5)
            })
            trust.addView(tv(s, 12f, 0xFFD8E1F0.toInt(), true))
        }
        heroCol.addView(trust)
        hero.addView(heroCol)
        col.addView(hero)

        // ---- quick actions ----
        val qaHead = hRow().apply { setPadding(dp(16), dp(16), dp(16), dp(2)) }
        qaHead.addView(tv("Quick actions", 17f, navy, true).apply { layoutParams = lp(0, -2, weight = 1f) })
        col.addView(qaHead)
        val qa1 = hRow().apply { setPadding(dp(16), dp(6), dp(16), 0) }
        qa1.addView(quickAction("edit", "Single certificate", "Name it, style it, download",
            goldTint, goldDeep) { showScreen(2) }.apply { layoutParams = lp(0, -2, weight = 1f, r = 6) })
        qa1.addView(quickAction("layers", "Batch from Excel", "CSV / XLSX to ZIP or PDF",
            0xFFE3ECFB.toInt(), navy2) { showScreen(3) }.apply { layoutParams = lp(0, -2, weight = 1f, l = 6) })
        col.addView(qa1)
        val qa2 = hRow().apply { setPadding(dp(16), dp(12), dp(16), 0) }
        qa2.addView(quickAction("grid", "Browse templates", "${Templates.all.size} professional designs",
            0xFFE4F3EC.toInt(), green) { showScreen(1) }.apply { layoutParams = lp(0, -2, weight = 1f, r = 6) })
        // continue-editing card carries live state
        val cont = quickAction("award", "Continue editing", "", 0xFFF3E8FB.toInt(), 0xFF6D28D9.toInt()) {
            showScreen(2)
        }
        continueSub = (cont.getChildAt(1) as LinearLayout).getChildAt(1) as TextView
        cont.layoutParams = lp(0, -2, weight = 1f, l = 6)
        qa2.addView(cont)
        col.addView(qa2)

        // ---- stats strip ----
        val stats = card(padH = 8, padV = 16).apply { layoutParams = lp(-1, -2, l = 16, t = 18, r = 16, b = 8) }
        val statsRow = hRow()
        listOf(
            "${Templates.all.size}" to "Templates",
            "1754 × 1240" to "Print-ready px",
            "3" to "PNG · PDF · ZIP"
        ).forEachIndexed { i, (big, small) ->
            if (i > 0) statsRow.addView(View(this).apply {
                setBackgroundColor(border); layoutParams = lp(1, dp(38))
            })
            val c = vCol().apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(4), 0, dp(4), 0)
                layoutParams = lp(0, -2, weight = 1f)
            }
            c.addView(tv(big, 17f, navy, true).apply {
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(-2, -2)
                    .apply { gravity = Gravity.CENTER_HORIZONTAL }
            })
            c.addView(tv(small, 11f, muted, true).apply {
                gravity = Gravity.CENTER; setPadding(0, dp(3), 0, 0)
                layoutParams = LinearLayout.LayoutParams(-2, -2)
                    .apply { gravity = Gravity.CENTER_HORIZONTAL }
            })
            statsRow.addView(c)
        }
        stats.addView(statsRow)
        col.addView(stats)

        // ---- featured templates ----
        val fHead = hRow().apply { setPadding(dp(16), dp(16), dp(16), dp(2)) }
        val fTitles = vCol().apply { layoutParams = lp(0, -2, weight = 1f) }
        fTitles.addView(tv("Featured templates", 17f, navy, true))
        fTitles.addView(tv("Tap one to make it yours", 12.5f, muted).apply { setPadding(0, dp(3), 0, 0) })
        fHead.addView(fTitles)
        val seeAll = appBtn("See all", "chevron", BtnStyle.TONAL, small = true) { showScreen(1) }
        fHead.addView(seeAll)
        col.addView(fHead)

        featuredRow = hRow(Gravity.TOP).apply { setPadding(dp(16), dp(10), dp(8), dp(4)) }
        val fScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        fScroll.addView(featuredRow)
        col.addView(fScroll)
        rebuildFeatured()

        // ---- how it works ----
        val how = card()
        sectionHead(how, "How it works", "Three steps to done")
        how.addView(spacer(6))
        listOf(
            Triple("grid", "Choose a template", "Classic, corporate, modern or colour — every design is original."),
            Triple("edit", "Add names & branding", "Recipient, course, organization logos and PNG signatures. Preview updates live."),
            Triple("download", "Download or batch", "Single PNG/PDF, or hundreds at once from Excel as a ZIP or one PDF.")
        ).forEachIndexed { i, (icon, title, sub) ->
            val row = hRow(Gravity.TOP).apply { setPadding(0, dp(10), 0, dp(2)) }
            val num = FrameLayout(this).apply {
                background = oval(if (i == 1) gold else navy)
                layoutParams = lp(dp(34), dp(34), r = 13)
            }
            num.addView(tv("${i + 1}", 15f, if (i == 1) navy else Color.WHITE, true).apply {
                layoutParams = FrameLayout.LayoutParams(-2, -2, Gravity.CENTER)
            })
            row.addView(num)
            val texts = vCol().apply { layoutParams = lp(0, -2, weight = 1f) }
            texts.addView(tv(title, 15f, navy, true))
            texts.addView(tv(sub, 13f, muted, lineMul = 1.4f).apply { setPadding(0, dp(3), 0, 0) })
            row.addView(texts)
            row.addView(IconView(this, icon, faint, dp(20)).apply {
                layoutParams = lp(dp(20), dp(20), l = 8, t = 6)
            })
            how.addView(row)
            if (i < 2) how.addView(View(this).apply {
                setBackgroundColor(border); layoutParams = lp(-1, 1, l = 47, t = 8)
            })
        }
        col.addView(how)

        col.addView(tv("CertificateMitra v6.0 · Original template designs · Your data never leaves this device",
            11.5f, faint, lineMul = 1.4f).apply {
            gravity = Gravity.CENTER; setPadding(dp(28), dp(14), dp(28), 0)
        })
        return scrollScreen(col)
    }

    private fun quickAction(icon: String, title: String, sub: String,
                            tintBg: Int, tintFg: Int, click: () -> Unit): LinearLayout {
        val c = vCol().apply {
            background = rounded(cardBg, 18, border)
            elevation = dp(1).toFloat()
            minimumHeight = dp(136)
            setPadding(dp(15), dp(15), dp(15), dp(15))
            isClickable = true; isFocusable = true
            contentDescription = title
            setOnClickListener { click() }
        }
        c.addView(iconCircle(icon, tintBg, tintFg))
        val texts = vCol()
        texts.addView(tv(title, 14.5f, navy, true, lineMul = 1.2f).apply { setPadding(0, dp(11), 0, 0) })
        texts.addView(tv(sub, 12f, muted, lineMul = 1.35f).apply { setPadding(0, dp(4), 0, 0) })
        c.addView(texts)
        return c
    }

    private fun rebuildFeatured() {
        if (!::featuredRow.isInitialized) return
        featuredRow.removeAllViews()
        val featured = (recentTemplates() + favouriteTemplates() +
            Templates.all.indices.toList()).distinct().take(8)
        for (i in featured) {
            val t = Templates.all[i]
            val selected = i == templateIdx
            val c = vCol().apply {
                background = rounded(cardBg, 18, if (selected) gold else border, if (selected) 2 else 1)
                elevation = dp(1).toFloat()
                setPadding(dp(10), dp(10), dp(10), dp(12))
                layoutParams = lp(dp(196), -2, r = 12)
                isClickable = true; contentDescription = "featured-${t.name}"
                setOnClickListener { selectTemplate(i); showScreen(2) }
            }
            val imgWrap = FrameLayout(this)
            imgWrap.addView(ImageView(this).apply {
                setImageBitmap(thumb(i)); scaleType = ImageView.ScaleType.FIT_XY
                background = rounded(0xFFF1ECDD.toInt(), 10)
                clipRounded(this, 10)
                layoutParams = FrameLayout.LayoutParams(dp(176), dp(124))
            })
            if (selected) imgWrap.addView(pill("IN USE", navy, gold).apply {
                layoutParams = FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END)
                    .apply { setMargins(0, dp(7), dp(7), 0) }
            })
            c.addView(imgWrap)
            val nameRow = hRow().apply { setPadding(dp(2), dp(10), dp(2), 0) }
            nameRow.addView(tv(t.name, 14.5f, navy, true).apply { layoutParams = lp(0, -2, weight = 1f) })
            nameRow.addView(pill(categoryOf(t), goldTint, goldDeep))
            c.addView(nameRow)
            featuredRow.addView(c)
        }
    }

    private fun favouriteTemplates(): List<Int> =
        (prefs().getString("favourites", "") ?: "").split(",")
            .mapNotNull { it.toIntOrNull() }.filter { it in Templates.all.indices }
    private fun recentTemplates(): List<Int> =
        (prefs().getString("recent", "") ?: "").split(",")
            .mapNotNull { it.toIntOrNull() }.filter { it in Templates.all.indices }
    private fun toggleFavourite(i: Int) {
        val favs = favouriteTemplates().toMutableList()
        if (i in favs) favs.remove(i) else favs.add(0, i)
        prefs().edit().putString("favourites", favs.joinToString(",")).apply()
        rebuildTemplateGrid(); rebuildFeatured()
        toast(if (i in favs) "Added to favourites" else "Removed from favourites")
    }

    private fun selectTemplate(i: Int) {
        templateIdx = i
        val recent = (listOf(i) + recentTemplates()).distinct().take(8)
        prefs().edit().putString("recent", recent.joinToString(",")).apply()
        accent = null // v1 behaviour: switching template resets accent override
        rebuildFeatured()
        rebuildTemplateGrid()
        rebuildAccentRow()
        refreshPreview()
        // hero preview follows selection
        screens.getOrNull(0)?.findViewWithTag<View>("hero")?.let { }
        findHeroPreview()?.setImageBitmap(thumb(i))
    }

    private fun findHeroPreview(): ImageView? {
        fun walk(v: View): ImageView? {
            if (v is ImageView && v.contentDescription == "hero-preview") return v
            if (v is ViewGroup) for (k in 0 until v.childCount) walk(v.getChildAt(k))?.let { return it }
            return null
        }
        return screens.getOrNull(0)?.let { walk(it) }
    }

    // ================= TEMPLATES =================
    private fun buildTemplates(): View {
        val root = vCol()
        screenTitle(root, "Template gallery", "Choose your design",
            "Original, print-ready layouts. Tap a design to apply it — tap again to open it in the Editor.")

        // search
        val searchWrap = hRow().apply {
            background = rounded(cardBg, 16, border)
            elevation = dp(1).toFloat()
            setPadding(dp(14), 0, dp(14), 0)
            layoutParams = lp(-1, dp(52), l = 16, t = 12, r = 16, b = 4)
        }
        searchWrap.addView(IconView(this, "search", faint, dp(20)).apply {
            layoutParams = lp(dp(20), dp(20), r = 10)
        })
        val search = EditText(this).apply {
            hint = "Search templates or categories"
            textSize = 15f; setTextColor(ink); setHintTextColor(faint)
            background = null; setPadding(0, 0, 0, 0)
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            layoutParams = lp(0, -1, weight = 1f)
            contentDescription = "template-search"
            addTextChangedListener(object : android.text.TextWatcher {
                override fun afterTextChanged(s: android.text.Editable?) {
                    searchQuery = s?.toString()?.trim().orEmpty()
                    rebuildTemplateGrid()
                }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        searchWrap.addView(search)
        root.addView(searchWrap)

        // category chips (derived from whatever templates exist)
        categoryRow = hRow().apply { setPadding(dp(16), dp(10), dp(8), dp(2)) }
        val chipScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        chipScroll.addView(categoryRow)
        root.addView(chipScroll)
        rebuildCategoryChips()

        templateCountLabel = tv("", 12f, muted, true, spacing = 0.08f)
            .apply { setPadding(dp(16), dp(10), dp(16), dp(2)) }
        root.addView(templateCountLabel)

        val col = vCol().apply { setPadding(0, dp(4), 0, dp(24)) }
        templateGrid = vCol()
        col.addView(templateGrid)
        val sv = scrollScreen(col)
        root.addView(sv, lp(-1, 0, weight = 1f))
        rebuildTemplateGrid()
        return root
    }

    private fun categories(): List<String> =
        listOf("All", "Favourites", "Recent") +
            Templates.all.map { categoryOf(it) }.distinct()

    private fun rebuildCategoryChips() {
        if (!::categoryRow.isInitialized) return
        categoryRow.removeAllViews()
        for (cat in categories()) {
            val selected = cat == categoryFilter
            val count = when (cat) {
                "All" -> Templates.all.size
                "Favourites" -> favouriteTemplates().size
                "Recent" -> recentTemplates().size
                else -> Templates.all.count { categoryOf(it) == cat }
            }
            val chip = tv("$cat  ·  $count", 13f, if (selected) Color.WHITE else navy, true).apply {
                background = rounded(if (selected) navy else cardBg, 24,
                    if (selected) navy else 0xFF98A2B3.toInt())
                gravity = Gravity.CENTER
                setPadding(dp(16), 0, dp(16), 0)
                layoutParams = lp(-2, dp(44), r = 8)
                isClickable = true; isFocusable = true
                contentDescription = "category-$cat"
                setOnClickListener {
                    categoryFilter = cat
                    rebuildCategoryChips(); rebuildTemplateGrid()
                }
            }
            categoryRow.addView(chip)
        }
    }

    private fun rebuildTemplateGrid() {
        if (!::templateGrid.isInitialized) return
        templateGrid.removeAllViews()
        val visible = Templates.all.indices.filter { i ->
            val t = Templates.all[i]
            (categoryFilter == "All" || categoryOf(t) == categoryFilter ||
                (categoryFilter == "Favourites" && i in favouriteTemplates()) ||
                (categoryFilter == "Recent" && i in recentTemplates())) &&
                (searchQuery.isBlank() ||
                    t.name.contains(searchQuery, true) ||
                    categoryOf(t).contains(searchQuery, true))
        }
        if (::templateCountLabel.isInitialized)
            templateCountLabel.text =
                "SHOWING ${visible.size} OF ${Templates.all.size} DESIGNS".uppercase()
        if (visible.isEmpty()) {
            val empty = card(padV = 28)
            empty.gravity = Gravity.CENTER_HORIZONTAL
            empty.addView(iconCircle("search", goldTint, goldDeep, 52, 24))
            empty.addView(tv("No templates match", 16f, navy, true).apply {
                gravity = Gravity.CENTER; setPadding(0, dp(14), 0, 0)
            })
            empty.addView(tv("Try a different search or category.", 13f, muted).apply {
                gravity = Gravity.CENTER; setPadding(0, dp(5), 0, 0)
            })
            empty.addView(ghostBtn("Clear filters") {
                searchQuery = ""; categoryFilter = "All"
                rebuildCategoryChips(); rebuildTemplateGrid()
            }.apply { layoutParams = lp(-2, -2, t = 16) })
            templateGrid.addView(empty)
            return
        }
        // strict 2-column grid, 16dp outer edges, 12dp gutter
        val colW = (screenWidthDp() - 32 - 12) / 2
        val imgH = (colW - 20) * 372 / 526
        visible.chunked(2).forEach { pair ->
            val row = hRow(Gravity.TOP).apply {
                setPadding(dp(16), dp(6), dp(16), dp(6))
            }
            pair.forEachIndexed { pos, i ->
                row.addView(templateCard(i, imgH).apply {
                    layoutParams = lp(0, -2, weight = 1f,
                        l = if (pos == 0) 0 else 6, r = if (pos == 0) 6 else 0)
                })
            }
            if (pair.size == 1) row.addView(View(this).apply {
                layoutParams = lp(0, 1, weight = 1f, l = 6)
            })
            templateGrid.addView(row)
        }
    }

    private fun templateCard(i: Int, imgH: Int): LinearLayout {
        val t = Templates.all[i]
        val selected = i == templateIdx
        val c = vCol().apply {
            background = rounded(cardBg, 18, if (selected) gold else border, if (selected) 2 else 1)
            elevation = dp(1).toFloat()
            setPadding(dp(10), dp(10), dp(10), dp(12))
            isClickable = true; isFocusable = true
            contentDescription = "template-${t.name}"
            setOnClickListener {
                if (i == templateIdx) showScreen(2)
                else { selectTemplate(i); toast("${t.name} applied — tap again to edit") }
            }
        }
        val imgWrap = FrameLayout(this)
        imgWrap.addView(ImageView(this).apply {
            setImageBitmap(thumb(i)); scaleType = ImageView.ScaleType.FIT_XY
            background = rounded(0xFFF1ECDD.toInt(), 10)
            clipRounded(this, 10)
            layoutParams = FrameLayout.LayoutParams(-1, dp(imgH))
        })
        if (selected) {
            val badge = hRow(Gravity.CENTER).apply {
                background = rounded(navy, 20)
                setPadding(dp(8), dp(4), dp(10), dp(4))
                layoutParams = FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END)
                    .apply { setMargins(0, dp(7), dp(7), 0) }
            }
            badge.addView(IconView(this, "check", gold, dp(12)).apply {
                layoutParams = lp(dp(12), dp(12), r = 4)
            })
            badge.addView(tv("IN USE", 10f, Color.WHITE, true, spacing = 0.08f))
            imgWrap.addView(badge)
        }
        val star = tv(if (i in favouriteTemplates()) "★" else "☆", 20f,
            if (i in favouriteTemplates()) goldDeep else faint, true).apply {
            gravity = Gravity.CENTER
            background = rounded(cardBg, 20, border)
            layoutParams = FrameLayout.LayoutParams(dp(38), dp(38), Gravity.TOP or Gravity.START)
                .apply { setMargins(dp(7), dp(7), 0, 0) }
            isClickable = true; contentDescription = "favourite-${t.name}"
            setOnClickListener { toggleFavourite(i) }
        }
        imgWrap.addView(star)
        c.addView(imgWrap)
        c.addView(tv(t.name, 14.5f, navy, true).apply {
            setPadding(dp(2), dp(10), dp(2), 0); maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        val meta = hRow().apply { setPadding(dp(2), dp(7), dp(2), 0) }
        meta.addView(pill(categoryOf(t), goldTint, goldDeep))
        meta.addView(View(this).apply { layoutParams = lp(0, 1, weight = 1f) })
        // accent dot pair = the template palette at a glance
        meta.addView(View(this).apply {
            background = oval(t.primary, border); layoutParams = lp(dp(14), dp(14), r = 4)
        })
        meta.addView(View(this).apply {
            background = oval(t.accent, border); layoutParams = lp(dp(14), dp(14))
        })
        c.addView(meta)
        c.addView(tv(if (selected) "Tap again to edit" else "Tap to apply",
            11.5f, if (selected) goldDeep else faint, true).apply {
            setPadding(dp(2), dp(8), dp(2), 0)
        })
        return c
    }

    // ================= EDITOR =================
    private fun buildEditor(): View {
        val root = vCol()

        // header row: title + current template chip (tap -> gallery)
        val head = hRow().apply { setPadding(dp(16), dp(16), dp(16), dp(4)) }
        val titles = vCol().apply { layoutParams = lp(0, -2, weight = 1f) }
        titles.addView(eyebrow("Certificate editor"))
        titles.addView(tv("Design yours", 25f, navy, true).apply { setPadding(0, dp(4), 0, 0) })
        head.addView(titles)
        val chip = hRow(Gravity.CENTER).apply {
            background = rounded(goldTint, 24, 0xFF8A6D10.toInt())
            setPadding(dp(13), dp(9), dp(10), dp(9))
            isClickable = true; contentDescription = "change-template"
            setOnClickListener { showScreen(1) }
        }
        chip.addView(IconView(this, "grid", goldDeep, dp(15)).apply {
            layoutParams = lp(dp(15), dp(15), r = 6)
        })
        editorTemplateChip = tv(Templates.all[templateIdx].name, 12.5f, 0xFF5C4700.toInt(), true)
        chip.addView(editorTemplateChip)
        chip.addView(IconView(this, "chevron", goldDeep, dp(14)).apply {
            layoutParams = lp(dp(14), dp(14), l = 3)
        })
        head.addView(chip)
        root.addView(head)

        // ---- sticky preview (pinned, never scrolls away) ----
        val mat = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(navy2, navy)).apply { cornerRadius = dp(20).toFloat() }
            layoutParams = lp(-1, -2, l = 16, t = 10, r = 16, b = 4)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            elevation = dp(2).toFloat()
        }
        val previewW = screenWidthDp() - 32 - 24
        preview = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            background = rounded(Color.WHITE, 8)
            clipRounded(this, 8)
            layoutParams = FrameLayout.LayoutParams(-1, dp((previewW / 1.414f).toInt()))
            contentDescription = "editor-preview"
            isClickable = true
            setOnTouchListener(previewTouchListener())
        }
        mat.addView(preview)
        val livePill = hRow(Gravity.CENTER).apply {
            background = rounded(0xE60B1F3A.toInt(), 20)
            setPadding(dp(9), dp(5), dp(11), dp(5))
            layoutParams = FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START)
                .apply { setMargins(dp(4), dp(4), 0, 0) }
        }
        livePill.addView(View(this).apply {
            background = oval(0xFF34D399.toInt()); layoutParams = lp(dp(7), dp(7), r = 6)
        })
        livePill.addView(tv("LIVE PREVIEW", 10f, Color.WHITE, true, spacing = 0.1f))
        mat.addView(livePill)
        val expand = FrameLayout(this).apply {
            background = oval(0xE60B1F3A.toInt())
            layoutParams = FrameLayout.LayoutParams(dp(34), dp(34), Gravity.BOTTOM or Gravity.END)
                .apply { setMargins(0, 0, dp(3), dp(3)) }
            isClickable = true; contentDescription = "expand-preview"
            setOnClickListener { showFullPreview() }
        }
        expand.addView(IconView(this, "expand", Color.WHITE, dp(17)).apply {
            layoutParams = FrameLayout.LayoutParams(dp(17), dp(17), Gravity.CENTER)
        })
        mat.addView(expand)
        root.addView(mat)

        // ---- scrollable grouped form ----
        val col = vCol().apply { setPadding(0, dp(6), 0, dp(20)) }
        val d0 = CertData()

        val recipient = card()
        sectionHead(recipient, "Step 1", "Recipient & course")
        field(recipient, "recipient", "Recipient name", d0.recipient, "e.g. Aarav Sharma")
        field(recipient, "course", "Course / program", d0.course, "e.g. Advanced Python")
        field(recipient, "achievement", "Achievement line", d0.achievement,
            "e.g. Completed with Distinction")
        field(recipient, "position", "Position / place (optional)", "",
            "1, 2, 3 — or type e.g. Runner-up. Blank = no place badge")
        recipient.addView(eyebrow("Place certificate", muted).apply { setPadding(0, dp(14), 0, dp(8)) })
        positionRow = hRow(Gravity.TOP)
        recipient.addView(positionRow)
        rebuildPositionRow()
        col.addView(recipient)

        val wording = card()
        sectionHead(wording, "Step 2", "Certificate wording")
        field(wording, "org", "Organization name", d0.org, "Your institute or company")
        field(wording, "title", "Certificate title", d0.title, "Certificate of Achievement")
        field(wording, "body", "Body text", d0.body, "Presented in recognition of…", multi = true)
        col.addView(wording)

        val issue = card()
        sectionHead(issue, "Step 3", "Issue details")
        val issueRow = hRow(Gravity.TOP)
        val dateCol = vCol().apply { layoutParams = lp(0, -2, weight = 1f, r = 6) }
        field(dateCol, "date", "Date of issue", d0.date, "16 December 2026")
        val idCol = vCol().apply { layoutParams = lp(0, -2, weight = 1f, l = 6) }
        field(idCol, "certId", "Certificate ID", d0.certId, "CM-2026-001")
        issueRow.addView(dateCol); issueRow.addView(idCol)
        issue.addView(issueRow)
        field(issue, "expiry", "Expiry / valid until (optional)", "",
            "e.g. 31 December 2027 — blank hides it")
        issue.addView(appBtn("Auto-generate next ID", "check", BtnStyle.TONAL, small = true) {
            fields["certId"]?.setText(nextAutoId()); refreshPreview()
        }.apply { layoutParams = lp(-1, dp(48), t = 12) })
        col.addView(issue)

        val sign = card()
        sectionHead(sign, "Step 4", "Signatories",
            "Second signatory is optional — leave it blank to show the date there instead.")
        val s1Row = hRow(Gravity.TOP)
        val s1n = vCol().apply { layoutParams = lp(0, -2, weight = 1f, r = 6) }
        field(s1n, "sign1Name", "Signatory 1 name", d0.sign1Name, "Director Name")
        val s1t = vCol().apply { layoutParams = lp(0, -2, weight = 1f, l = 6) }
        field(s1t, "sign1Title", "Signatory 1 title", d0.sign1Title, "Director")
        s1Row.addView(s1n); s1Row.addView(s1t)
        sign.addView(s1Row)
        val s2Row = hRow(Gravity.TOP)
        val s2n = vCol().apply { layoutParams = lp(0, -2, weight = 1f, r = 6) }
        field(s2n, "sign2Name", "Signatory 2 name (optional)", "", "Optional")
        val s2t = vCol().apply { layoutParams = lp(0, -2, weight = 1f, l = 6) }
        field(s2t, "sign2Title", "Signatory 2 title (optional)", "", "Optional")
        s2Row.addView(s2n); s2Row.addView(s2t)
        sign.addView(s2Row)
        col.addView(sign)

        // ---- design selectors as swatches ----
        val design = card()
        sectionHead(design, "Step 5", "Design",
            "Font, accent colour and seal — applied instantly to the preview.")
        design.addView(eyebrow("Font style", muted).apply { setPadding(0, dp(16), 0, dp(8)) })
        fontRow = hRow(Gravity.TOP)
        design.addView(fontRow)
        rebuildFontRow()
        design.addView(eyebrow("Accent colour", muted).apply { setPadding(0, dp(18), 0, dp(8)) })
        accentRow = hRow(Gravity.TOP)
        val accentScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false; overScrollMode = View.OVER_SCROLL_NEVER
        }
        accentScroll.addView(accentRow)
        design.addView(accentScroll)
        rebuildAccentRow()
        design.addView(eyebrow("Badge / seal", muted).apply { setPadding(0, dp(18), 0, dp(8)) })
        badgeRow = hRow(Gravity.TOP)
        val badgeScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false; overScrollMode = View.OVER_SCROLL_NEVER
        }
        badgeScroll.addView(badgeRow)
        design.addView(badgeScroll)
        rebuildBadgeRow()
        design.addView(eyebrow("1st / 2nd / 3rd badge style", muted).apply { setPadding(0, dp(18), 0, dp(8)) })
        design.addView(tv("Gold for 1st, silver for 2nd, bronze for 3rd — pick the badge design. " +
            "It replaces the seal when a position is set in Step 1.",
            13f, muted, lineMul = 1.4f))
        placeBadgeRow = hRow(Gravity.TOP).apply { setPadding(0, dp(10), 0, 0) }
        design.addView(placeBadgeRow)
        rebuildPlaceBadgeRow()
        design.addView(divider())
        design.addView(eyebrow("Background image", muted).apply { setPadding(0, 0, 0, dp(4)) })
        design.addView(tv("Upload your own background photo or artwork. It fills the whole certificate — " +
            "drag the preview to position it, pinch to zoom, then set opacity so text stays readable.",
            13f, muted, lineMul = 1.4f))
        bgCol = vCol().apply { setPadding(0, dp(6), 0, 0) }
        design.addView(bgCol)
        rebuildBgControls()
        col.addView(design)

        // ---- logo & signatures ----
        val uploads = card()
        sectionHead(uploads, "Step 6", "Logos & signatures",
            "Add up to 6 organization logos and place each one exactly. Signatures: PNG only — transparent is best.")
        uploadCol = vCol().apply { setPadding(0, dp(6), 0, 0) }
        uploads.addView(uploadCol)
        uploadStatus = tv("", 12.5f, green, true).apply { setPadding(0, dp(10), 0, 0) }
        uploads.addView(uploadStatus)
        col.addView(uploads)
        rebuildUploads()

        // ---- v4: QR, watermark, text adjust, share, print ----
        val v4 = card()
        sectionHead(v4, "Step 7", "Verify, watermark & share",
            "QR verification, watermark, per-field text position/size, print-ready PDF and direct sharing.")
        v4Col = vCol().apply { setPadding(0, dp(6), 0, 0) }
        v4.addView(v4Col)
        col.addView(v4)
        rebuildV4()

        val sv = scrollScreen(col)
        root.addView(sv, lp(-1, 0, weight = 1f))

        // ---- pinned download bar (thumb zone) ----
        val barWrap = vCol().apply { setBackgroundColor(bg) }
        barWrap.addView(View(this).apply {
            setBackgroundColor(border); layoutParams = lp(-1, 1)
        })
        val bar = hRow().apply { setPadding(dp(16), dp(10), dp(16), dp(12)) }
        bar.addView(ghostBtn("PNG", "download") {
            val d = data(); val snap = snapshotRenderer()
            saveFile("${safe(d.recipient)}-certificate.png", "image/png",
                listOf(BatchItem(d, templateIdx, logoPlacements()))) { out, _, _ ->
                val bmp = snap(d, 1754, 1240); bmp.compress(Bitmap.CompressFormat.PNG, 100, out); bmp.recycle()
            }
        }.apply { layoutParams = lp(0, dp(54), weight = 1f, r = 6) })
        bar.addView(primaryBtn("Download PDF", "download", goldBtn = true) {
            val d = data(); val snap = snapshotRenderer()
            saveFile("${safe(d.recipient)}-certificate.pdf", "application/pdf",
                listOf(BatchItem(d, templateIdx, logoPlacements()))) { out, prog, cancelled ->
                writePdf(out, listOf(BatchItem(d, templateIdx, logoPlacements())), snap, prog, cancelled)
            }
        }.apply { layoutParams = lp(0, dp(54), weight = 1.4f, l = 6) })
        barWrap.addView(bar)
        root.addView(barWrap)
        return root
    }

    /** Drag on preview pans background focal point; pinch zooms it.
     *  A near-stationary tap still opens the full preview. */
    private fun previewTouchListener(): View.OnTouchListener {
        var downX = 0f; var downY = 0f; var lastX = 0f; var lastY = 0f; var moved = 0f
        val scaleDetector = ScaleGestureDetector(this,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    if (bgImage == null) return false
                    bgZoom = (bgZoom * detector.scaleFactor).coerceIn(1f, 3f)
                    moved += 100f
                    refreshPreviewDebounced()
                    return true
                }
                override fun onScaleEnd(detector: ScaleGestureDetector) {
                    rebuildBgControls(); refreshPreview()
                }
            })
        return View.OnTouchListener { v, e ->
            scaleDetector.onTouchEvent(e)
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.x; downY = e.y; lastX = e.x; lastY = e.y; moved = 0f
                    v.parent?.requestDisallowInterceptTouchEvent(bgImage != null || dragTextMode)
                }
                MotionEvent.ACTION_MOVE -> {
                    if (dragTextMode && e.pointerCount == 1) {
                        val dx = e.x - lastX; val dy = e.y - lastY
                        moved += kotlin.math.abs(dx) + kotlin.math.abs(dy)
                        val cur = adjusts[adjustField] ?: FieldAdjust()
                        adjusts[adjustField] = cur.copy(
                            dx = (cur.dx + dx / maxOf(1, v.width)).coerceIn(-0.4f, 0.4f),
                            dy = (cur.dy + dy / maxOf(1, v.height)).coerceIn(-0.4f, 0.4f))
                        refreshPreviewDebounced()
                    } else if (bgImage != null && e.pointerCount == 1 && !scaleDetector.isInProgress) {
                        val dx = e.x - lastX; val dy = e.y - lastY
                        moved += kotlin.math.abs(dx) + kotlin.math.abs(dy)
                        if (moved > dp(6)) {
                            // Dragging photo right reveals left side: focal moves opposite.
                            bgFocalX = (bgFocalX - dx / maxOf(1, v.width) * 1.6f).coerceIn(0f, 1f)
                            bgFocalY = (bgFocalY - dy / maxOf(1, v.height) * 1.6f).coerceIn(0f, 1f)
                            refreshPreviewDebounced()
                        }
                    }
                    lastX = e.x; lastY = e.y
                }
                MotionEvent.ACTION_UP -> {
                    v.parent?.requestDisallowInterceptTouchEvent(false)
                    if (moved <= dp(6) && kotlin.math.abs(e.x - downX) <= dp(6)) showFullPreview()
                    else if (bgImage != null) { rebuildBgControls(); refreshPreview() }
                }
                MotionEvent.ACTION_CANCEL -> v.parent?.requestDisallowInterceptTouchEvent(false)
            }
            true
        }
    }

    private fun showFullPreview() {
        val iv = ImageView(this).apply {
            setImageBitmap(render(w = 1403, h = 992))
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        AlertDialog.Builder(this)
            .setTitle("${Templates.all[templateIdx].name} — full preview")
            .setView(iv)
            .setPositiveButton("Download PDF") { _, _ ->
                val d = data(); val snap = snapshotRenderer()
                saveFile("${safe(d.recipient)}-certificate.pdf", "application/pdf",
                    listOf(BatchItem(d, templateIdx, logoPlacements()))) { out, prog, cancelled ->
                    writePdf(out, listOf(BatchItem(d, templateIdx, logoPlacements())), snap, prog, cancelled)
                }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun field(parent: LinearLayout, key: String, label: String,
                      value: String, hint: String, multi: Boolean = false) {
        parent.addView(eyebrow(label, muted).apply { setPadding(0, dp(14), 0, dp(7)) })
        val et = EditText(this).apply {
            setText(value); this.hint = hint
            textSize = 15f; setTextColor(ink); setHintTextColor(faint)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            minHeight = dp(52)
            background = rounded(fieldBg, 12, border)
            if (multi) { minLines = 3; gravity = Gravity.TOP }
            inputType = InputType.TYPE_CLASS_TEXT or
                if (multi) InputType.TYPE_TEXT_FLAG_MULTI_LINE else 0
            contentDescription = "field-$key"
            setOnFocusChangeListener { _, hasFocus ->
                background = rounded(fieldBg, 12, if (hasFocus) goldDeep else 0xFFB9AF93.toInt(),
                    if (hasFocus) 2 else 1)
            }
            addTextChangedListener(object : android.text.TextWatcher {
                override fun afterTextChanged(s: android.text.Editable?) { refreshPreviewDebounced() }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        fields[key] = et
        parent.addView(et)
    }

    // ---- swatch selectors ----
    private fun rebuildFontRow() {
        if (!::fontRow.isInitialized) return
        fontRow.removeAllViews()
        val options = listOf(
            Triple("Serif", Typeface.SERIF, "Classic"),
            Triple("Sans", Typeface.SANS_SERIF, "Clean"),
            Triple("Mono", Typeface.MONOSPACE, "Technical"),
            Triple("Script", Typeface.create("cursive", Typeface.BOLD), "Name only"),
            Triple("বাংলা", Typeface.SANS_SERIF, "Bengali"),
            Triple("हिन्दी", Typeface.SANS_SERIF, "Hindi"))
        options.forEachIndexed { i, (label, face, sub) ->
            val selected = i == fontStyle
            val c = vCol().apply {
                gravity = Gravity.CENTER_HORIZONTAL
                background = rounded(if (selected) goldTint else fieldBg, 14,
                    if (selected) gold else border, if (selected) 2 else 1)
                setPadding(dp(4), dp(10), dp(4), dp(10))
                layoutParams = lp(0, -2, weight = 1f, l = if (i == 0) 0 else 4,
                    r = if (i == options.lastIndex) 0 else 4)
                isClickable = true; isFocusable = true
                contentDescription = "font-$label"
                setOnClickListener { fontStyle = i; rebuildFontRow(); refreshPreview() }
            }
            c.addView(tv(when (label) { "বাংলা" -> "অ"; "हिन्दी" -> "अ"; else -> "Ag" },
                19f, navy, true).apply {
                typeface = face; gravity = Gravity.CENTER
            })
            c.addView(tv(label, 12f, navy, true).apply {
                gravity = Gravity.CENTER; setPadding(0, dp(5), 0, 0)
            })
            c.addView(tv(sub, 10f, muted).apply {
                gravity = Gravity.CENTER; setPadding(0, dp(2), 0, 0); maxLines = 1
            })
            fontRow.addView(c)
        }
    }

    private fun swatch(label: String, color: Int, selected: Boolean,
                       checkColor: Int = Color.WHITE, click: () -> Unit): LinearLayout {
        val c = vCol().apply {
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = lp(dp(58), -2, r = 4)
            isClickable = true; isFocusable = true
            contentDescription = "swatch-$label"
            setOnClickListener { click() }
        }
        val ring = FrameLayout(this).apply {
            background = oval(Color.TRANSPARENT, if (selected) gold else border,
                if (selected) 2 else 1)
            layoutParams = lp(dp(48), dp(48))
        }
        val dot = FrameLayout(this).apply {
            background = oval(color)
            layoutParams = FrameLayout.LayoutParams(dp(38), dp(38), Gravity.CENTER)
        }
        if (selected) dot.addView(tv("✓", 17f, if (Color.luminance(color) > 0.35f) navy else checkColor, true).apply {
            layoutParams = FrameLayout.LayoutParams(-2, -2, Gravity.CENTER)
        })
        ring.addView(dot)
        c.addView(ring)
        c.addView(tv(label, 11f, if (selected) navy else muted, selected).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0); maxLines = 1
        })
        return c
    }

    private fun rebuildAccentRow() {
        if (!::accentRow.isInitialized) return
        accentRow.removeAllViews()
        val templateAccent = Templates.all[templateIdx].accent
        val options: List<Pair<String, Int?>> = listOf(
            "Template" to null, "Gold" to 0xFFC9A227.toInt(), "Blue" to 0xFF2563EB.toInt(),
            "Green" to 0xFF059669.toInt(), "Red" to 0xFFDC2626.toInt(),
            "Violet" to 0xFF7C3AED.toInt(), "Black" to 0xFF111827.toInt())
        for ((label, c) in options) {
            accentRow.addView(swatch(label, c ?: templateAccent, accent == c) {
                accent = c; rebuildAccentRow(); refreshPreview()
            })
        }
    }

    private fun rebuildBadgeRow() {
        if (!::badgeRow.isInitialized) return
        badgeRow.removeAllViews()
        val options: List<Pair<String, String?>> = listOf(
            "Auto" to null, "Gold" to "gold", "Purple" to "purple",
            "Navy" to "navy", "Red" to "red", "Emerald" to "emerald")
        val fallbackColors = mapOf(
            "gold" to 0xFFC9A227.toInt(), "purple" to 0xFF7C3AED.toInt(),
            "navy" to 0xFF1D4ED8.toInt(), "red" to 0xFFDC2626.toInt(),
            "emerald" to 0xFF059669.toInt())
        for ((label, v) in options) {
            val selected = badgeChoice == v
            val c = vCol().apply {
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = lp(dp(62), -2, r = 4)
                isClickable = true; isFocusable = true
                contentDescription = "badge-$label"
                setOnClickListener { badgeChoice = v; rebuildBadgeRow(); refreshPreview() }
            }
            val ring = FrameLayout(this).apply {
                background = rounded(if (selected) goldTint else fieldBg, 16,
                    if (selected) gold else border, if (selected) 2 else 1)
                layoutParams = lp(dp(56), dp(56))
            }
            val shownName = v ?: autoBadgeName(templateIdx)
            val bmp = badgeBitmapFor(shownName)
            if (bmp != null) {
                ring.addView(ImageView(this).apply {
                    setImageBitmap(bmp); scaleType = ImageView.ScaleType.FIT_CENTER
                    layoutParams = FrameLayout.LayoutParams(dp(44), dp(44), Gravity.CENTER)
                })
            } else {
                ring.addView(tv("★", 24f, fallbackColors[shownName] ?: gold, true).apply {
                    layoutParams = FrameLayout.LayoutParams(-2, -2, Gravity.CENTER)
                })
            }
            if (v == null) ring.addView(tv("AUTO", 8f, Color.WHITE, true, spacing = 0.08f).apply {
                background = rounded(navy, 8)
                setPadding(dp(5), dp(2), dp(5), dp(2))
                layoutParams = FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
                    .apply { setMargins(0, 0, 0, dp(3)) }
            })
            c.addView(ring)
            c.addView(tv(label, 11f, if (selected) navy else muted, selected).apply {
                gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0); maxLines = 1
            })
            badgeRow.addView(c)
        }
    }

    private fun rebuildPositionRow() {
        if (!::positionRow.isInitialized) return
        positionRow.removeAllViews()
        val current = fields["position"]?.text?.toString()?.trim() ?: ""
        val options = listOf("None" to "", "1st" to "1", "2nd" to "2", "3rd" to "3")
        for ((label, v) in options) {
            val selected = current == v || (v.isNotEmpty() &&
                CertRenderer.positionRank(current).toString() == v)
            val chip = tv(label, 14f, if (selected) Color.WHITE else navy, true).apply {
                gravity = Gravity.CENTER
                background = rounded(if (selected) navy else fieldBg, 14, if (selected) navy else border)
                layoutParams = lp(0, dp(48), weight = 1f, r = if (label == "3rd") 0 else 8)
                isClickable = true; isFocusable = true
                contentDescription = "position-$label"
                setOnClickListener {
                    fields["position"]?.setText(v)
                    rebuildPositionRow(); rebuildPlaceBadgeRow(); refreshPreview()
                }
            }
            positionRow.addView(chip)
        }
    }

    private fun rebuildPlaceBadgeRow() {
        if (!::placeBadgeRow.isInitialized) return
        placeBadgeRow.removeAllViews()
        val rank = CertRenderer.positionRank(fields["position"]?.text?.toString() ?: "")
            .takeIf { it in 1..3 } ?: 1
        val styles = listOf("Rosette" to "rosette", "Medal" to "medal",
            "Shield" to "shield", "Laurel" to "laurel")
        for ((label, v) in styles) {
            val selected = placeBadgeStyle == v
            val c = vCol().apply {
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = lp(0, -2, weight = 1f, r = if (v == "laurel") 0 else 8)
                isClickable = true; isFocusable = true
                contentDescription = "place-badge-$label"
                setOnClickListener { placeBadgeStyle = v; rebuildPlaceBadgeRow(); refreshPreview() }
            }
            val ring = FrameLayout(this).apply {
                background = rounded(if (selected) goldTint else fieldBg, 16,
                    if (selected) gold else border, if (selected) 2 else 1)
                layoutParams = lp(dp(64), dp(64))
            }
            badgeBitmapFor("place-$rank-$v")?.let { bmp ->
                ring.addView(ImageView(this).apply {
                    setImageBitmap(bmp); scaleType = ImageView.ScaleType.FIT_CENTER
                    layoutParams = FrameLayout.LayoutParams(dp(54), dp(54), Gravity.CENTER)
                })
            }
            c.addView(ring)
            c.addView(tv(label, 11f, if (selected) navy else muted, selected).apply {
                gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0); maxLines = 1
            })
            placeBadgeRow.addView(c)
        }
    }

    // ---- upload cards with previews ----
    private fun labelledSlider(label: String, valuePct: Int, desc: String,
                               enabled: Boolean = true, onChange: (Int) -> Unit): LinearLayout {
        val wrap = vCol().apply { setPadding(0, dp(8), 0, 0) }
        val head = hRow()
        head.addView(tv(label, 13f, navy, true).apply { layoutParams = lp(0, -2, weight = 1f) })
        val value = pill("$valuePct%", if (enabled) navy else 0xFFEAECF0.toInt(),
            if (enabled) Color.WHITE else 0xFF475467.toInt())
        head.addView(value)
        wrap.addView(head)
        wrap.addView(SeekBar(this).apply {
            max = 100; progress = valuePct.coerceIn(0, 100); isEnabled = enabled
            contentDescription = desc
            progressTintList = ColorStateList.valueOf(goldDeep)
            progressBackgroundTintList = ColorStateList.valueOf(0xFFD0D5DD.toInt())
            thumbTintList = ColorStateList.valueOf(navy)
            layoutParams = lp(-1, dp(44))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, v: Int, fromUser: Boolean) {
                    value.text = "$v%"
                    if (fromUser) { onChange(v); refreshPreviewDebounced() }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) { refreshPreview() }
            })
        })
        return wrap
    }

    private fun rebuildUploads() {
        if (!::uploadCol.isInitialized) return
        uploadCol.removeAllViews()
        // ---- multiple organization logos, each independently placed ----
        val logoHead = hRow().apply { setPadding(0, dp(10), 0, dp(4)) }
        val logoTexts = vCol().apply { layoutParams = lp(0, -2, weight = 1f) }
        logoTexts.addView(tv("Organization logos", 15f, navy, true))
        logoTexts.addView(tv(
            if (logos.isEmpty()) "Add one or more logos — partner, sponsor, institute…"
            else "${logos.size} logo${if (logos.size == 1) "" else "s"} · drag sliders to place each one",
            12f, muted, lineMul = 1.35f).apply { setPadding(0, dp(3), 0, 0) })
        logoHead.addView(logoTexts)
        logoHead.addView(pill("${logos.size}/6", goldTint, goldDeep))
        uploadCol.addView(logoHead)
        logos.forEachIndexed { idx, item ->
            val cardBox = vCol().apply {
                background = rounded(fieldBg, 14, border)
                setPadding(dp(12), dp(10), dp(12), dp(12))
                layoutParams = lp(-1, -2, t = 8)
            }
            val row = hRow()
            val thumbBox = FrameLayout(this).apply {
                background = rounded(Color.WHITE, 12, border)
                layoutParams = lp(dp(54), dp(54), r = 11)
            }
            thumbBox.addView(ImageView(this).apply {
                setImageBitmap(item.bitmap); scaleType = ImageView.ScaleType.FIT_CENTER
                setPadding(dp(4), dp(4), dp(4), dp(4))
                layoutParams = FrameLayout.LayoutParams(-1, -1)
            })
            row.addView(thumbBox)
            val texts = vCol().apply { layoutParams = lp(0, -2, weight = 1f) }
            texts.addView(tv("Logo ${idx + 1}", 14.5f, navy, true))
            texts.addView(tv(item.name, 12f, green).apply {
                setPadding(0, dp(3), 0, 0); maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.MIDDLE
            })
            row.addView(texts)
            row.addView(appBtn("Remove", null, BtnStyle.DANGER, small = true) {
                logos.removeAt(idx)
                uploadStatus.text = "Logo ${idx + 1} removed"
                rebuildUploads(); refreshPreview()
            }.apply { minimumWidth = dp(104); layoutParams = lp(dp(104), dp(48)) })
            cardBox.addView(row)
            cardBox.addView(labelledSlider("Horizontal position", (item.x * 100).toInt(),
                "logo-${idx + 1}-x") { v -> item.x = v / 100f })
            cardBox.addView(labelledSlider("Vertical position", (item.y * 100).toInt(),
                "logo-${idx + 1}-y") { v -> item.y = v / 100f })
            cardBox.addView(labelledSlider("Logo size",
                (((item.size - 0.04f) / 0.41f) * 100).toInt(), "logo-${idx + 1}-size") { v ->
                item.size = 0.04f + (v / 100f) * 0.41f
            })
            val posRow = hRow().apply { setPadding(0, dp(10), 0, 0) }
            val presets = listOf(
                "Left" to (0.16f to 0.11f), "Mid" to (0.50f to 0.11f),
                "Right" to (0.84f to 0.11f), "Base" to (0.50f to 0.88f))
            presets.forEachIndexed { pi, (label, pos) ->
                val active = kotlin.math.abs(item.x - pos.first) < 0.01f &&
                    kotlin.math.abs(item.y - pos.second) < 0.01f
                posRow.addView(appBtn(label, null,
                    if (active) BtnStyle.PRIMARY else BtnStyle.SECONDARY, small = true) {
                    item.x = pos.first; item.y = pos.second
                    rebuildUploads(); refreshPreview()
                }.apply {
                    layoutParams = lp(0, dp(48), weight = 1f,
                        l = if (pi == 0) 0 else 4, r = if (pi == presets.lastIndex) 0 else 4)
                })
            }
            cardBox.addView(posRow)
            cardBox.addView(appBtn(
                if (item.plate) "White plate: ON" else "White plate: OFF", null,
                if (item.plate) BtnStyle.TONAL else BtnStyle.SECONDARY, small = true) {
                item.plate = !item.plate
                rebuildUploads(); refreshPreview()
            }.apply { layoutParams = lp(-1, dp(48), t = 8) })
            uploadCol.addView(cardBox)
        }
        uploadCol.addView(appBtn(
            if (logos.isEmpty()) "Add organization logo" else "Add another logo",
            "upload", BtnStyle.PRIMARY, enabled = logos.size < 6) { pick(101, "image/*") }
            .apply { layoutParams = lp(-1, dp(54), t = 12) })
        if (logos.size >= 6) uploadCol.addView(tv("Maximum 6 logos reached.",
            12f, muted, true).apply { setPadding(0, dp(8), 0, 0) })
        uploadCol.addView(View(this).apply {
            setBackgroundColor(border); layoutParams = lp(-1, 1, t = 16, b = 2)
        })
        uploadCol.addView(uploadCard("signature", "Signature 1", "PNG only · transparent is best",
            sig1, sig1Name, 102, "image/png") { sig1 = null; sig1Name = "" })
        uploadCol.addView(View(this).apply {
            setBackgroundColor(border); layoutParams = lp(-1, 1, l = 70)
        })
        uploadCol.addView(uploadCard("signature", "Signature 2", "PNG only · optional second signatory",
            sig2, sig2Name, 103, "image/png") { sig2 = null; sig2Name = "" })
        if (logos.isNotEmpty() || sig1 != null || sig2 != null || bgImage != null) {
            val clear = appBtn("Remove all images", null, BtnStyle.DANGER, small = true) {
                logos.clear(); sig1 = null; sig2 = null; bgImage = null; bgName = ""
                sig1Name = ""; sig2Name = ""
                bgFocalX = 0.5f; bgFocalY = 0.5f; bgZoom = 1f
                rebuildBgControls()
                uploadStatus.text = "Images removed"
                rebuildUploads(); refreshPreview()
            }.apply { layoutParams = lp(-1, dp(48), t = 14) }
            uploadCol.addView(clear)
        }
    }

    private fun uploadCard(icon: String, title: String, hint: String, bmp: Bitmap?,
                           fileName: String, code: Int, mime: String,
                           onRemove: () -> Unit): LinearLayout {
        val row = hRow().apply {
            setPadding(0, dp(12), 0, dp(12))
            layoutParams = lp(-1, -2)
        }
        // thumbnail / placeholder
        val thumbBox = FrameLayout(this).apply {
            background = rounded(Color.WHITE, 12, border)
            layoutParams = lp(dp(58), dp(58), r = 12)
        }
        if (bmp != null) {
            thumbBox.addView(ImageView(this).apply {
                setImageBitmap(bmp); scaleType = ImageView.ScaleType.FIT_CENTER
                setPadding(dp(4), dp(4), dp(4), dp(4))
                layoutParams = FrameLayout.LayoutParams(-1, -1)
            })
        } else {
            thumbBox.addView(IconView(this, icon, faint, dp(26)).apply {
                layoutParams = FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER)
            })
        }
        row.addView(thumbBox)
        val texts = vCol().apply { layoutParams = lp(0, -2, weight = 1f) }
        texts.addView(tv(title, 14.5f, navy, true))
        texts.addView(tv(if (bmp != null && fileName.isNotBlank()) fileName else hint,
            12f, if (bmp != null) green else muted).apply {
            setPadding(0, dp(3), 0, 0); maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.MIDDLE
        })
        if (bmp != null) texts.addView(tv("Tap Replace to change it", 11f, faint)
            .apply { setPadding(0, dp(2), 0, 0) })
        row.addView(texts)
        val actions = vCol().apply { gravity = Gravity.END }
        actions.addView(appBtn(if (bmp != null) "Replace" else "Upload", "upload",
            BtnStyle.PRIMARY, small = true) { pick(code, mime) }
            .apply { minimumWidth = dp(134); layoutParams = lp(dp(134), dp(48)) })
        if (bmp != null) actions.addView(appBtn("Remove", null, BtnStyle.DANGER, small = true) {
            onRemove(); uploadStatus.text = "$title removed"
            rebuildUploads(); refreshPreview()
        }.apply { minimumWidth = dp(134); layoutParams = lp(dp(134), dp(48), t = 8) })
        row.addView(actions)
        return row
    }

    // ---- background image + opacity ----
    private fun rebuildBgControls() {
        if (!::bgCol.isInitialized) return
        bgCol.removeAllViews()
        val row = hRow().apply { setPadding(0, dp(8), 0, dp(4)) }
        val thumbBox = FrameLayout(this).apply {
            background = rounded(Color.WHITE, 12, border)
            layoutParams = lp(dp(72), dp(52), r = 12)
        }
        if (bgImage != null) {
            thumbBox.addView(ImageView(this).apply {
                setImageBitmap(bgImage); scaleType = ImageView.ScaleType.CENTER_CROP
                alpha = 0.35f + bgOpacity * 0.65f
                clipRounded(this, 12)
                layoutParams = FrameLayout.LayoutParams(-1, -1)
            })
        } else {
            thumbBox.addView(IconView(this, "image", faint, dp(26)).apply {
                layoutParams = FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER)
            })
        }
        row.addView(thumbBox)
        val texts = vCol().apply { layoutParams = lp(0, -2, weight = 1f) }
        texts.addView(tv(if (bgImage != null) "Background applied" else "No background image",
            14.5f, navy, true))
        texts.addView(tv(if (bgImage != null && bgName.isNotBlank()) bgName
            else "Any image · fills the certificate, centre-cropped",
            12f, if (bgImage != null) green else muted).apply {
            setPadding(0, dp(3), 0, 0); maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.MIDDLE
        })
        row.addView(texts)
        val actions = vCol().apply { gravity = Gravity.END }
        actions.addView(appBtn(if (bgImage != null) "Replace" else "Upload", "upload",
            BtnStyle.PRIMARY, small = true) { pick(105, "image/*") }
            .apply { minimumWidth = dp(134); layoutParams = lp(dp(134), dp(48)) })
        if (bgImage != null) actions.addView(appBtn("Remove", null, BtnStyle.DANGER, small = true) {
            bgImage = null; bgName = ""
            bgFocalX = 0.5f; bgFocalY = 0.5f; bgZoom = 1f
            uploadStatus.text = "Background image removed"
            rebuildBgControls(); rebuildUploads(); refreshPreview()
        }.apply { minimumWidth = dp(134); layoutParams = lp(dp(134), dp(48), t = 8) })
        row.addView(actions)
        bgCol.addView(row)

        // opacity slider (enabled once an image is chosen)
        val pct = (bgOpacity * 100).toInt()
        val sliderHead = hRow().apply { setPadding(0, dp(14), 0, dp(2)) }
        sliderHead.addView(tv("Background opacity", 14f, navy, true)
            .apply { layoutParams = lp(0, -2, weight = 1f) })
        val pctLabel = pill("$pct%", if (bgImage != null) navy else 0xFFEAECF0.toInt(),
            if (bgImage != null) Color.WHITE else 0xFF475467.toInt())
        pctLabel.contentDescription = "bg-opacity-value"
        sliderHead.addView(pctLabel)
        bgCol.addView(sliderHead)
        val seek = SeekBar(this).apply {
            max = 100; progress = pct
            isEnabled = bgImage != null
            contentDescription = "bg-opacity-slider"
            progressTintList = ColorStateList.valueOf(goldDeep)
            progressBackgroundTintList = ColorStateList.valueOf(0xFFD0D5DD.toInt())
            thumbTintList = ColorStateList.valueOf(navy)
            layoutParams = lp(-1, dp(48))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, v: Int, fromUser: Boolean) {
                    bgOpacity = v / 100f
                    pctLabel.text = "$v%"
                    if (fromUser) refreshPreviewDebounced()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) { refreshPreview() }
            })
        }
        bgCol.addView(seek)
        val scale = hRow()
        scale.addView(tv("0% invisible", 11.5f, muted, true)
            .apply { layoutParams = lp(0, -2, weight = 1f) })
        scale.addView(tv("100% full photo", 11.5f, muted, true))
        bgCol.addView(scale)
        // quick presets
        val presets = hRow().apply { setPadding(0, dp(12), 0, dp(2)) }
        listOf(10, 25, 40, 60, 85).forEachIndexed { i, v ->
            val active = bgImage != null && pct == v
            presets.addView(appBtn("$v%", null,
                if (active) BtnStyle.PRIMARY else BtnStyle.SECONDARY,
                enabled = bgImage != null, small = true) {
                bgOpacity = v / 100f; rebuildBgControls(); refreshPreview()
            }.apply {
                layoutParams = lp(0, dp(48), weight = 1f,
                    l = if (i == 0) 0 else 4, r = if (i == 4) 0 else 4)
            })
        }
        bgCol.addView(presets)
        // ---- background position / zoom ----
        bgCol.addView(eyebrow("Background position", muted).apply { setPadding(0, dp(18), 0, dp(2)) })
        bgCol.addView(tv("Drag the live preview to pan, pinch to zoom — or use these sliders.",
            12.5f, muted, lineMul = 1.4f))
        bgCol.addView(labelledSlider("Horizontal position", (bgFocalX * 100).toInt(),
            "bg-position-x", enabled = bgImage != null) { v -> bgFocalX = v / 100f })
        bgCol.addView(labelledSlider("Vertical position", (bgFocalY * 100).toInt(),
            "bg-position-y", enabled = bgImage != null) { v -> bgFocalY = v / 100f })
        bgCol.addView(labelledSlider("Background zoom",
            (((bgZoom - 1f) / 2f) * 100).toInt(), "bg-zoom",
            enabled = bgImage != null) { v -> bgZoom = 1f + (v / 100f) * 2f })
        val bgPosRow = hRow().apply { setPadding(0, dp(10), 0, dp(2)) }
        listOf("Left" to 0, "Centre" to 50, "Right" to 100).forEachIndexed { i, (label, v) ->
            bgPosRow.addView(appBtn(label, null,
                if (bgImage != null && (bgFocalX * 100).toInt() == v) BtnStyle.PRIMARY
                else BtnStyle.SECONDARY, enabled = bgImage != null, small = true) {
                bgFocalX = v / 100f; rebuildBgControls(); refreshPreview()
            }.apply {
                layoutParams = lp(0, dp(48), weight = 1f,
                    l = if (i == 0) 0 else 4, r = if (i == 2) 0 else 4)
            })
        }
        bgCol.addView(bgPosRow)
        bgCol.addView(appBtn("Reset background position", null, BtnStyle.SECONDARY,
            enabled = bgImage != null, small = true) {
            bgFocalX = 0.5f; bgFocalY = 0.5f; bgZoom = 1f
            rebuildBgControls(); refreshPreview()
        }.apply { layoutParams = lp(-1, dp(48), t = 8) })
        if (bgImage == null) bgCol.addView(tv(
            "Upload an image to enable opacity and position controls. 20–35% keeps text readable on most photos.",
            12f, muted, lineMul = 1.4f).apply { setPadding(0, dp(10), 0, 0) })
    }

    // ================= BATCH =================
    private fun buildBatch(): View {
        val col = vCol().apply { setPadding(0, dp(4), 0, dp(26)) }
        screenTitle(col, "Batch certificates", "Whole class, one file",
            "Upload an Excel or CSV list and generate every certificate at once — " +
            "using your current template, wording, logo and signatures.")

        // current design strip
        val designStrip = card(padH = 16, padV = 12)
        val dsRow = hRow()
        batchDesignThumb = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            background = rounded(0xFFF1ECDD.toInt(), 8, border)
            clipRounded(this, 8)
            layoutParams = lp(dp(84), dp(59), r = 13)
        }
        dsRow.addView(batchDesignThumb)
        val dsTexts = vCol().apply { layoutParams = lp(0, -2, weight = 1f) }
        dsTexts.addView(eyebrow("Batch will use", muted))
        batchDesignLabel = tv("", 15f, navy, true).apply { setPadding(0, dp(4), 0, 0) }
        dsTexts.addView(batchDesignLabel)
        dsTexts.addView(tv("Font, accent, badge, background position, logos & signatures from the Editor",
            12f, muted, lineMul = 1.35f).apply { setPadding(0, dp(3), 0, 0) })
        dsRow.addView(dsTexts)
        dsRow.addView(appBtn("Change", "grid", BtnStyle.TONAL, small = true) { showScreen(1) })
        designStrip.addView(dsRow)
        col.addView(designStrip)

        // format card
        val format = card()
        sectionHead(format, "File format", "Columns your file needs",
            "First row is the header. Keep the names exactly as shown and do not merge cells.")
        val chips = vCol().apply { setPadding(0, dp(14), 0, 0) }
        val columns = listOf(
            "name" to true, "course" to false, "achievement" to false,
            "date" to false, "certificate_id" to false,
            "signatory_name" to false, "signatory_title" to false,
            "email" to false, "template" to false, "logo" to false,
            "expiry_date" to false, "position" to false, "badge" to false)
        columns.chunked(3).forEach { group ->
            val r = hRow().apply { setPadding(0, 0, 0, dp(8)) }
            group.forEach { (name, required) ->
                val chip = hRow(Gravity.CENTER).apply {
                    background = rounded(if (required) navy else fieldBg, 10,
                        if (required) navy else border)
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                    layoutParams = lp(-2, -2, r = 8)
                }
                chip.addView(tv(name, 12f, if (required) Color.WHITE else navy, true).apply {
                    typeface = Typeface.MONOSPACE
                })
                if (required) chip.addView(tv("REQUIRED", 8.5f, gold, true, spacing = 0.08f)
                    .apply { setPadding(dp(7), 0, 0, 0) })
                r.addView(chip)
            }
            chips.addView(r)
        }
        format.addView(chips)
        listOf(
            "One row = one certificate. Only name is required.",
            "Empty cells fall back to the values in the Editor.",
            "Works with .xlsx and .csv files.",
            "template = template name or number (1-40) per row. logo = logo number (1-6) or none.",
            "email enables per-person WhatsApp/email sharing. Blank certificate_id gets a unique auto ID.",
            "position = 1, 2 or 3 for 1st/2nd/3rd place certificates. badge = rosette, medal, shield or laurel."
        ).forEach { rule ->
            val r = hRow(Gravity.TOP).apply { setPadding(0, dp(7), 0, 0) }
            r.addView(IconView(this, "check", green, dp(16)).apply {
                layoutParams = lp(dp(16), dp(16), r = 9, t = 1)
            })
            r.addView(tv(rule, 13.5f, ink, lineMul = 1.4f).apply {
                layoutParams = lp(0, -2, weight = 1f)
            })
            format.addView(r)
        }
        format.addView(divider())
        format.addView(eyebrow("Start from the demo file", muted).apply { setPadding(0, 0, 0, dp(10)) })
        val demoRow = hRow()
        demoRow.addView(demoCard("table", "Demo Excel", ".xlsx · 3 sample rows") {
            saveAsset("CertificateMitra-demo-batch.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
        }.apply { layoutParams = lp(0, -2, weight = 1f, r = 12) })
        demoRow.addView(View(this).apply {
            setBackgroundColor(border); layoutParams = lp(1, dp(92))
        })
        demoRow.addView(demoCard("file", "Demo CSV", ".csv · 3 sample rows") {
            saveAsset("CertificateMitra-demo-batch.csv", "text/csv")
        }.apply { layoutParams = lp(0, -2, weight = 1f, l = 12) })
        format.addView(demoRow)
        col.addView(format)

        // upload dropzone
        val drop = vCol().apply {
            gravity = Gravity.CENTER_HORIZONTAL
            background = rounded(goldTint, 20, gold, 2)
            setPadding(dp(20), dp(24), dp(20), dp(24))
            layoutParams = lp(-1, -2, l = 16, t = 8, r = 16, b = 8)
            isClickable = true; isFocusable = true
            contentDescription = "batch-upload"
            setOnClickListener { pick(104, "*/*") }
        }
        drop.addView(iconCircle("upload", navy, gold, 56, 26))
        drop.addView(tv("Upload Excel / CSV", 17f, navy, true).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(14), 0, 0)
        })
        drop.addView(tv("Tap to choose your filled demo file\n.xlsx or .csv from this device",
            13f, muted, lineMul = 1.45f).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0)
        })
        drop.addView(appBtn("Choose file", "upload", BtnStyle.PRIMARY) { pick(104, "*/*") }
            .apply { layoutParams = lp(-1, dp(54), t = 18) })
        col.addView(drop)

        // loaded summary + rows preview
        batchSummary = vCol()
        col.addView(batchSummary)
        batchListCol = vCol()
        col.addView(batchListCol)

        // actions
        val actionsCard = card()
        sectionHead(actionsCard, "Generate", "Download the batch",
            "ZIP gives one PNG per person. PDF gives a single print-ready file with every certificate.")
        batchActions = vCol().apply { setPadding(0, dp(16), 0, 0) }
        actionsCard.addView(batchActions)
        col.addView(actionsCard)

        col.addView(tv("CertificateMitra v6.0 · Batch files are processed on this device only",
            11.5f, faint).apply {
            gravity = Gravity.CENTER; setPadding(dp(24), dp(14), dp(24), 0)
        })

        rebuildBatch()
        return scrollScreen(col)
    }

    private fun demoCard(icon: String, title: String, sub: String, click: () -> Unit): LinearLayout {
        val c = vCol().apply {
            setPadding(dp(4), dp(6), dp(4), dp(6))
            isClickable = true; isFocusable = true
            contentDescription = title
            setOnClickListener { click() }
        }
        val top = hRow()
        top.addView(iconCircle(icon, goldTint, goldDeep, 40, 20))
        top.addView(View(this).apply { layoutParams = lp(0, 1, weight = 1f) })
        top.addView(IconView(this, "download", faint, dp(18)).apply {
            layoutParams = lp(dp(18), dp(18))
        })
        c.addView(top)
        c.addView(tv(title, 14.5f, navy, true).apply { setPadding(0, dp(11), 0, 0) })
        c.addView(tv(sub, 11.5f, muted).apply { setPadding(0, dp(3), 0, 0) })
        c.addView(appBtn("Download", "download", BtnStyle.TONAL, small = true) { click() }
            .apply { layoutParams = lp(-1, dp(48), t = 12) })
        return c
    }

    private fun rebuildBatch() {
        if (!::batchSummary.isInitialized) return
        batchSummary.removeAllViews()
        batchListCol.removeAllViews()
        batchActions.removeAllViews()

        val loaded = batchRows.isNotEmpty()
        if (loaded) {
            val summary = card(padH = 16, padV = 14)
            val row = hRow()
            row.addView(iconCircle("check", 0xFFE4F3EC.toInt(), green, 46, 22))
            val texts = vCol().apply {
                layoutParams = lp(0, -2, weight = 1f, l = 13)
            }
            texts.addView(tv("${batchRows.size} certificates ready", 16f, navy, true))
            texts.addView(tv(batchFileName, 12.5f, muted).apply {
                setPadding(0, dp(3), 0, 0); maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.MIDDLE
            })
            row.addView(texts)
            row.addView(appBtn("Clear", null, BtnStyle.DANGER, small = true) {
                batchRows = emptyList(); batchFileName = ""; batchWarnings = emptyList()
                rebuildBatch(); toast("Batch cleared")
            })
            summary.addView(row)
            batchSummary.addView(summary)
            val dupText = duplicateSummary()
            if (dupText.isNotBlank() || batchWarnings.isNotEmpty()) {
                val warn = card(padH = 16, padV = 14)
                warn.addView(tv("Check before generating", 15f, red, true))
                if (dupText.isNotBlank()) warn.addView(tv(
                    "Duplicates: $dupText. You will be asked before generating.",
                    13f, ink, lineMul = 1.4f).apply { setPadding(0, dp(6), 0, 0) })
                batchWarnings.forEach { w ->
                    warn.addView(tv(w, 13f, ink, lineMul = 1.4f)
                        .apply { setPadding(0, dp(6), 0, 0) })
                }
                batchSummary.addView(warn)
            }

            // rows preview list
            val listCard = card(padH = 16, padV = 14)
            val head = hRow()
            head.addView(tv("Loaded rows", 15f, navy, true).apply {
                layoutParams = lp(0, -2, weight = 1f)
            })
            head.addView(pill("${batchRows.size} rows", goldTint, goldDeep))
            listCard.addView(head)
            val maxShow = 20
            batchRows.take(maxShow).forEachIndexed { i, r ->
                val name = r["name"].orEmpty()
                val rowItem = hRow().apply { setPadding(0, dp(11), 0, dp(11)) }
                val avatar = FrameLayout(this).apply {
                    background = oval(if (i % 2 == 0) navy else gold)
                    layoutParams = lp(dp(40), dp(40), r = 12)
                }
                val initials = name.split(" ").filter { it.isNotBlank() }
                    .take(2).joinToString("") { it.first().uppercase() }
                    .ifBlank { "?" }
                avatar.addView(tv(initials, 13f,
                    if (i % 2 == 0) Color.WHITE else navy, true).apply {
                    layoutParams = FrameLayout.LayoutParams(-2, -2, Gravity.CENTER)
                })
                rowItem.addView(avatar)
                val texts2 = vCol().apply { layoutParams = lp(0, -2, weight = 1f) }
                texts2.addView(tv(name, 14.5f, ink, true).apply {
                    maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
                })
                val sub = r["course"]?.takeIf { it.isNotBlank() }
                    ?: r["date"]?.takeIf { it.isNotBlank() }
                    ?: "Uses Editor values"
                texts2.addView(tv(sub, 12f, muted).apply {
                    setPadding(0, dp(2), 0, 0); maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                })
                rowItem.addView(texts2)
                r["certificate_id"]?.takeIf { it.isNotBlank() }?.let { id ->
                    rowItem.addView(tv(id, 11f, faint, true).apply {
                        typeface = Typeface.MONOSPACE
                    })
                }
                rowItem.addView(appBtn("Share", "share", BtnStyle.TONAL, small = true) {
                    val item = batchItem(r, 0)
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Share ${item.data.recipient}'s certificate")
                        .setItems(arrayOf("WhatsApp", "Email" +
                            if (item.email.isNotBlank()) " (${item.email})" else "",
                            "Other apps")) { _, which ->
                            shareCert(item, when (which) {
                                0 -> "whatsapp"; 1 -> "email"; else -> "chooser"
                            })
                        }.show()
                }.apply { layoutParams = lp(dp(96), dp(48), l = 8) })
                listCard.addView(rowItem)
                if (i < minOf(batchRows.size, maxShow) - 1)
                    listCard.addView(View(this).apply {
                        setBackgroundColor(border); layoutParams = lp(-1, 1, l = 52)
                    })
            }
            if (batchRows.size > maxShow)
                listCard.addView(tv("+ ${batchRows.size - maxShow} more rows in the file",
                    12.5f, muted, true).apply {
                    gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(2))
                })
            batchListCol.addView(listCard)
        } else {
            val empty = card(padH = 16, padV = 14)
            val row = hRow()
            row.addView(iconCircle("layers", fieldBg, faint, 46, 22))
            val texts = vCol().apply { layoutParams = lp(0, -2, weight = 1f, l = 13) }
            texts.addView(tv("No batch file loaded yet", 15f, navy, true))
            texts.addView(tv("Download a demo above, fill it in, then upload it.",
                12.5f, muted, lineMul = 1.35f).apply { setPadding(0, dp(3), 0, 0) })
            row.addView(texts)
            empty.addView(row)
            batchSummary.addView(empty)
        }

        val zipBtn = primaryBtn(
            if (loaded) "Batch ZIP · ${batchRows.size} PNGs" else "Batch ZIP (PNGs)",
            "archive", goldBtn = true, enabled = loaded) { batchZip() }
        zipBtn.layoutParams = lp(-1, dp(54))
        batchActions.addView(zipBtn)
        val pdfBtn = primaryBtn(
            if (loaded) "Batch PDF · ${batchRows.size} pages" else "Batch PDF",
            "file", enabled = loaded) { batchPdf() }
        pdfBtn.layoutParams = lp(-1, dp(54), t = 10)
        batchActions.addView(pdfBtn)
        if (!loaded) batchActions.addView(tv("Upload a file above to enable these.",
            12f, faint, true).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(10), 0, 0)
        })
    }

    // ================= v4 features =================
    private fun toggleRow(label: String, sub: String, on: Boolean, click: () -> Unit): LinearLayout {
        val row = hRow().apply { setPadding(0, dp(10), 0, dp(10)) }
        val texts = vCol().apply { layoutParams = lp(0, -2, weight = 1f, r = 10) }
        texts.addView(tv(label, 14.5f, navy, true))
        texts.addView(tv(sub, 12f, muted, lineMul = 1.35f).apply { setPadding(0, dp(2), 0, 0) })
        row.addView(texts)
        row.addView(appBtn(if (on) "ON" else "OFF", null,
            if (on) BtnStyle.PRIMARY else BtnStyle.SECONDARY, small = true) { click() }
            .apply { layoutParams = lp(dp(84), dp(48)) })
        return row
    }

    private fun rebuildV4() {
        if (!::v4Col.isInitialized) return
        v4Col.removeAllViews()
        v4Col.addView(toggleRow("QR verification code",
            "Scannable code with ID, name, org, course, date + checksum. Verify in More tab.",
            qrEnabled) { qrEnabled = !qrEnabled; rebuildV4(); refreshPreview() })
        v4Col.addView(toggleRow("Print-ready A4 PDF (bleed + crop marks)",
            "PDF exports get 3mm bleed and crop marks for professional printing.",
            printReady) { printReady = !printReady; rebuildV4() })
        v4Col.addView(toggleRow("Auto certificate ID sequence",
            "Blank batch IDs get unique sequential IDs automatically.",
            autoId) { autoId = !autoId; rebuildV4() })
        v4Col.addView(divider())
        // watermark
        v4Col.addView(eyebrow("Watermark", muted).apply { setPadding(0, 0, 0, dp(7)) })
        val wmField = EditText(this).apply {
            setText(watermarkText); hint = "Watermark text e.g. ORIGINAL / DRAFT"
            textSize = 15f; setTextColor(ink); setHintTextColor(faint)
            setPadding(dp(14), dp(12), dp(14), dp(12)); minHeight = dp(52)
            background = rounded(fieldBg, 12, border)
            contentDescription = "field-watermark"
            addTextChangedListener(object : android.text.TextWatcher {
                override fun afterTextChanged(s: android.text.Editable?) {
                    watermarkText = s?.toString() ?: ""; refreshPreviewDebounced()
                }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        v4Col.addView(wmField)
        val wmRow = hRow().apply { setPadding(0, dp(10), 0, 0) }
        wmRow.addView(appBtn(
            if (watermarkImage == null) "Watermark image" else "Change watermark image",
            "image", BtnStyle.SECONDARY, small = true) { pick(106, "image/*") }
            .apply { layoutParams = lp(0, dp(48), weight = 1f, r = 6) })
        if (watermarkImage != null) wmRow.addView(appBtn("Remove", null, BtnStyle.DANGER, small = true) {
            watermarkImage = null; watermarkName = ""; rebuildV4(); refreshPreview()
        }.apply { layoutParams = lp(0, dp(48), weight = 0.6f, l = 6) })
        v4Col.addView(wmRow)
        if (watermarkName.isNotBlank())
            v4Col.addView(tv(watermarkName, 12f, green, true).apply { setPadding(0, dp(6), 0, 0) })
        v4Col.addView(labelledSlider("Watermark opacity",
            (watermarkOpacity * 100).toInt(), "watermark-opacity") { v ->
            watermarkOpacity = v / 100f
        })
        v4Col.addView(divider())
        // custom font
        v4Col.addView(eyebrow("Custom font (.ttf / .otf)", muted).apply { setPadding(0, 0, 0, dp(7)) })
        val fontRow2 = hRow()
        fontRow2.addView(appBtn(
            if (customFont == null) "Upload custom font" else "Change font",
            "upload", BtnStyle.SECONDARY, small = true) { pick(107, "*/*") }
            .apply { layoutParams = lp(0, dp(48), weight = 1f, r = 6) })
        if (customFont != null) fontRow2.addView(appBtn("Remove font", null, BtnStyle.DANGER, small = true) {
            customFont = null; customFontName = ""
            File(filesDir, "custom-font.bin").delete()
            rebuildV4(); refreshPreview()
        }.apply { layoutParams = lp(0, dp(48), weight = 0.7f, l = 6) })
        v4Col.addView(fontRow2)
        v4Col.addView(tv(
            if (customFont != null) "Using: $customFontName"
            else "Bengali (বাংলা) and Hindi (हिन्दी) font styles are in Step 5 — no upload needed.",
            12f, if (customFont != null) green else muted, customFont != null)
            .apply { setPadding(0, dp(7), 0, 0) })
        v4Col.addView(divider())
        // text position / size per field
        v4Col.addView(eyebrow("Text position & size", muted).apply { setPadding(0, 0, 0, dp(7)) })
        val fieldNames = listOf("recipient" to "Recipient", "title" to "Title",
            "org" to "Organization", "course" to "Course",
            "achievement" to "Achievement", "body" to "Body", "date" to "Date")
        val chipScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false; overScrollMode = View.OVER_SCROLL_NEVER
        }
        val chipRow = hRow()
        for ((key, label) in fieldNames) {
            val selected = adjustField == key
            chipRow.addView(tv(label, 13f, if (selected) Color.WHITE else navy, true).apply {
                background = rounded(if (selected) navy else fieldBg, 24,
                    if (selected) navy else border)
                gravity = Gravity.CENTER; setPadding(dp(15), 0, dp(15), 0)
                layoutParams = lp(-2, dp(44), r = 8)
                isClickable = true; contentDescription = "adjust-$key"
                setOnClickListener { adjustField = key; rebuildV4() }
            })
        }
        chipScroll.addView(chipRow); v4Col.addView(chipScroll)
        val cur = adjusts[adjustField] ?: FieldAdjust()
        v4Col.addView(labelledSlider("Horizontal position",
            ((cur.dx + 0.4f) / 0.8f * 100).toInt(), "adjust-x") { v ->
            val c = adjusts[adjustField] ?: FieldAdjust()
            adjusts[adjustField] = c.copy(dx = v / 100f * 0.8f - 0.4f)
        })
        v4Col.addView(labelledSlider("Vertical position",
            ((cur.dy + 0.4f) / 0.8f * 100).toInt(), "adjust-y") { v ->
            val c = adjusts[adjustField] ?: FieldAdjust()
            adjusts[adjustField] = c.copy(dy = v / 100f * 0.8f - 0.4f)
        })
        v4Col.addView(labelledSlider("Font size",
            ((cur.scale - 0.5f) / 1.5f * 100).toInt(), "adjust-size") { v ->
            val c = adjusts[adjustField] ?: FieldAdjust()
            adjusts[adjustField] = c.copy(scale = 0.5f + v / 100f * 1.5f)
        })
        val adjRow = hRow().apply { setPadding(0, dp(10), 0, 0) }
        adjRow.addView(appBtn(if (dragTextMode) "Drag on preview: ON" else "Drag text on preview",
            "edit", if (dragTextMode) BtnStyle.PRIMARY else BtnStyle.SECONDARY, small = true) {
            dragTextMode = !dragTextMode; rebuildV4()
            toast(if (dragTextMode) "Drag the preview to move the selected text" else "Drag mode off — preview drags background again")
        }.apply { layoutParams = lp(0, dp(48), weight = 1.4f, r = 6) })
        adjRow.addView(appBtn("Reset", null, BtnStyle.TONAL, small = true) {
            adjusts.remove(adjustField); rebuildV4(); refreshPreview()
        }.apply { layoutParams = lp(0, dp(48), weight = 0.6f, l = 6) })
        v4Col.addView(adjRow)
        v4Col.addView(divider())
        // undo / redo + share
        val undoRow = hRow()
        undoRow.addView(appBtn("Undo", null, BtnStyle.SECONDARY, small = true,
            enabled = undoStack.isNotEmpty()) { undo() }
            .apply { layoutParams = lp(0, dp(48), weight = 1f, r = 6) })
        undoRow.addView(appBtn("Redo", null, BtnStyle.SECONDARY, small = true,
            enabled = redoStack.isNotEmpty()) { redo() }
            .apply { layoutParams = lp(0, dp(48), weight = 1f, l = 6) })
        v4Col.addView(undoRow)
        val shareRow = hRow().apply { setPadding(0, dp(10), 0, 0) }
        shareRow.addView(appBtn("Share WhatsApp", "share", BtnStyle.PRIMARY, small = true) {
            shareCert(BatchItem(data(), templateIdx, logoPlacements()), "whatsapp")
        }.apply { layoutParams = lp(0, dp(48), weight = 1f, r = 6) })
        shareRow.addView(appBtn("Share Email", "share", BtnStyle.SECONDARY, small = true) {
            shareCert(BatchItem(data(), templateIdx, logoPlacements()), "email")
        }.apply { layoutParams = lp(0, dp(48), weight = 1f, l = 6) })
        v4Col.addView(shareRow)
    }

    // ---- undo / redo ----
    private var undoCaptureJob: Runnable? = null
    private fun captureUndoDebounced() {
        if (applyingState || fields.isEmpty()) return
        undoCaptureJob?.let { handler.removeCallbacks(it) }
        val job = Runnable {
            if (applyingState) return@Runnable
            val now = try { captureStateJson() } catch (e: Exception) { return@Runnable }
            if (now != lastCapturedState && lastCapturedState.isNotEmpty()) {
                undoStack.add(lastCapturedState)
                if (undoStack.size > 50) undoStack.removeAt(0)
                redoStack.clear()
            }
            lastCapturedState = now
            try { prefs().edit().putString("draft", now).apply() } catch (e: Exception) { }
        }
        undoCaptureJob = job
        handler.postDelayed(job, 700)
    }
    private fun undo() {
        if (undoStack.isEmpty()) { toast("Nothing to undo"); return }
        redoStack.add(captureStateJson())
        val prev = undoStack.removeAt(undoStack.lastIndex)
        applyingState = true
        try { applyStateJson(prev) } finally { applyingState = false }
        lastCapturedState = prev
        rebuildV4(); refreshPreview(); toast("Undone")
    }
    private fun redo() {
        if (redoStack.isEmpty()) { toast("Nothing to redo"); return }
        undoStack.add(captureStateJson())
        val next = redoStack.removeAt(redoStack.lastIndex)
        applyingState = true
        try { applyStateJson(next) } finally { applyingState = false }
        lastCapturedState = next
        rebuildV4(); refreshPreview(); toast("Redone")
    }

    // ---- state JSON (draft / undo / profiles / backup) ----
    private fun captureStateJson(): String {
        val o = JSONObject()
        val f = JSONObject()
        fields.forEach { (k, et) -> f.put(k, et.text?.toString() ?: "") }
        o.put("fields", f)
        o.put("templateIdx", templateIdx); o.put("fontStyle", fontStyle)
        o.put("accent", accent ?: JSONObject.NULL)
        o.put("badgeChoice", badgeChoice ?: JSONObject.NULL)
        o.put("placeBadgeStyle", placeBadgeStyle)
        o.put("bgOpacity", bgOpacity.toDouble()); o.put("bgFocalX", bgFocalX.toDouble())
        o.put("bgFocalY", bgFocalY.toDouble()); o.put("bgZoom", bgZoom.toDouble())
        o.put("qrEnabled", qrEnabled); o.put("printReady", printReady); o.put("autoId", autoId)
        o.put("watermarkText", watermarkText)
        o.put("watermarkOpacity", watermarkOpacity.toDouble())
        o.put("customFontName", customFontName)
        val adj = JSONObject()
        adjusts.forEach { (k, v) -> adj.put(k, JSONArray(listOf(v.dx.toDouble(), v.dy.toDouble(), v.scale.toDouble()))) }
        o.put("adjusts", adj)
        val lg = JSONArray()
        logos.forEach { item ->
            lg.put(JSONObject().put("name", item.name).put("x", item.x.toDouble())
                .put("y", item.y.toDouble()).put("size", item.size.toDouble())
                .put("plate", item.plate))
        }
        o.put("logos", lg)
        o.put("sig1Name", sig1Name); o.put("sig2Name", sig2Name); o.put("bgName", bgName)
        return o.toString()
    }

    private fun applyStateJson(raw: String) {
        val o = JSONObject(raw)
        val wasApplying = applyingState; applyingState = true
        try {
            val f = o.optJSONObject("fields")
            if (f != null) fields.forEach { (k, et) ->
                if (f.has(k)) et.setText(f.optString(k))
            }
            templateIdx = o.optInt("templateIdx", templateIdx).coerceIn(0, Templates.all.lastIndex)
            fontStyle = o.optInt("fontStyle", fontStyle).coerceIn(0, 5)
            accent = if (o.isNull("accent")) null else o.optInt("accent")
            badgeChoice = if (o.isNull("badgeChoice")) null else o.optString("badgeChoice").ifBlank { null }
            placeBadgeStyle = o.optString("placeBadgeStyle", "rosette")
                .takeIf { it in listOf("rosette", "medal", "shield", "laurel") } ?: "rosette"
            bgOpacity = o.optDouble("bgOpacity", bgOpacity.toDouble()).toFloat().coerceIn(0f, 1f)
            bgFocalX = o.optDouble("bgFocalX", 0.5).toFloat().coerceIn(0f, 1f)
            bgFocalY = o.optDouble("bgFocalY", 0.5).toFloat().coerceIn(0f, 1f)
            bgZoom = o.optDouble("bgZoom", 1.0).toFloat().coerceIn(1f, 3f)
            qrEnabled = o.optBoolean("qrEnabled", qrEnabled)
            printReady = o.optBoolean("printReady", printReady)
            autoId = o.optBoolean("autoId", autoId)
            watermarkText = o.optString("watermarkText", watermarkText)
            watermarkOpacity = o.optDouble("watermarkOpacity", 0.14).toFloat().coerceIn(0f, 0.6f)
            adjusts.clear()
            o.optJSONObject("adjusts")?.let { adj ->
                adj.keys().forEach { k ->
                    val a = adj.optJSONArray(k)
                    if (a != null && a.length() >= 3) adjusts[k] = FieldAdjust(
                        a.optDouble(0).toFloat(), a.optDouble(1).toFloat(), a.optDouble(2, 1.0).toFloat())
                }
            }
            // logo placements (bitmaps restored separately for profiles)
            val lg = o.optJSONArray("logos")
            if (lg != null) for (i in 0 until minOf(lg.length(), logos.size)) {
                val item = lg.optJSONObject(i) ?: continue
                logos[i].x = item.optDouble("x", logos[i].x.toDouble()).toFloat()
                logos[i].y = item.optDouble("y", logos[i].y.toDouble()).toFloat()
                logos[i].size = item.optDouble("size", logos[i].size.toDouble()).toFloat()
                logos[i].plate = item.optBoolean("plate", logos[i].plate)
            }
        } finally { applyingState = wasApplying }
        if (::fontRow.isInitialized) rebuildFontRow()
        if (::accentRow.isInitialized) rebuildAccentRow()
        if (::badgeRow.isInitialized) rebuildBadgeRow()
        if (::positionRow.isInitialized) rebuildPositionRow()
        if (::placeBadgeRow.isInitialized) rebuildPlaceBadgeRow()
        if (::bgCol.isInitialized) rebuildBgControls()
        if (::uploadCol.isInitialized) rebuildUploads()
        if (::v4Col.isInitialized) rebuildV4()
        rebuildFeatured(); rebuildTemplateGrid()
    }

    // ---- auto ID sequence ----
    private fun nextAutoId(): String {
        val p = prefs()
        val next = p.getInt("idSeq", 0) + 1
        p.edit().putInt("idSeq", next).apply()
        val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        return "CM-$year-%03d".format(next)
    }
    private fun peekAutoId(offset: Int): String {
        val next = prefs().getInt("idSeq", 0) + 1 + offset
        val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        return "CM-$year-%03d".format(next)
    }
    private fun commitAutoIds(count: Int) {
        if (count > 0) prefs().edit()
            .putInt("idSeq", prefs().getInt("idSeq", 0) + count).apply()
    }

    // ---- share (WhatsApp / email / chooser) ----
    private fun shareCert(item: BatchItem, channel: String) {
        toast("Preparing certificate…")
        val snap = snapshotRenderer()
        renderExecutor.execute {
            try {
                val bmp = snap(item, 1754, 1240)
                val dir = File(filesDir, "shared").apply { mkdirs() }
                val file = File(dir, "${safe(item.data.recipient)}-certificate.png")
                file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bmp.recycle()
                val uri = Uri.parse("content://com.certificatemintra.app.share/${file.name}")
                runOnUiThread {
                    recordHistory(listOf(item))
                    val text = "Certificate for ${item.data.recipient} — ${item.data.course} (${item.data.certId})"
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TEXT, text)
                        putExtra(Intent.EXTRA_SUBJECT, "Your certificate — ${item.data.org}")
                        if (item.email.isNotBlank())
                            putExtra(Intent.EXTRA_EMAIL, arrayOf(item.email))
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    try {
                        when (channel) {
                            "whatsapp" -> {
                                intent.setPackage("com.whatsapp")
                                startActivity(intent)
                            }
                            "email" -> startActivity(Intent.createChooser(intent, "Send certificate by email"))
                            else -> startActivity(Intent.createChooser(intent, "Share certificate"))
                        }
                    } catch (e: Exception) {
                        intent.setPackage(null)
                        try { startActivity(Intent.createChooser(intent, "Share certificate")) }
                        catch (e2: Exception) { toast("No app found to share with") }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { toast("Share failed: ${e.message}") }
            }
        }
    }

    // ---- history ----
    private fun historyFile() = File(filesDir, "history.json")
    private fun readHistory(): JSONArray = try {
        if (historyFile().exists()) JSONArray(historyFile().readText()) else JSONArray()
    } catch (e: Exception) { JSONArray() }

    private fun recordHistory(items: List<BatchItem>) {
        if (items.isEmpty()) return
        renderExecutor.execute {
            try {
                val dir = File(filesDir, "history").apply { mkdirs() }
                val arr = readHistory()
                val snap = snapshotRenderer()
                for (item in items.take(50)) {
                    val id = System.currentTimeMillis().toString() + "-" +
                        (0..9999).random()
                    val bmp = snap(item, 1052, 744)
                    File(dir, "$id.png").outputStream().use {
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                    bmp.recycle()
                    val o = JSONObject()
                    o.put("id", id); o.put("when", System.currentTimeMillis())
                    o.put("recipient", item.data.recipient); o.put("org", item.data.org)
                    o.put("course", item.data.course); o.put("date", item.data.date)
                    o.put("certId", item.data.certId); o.put("title", item.data.title)
                    o.put("achievement", item.data.achievement)
                    o.put("template", Templates.all[item.templateIdx.coerceIn(0, Templates.all.lastIndex)].name)
                    o.put("check", checksum(item.data))
                    // newest first
                    val next = JSONArray(); next.put(o)
                    for (i in 0 until arr.length()) next.put(arr.get(i))
                    while (next.length() > 100) {
                        val old = next.optJSONObject(next.length() - 1)
                        old?.optString("id")?.let { File(dir, "$it.png").delete() }
                        next.remove(next.length() - 1)
                    }
                    historyFile().writeText(next.toString())
                    // refresh arr for next item
                    arr.put(o)
                }
                runOnUiThread { if (screen == 4) rebuildMore() }
            } catch (e: Exception) { /* history is best-effort */ }
        }
    }

    // ---- profiles ----
    private fun profilesDir() = File(filesDir, "profiles").apply { mkdirs() }
    private fun listProfiles(): List<JSONObject> {
        val out = mutableListOf<JSONObject>()
        profilesDir().listFiles()?.filter { it.isDirectory }?.forEach { dir ->
            try {
                val meta = File(dir, "profile.json")
                if (meta.exists()) out.add(JSONObject(meta.readText()).put("dir", dir.name))
            } catch (e: Exception) { }
        }
        return out.sortedByDescending { it.optLong("when") }
    }
    private fun saveBitmapPng(bmp: Bitmap?, file: File) {
        if (bmp == null) { file.delete(); return }
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    private fun saveProfile(name: String) {
        val id = System.currentTimeMillis().toString()
        val dir = File(profilesDir(), id).apply { mkdirs() }
        logos.forEachIndexed { i, item -> saveBitmapPng(item.bitmap, File(dir, "logo$i.png")) }
        saveBitmapPng(sig1, File(dir, "sig1.png")); saveBitmapPng(sig2, File(dir, "sig2.png"))
        saveBitmapPng(bgImage, File(dir, "bg.png"))
        saveBitmapPng(watermarkImage, File(dir, "watermark.png"))
        val fontFile = File(filesDir, "custom-font.bin")
        if (customFont != null && fontFile.exists())
            fontFile.copyTo(File(dir, "font.bin"), overwrite = true)
        val meta = JSONObject()
        meta.put("name", name.ifBlank { data().org.ifBlank { "Organization profile" } })
        meta.put("when", System.currentTimeMillis())
        meta.put("state", JSONObject(captureStateJson()))
        meta.put("logoCount", logos.size)
        meta.put("logoNames", JSONArray(logos.map { it.name }))
        meta.put("sig1Name", sig1Name); meta.put("sig2Name", sig2Name)
        meta.put("bgName", bgName); meta.put("watermarkName", watermarkName)
        meta.put("customFontName", customFontName)
        File(dir, "profile.json").writeText(meta.toString())
        toast("Profile saved: ${meta.optString("name")}")
        rebuildMore()
    }
    private fun loadProfile(meta: JSONObject) {
        val dir = File(profilesDir(), meta.optString("dir"))
        fun bmp(name: String): Bitmap? {
            val f = File(dir, name)
            return if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
        }
        logos.clear()
        val names = meta.optJSONArray("logoNames")
        for (i in 0 until meta.optInt("logoCount", 0)) {
            val b = bmp("logo$i.png") ?: continue
            logos.add(LogoItem(b, names?.optString(i) ?: "logo${i + 1}.png", 0.5f, 0.11f, 0.16f))
        }
        sig1 = bmp("sig1.png"); sig2 = bmp("sig2.png")
        sig1Name = meta.optString("sig1Name"); sig2Name = meta.optString("sig2Name")
        bgImage = bmp("bg.png"); bgName = meta.optString("bgName")
        watermarkImage = bmp("watermark.png"); watermarkName = meta.optString("watermarkName")
        val font = File(dir, "font.bin")
        if (font.exists()) {
            font.copyTo(File(filesDir, "custom-font.bin"), overwrite = true)
            customFontName = meta.optString("customFontName")
            loadCustomFontFromDisk()
        }
        meta.optJSONObject("state")?.let { applyStateJson(it.toString()) }
        rebuildUploads(); rebuildBgControls(); rebuildV4(); refreshPreview()
        toast("Profile loaded: ${meta.optString("name")}")
        showScreen(2)
    }
    private fun loadCustomFontFromDisk() {
        val f = File(filesDir, "custom-font.bin")
        if (f.exists() && f.length() > 0) {
            try {
                customFont = Typeface.createFromFile(f)
                if (customFontName.isBlank())
                    customFontName = prefs().getString("customFontName", "") ?: ""
            } catch (e: Exception) { customFont = null }
        }
    }

    // ---- backup / restore ----
    private fun exportBackup() {
        saveFile("CertificateMitra-backup.json", "application/json") { out, _, _ ->
            val root = JSONObject()
            root.put("app", "CertificateMitra"); root.put("version", 4)
            root.put("draft", JSONObject(captureStateJson()))
            root.put("idSeq", prefs().getInt("idSeq", 0))
            root.put("favourites", prefs().getString("favourites", ""))
            root.put("recent", prefs().getString("recent", ""))
            val profiles = JSONArray()
            listProfiles().forEach { meta ->
                val dir = File(profilesDir(), meta.optString("dir"))
                val entry = JSONObject(meta.toString())
                val files = JSONObject()
                dir.listFiles()?.forEach { f ->
                    if (f.isFile && f.length() < 8 * 1024 * 1024)
                        files.put(f.name, android.util.Base64.encodeToString(
                            f.readBytes(), android.util.Base64.NO_WRAP))
                }
                entry.put("files", files); profiles.put(entry)
            }
            root.put("profiles", profiles)
            root.put("history", readHistory())
            out.write(root.toString().toByteArray(Charsets.UTF_8))
        }
    }
    private fun importBackup(bytes: ByteArray) {
        val root = JSONObject(String(bytes, Charsets.UTF_8))
        if (root.optString("app") != "CertificateMitra")
            throw IllegalArgumentException("Not a CertificateMitra backup file")
        prefs().edit()
            .putInt("idSeq", root.optInt("idSeq", prefs().getInt("idSeq", 0)))
            .putString("favourites", root.optString("favourites", ""))
            .putString("recent", root.optString("recent", "")).apply()
        val profiles = root.optJSONArray("profiles")
        var restored = 0
        if (profiles != null) for (i in 0 until profiles.length()) {
            val entry = profiles.optJSONObject(i) ?: continue
            val dirName = entry.optString("dir").ifBlank { System.currentTimeMillis().toString() + i }
                .replace(Regex("[^A-Za-z0-9_-]"), "")
            val dir = File(profilesDir(), dirName).apply { mkdirs() }
            val files = entry.optJSONObject("files")
            files?.keys()?.forEach { name ->
                val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "")
                if (safeName.isNotBlank())
                    File(dir, safeName).writeBytes(android.util.Base64.decode(
                        files.optString(name), android.util.Base64.DEFAULT))
            }
            entry.remove("files")
            File(dir, "profile.json").writeText(entry.toString())
            restored++
        }
        root.optJSONArray("history")?.let { historyFile().writeText(it.toString()) }
        root.optJSONObject("draft")?.let { applyStateJson(it.toString()) }
        rebuildMore(); refreshPreview()
        toast("Backup restored: $restored profile(s)")
    }

    // ---- verify ----
    private fun verifyInput(raw: String): String {
        val text = raw.trim()
        if (text.isEmpty()) return "Paste the QR text or type a certificate ID."
        val fieldsMap = mutableMapOf<String, String>()
        text.lineSequence().forEach { line ->
            val idx = line.indexOf(':')
            if (idx > 0) fieldsMap[line.substring(0, idx).trim().lowercase()] =
                line.substring(idx + 1).trim()
        }
        val id = fieldsMap["id"] ?: text
        val arr = readHistory()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("certId").equals(id, true)) {
                val check = fieldsMap["check"]
                val payloadMismatch = listOf(
                    "name" to o.optString("recipient"), "org" to o.optString("org"),
                    "course" to o.optString("course"), "date" to o.optString("date")
                ).any { (k, v) -> fieldsMap[k]?.let { !it.equals(v, true) } == true }
                val checkNote = when {
                    payloadMismatch ->
                        "\nWARNING: QR details DO NOT MATCH the issued record — possible tampering"
                    check == null -> ""
                    check.equals(o.optString("check"), true) -> "\nChecksum: MATCHES issued record"
                    else -> "\nChecksum: DOES NOT MATCH — possible tampering"
                }
                return (if (payloadMismatch) "ID FOUND BUT DETAILS TAMPERED\n" else "VERIFIED — issued by this device\n") +
                    "Name: ${o.optString("recipient")}\nOrganization: ${o.optString("org")}\n" +
                    "Course: ${o.optString("course")}\nDate: ${o.optString("date")}\n" +
                    "Certificate ID: ${o.optString("certId")}\nTemplate: ${o.optString("template")}" +
                    checkNote
            }
        }
        // Not in local history: still decode the QR payload for the checker.
        if (fieldsMap.containsKey("name")) {
            val d = CertData().apply {
                certId = fieldsMap["id"] ?: ""; recipient = fieldsMap["name"] ?: ""
                org = fieldsMap["org"] ?: ""; course = fieldsMap["course"] ?: ""
                date = fieldsMap["date"] ?: ""
            }
            val ok = fieldsMap["check"]?.equals(checksum(d), true) == true
            return (if (ok) "QR checksum valid (issued elsewhere / history cleared)\n"
                    else "QR checksum INVALID — data may be tampered\n") +
                "Name: ${d.recipient}\nOrganization: ${d.org}\nCourse: ${d.course}\n" +
                "Date: ${d.date}\nCertificate ID: ${d.certId}"
        }
        return "NOT FOUND — no issued certificate with ID \"$id\" on this device."
    }

    // ================= MORE screen =================
    private fun buildMore(): View {
        val col = vCol().apply { setPadding(0, dp(4), 0, dp(26)) }
        screenTitle(col, "More", "Profiles, history & verify",
            "Saved organizations, issued certificates, QR verification and backup.")
        moreCol = vCol()
        col.addView(moreCol)
        rebuildMore()
        return scrollScreen(col)
    }

    private fun rebuildMore() {
        if (!::moreCol.isInitialized) return
        moreCol.removeAllViews()
        // profiles
        val profiles = card()
        sectionHead(profiles, "Organization profiles", "Save once, reuse forever",
            "Logo(s), signatures, template, wording and every setting in one tap.")
        val nameField = EditText(this).apply {
            hint = "Profile name e.g. ${data().org.ifBlank { "My Institute" }}"
            textSize = 15f; setTextColor(ink); setHintTextColor(faint)
            setPadding(dp(14), dp(12), dp(14), dp(12)); minHeight = dp(52)
            background = rounded(fieldBg, 12, border)
            contentDescription = "profile-name"
        }
        profiles.addView(nameField.apply { layoutParams = lp(-1, -2, t = 14) })
        profiles.addView(primaryBtn("Save current as profile", "check") {
            saveProfile(nameField.text?.toString()?.trim() ?: "")
        }.apply { layoutParams = lp(-1, dp(54), t = 10) })
        val saved = listProfiles()
        if (saved.isEmpty()) profiles.addView(tv("No profiles saved yet.", 13f, muted)
            .apply { setPadding(0, dp(12), 0, 0) })
        saved.forEach { meta ->
            val row = hRow().apply { setPadding(0, dp(12), 0, 0) }
            val texts = vCol().apply { layoutParams = lp(0, -2, weight = 1f, r = 8) }
            texts.addView(tv(meta.optString("name"), 15f, navy, true))
            texts.addView(tv(
                java.text.SimpleDateFormat("d MMM yyyy, h:mm a", java.util.Locale.ENGLISH)
                    .format(java.util.Date(meta.optLong("when"))),
                12f, muted).apply { setPadding(0, dp(2), 0, 0) })
            row.addView(texts)
            row.addView(appBtn("Load", null, BtnStyle.PRIMARY, small = true) { loadProfile(meta) }
                .apply { layoutParams = lp(dp(84), dp(48), r = 8) })
            row.addView(appBtn("Delete", null, BtnStyle.DANGER, small = true) {
                File(profilesDir(), meta.optString("dir")).deleteRecursively()
                toast("Profile deleted"); rebuildMore()
            }.apply { layoutParams = lp(dp(92), dp(48)) })
            profiles.addView(row)
        }
        moreCol.addView(profiles)
        // verify
        val verify = card()
        sectionHead(verify, "Verify", "Check a certificate",
            "Scan the QR with any camera app, paste its text here — or type the certificate ID.")
        val verifyField = EditText(this).apply {
            hint = "Paste QR text or certificate ID e.g. CM-2026-001"
            textSize = 14f; setTextColor(ink); setHintTextColor(faint)
            setPadding(dp(14), dp(12), dp(14), dp(12)); minLines = 3
            gravity = Gravity.TOP
            background = rounded(fieldBg, 12, border)
            contentDescription = "verify-input"
        }
        verify.addView(verifyField.apply { layoutParams = lp(-1, -2, t = 14) })
        val verifyResult = tv("", 13.5f, ink, lineMul = 1.5f).apply {
            setPadding(0, dp(12), 0, 0); contentDescription = "verify-result"
        }
        verify.addView(primaryBtn("Verify certificate", "check") {
            verifyResult.text = verifyInput(verifyField.text?.toString() ?: "")
        }.apply { layoutParams = lp(-1, dp(54), t = 10) })
        verify.addView(verifyResult)
        moreCol.addView(verify)
        // history
        val history = card()
        sectionHead(history, "History", "Issued certificates",
            "Every download/share is recorded here. Re-download or share again anytime.")
        val arr = readHistory()
        if (arr.length() == 0) history.addView(tv("Nothing issued yet — download or share a certificate first.",
            13f, muted).apply { setPadding(0, dp(12), 0, 0) })
        for (i in 0 until minOf(arr.length(), 30)) {
            val o = arr.optJSONObject(i) ?: continue
            val row = hRow(Gravity.TOP).apply { setPadding(0, dp(12), 0, 0) }
            val imgFile = File(File(filesDir, "history"), "${o.optString("id")}.png")
            val thumbBox = FrameLayout(this).apply {
                background = rounded(fieldBg, 10, border)
                layoutParams = lp(dp(76), dp(54), r = 11)
            }
            if (imgFile.exists()) thumbBox.addView(ImageView(this).apply {
                setImageBitmap(BitmapFactory.decodeFile(imgFile.absolutePath))
                scaleType = ImageView.ScaleType.FIT_XY
                layoutParams = FrameLayout.LayoutParams(-1, -1)
            })
            row.addView(thumbBox)
            val texts = vCol().apply { layoutParams = lp(0, -2, weight = 1f, r = 8) }
            texts.addView(tv(o.optString("recipient"), 14.5f, navy, true).apply {
                maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
            })
            texts.addView(tv("${o.optString("certId")} · ${o.optString("course")}",
                12f, muted).apply {
                setPadding(0, dp(2), 0, 0); maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            })
            row.addView(texts)
            row.addView(appBtn("PNG", "download", BtnStyle.TONAL, small = true) {
                if (imgFile.exists()) saveFile(
                    "${safe(o.optString("recipient"))}-certificate.png", "image/png") { out, _, _ ->
                    imgFile.inputStream().use { it.copyTo(out) }
                } else toast("Image no longer stored")
            }.apply { layoutParams = lp(dp(84), dp(48)) })
            history.addView(row)
        }
        if (arr.length() > 0) history.addView(appBtn("Clear history", null, BtnStyle.DANGER, small = true) {
            File(filesDir, "history").deleteRecursively()
            historyFile().delete(); rebuildMore(); toast("History cleared")
        }.apply { layoutParams = lp(-1, dp(48), t = 14) })
        moreCol.addView(history)
        // backup
        val backup = card()
        sectionHead(backup, "Backup", "Export / restore everything",
            "Profiles, history, favourites and ID sequence in one file. Keep it safe.")
        val backupRow = hRow().apply { setPadding(0, dp(14), 0, 0) }
        backupRow.addView(appBtn("Export backup", "download", BtnStyle.PRIMARY, small = true) {
            exportBackup()
        }.apply { layoutParams = lp(0, dp(48), weight = 1f, r = 6) })
        backupRow.addView(appBtn("Restore backup", "upload", BtnStyle.SECONDARY, small = true) {
            pick(108, "*/*")
        }.apply { layoutParams = lp(0, dp(48), weight = 1f, l = 6) })
        backup.addView(backupRow)
        moreCol.addView(backup)
        moreCol.addView(tv("CertificateMitra v6.0 · 40 templates · QR verify · Profiles · History",
            11.5f, faint).apply {
            gravity = Gravity.CENTER; setPadding(dp(24), dp(14), dp(24), 0)
        })
    }

    // ================= file flows (v1, preserved) =================
    private fun safe(s: String): String {
        val cleaned = s.trim().replace(Regex("[^\\p{L}\\p{N}_-]+"), "-").trim('-')
        return cleaned.ifBlank { "certificate" }.take(80)
    }

    private fun pick(code: Int, type: String) {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); this.type = type
            if (code == 101) putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            if (code == 104) putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "text/csv", "text/comma-separated-values", "*/*"))
        }, code)
    }

    private fun fileName(uri: Uri): String {
        contentResolver.query(uri, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (i >= 0 && c.moveToFirst()) return c.getString(i) ?: "file"
        }
        return "file"
    }

    private fun readCappedUri(uri: Uri, maxMb: Int): ByteArray =
        contentResolver.openInputStream(uri)!!.use {
            BatchParser.readCapped(it, maxMb * 1024 * 1024)
        }

    /** All file reading/parsing/decoding happens off the UI thread with
     *  hard size caps — no ANR, no OOM from a huge file. */
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: data?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri ?: return
        if (requestCode == 201) { runPendingSave(uri); return }
        toast("Loading file…")
        Thread {
            try {
                when (requestCode) {
                    101 -> {
                        val uris = mutableListOf<Uri>()
                        data?.clipData?.let { clip ->
                            for (i in 0 until clip.itemCount) clip.getItemAt(i).uri?.let { uris.add(it) }
                        }
                        if (uris.isEmpty()) data?.data?.let { uris.add(it) }
                        val decoded = uris.take(6).mapNotNull { u ->
                            try {
                                val bmp = decodeImage(readCappedUri(u, 15), 1200)
                                if (bmp == null) null else bmp to fileName(u)
                            } catch (e: Exception) { null }
                        }
                        runOnUiThread {
                            val defaults = listOf(0.50f to 0.11f, 0.16f to 0.11f, 0.84f to 0.11f,
                                0.16f to 0.88f, 0.50f to 0.88f, 0.84f to 0.88f)
                            var added = 0
                            for ((bmp, name) in decoded) {
                                if (logos.size >= 6) break
                                val pos = defaults[logos.size.coerceIn(0, defaults.lastIndex)]
                                logos.add(LogoItem(bmp, name, pos.first, pos.second,
                                    if (logos.isEmpty()) 0.16f else 0.13f))
                                added++
                            }
                            if (added == 0) { toast("Could not read logo image (max 15 MB)"); return@runOnUiThread }
                            uploadStatus.text = "$added logo${if (added == 1) "" else "s"} added — place each with its sliders"
                            rebuildUploads(); refreshPreview()
                        }
                    }
                    102, 103, 105, 106 -> {
                        val bytes = readCappedUri(uri, 15)
                        if (requestCode == 102 || requestCode == 103) {
                            val isPng = bytes.size > 8 && bytes[0] == 0x89.toByte() &&
                                bytes[1] == 'P'.code.toByte() && bytes[2] == 'N'.code.toByte() &&
                                bytes[3] == 'G'.code.toByte()
                            if (!isPng) {
                                runOnUiThread { toast("Signature must be a PNG file only") }
                                return@Thread
                            }
                        }
                        val maxDim = if (requestCode == 105) 1920 else 1200
                        val bmp = decodeImage(bytes, maxDim)
                        val name = fileName(uri)
                        runOnUiThread {
                            if (bmp == null) { toast("Could not read image"); return@runOnUiThread }
                            when (requestCode) {
                                102 -> { sig1 = bmp; sig1Name = name }
                                103 -> { sig2 = bmp; sig2Name = name }
                                106 -> { watermarkImage = bmp; watermarkName = name }
                                else -> { bgImage = bmp; bgName = name }
                            }
                            uploadStatus.text = "Loaded: $name"
                            rebuildUploads(); rebuildBgControls(); rebuildV4(); refreshPreview()
                        }
                    }
                    104 -> {
                        val name = fileName(uri)
                        val rows = contentResolver.openInputStream(uri)!!.use {
                            BatchParser.parse(it, name)
                        }
                        val warnings = BatchParser.lastWarnings
                        runOnUiThread {
                            batchRows = rows; batchFileName = name
                            batchWarnings = warnings
                            rebuildBatch()
                            val dups = duplicateSummary()
                            toast("${rows.size} rows loaded" +
                                if (dups.isNotBlank()) " — warning: $dups" else "")
                            if (warnings.isNotEmpty())
                                AlertDialog.Builder(this@MainActivity)
                                    .setTitle("Check your file")
                                    .setMessage(warnings.joinToString("\n\n"))
                                    .setPositiveButton("OK", null).show()
                        }
                    }
                    107 -> {
                        val bytes = readCappedUri(uri, 10)
                        val name = fileName(uri)
                        val lower = name.lowercase()
                        if (!lower.endsWith(".ttf") && !lower.endsWith(".otf"))
                            throw IllegalArgumentException("Font file must be .ttf or .otf")
                        val file = File(filesDir, "custom-font.bin")
                        file.writeBytes(bytes)
                        val face = try { Typeface.createFromFile(file) }
                            catch (e: Exception) { null }
                        if (face == null) {
                            file.delete()
                            throw IllegalArgumentException("Could not read that font file")
                        }
                        runOnUiThread {
                            customFont = face; customFontName = name
                            prefs().edit().putString("customFontName", name).apply()
                            rebuildV4(); refreshPreview()
                            toast("Custom font applied: $name")
                        }
                    }
                    108 -> {
                        val bytes = readCappedUri(uri, 25)
                        runOnUiThread {
                            try { importBackup(bytes) }
                            catch (e: Exception) { toast("Restore failed: ${e.message}") }
                        }
                    }
                }
            } catch (e: OutOfMemoryError) {
                runOnUiThread { toast("File too large for this device — try a smaller file") }
            } catch (e: Exception) {
                runOnUiThread { toast("Error: ${e.message}") }
            }
        }.start()
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    private fun saveFile(name: String, mime: String,
                         history: List<BatchItem> = emptyList(),
                         producer: (OutputStream, (Int, Int) -> Unit, () -> Boolean) -> Unit) {
        pendingSave = producer
        pendingHistory = history
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = mime
            putExtra(Intent.EXTRA_TITLE, name)
        }, 201)
    }

    private fun runPendingSave(uri: Uri) {
        val producer = pendingSave ?: return; pendingSave = null
        val history = pendingHistory; pendingHistory = emptyList()
        exportCancelled.set(false)
        val col = vCol().apply { setPadding(dp(24), dp(18), dp(24), dp(8)) }
        progressLabel = tv("Preparing…", 14f, ink, true)
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = 0; layoutParams = lp(-1, dp(18), t = 12)
        }
        col.addView(progressLabel); col.addView(progressBar)
        progressDialog = AlertDialog.Builder(this)
            .setTitle("Generating certificates")
            .setView(col)
            .setNegativeButton("Cancel") { _, _ -> exportCancelled.set(true) }
            .setCancelable(false)
            .show()
        Thread {
            try {
                contentResolver.openOutputStream(uri)!!.use { out ->
                    producer(out, { done, total ->
                        runOnUiThread {
                            progressBar?.max = maxOf(1, total)
                            progressBar?.progress = done
                            progressLabel?.text = if (total > 1)
                                "Certificate $done of $total" else "Writing file…"
                        }
                    }, { exportCancelled.get() })
                }
                runOnUiThread {
                    progressDialog?.dismiss(); progressDialog = null
                    toast("Saved successfully")
                    if (history.isNotEmpty()) recordHistory(history)
                }
            } catch (e: java.util.concurrent.CancellationException) {
                runOnUiThread {
                    progressDialog?.dismiss(); progressDialog = null
                    toast("Export cancelled — the partial file can be deleted")
                }
            } catch (e: OutOfMemoryError) {
                runOnUiThread {
                    progressDialog?.dismiss(); progressDialog = null
                    toast("Out of memory — try a smaller batch")
                }
            } catch (e: Exception) {
                runOnUiThread {
                    progressDialog?.dismiss(); progressDialog = null
                    toast("Save failed: ${e.message}")
                }
            }
        }.start()
    }

    private fun saveAsset(name: String, mime: String) =
        saveFile(name, mime) { out, _, _ -> assets.open(name).use { it.copyTo(out) } }

    private fun decodeImage(bytes: ByteArray, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        var bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        if (maxOf(bmp.width, bmp.height) > maxDim) {
            val sc = maxDim.toFloat() / maxOf(bmp.width, bmp.height)
            bmp = Bitmap.createScaledBitmap(bmp,
                (bmp.width * sc).toInt().coerceAtLeast(1),
                (bmp.height * sc).toInt().coerceAtLeast(1), true)
        }
        return try {
            val exif = android.media.ExifInterface(java.io.ByteArrayInputStream(bytes))
            val degrees = when (exif.getAttributeInt(
                android.media.ExifInterface.TAG_ORIENTATION,
                android.media.ExifInterface.ORIENTATION_NORMAL)) {
                android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees == 0f) bmp else Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height,
                Matrix().apply { postRotate(degrees) }, true)
        } catch (e: Exception) { bmp }
    }

    /** Streams one rendered page at a time. Print-ready = A4 landscape
     *  with 3mm bleed (page 859x612pt) + crop marks. */
    private fun writePdf(out: OutputStream, items: List<BatchItem>,
                         snap: RenderSnap,
                         progress: (Int, Int) -> Unit = { _, _ -> },
                         cancelled: () -> Boolean = { false }) {
        val doc = PdfDocument()
        try {
            val bleed = if (printReady) 9 else 0
            val pageW = 842 + bleed * 2; val pageH = 595 + bleed * 2
            items.forEachIndexed { i, item ->
                if (cancelled()) throw java.util.concurrent.CancellationException()
                val bmp = snap(item, 1754, 1240)
                val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, i + 1).create())
                val canvas = page.canvas
                canvas.drawBitmap(bmp, null,
                    RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()),
                    Paint(Paint.FILTER_BITMAP_FLAG))
                bmp.recycle()
                if (printReady) {
                    val mark = Paint().apply {
                        color = Color.BLACK; strokeWidth = 0.7f; style = Paint.Style.STROKE
                    }
                    val len = 14f; val gap = 3f
                    // crop marks at the trim corners (inset = bleed)
                    for ((cx, cy, sx, sy) in listOf(
                        listOf(bleed.toFloat(), bleed.toFloat(), -1f, -1f),
                        listOf(pageW - bleed.toFloat(), bleed.toFloat(), 1f, -1f),
                        listOf(bleed.toFloat(), pageH - bleed.toFloat(), -1f, 1f),
                        listOf(pageW - bleed.toFloat(), pageH - bleed.toFloat(), 1f, 1f))) {
                        canvas.drawLine(cx + sx * gap, cy, cx + sx * (gap + len), cy, mark)
                        canvas.drawLine(cx, cy + sy * gap, cx, cy + sy * (gap + len), mark)
                    }
                }
                doc.finishPage(page)
                progress(i + 1, items.size)
            }
            doc.writeTo(out)
        } finally { doc.close() }
    }

    private fun templateIndexFor(value: String?): Int {
        val v = value?.trim().orEmpty()
        if (v.isBlank()) return templateIdx
        v.toIntOrNull()?.let { if (it in 1..Templates.all.size) return it - 1 }
        val exact = Templates.all.indexOfFirst { it.name.equals(v, true) }
        if (exact >= 0) return exact
        val partial = Templates.all.indexOfFirst { it.name.contains(v, true) }
        return if (partial >= 0) partial else templateIdx
    }

    private fun logosFor(value: String?): List<LogoPlacement> {
        val v = value?.trim().orEmpty()
        if (v.isBlank()) return logoPlacements()
        if (v.equals("none", true) || v == "0") return emptyList()
        val wanted = v.split(",", ";", " ").map { it.trim() }.filter { it.isNotBlank() }
        val picked = mutableListOf<LogoPlacement>()
        for (w in wanted) {
            val byNumber = w.toIntOrNull()?.let { logos.getOrNull(it - 1) }
            val byName = logos.firstOrNull { it.name.equals(w, true) || it.name.contains(w, true) }
            val item = byNumber ?: byName
            if (item != null) picked.add(LogoPlacement(item.bitmap, item.x, item.y, item.size, item.plate))
        }
        return if (picked.isEmpty()) logoPlacements() else picked
    }

    private fun batchItem(row: Map<String, String>, autoIdOffset: Int): BatchItem {
        val d = data()
        row["name"]?.takeIf { it.isNotBlank() }?.let { d.recipient = it }
        row["course"]?.takeIf { it.isNotBlank() }?.let { d.course = it }
        row["achievement"]?.takeIf { it.isNotBlank() }?.let { d.achievement = it }
        row["date"]?.takeIf { it.isNotBlank() }?.let { d.date = it }
        val rowId = row["certificate_id"]?.takeIf { it.isNotBlank() }
        // Blank IDs never duplicate the editor ID: unique sequence instead.
        d.certId = rowId ?: if (autoId) peekAutoId(autoIdOffset)
            else "CM-${autoIdOffset + 1}"
        row["signatory_name"]?.takeIf { it.isNotBlank() }?.let { d.sign1Name = it }
        row["signatory_title"]?.takeIf { it.isNotBlank() }?.let { d.sign1Title = it }
        row["position"]?.takeIf { it.isNotBlank() }?.let { d.position = it }
        val style = row["badge"]?.trim()?.lowercase()
            ?.takeIf { it in listOf("rosette", "medal", "shield", "laurel") }
        return BatchItem(d, templateIndexFor(row["template"]), logosFor(row["logo"]),
            row["email"]?.trim() ?: "",
            row["expiry_date"]?.takeIf { it.isNotBlank() }, style)
    }

    private fun batchItems(): List<BatchItem> {
        var autoCount = 0
        val items = batchRows.map { row ->
            val needsAuto = row["certificate_id"].isNullOrBlank() && autoId
            val item = batchItem(row, autoCount)
            if (needsAuto) autoCount++
            item
        }
        commitAutoIds(autoCount)
        return items
    }

    private fun duplicateSummary(): String {
        if (batchRows.isEmpty()) return ""
        val names = batchRows.map { it["name"]?.trim()?.lowercase() ?: "" }
            .filter { it.isNotBlank() }
        val dupNames = names.groupBy { it }.filter { it.value.size > 1 }
        val ids = batchRows.map { it["certificate_id"]?.trim()?.lowercase() ?: "" }
            .filter { it.isNotBlank() }
        val dupIds = ids.groupBy { it }.filter { it.value.size > 1 }
        val parts = mutableListOf<String>()
        if (dupNames.isNotEmpty()) parts.add(
            "${dupNames.values.sumOf { it.size }} rows share ${dupNames.size} duplicate name(s)")
        if (dupIds.isNotEmpty()) parts.add(
            "${dupIds.values.sumOf { it.size }} rows share ${dupIds.size} duplicate certificate ID(s)")
        return parts.joinToString("; ")
    }

    private fun confirmDuplicatesThen(action: () -> Unit) {
        val dups = duplicateSummary()
        if (dups.isBlank()) { action(); return }
        AlertDialog.Builder(this)
            .setTitle("Duplicates found")
            .setMessage("$dups.\n\nGenerate anyway? Duplicate IDs will print on multiple certificates.")
            .setPositiveButton("Generate anyway") { _, _ -> action() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun batchZip() {
        if (batchRows.isEmpty()) { toast("Upload an Excel/CSV file first"); return }
        confirmDuplicatesThen {
            val items = batchItems(); val snap = snapshotRenderer()
            saveFile("CertificateMitra-batch.zip", "application/zip", items) { out, progress, cancelled ->
                val zip = ZipOutputStream(out)
                val used = mutableSetOf<String>()
                items.forEachIndexed { i, item ->
                    if (cancelled()) throw java.util.concurrent.CancellationException()
                    var name = "${safe(item.data.certId)}-${safe(item.data.recipient)}.png"
                    var suffix = 2
                    while (!used.add(name)) {
                        name = "${safe(item.data.certId)}-${safe(item.data.recipient)}-${suffix++}.png"
                    }
                    zip.putNextEntry(ZipEntry(name))
                    val bmp = snap(item, 1754, 1240)
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, zip); bmp.recycle()
                    zip.closeEntry()
                    progress(i + 1, items.size)
                }
                zip.finish(); zip.flush()
            }
        }
    }

    private fun batchPdf() {
        if (batchRows.isEmpty()) { toast("Upload an Excel/CSV file first"); return }
        confirmDuplicatesThen {
            val items = batchItems(); val snap = snapshotRenderer()
            saveFile("CertificateMitra-batch.pdf", "application/pdf", items) { out, progress, cancelled ->
                writePdf(out, items, snap, progress, cancelled)
            }
        }
    }
}

/** Line icons drawn as vector paths — consistent 1.8-unit stroke on a 24 grid,
 *  round caps/joins (Iconify/Lucide style). No emoji anywhere in the UI. */
class IconView(context: android.content.Context, private val kind: String,
               color: Int, private val sizePx: Int) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        this.color = color
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL; this.color = color
    }

    fun setColor(c: Int) { paint.color = c; fill.color = c; invalidate() }

    override fun onMeasure(wSpec: Int, hSpec: Int) = setMeasuredDimension(sizePx, sizePx)

    override fun onDraw(canvas: Canvas) {
        val s = minOf(width, height).toFloat() / 24f
        paint.strokeWidth = 1.8f * s
        fun p(vararg pts: Float): Path {
            val path = Path()
            path.moveTo(pts[0] * s, pts[1] * s)
            var i = 2
            while (i < pts.size) { path.lineTo(pts[i] * s, pts[i + 1] * s); i += 2 }
            return path
        }
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            canvas.drawLine(x1 * s, y1 * s, x2 * s, y2 * s, paint)
        fun circle(cx: Float, cy: Float, r: Float) =
            canvas.drawCircle(cx * s, cy * s, r * s, paint)
        fun rrect(x: Float, y: Float, w: Float, h: Float, r: Float) =
            canvas.drawRoundRect(RectF(x * s, y * s, (x + w) * s, (y + h) * s),
                r * s, r * s, paint)

        when (kind) {
            "home" -> {
                canvas.drawPath(p(3f, 10.5f, 12f, 3f, 21f, 10.5f), paint)
                canvas.drawPath(p(5.5f, 9f, 5.5f, 20.5f, 18.5f, 20.5f, 18.5f, 9f), paint)
                canvas.drawPath(p(9.5f, 20.5f, 9.5f, 14.5f, 14.5f, 14.5f, 14.5f, 20.5f), paint)
            }
            "grid" -> {
                rrect(3.5f, 3.5f, 7f, 7f, 1.8f); rrect(13.5f, 3.5f, 7f, 7f, 1.8f)
                rrect(3.5f, 13.5f, 7f, 7f, 1.8f); rrect(13.5f, 13.5f, 7f, 7f, 1.8f)
            }
            "edit" -> {
                canvas.drawPath(p(4f, 20f, 5f, 15.5f, 16.5f, 4f, 20f, 7.5f, 8.5f, 19f, 4f, 20f), paint)
                line(14.5f, 6f, 18f, 9.5f)
            }
            "layers" -> {
                canvas.drawPath(p(12f, 3f, 21f, 8f, 12f, 13f, 3f, 8f, 12f, 3f), paint)
                canvas.drawPath(p(3.5f, 12.5f, 12f, 17f, 20.5f, 12.5f), paint)
                canvas.drawPath(p(3.5f, 16.5f, 12f, 21f, 20.5f, 16.5f), paint)
            }
            "award" -> {
                circle(12f, 9f, 5.5f)
                canvas.drawPath(p(8.8f, 13.5f, 7f, 21f, 12f, 18.2f, 17f, 21f, 15.2f, 13.5f), paint)
                canvas.drawCircle(12f * s, 9f * s, 1.6f * s, fill)
            }
            "check" -> canvas.drawPath(p(4.5f, 12.5f, 9.5f, 17.5f, 19.5f, 6.5f), paint)
            "chevron" -> canvas.drawPath(p(9f, 5f, 16f, 12f, 9f, 19f), paint)
            "search" -> { circle(10.5f, 10.5f, 6.5f); line(15.5f, 15.5f, 20.5f, 20.5f) }
            "download" -> {
                line(12f, 3.5f, 12f, 15f)
                canvas.drawPath(p(6.5f, 10f, 12f, 15.5f, 17.5f, 10f), paint)
                canvas.drawPath(p(4f, 17f, 4f, 20.5f, 20f, 20.5f, 20f, 17f), paint)
            }
            "upload" -> {
                line(12f, 15.5f, 12f, 4.5f)
                canvas.drawPath(p(6.5f, 9.5f, 12f, 4f, 17.5f, 9.5f), paint)
                canvas.drawPath(p(4f, 17f, 4f, 20.5f, 20f, 20.5f, 20f, 17f), paint)
            }
            "file" -> {
                canvas.drawPath(p(6f, 3f, 14f, 3f, 18.5f, 7.5f, 18.5f, 21f, 6f, 21f, 6f, 3f), paint)
                canvas.drawPath(p(14f, 3f, 14f, 7.5f, 18.5f, 7.5f), paint)
                line(9f, 12.5f, 15.5f, 12.5f); line(9f, 16f, 15.5f, 16f)
            }
            "table" -> {
                rrect(3.5f, 4.5f, 17f, 15f, 2f)
                line(3.5f, 9.5f, 20.5f, 9.5f); line(3.5f, 14.5f, 20.5f, 14.5f)
                line(9.2f, 4.5f, 9.2f, 19.5f); line(15f, 4.5f, 15f, 19.5f)
            }
            "archive" -> {
                rrect(3f, 4f, 18f, 4.5f, 1.2f)
                canvas.drawPath(p(5f, 8.5f, 5f, 19.5f, 19f, 19.5f, 19f, 8.5f), paint)
                line(9.5f, 13f, 14.5f, 13f)
            }
            "image" -> {
                rrect(3.5f, 5f, 17f, 14f, 2f)
                circle(8.8f, 9.8f, 1.7f)
                canvas.drawPath(p(4.5f, 17.5f, 10f, 12.5f, 13.5f, 15.5f, 16f, 13f, 19.5f, 16.5f), paint)
            }
            "signature" -> {
                val path = Path()
                path.moveTo(3f * s, 17f * s)
                path.cubicTo(6f * s, 8f * s, 8f * s, 8f * s, 9f * s, 14f * s)
                path.cubicTo(10f * s, 19f * s, 12f * s, 10f * s, 14.5f * s, 11f * s)
                path.cubicTo(17f * s, 12f * s, 18f * s, 16f * s, 21f * s, 14f * s)
                canvas.drawPath(path, paint)
                line(3.5f, 20.5f, 20.5f, 20.5f)
            }
            "share" -> {
                circle(6f, 12f, 2.6f); circle(17.5f, 5.5f, 2.6f); circle(17.5f, 18.5f, 2.6f)
                line(8.3f, 10.8f, 15.2f, 6.7f); line(8.3f, 13.2f, 15.2f, 17.3f)
            }
            "expand" -> {
                canvas.drawPath(p(4f, 9f, 4f, 4f, 9f, 4f), paint)
                canvas.drawPath(p(15f, 4f, 20f, 4f, 20f, 9f), paint)
                canvas.drawPath(p(20f, 15f, 20f, 20f, 15f, 20f), paint)
                canvas.drawPath(p(9f, 20f, 4f, 20f, 4f, 15f), paint)
            }
            else -> circle(12f, 12f, 8f)
        }
    }
}

/** Subtle engraved decoration for the hero: concentric seal rings + fine
 *  guilloche-style arcs in low-alpha gold. Flat colour only — no glow. */
class HeroDecorView(context: android.content.Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    override fun onDraw(canvas: Canvas) {
        paint.style = Paint.Style.STROKE
        val w = width.toFloat(); val h = height.toFloat()
        paint.color = 0xFFC9A227.toInt()
        // seal rings, top-right, partly cropped
        val cx = w * 0.94f; val cy = h * 0.02f
        for (i in 0..4) {
            paint.alpha = 46 - i * 8
            paint.strokeWidth = 1.4f
            canvas.drawCircle(cx, cy, (46 + i * 34) * resources.displayMetrics.density, paint)
        }
        // fine arcs bottom-left
        val bx = w * 0.02f; val by = h * 1.02f
        for (i in 0..3) {
            paint.alpha = 30 - i * 6
            canvas.drawCircle(bx, by, (40 + i * 30) * resources.displayMetrics.density, paint)
        }
        paint.alpha = 255
    }
}

/** Serves shared certificate PNGs from internal storage (no androidx needed). */
class ShareProvider : android.content.ContentProvider() {
    override fun onCreate() = true
    override fun query(uri: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?) = null
    override fun getType(uri: Uri) = "image/png"
    override fun insert(uri: Uri, values: android.content.ContentValues?) = null
    override fun delete(uri: Uri, s: String?, a: Array<String>?) = 0
    override fun update(uri: Uri, v: android.content.ContentValues?, s: String?, a: Array<String>?) = 0
    override fun openFile(uri: Uri, mode: String): android.os.ParcelFileDescriptor {
        val name = (uri.lastPathSegment ?: "").replace(Regex("[^A-Za-z0-9._-]"), "")
        val file = java.io.File(java.io.File(context!!.filesDir, "shared"), name)
        if (!file.exists()) throw java.io.FileNotFoundException(name)
        return android.os.ParcelFileDescriptor.open(file,
            android.os.ParcelFileDescriptor.MODE_READ_ONLY)
    }
}
