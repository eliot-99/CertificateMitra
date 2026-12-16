package com.certificatemintra.app

import android.graphics.*
import kotlin.math.*

/**
 * CertificateMitra template renderer (v3 layouts).
 *
 * Forty original, structurally distinct certificate designs. Each template
 * has its own composition (sidebar / diagonal / dome / waves / dark / Swiss
 * grid / crest / wax seal ...), border language, typography and seal
 * placement — they are not recolours of one layout.
 *
 * Public API preserved from v1: [CertData], [Template] (name/bg/primary/
 * accent/text/style, plus a defaulted [Template.category]), [Templates.all]
 * and [CertRenderer.render] with the same signature. Logo, signature
 * bitmaps, badge bitmap, fontStyle (0 serif / 1 sans / 2 mono / 3 script
 * recipient name) and accent override are honoured by every layout.
 * All geometry is proportional to the canvas, so the same code renders the
 * 1754x1240 export and the 526x372 template thumbnails.
 */

data class CertData(
    var org: String = "Your Organization",
    var title: String = "Certificate of Achievement",
    var recipient: String = "Recipient Name",
    var course: String = "Advanced Course",
    var achievement: String = "Successfully Completed",
    var body: String = "This certificate is proudly presented in recognition of outstanding dedication, successful completion of the program, and exemplary performance throughout the course.",
    var date: String = "16 December 2026",
    var certId: String = "CM-2026-001",
    var sign1Name: String = "Director Name",
    var sign1Title: String = "Director",
    var sign2Name: String = "",
    var sign2Title: String = ""
)

data class Template(
    val name: String, val bg: Int, val primary: Int, val accent: Int,
    val text: Int, val style: Int, val category: String = "Classic"
)

/** User background framing: focal point (0..1) + zoom (>=1, cover-safe). */
data class BgTransform(val focalX: Float = 0.5f, val focalY: Float = 0.5f, val zoom: Float = 1f)

/** Per-field text adjustment: offset as fraction of W/H, size multiplier. */
data class FieldAdjust(val dx: Float = 0f, val dy: Float = 0f, val scale: Float = 1f)

/** v4 render extras: QR verification, watermark, custom font, per-field
 *  text position/size, expiry line. All defaulted; old calls unchanged. */
data class RenderOptions(
    val qrPayload: String? = null,
    val watermarkText: String = "",
    val watermarkImage: Bitmap? = null,
    val watermarkOpacity: Float = 0.14f,
    val customFont: Typeface? = null,
    val adjusts: Map<String, FieldAdjust> = emptyMap(),
    val expiry: String = ""
)

/** One organization logo placed by centre (0..1 of certificate) + width fraction. */
data class LogoPlacement(
    val bitmap: Bitmap, val x: Float = 0.5f, val y: Float = 0.11f,
    val size: Float = 0.16f, val plate: Boolean = false
)

object Templates {
    val all = listOf(
        Template("Classic Gold",     0xFFFFFBF0.toInt(), 0xFF0B1F3A.toInt(), 0xFFC9A227.toInt(), 0xFF1A1A1A.toInt(), 0,  "Classic"),
        Template("Royal Navy",       0xFFF7F9FD.toInt(), 0xFF0B2A5B.toInt(), 0xFFC9A227.toInt(), 0xFF14213D.toInt(), 1,  "Formal"),
        Template("Emerald Botanical",0xFFF6FBF4.toInt(), 0xFF064E3B.toInt(), 0xFF14936B.toInt(), 0xFF10231C.toInt(), 2,  "Nature"),
        Template("Crimson Diploma",  0xFFFFF9F2.toInt(), 0xFF7F1D1D.toInt(), 0xFFA6192E.toInt(), 0xFF2B1212.toInt(), 3,  "Diploma"),
        Template("Minimal Swiss",    0xFFFFFFFF.toInt(), 0xFF111111.toInt(), 0xFFE30613.toInt(), 0xFF111111.toInt(), 4,  "Minimal"),
        Template("Corporate Diagonal",0xFFF8FAFC.toInt(),0xFF0F3B57.toInt(), 0xFFF59E0B.toInt(), 0xFF17202A.toInt(), 5,  "Corporate"),
        Template("Vintage Parchment",0xFFF3E5C3.toInt(), 0xFF5B3A1E.toInt(), 0xFFA16207.toInt(), 0xFF3B2A18.toInt(), 6,  "Vintage"),
        Template("Modern Violet",    0xFF1B0733.toInt(), 0xFFEDE9FE.toInt(), 0xFFA78BFA.toInt(), 0xFFF5F3FF.toInt(), 7,  "Modern"),
        Template("Ocean Wave",       0xFFF2F9FC.toInt(), 0xFF075985.toInt(), 0xFF0E9BB5.toInt(), 0xFF0C2D3E.toInt(), 8,  "Nature"),
        Template("Sunset Arc",       0xFFFFF7ED.toInt(), 0xFF7C2D12.toInt(), 0xFFF97316.toInt(), 0xFF431407.toInt(), 9,  "Modern"),
        Template("Black Gold Luxury",0xFF0D0D0F.toInt(), 0xFFF3D27A.toInt(), 0xFFC9A227.toInt(), 0xFFF5EFE0.toInt(), 10, "Luxury"),
        Template("Academic Crest",   0xFFFBF8F1.toInt(), 0xFF1E3A5F.toInt(), 0xFFB8860B.toInt(), 0xFF1A2433.toInt(), 11, "Academic"),
        Template("Art Deco Fan",     0xFF111111.toInt(), 0xFFF3D27A.toInt(), 0xFFC9A227.toInt(), 0xFFF7EFDA.toInt(), 12, "Luxury"),
        Template("Bauhaus Mosaic",   0xFFFFF8E7.toInt(), 0xFF1D3557.toInt(), 0xFFE63946.toInt(), 0xFF17202A.toInt(), 13, "Modern"),
        Template("Corporate Header", 0xFFFFFFFF.toInt(), 0xFF0B2A5B.toInt(), 0xFF2F80ED.toInt(), 0xFF17202A.toInt(), 14, "Corporate"),
        Template("Laurel Honour",    0xFFFFFBEB.toInt(), 0xFF365314.toInt(), 0xFFB8860B.toInt(), 0xFF26320F.toInt(), 15, "Classic"),
        Template("Ribbon Banner",    0xFFFFF7F7.toInt(), 0xFF7F1D1D.toInt(), 0xFFC9A227.toInt(), 0xFF2B1212.toInt(), 16, "Diploma"),
        Template("Geometric Prism",  0xFFF8FAFC.toInt(), 0xFF312E81.toInt(), 0xFF06B6D4.toInt(), 0xFF17202A.toInt(), 17, "Modern"),
        Template("Memphis Pop",      0xFFFFFDF5.toInt(), 0xFF111827.toInt(), 0xFFFF5D8F.toInt(), 0xFF17202A.toInt(), 18, "Creative"),
        Template("Blueprint Tech",   0xFF0A2540.toInt(), 0xFFE0F2FE.toInt(), 0xFF38BDF8.toInt(), 0xFFF0F9FF.toInt(), 19, "Tech"),
        Template("Marble Vein",      0xFFFAFAF9.toInt(), 0xFF44403C.toInt(), 0xFFB8860B.toInt(), 0xFF292524.toInt(), 20, "Luxury"),
        Template("Watercolor Wash",  0xFFFFFDF7.toInt(), 0xFF7C3AED.toInt(), 0xFFF59E0B.toInt(), 0xFF2E1065.toInt(), 21, "Creative"),
        Template("Varsity Stripe",   0xFFFFFFFF.toInt(), 0xFF7F1D1D.toInt(), 0xFF1E3A5F.toInt(), 0xFF17202A.toInt(), 22, "Academic"),
        Template("Portico Columns",  0xFFFBF8F1.toInt(), 0xFF57534E.toInt(), 0xFFB8860B.toInt(), 0xFF292524.toInt(), 23, "Diploma"),
        Template("Ticket Credential",0xFFFFF7ED.toInt(), 0xFF9A3412.toInt(), 0xFFF97316.toInt(), 0xFF431407.toInt(), 24, "Corporate"),
        Template("Hexagon Badge",    0xFFF0FDF9.toInt(), 0xFF065F46.toInt(), 0xFF10B981.toInt(), 0xFF052E22.toInt(), 25, "Tech"),
        Template("Isometric Steps",  0xFFF8FAFC.toInt(), 0xFF0F766E.toInt(), 0xFFF59E0B.toInt(), 0xFF134E4A.toInt(), 26, "Corporate"),
        Template("Chalkboard",       0xFF173F35.toInt(), 0xFFF8FAFC.toInt(), 0xFFFDE68A.toInt(), 0xFFF8FAFC.toInt(), 27, "Academic"),
        Template("Riso Poster",      0xFFFFF7ED.toInt(), 0xFF1E3A8A.toInt(), 0xFFFF4D6D.toInt(), 0xFF17202A.toInt(), 28, "Creative"),
        Template("Mountain Horizon", 0xFFF0F9FF.toInt(), 0xFF164E63.toInt(), 0xFFF59E0B.toInt(), 0xFF164E63.toInt(), 29, "Nature"),
        Template("Circuit Signal",   0xFF07111F.toInt(), 0xFFE2E8F0.toInt(), 0xFF22D3EE.toInt(), 0xFFF1F5F9.toInt(), 30, "Tech"),
        Template("Patchwork Border", 0xFFFFFDF7.toInt(), 0xFF7C2D12.toInt(), 0xFF0E7490.toInt(), 0xFF292524.toInt(), 31, "Creative"),
        Template("Astrolabe Rings",  0xFF0F172A.toInt(), 0xFFFDE68A.toInt(), 0xFFC9A227.toInt(), 0xFFF8FAFC.toInt(), 32, "Luxury"),
        Template("Brushstroke",      0xFFFFFFFF.toInt(), 0xFF111827.toInt(), 0xFFDC2626.toInt(), 0xFF17202A.toInt(), 33, "Creative"),
        Template("Chevron Stack",    0xFFF8FAFC.toInt(), 0xFF1E40AF.toInt(), 0xFFF59E0B.toInt(), 0xFF17202A.toInt(), 34, "Corporate"),
        Template("Arch Window",      0xFFFFF7ED.toInt(), 0xFF7C2D12.toInt(), 0xFFC2410C.toInt(), 0xFF431407.toInt(), 35, "Classic"),
        Template("Split Duo",        0xFFFFFFFF.toInt(), 0xFF111827.toInt(), 0xFFEAB308.toInt(), 0xFF17202A.toInt(), 36, "Modern"),
        Template("Topo Contour",     0xFFF7FEE7.toInt(), 0xFF365314.toInt(), 0xFF65A30D.toInt(), 0xFF1A2E05.toInt(), 37, "Nature"),
        Template("Starburst Award",  0xFF1E1B4B.toInt(), 0xFFFFF7ED.toInt(), 0xFFF59E0B.toInt(), 0xFFFFFBEB.toInt(), 38, "Modern"),
        Template("Editorial Grid",   0xFFFFFFFF.toInt(), 0xFF111111.toInt(), 0xFFDC2626.toInt(), 0xFF111111.toInt(), 39, "Minimal")
    )
}

/** Drawing context + shared primitives for one render pass. */
private class Ctx(
    val c: Canvas, val d: CertData, val t: Template, val accent: Int,
    val accentOverridden: Boolean, val logo: Bitmap?, val sig1: Bitmap?,
    val sig2: Bitmap?, val badge: Bitmap?, val fontStyle: Int,
    val w: Int, val h: Int, val bgImage: Bitmap? = null, val bgOpacity: Float = 0f,
    val logos: List<LogoPlacement> = emptyList(), val bgTransform: BgTransform = BgTransform(),
    val opts: RenderOptions = RenderOptions()
) {
    val W = w.toFloat(); val H = h.toFloat()
    val hasBg = bgImage != null && bgOpacity > 0f
    /** Large decorative fills become translucent over a user background so
     *  the rectangular full-cover photo remains visible edge to edge. */
    val decorAlpha = if (hasBg) 170 else 255
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    val serif  = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    val serifB = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    val sans   = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    val sansB  = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    val monoB  = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    val script = Typeface.create("cursive", Typeface.BOLD)

    /** Layout-preferred heading font, unless the user picked Sans/Mono. */
    private fun custom(bold: Boolean): Typeface? =
        opts.customFont?.let { if (bold) Typeface.create(it, Typeface.BOLD) else it }
    fun head(pref: Typeface) = custom(true) ?: when (fontStyle) { 1, 4, 5 -> sansB; 2 -> monoB; else -> pref }
    fun bodyF(pref: Typeface) = custom(false) ?: when (fontStyle) { 1, 4, 5 -> sans; 2 -> Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL); else -> pref }
    /** Script is used for the recipient name only when fontStyle == 3.
     *  4 = Bengali, 5 = Hindi: sans stack with platform Noto fallback. */
    fun nameF(pref: Typeface) = custom(true) ?: when (fontStyle) { 1, 4, 5 -> sansB; 2 -> monoB; 3 -> script; else -> pref }
    /** Which logical field a drawn string belongs to (for drag/size adjust). */
    fun fieldKey(s: String): String? {
        val v = s.trim()
        return when {
            v.isEmpty() -> null
            v.equals(d.recipient.trim(), true) -> "recipient"
            v.equals(d.title.trim(), true) -> "title"
            v.equals(d.org.trim(), true) -> "org"
            v.equals(d.course.trim(), true) -> "course"
            v.equals(d.achievement.trim(), true) -> "achievement"
            v.equals(d.date.trim(), true) -> "date"
            else -> null
        }
    }

    fun mix(a: Int, b: Int, f: Float): Int {
        val g = f.coerceIn(0f, 1f)
        fun ch(x: Int, y: Int) = (x + (y - x) * g).roundToInt().coerceIn(0, 255)
        return Color.rgb(ch(Color.red(a), Color.red(b)), ch(Color.green(a), Color.green(b)), ch(Color.blue(a), Color.blue(b)))
    }
    fun alpha(color: Int, a: Int) = Color.argb(a.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    fun fill(color: Int, a: Int = 255) { p.style = Paint.Style.FILL; p.shader = null; p.color = color; p.alpha = a }
    fun stroke(color: Int, width: Float, a: Int = 255) {
        p.style = Paint.Style.STROKE; p.shader = null; p.color = color; p.alpha = a
        p.strokeWidth = max(1f, width); p.strokeCap = Paint.Cap.BUTT
    }
    fun rect(x0: Float, y0: Float, x1: Float, y1: Float, color: Int, a: Int = 255) { fill(color, a); c.drawRect(x0, y0, x1, y1, p) }
    fun line(x0: Float, y0: Float, x1: Float, y1: Float, color: Int, width: Float, a: Int = 255) {
        stroke(color, width, a); p.strokeCap = Paint.Cap.SQUARE; c.drawLine(x0, y0, x1, y1, p)
    }
    fun poly(points: List<Pair<Float, Float>>, color: Int, a: Int = 255) {
        val path = Path(); points.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
        path.close(); fill(color, a); c.drawPath(path, p)
    }
    fun diamond(cx: Float, cy: Float, s: Float, color: Int, a: Int = 255) {
        c.save(); c.translate(cx, cy); c.rotate(45f); fill(color, a); c.drawRect(-s, -s, s, s, p); c.restore()
    }
    fun star(cx: Float, cy: Float, r: Float, color: Int, a: Int = 255) {
        val path = Path()
        for (i in 0 until 10) {
            val ang = -PI / 2 + i * PI / 5; val rad = if (i % 2 == 0) r else r * 0.45f
            val x = cx + cos(ang).toFloat() * rad; val y = cy + sin(ang).toFloat() * rad
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close(); fill(color, a); c.drawPath(path, p)
    }

    fun measure(s: String, size: Float, font: Typeface, spacing: Float = 0f): Float {
        p.typeface = font; p.textSize = size; p.letterSpacing = spacing
        val m = p.measureText(s) + if (spacing != 0f) spacing * size * max(0, s.length - 1) else 0f
        p.letterSpacing = 0f; return m
    }
    fun fit(s: String, maxW: Float, size: Float, font: Typeface, spacing: Float = 0f): Float {
        if (s.isEmpty() || maxW <= 0f) return size
        val tw = measure(s, size, font, spacing)
        return if (tw > maxW) max(H * 0.010f, size * maxW / tw) else size
    }
    /** Draw text, auto-shrinking to [maxW] when given. Returns the size used. */
    fun txt(s: String, x: Float, y: Float, size: Float, color: Int, font: Typeface,
            align: Paint.Align = Paint.Align.CENTER, spacing: Float = 0f, maxW: Float = 0f, a: Int = 255): Float {
        if (s.isBlank()) return size
        val adj = fieldKey(s)?.let { opts.adjusts[it] }
        val scaled = size * (adj?.scale?.coerceIn(0.5f, 2f) ?: 1f)
        val sz = if (maxW > 0f) fit(s, maxW, scaled, font, spacing) else scaled
        fill(color, a); p.textSize = sz; p.typeface = font; p.textAlign = align; p.letterSpacing = spacing
        c.drawText(s, x + (adj?.dx ?: 0f) * W, y + (adj?.dy ?: 0f) * H, p)
        p.letterSpacing = 0f; p.alpha = 255
        return sz
    }

    private fun wrap(s: String, maxW: Float, size: Float, font: Typeface): List<String> {
        val lines = mutableListOf<String>(); var line = ""
        for (word in s.trim().split(Regex("\\s+"))) {
            if (word.isEmpty()) continue
            val test = if (line.isEmpty()) word else "$line $word"
            if (measure(test, size, font) > maxW && line.isNotEmpty()) { lines.add(line); line = word } else line = test
        }
        if (line.isNotEmpty()) lines.add(line)
        return lines
    }
    /** Wrapped body copy; shrinks until it fits [maxLines], ellipsises as a last resort. Returns last baseline. */
    fun body(x: Float, y: Float, maxW: Float, size: Float, color: Int, font: Typeface,
             align: Paint.Align = Paint.Align.CENTER, maxLines: Int = 3, lineH: Float = H * 0.034f, a: Int = 235): Float {
        if (d.body.isBlank()) return y
        val adj = opts.adjusts["body"]
        val bx = x + (adj?.dx ?: 0f) * W; val by = y + (adj?.dy ?: 0f) * H
        var sz = size * (adj?.scale?.coerceIn(0.5f, 2f) ?: 1f)
        var lines = wrap(d.body, maxW, sz, font)
        while (lines.size > maxLines && sz > H * 0.0145f) { sz *= 0.92f; lines = wrap(d.body, maxW, sz, font) }
        if (lines.size > maxLines) {
            lines = lines.take(maxLines).toMutableList()
            var last = lines.last()
            while (last.isNotEmpty() && measure("$last…", sz, font) > maxW) last = last.dropLast(1).trimEnd()
            lines[lines.lastIndex] = "$last…"
        }
        var ly = by
        for (l in lines) { txt(l, bx, ly, sz, color, font, align, a = a); ly += lineH * (sz / size).coerceIn(0.8f, 1f) }
        return ly - lineH
    }

    /** Logo centred on (cx, cy) — or left edge at cx when [left]. Optional plate behind it. */
    fun logoAt(cx: Float, cy: Float, maxW: Float, maxH: Float, plate: Int? = null, left: Boolean = false): Boolean {
        if (logos.isNotEmpty()) return true // custom logos drawn as overlay at user positions
        val bmp = logo ?: return false
        val scale = min(maxW / bmp.width, maxH / bmp.height)
        val dw = bmp.width * scale; val dh = bmp.height * scale
        val x0 = if (left) cx else cx - dw / 2; val y0 = cy - dh / 2
        if (plate != null) {
            val pad = H * 0.012f; fill(plate)
            c.drawRoundRect(RectF(x0 - pad, y0 - pad, x0 + dw + pad, y0 + dh + pad), H * 0.014f, H * 0.014f, p)
        }
        c.drawBitmap(bmp, null, RectF(x0, y0, x0 + dw, y0 + dh), bmpPaint)
        return true
    }

    /**
     * Seal / badge at (cx, cy). A user badge bitmap replaces the drawn seal.
     * [wax] draws an irregular wax stamp instead of a serrated foil rosette.
     */
    fun seal(cx: Float, cy: Float, r: Float, outer: Int, inner: Int, starColor: Int,
             ribbon: Int? = null, wax: Boolean = false) {
        if (badge != null) {
            val size = r * 3.7f
            c.drawBitmap(badge, null, RectF(cx - size / 2, cy + r * 0.15f - size / 2, cx + size / 2, cy + r * 0.15f + size / 2), bmpPaint)
            return
        }
        if (wax) {
            val path = Path(); val steps = 90
            for (i in 0..steps) {
                val ang = i.toFloat() / steps * 2 * PI
                val rad = r * (1f + 0.055f * sin(ang * 7 + 1.3).toFloat() + 0.035f * sin(ang * 13).toFloat())
                val x = cx + cos(ang).toFloat() * rad; val y = cy + sin(ang).toFloat() * rad
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            p.style = Paint.Style.FILL
            p.shader = RadialGradient(cx - r * 0.35f, cy - r * 0.4f, r * 1.8f,
                intArrayOf(mix(outer, Color.WHITE, 0.35f), outer, mix(outer, Color.BLACK, 0.35f)),
                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
            c.drawPath(path, p); p.shader = null
            stroke(alpha(starColor, 200), max(1.2f, H * 0.0022f)); c.drawCircle(cx, cy, r * 0.74f, p)
            star(cx, cy, r * 0.42f, starColor, 230)
            return
        }
        if (ribbon != null) {
            fill(ribbon)
            val rib = Path()
            rib.moveTo(cx - r * 0.52f, cy + r * 0.70f); rib.lineTo(cx - r * 0.92f, cy + r * 1.72f)
            rib.lineTo(cx - r * 0.28f, cy + r * 1.42f); rib.lineTo(cx, cy + r * 1.72f)
            rib.lineTo(cx + r * 0.28f, cy + r * 1.42f); rib.lineTo(cx + r * 0.92f, cy + r * 1.72f)
            rib.lineTo(cx + r * 0.52f, cy + r * 0.70f); rib.close(); c.drawPath(rib, p)
        }
        val serr = Path(); val teeth = 72
        for (i in 0..teeth) {
            val ang = i.toFloat() / teeth * 2 * PI
            val rad = r * if (i % 2 == 0) 1.07f else 0.97f
            val x = cx + cos(ang).toFloat() * rad; val y = cy + sin(ang).toFloat() * rad
            if (i == 0) serr.moveTo(x, y) else serr.lineTo(x, y)
        }
        serr.close()
        p.style = Paint.Style.FILL
        p.shader = RadialGradient(cx - r * 0.35f, cy - r * 0.35f, r * 1.8f,
            intArrayOf(mix(outer, Color.WHITE, 0.55f), outer, inner),
            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
        c.drawPath(serr, p); p.shader = null
        stroke(Color.WHITE, max(1.2f, H * 0.0022f), 235); c.drawCircle(cx, cy, r * 0.80f, p)
        stroke(Color.WHITE, max(1f, H * 0.0012f), 200); c.drawCircle(cx, cy, r * 0.66f, p)
        star(cx, cy, r * 0.40f, starColor)
    }

    fun sigBlock(cx: Float, lineY: Float, halfW: Float, bmp: Bitmap?, name: String, title: String,
                 color: Int, lineColor: Int, plate: Int? = null) {
        if (bmp != null) {
            val maxH = H * 0.068f; val maxW = halfW * 1.72f
            val scale = min(maxW / bmp.width, maxH / bmp.height)
            val dw = bmp.width * scale; val dh = bmp.height * scale
            val x0 = cx - dw / 2; val y1 = lineY - H * 0.008f
            if (plate != null) {
                val pad = H * 0.008f; fill(plate)
                c.drawRoundRect(RectF(x0 - pad, y1 - dh - pad, x0 + dw + pad, y1 + pad), H * 0.010f, H * 0.010f, p)
            }
            c.drawBitmap(bmp, null, RectF(x0, y1 - dh, x0 + dw, y1), bmpPaint)
        }
        line(cx - halfW, lineY, cx + halfW, lineY, lineColor, H * 0.0018f)
        txt(name, cx, lineY + H * 0.032f, H * 0.0235f, color, sansB, maxW = halfW * 2.05f)
        txt(title, cx, lineY + H * 0.058f, H * 0.0195f, color, sans, maxW = halfW * 2.05f, a = 210)
    }
    fun dateBlock(cx: Float, lineY: Float, halfW: Float, color: Int, lineColor: Int) {
        line(cx - halfW, lineY, cx + halfW, lineY, lineColor, H * 0.0018f)
        txt(d.date, cx, lineY + H * 0.032f, H * 0.0235f, color, sansB, maxW = halfW * 2.05f)
        txt("Date of Issue", cx, lineY + H * 0.058f, H * 0.0195f, color, sans, a = 210)
    }

    /**
     * Standard three-slot footer: signature | seal | signature-or-date.
     * With a second signatory the date moves to a small line above the seal.
     * [dateFirst] swaps the outer slots (date left, signature right).
     */
    fun footer3(leftCx: Float, midCx: Float, rightCx: Float, lineY: Float, halfW: Float,
                color: Int, lineColor: Int, sealCy: Float, sealR: Float,
                sealOuter: Int, sealInner: Int, sealStar: Int, ribbon: Int? = null,
                wax: Boolean = false, plate: Int? = null, dateFirst: Boolean = false, dateAbove: Boolean = true) {
        val has2 = d.sign2Name.isNotBlank() || sig2 != null
        when {
            has2 -> {
                sigBlock(leftCx, lineY, halfW, sig1, d.sign1Name, d.sign1Title, color, lineColor, plate)
                sigBlock(rightCx, lineY, halfW, sig2, d.sign2Name, d.sign2Title, color, lineColor, plate)
                if (dateAbove) txt(d.date, midCx, sealCy - sealR * 2.15f, H * 0.020f, color, sans, maxW = W * 0.30f, a = 220)
            }
            dateFirst -> {
                dateBlock(leftCx, lineY, halfW, color, lineColor)
                sigBlock(rightCx, lineY, halfW, sig1, d.sign1Name, d.sign1Title, color, lineColor, plate)
            }
            else -> {
                sigBlock(leftCx, lineY, halfW, sig1, d.sign1Name, d.sign1Title, color, lineColor, plate)
                dateBlock(rightCx, lineY, halfW, color, lineColor)
            }
        }
        seal(midCx, sealCy, sealR, sealOuter, sealInner, sealStar, ribbon, wax)
    }

    fun certId(x: Float, y: Float, color: Int, align: Paint.Align = Paint.Align.LEFT, a: Int = 200, maxW: Float = W * 0.34f) {
        if (d.certId.isBlank()) return
        txt("Certificate ID: ${d.certId}", x, y, H * 0.0175f, color, sans, align, maxW = maxW, a = a)
    }

    /** Engraved guilloche band (Classic Gold frame). */
    fun guilloche(x0: Float, y0: Float, x1: Float, y1: Float, horizontal: Boolean, c1: Int, c2: Int) {
        p.style = Paint.Style.STROKE; p.strokeWidth = max(1f, H * 0.0011f)
        for (phase in 0..2) {
            p.color = if (phase == 1) c2 else c1; p.alpha = if (phase == 1) 110 else 165
            val path = Path(); val len = if (horizontal) x1 - x0 else y1 - y0
            val amp = (if (horizontal) y1 - y0 else x1 - x0) * 0.32f
            val mid = if (horizontal) (y0 + y1) / 2 else (x0 + x1) / 2
            val waves = (len / (H * 0.055f)).roundToInt().coerceAtLeast(6); val steps = waves * 24
            for (i in 0..steps) {
                val f = i.toFloat() / steps
                val off = sin(f * waves * 2 * PI + phase * 2.1).toFloat() * amp
                val px = if (horizontal) x0 + len * f else mid + off
                val py = if (horizontal) mid + off else y0 + len * f
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            c.drawPath(path, p)
        }
        p.alpha = 255
    }
    fun rosette(cx: Float, cy: Float, r: Float, c1: Int, c2: Int) {
        p.style = Paint.Style.STROKE; p.strokeWidth = max(1f, H * 0.0011f)
        for (ring in 0..2) {
            p.color = if (ring == 1) c2 else c1; p.alpha = 195 - ring * 45
            val path = Path(); val bigR = r * (1f - ring * 0.22f); val rr = bigR * 0.38f; val dd = bigR * 0.62f
            val steps = 300
            for (i in 0..steps) {
                val ang = i.toFloat() / steps * 2 * PI
                val px = cx + ((bigR - rr) * cos(ang) + dd * cos((bigR - rr) / rr * ang)).toFloat()
                val py = cy + ((bigR - rr) * sin(ang) - dd * sin((bigR - rr) / rr * ang)).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            c.drawPath(path, p)
        }
        p.alpha = 255; fill(c1); c.drawCircle(cx, cy, r * 0.10f, p)
    }

    /** Botanical leaf: rotated ellipse with a centre vein. */
    fun leaf(cx: Float, cy: Float, len: Float, angleDeg: Float, color: Int, a: Int = 255) {
        c.save(); c.translate(cx, cy); c.rotate(angleDeg)
        fill(color, a); c.drawOval(RectF(-len / 2, -len * 0.20f, len / 2, len * 0.20f), p)
        stroke(Color.WHITE, max(1f, H * 0.0012f), 130); c.drawLine(-len * 0.42f, 0f, len * 0.42f, 0f, p)
        c.restore()
    }

    /** Shield outline path centred on cx, top edge at topY. */
    fun shieldPath(cx: Float, topY: Float, sw: Float, sh: Float): Path {
        val path = Path()
        path.moveTo(cx - sw / 2, topY)
        path.lineTo(cx + sw / 2, topY)
        path.lineTo(cx + sw / 2, topY + sh * 0.42f)
        path.cubicTo(cx + sw / 2, topY + sh * 0.78f, cx + sw * 0.28f, topY + sh * 0.94f, cx, topY + sh)
        path.cubicTo(cx - sw * 0.28f, topY + sh * 0.94f, cx - sw / 2, topY + sh * 0.78f, cx - sw / 2, topY + sh * 0.42f)
        path.close(); return path
    }

    /**
     * Centred text stack shared by the centred layouts. [gap] compresses the
     * vertical rhythm when a logo occupies the top slot. Returns body bottom.
     */
    fun stack(cx: Float, orgY: Float, maxW: Float, headColor: Int, textColor: Int,
              headPref: Typeface, bodyPref: Typeface, namePref: Typeface,
              gap: Float = 1f, titleCaps: Boolean = false, titleSize: Float = H * 0.052f,
              nameSize: Float = H * 0.082f, orgColor: Int = headColor, orgSize: Float = H * 0.033f,
              divider: Int = 1, pill: Boolean = false, presented: String = "PROUDLY PRESENTED TO",
              bodyMaxW: Float = maxW * 0.86f, showOrg: Boolean = true): Float {
        val g = gap; val hs = 0.90f + 0.10f * g
        if (showOrg) txt(d.org.uppercase(), cx, orgY, orgSize * hs, orgColor, sansB,
            spacing = 0.12f, maxW = maxW)
        when (divider) {
            1 -> { rect(cx - W * 0.075f, orgY + H * 0.020f * g, cx + W * 0.075f, orgY + H * 0.0235f * g, accent)
                   diamond(cx, orgY + H * 0.0218f * g, H * 0.0105f, accent) }
            2 -> { line(cx - W * 0.16f, orgY + H * 0.022f * g, cx - W * 0.025f, orgY + H * 0.022f * g, accent, H * 0.0018f)
                   line(cx + W * 0.025f, orgY + H * 0.022f * g, cx + W * 0.16f, orgY + H * 0.022f * g, accent, H * 0.0018f)
                   diamond(cx, orgY + H * 0.022f * g, H * 0.009f, accent) }
            3 -> { // flourish: tapered rules with end dots
                   line(cx - W * 0.17f, orgY + H * 0.022f * g, cx - W * 0.02f, orgY + H * 0.022f * g, accent, H * 0.0026f)
                   line(cx + W * 0.02f, orgY + H * 0.022f * g, cx + W * 0.17f, orgY + H * 0.022f * g, accent, H * 0.0026f)
                   fill(accent); c.drawCircle(cx - W * 0.185f, orgY + H * 0.022f * g, H * 0.005f, p)
                   c.drawCircle(cx + W * 0.185f, orgY + H * 0.022f * g, H * 0.005f, p)
                   diamond(cx, orgY + H * 0.022f * g, H * 0.010f, accent) }
        }
        val title = if (titleCaps) d.title.uppercase() else d.title
        txt(title, cx, orgY + H * 0.118f * g, titleSize * hs, headColor, head(headPref),
            spacing = if (titleCaps) 0.06f else 0f, maxW = maxW)
        txt(presented, cx, orgY + H * 0.168f * g, H * 0.0205f * hs, accent, sansB, spacing = 0.28f, maxW = maxW * 0.9f)
        txt(d.recipient, cx, orgY + H * 0.258f * g, nameSize * hs, textColor, nameF(namePref), maxW = maxW * 0.97f)
        rect(cx - maxW * 0.24f, orgY + H * 0.278f * g, cx + maxW * 0.24f, orgY + H * 0.2805f * g, accent)
        val achY = orgY + H * 0.330f * g
        if (pill && d.achievement.isNotBlank()) {
            val sz = fit(d.achievement.uppercase(), maxW * 0.8f, H * 0.021f * hs, sansB, 0.14f)
            val tw = measure(d.achievement.uppercase(), sz, sansB, 0.14f)
            val pw = tw + H * 0.055f; val ph = H * 0.042f * hs
            stroke(accent, H * 0.0022f)
            c.drawRoundRect(RectF(cx - pw / 2, achY - ph * 0.78f, cx + pw / 2, achY + ph * 0.30f), ph / 2, ph / 2, p)
            txt(d.achievement.uppercase(), cx, achY, sz, accent, sansB, spacing = 0.14f)
        } else {
            txt(d.achievement, cx, achY, H * 0.0295f * hs, accent, sansB, maxW = maxW * 0.92f)
        }
        txt(d.course, cx, orgY + H * 0.380f * g, H * 0.039f * hs, headColor, head(headPref), maxW = maxW * 0.95f)
        return body(cx, orgY + H * 0.430f * g, bodyMaxW, H * 0.0235f * hs, textColor, bodyF(bodyPref))
    }
}

object CertRenderer {
    @JvmOverloads
    fun render(d: CertData, t: Template, logo: Bitmap?, sig1: Bitmap?, sig2: Bitmap?,
               fontStyle: Int = 0, accentOverride: Int? = null, w: Int = 1754, h: Int = 1240,
               badge: Bitmap? = null, bgImage: Bitmap? = null, bgOpacity: Float = 0f,
               logos: List<LogoPlacement> = emptyList(), bgTransform: BgTransform = BgTransform(),
               opts: RenderOptions = RenderOptions()): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val r = Ctx(Canvas(bmp), d, t, accentOverride ?: t.accent, accentOverride != null,
            logo, sig1, sig2, badge, fontStyle, w, h, bgImage, bgOpacity, logos, bgTransform, opts)
        r.c.drawColor(t.bg)
        drawBackground(r)
        when (t.style) {
            1 -> royalNavy(r); 2 -> emerald(r); 3 -> crimson(r); 4 -> swiss(r)
            5 -> corporate(r); 6 -> vintage(r); 7 -> violet(r); 8 -> ocean(r)
            9 -> sunset(r); 10 -> blackGold(r); 11 -> academic(r)
            12 -> artDeco(r); 13 -> bauhaus(r); 14 -> corpHeader(r); 15 -> laurel(r)
            16 -> ribbonBanner(r); 17 -> prism(r); 18 -> memphis(r); 19 -> blueprint(r)
            20 -> marble(r); 21 -> watercolor(r); 22 -> varsity(r); 23 -> portico(r)
            24 -> ticket(r); 25 -> hexagon(r); 26 -> isometric(r); 27 -> chalkboard(r)
            28 -> riso(r); 29 -> mountain(r); 30 -> circuit(r); 31 -> patchwork(r)
            32 -> astrolabe(r); 33 -> brushstroke(r); 34 -> chevron(r); 35 -> archWindow(r)
            36 -> splitDuo(r); 37 -> topo(r); 38 -> starburst(r); 39 -> editorial(r)
            else -> classic(r)
        }
        drawCustomLogos(r)
        drawWatermark(r)
        drawExpiry(r)
        drawQr(r)
        return bmp
    }

    /** User background photo: full-bleed centre-crop over the template base
     *  colour, alpha = chosen opacity. Layout, decorations and text draw on
     *  top, so preview / PNG / PDF / batch all honour it identically. */
    /** Exact centre-crop source rectangle for CSS-style `cover`: the crop
     *  has the certificate aspect ratio, so drawing it into (0,0,W,H)
     *  fills every edge with no gap, letterbox or distortion. */
    fun coverSourceRect(imgW: Int, imgH: Int, destW: Int, destH: Int): Rect {
        require(imgW > 0 && imgH > 0 && destW > 0 && destH > 0)
        val imgAspect = imgW.toDouble() / imgH
        val destAspect = destW.toDouble() / destH
        return if (imgAspect > destAspect) {
            val cropW = (imgH * destAspect).toInt().coerceIn(1, imgW)
            val left = (imgW - cropW) / 2
            Rect(left, 0, left + cropW, imgH)
        } else {
            val cropH = (imgW / destAspect).toInt().coerceIn(1, imgH)
            val top = (imgH - cropH) / 2
            Rect(0, top, imgW, top + cropH)
        }
    }

    fun coverSourceRect(imgW: Int, imgH: Int, destW: Int, destH: Int, tr: BgTransform): Rect {
        val base = coverSourceRect(imgW, imgH, destW, destH)
        val zoom = tr.zoom.coerceIn(1f, 3f)
        val cropW = (base.width() / zoom).toInt().coerceIn(1, imgW)
        val cropH = (base.height() / zoom).toInt().coerceIn(1, imgH)
        val maxLeft = imgW - cropW; val maxTop = imgH - cropH
        val left = (maxLeft * tr.focalX.coerceIn(0f, 1f)).toInt().coerceIn(0, maxLeft)
        val top = (maxTop * tr.focalY.coerceIn(0f, 1f)).toInt().coerceIn(0, maxTop)
        return Rect(left, top, left + cropW, top + cropH)
    }

    private fun drawWatermark(r: Ctx) {
        val alpha = (r.opts.watermarkOpacity.coerceIn(0f, 0.6f) * 255).toInt()
        if (alpha <= 0) return
        r.opts.watermarkImage?.let { img ->
            if (img.width > 0 && img.height > 0) {
                val dw = r.W * 0.52f; val dh = dw * img.height / img.width
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.alpha = alpha }
                r.c.drawBitmap(img, null, RectF(r.W / 2 - dw / 2, r.H / 2 - dh / 2, r.W / 2 + dw / 2, r.H / 2 + dh / 2), paint)
            }
        }
        val text = r.opts.watermarkText.trim()
        if (text.isNotEmpty()) {
            r.c.save(); r.c.translate(r.W / 2, r.H / 2); r.c.rotate(-24f)
            val size = r.fit(text, r.W * 0.92f, r.H * 0.115f, r.sansB, 0.08f)
            for (row in -1..1)
                r.txt(text.uppercase(), 0f, row * r.H * 0.34f + size * 0.35f, size,
                    r.t.primary, r.sansB, spacing = 0.08f, a = alpha)
            r.c.restore()
        }
    }

    private fun drawExpiry(r: Ctx) {
        val expiry = r.opts.expiry.trim()
        if (expiry.isEmpty()) return
        val label = "Valid until: $expiry"
        val size = r.H * 0.019f
        val tw = r.measure(label, size, r.sansB)
        val pad = r.H * 0.012f
        val x0 = r.W * 0.045f; val y1 = r.H * 0.962f
        r.fill(Color.WHITE, 225)
        r.c.drawRoundRect(RectF(x0 - pad, y1 - size - pad * 1.4f, x0 + tw + pad, y1 + pad * 0.6f),
            r.H * 0.010f, r.H * 0.010f, r.p)
        r.txt(label, x0, y1, size, 0xFF17202A.toInt(), r.sansB, Paint.Align.LEFT)
    }

    private fun drawQr(r: Ctx) {
        val payload = r.opts.qrPayload?.takeIf { it.isNotBlank() } ?: return
        val matrix = QrCode.encode(payload)
        val n = matrix.size
        val box = r.H * 0.155f
        val quiet = box * 0.07f
        val x1 = r.W * 0.968f; val y1 = r.H * 0.968f
        val x0 = x1 - box; val y0 = y1 - box - r.H * 0.026f
        r.fill(Color.WHITE, 242)
        r.c.drawRoundRect(RectF(x0, y0, x1, y1), r.H * 0.012f, r.H * 0.012f, r.p)
        r.stroke(0xFF17202A.toInt(), max(1f, r.H * 0.0016f), 160)
        r.c.drawRoundRect(RectF(x0, y0, x1, y1), r.H * 0.012f, r.H * 0.012f, r.p)
        val cell = (box - quiet * 2) / n
        r.fill(0xFF111111.toInt())
        for (yy in 0 until n) for (xx in 0 until n) if (matrix[yy][xx]) {
            val cx0 = x0 + quiet + xx * cell; val cy0 = y0 + quiet + yy * cell
            r.c.drawRect(cx0, cy0, cx0 + cell + 0.6f, cy0 + cell + 0.6f, r.p)
        }
        r.txt("SCAN TO VERIFY", (x0 + x1) / 2, y1 - r.H * 0.008f, r.H * 0.0155f,
            0xFF17202A.toInt(), r.sansB, spacing = 0.12f)
    }

    private fun drawCustomLogos(r: Ctx) {
        for (item in r.logos) {
            val bmp = item.bitmap
            if (bmp.width <= 0 || bmp.height <= 0) continue
            val dw = (item.size.coerceIn(0.04f, 0.45f) * r.W)
            val dh = dw * bmp.height / bmp.width
            val cx = item.x.coerceIn(0.02f, 0.98f) * r.W
            val cy = item.y.coerceIn(0.02f, 0.98f) * r.H
            val x0 = cx - dw / 2; val y0 = cy - dh / 2
            if (item.plate) {
                val pad = r.H * 0.012f
                r.fill(Color.WHITE, 235)
                r.c.drawRoundRect(RectF(x0 - pad, y0 - pad, x0 + dw + pad, y0 + dh + pad),
                    r.H * 0.014f, r.H * 0.014f, r.p)
            }
            r.c.drawBitmap(bmp, null, RectF(x0, y0, x0 + dw, y0 + dh), r.bmpPaint)
        }
    }

    private fun drawBackground(r: Ctx) {
        val img = r.bgImage ?: return
        val alpha = (r.bgOpacity.coerceIn(0f, 1f) * 255).toInt()
        if (alpha <= 0 || img.width <= 0 || img.height <= 0) return
        val src = coverSourceRect(img.width, img.height, r.w, r.h, r.bgTransform)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.alpha = alpha }
        // Destination is the complete certificate, edge to edge.
        r.c.drawBitmap(img, src, Rect(0, 0, r.w, r.h), paint)
    }

    // ---------------------------------------------------------------- 0
    /** Classic Gold: centred, engraved guilloche frame, seal bottom-centre. */
    private fun classic(r: Ctx) {
        val (W, H, t) = Triple(r.W, r.H, r.t)
        r.stroke(r.accent, H * 0.006f); r.c.drawRect(W * 0.035f, H * 0.045f, W * 0.965f, H * 0.955f, r.p)
        r.stroke(t.primary, H * 0.0022f); r.c.drawRect(W * 0.047f, H * 0.062f, W * 0.953f, H * 0.938f, r.p)
        for ((fx, fy) in listOf(0.035f to 0.045f, 0.965f to 0.045f, 0.035f to 0.955f, 0.965f to 0.955f))
            r.diamond(W * fx, H * fy, H * 0.016f, r.accent)
        val bx0 = W * 0.056f; val bx1 = W * 0.944f; val by0 = H * 0.074f; val by1 = H * 0.926f; val band = H * 0.024f
        r.guilloche(bx0, by0, bx1, by0 + band, true, r.accent, t.primary)
        r.guilloche(bx0, by1 - band, bx1, by1, true, r.accent, t.primary)
        r.guilloche(bx0, by0, bx0 + band * 0.72f, by1, false, r.accent, t.primary)
        r.guilloche(bx1 - band * 0.72f, by0, bx1, by1, false, r.accent, t.primary)
        r.rosette(bx0 + band * 0.36f, by0 + band / 2, band * 0.8f, r.accent, t.primary)
        r.rosette(bx1 - band * 0.36f, by0 + band / 2, band * 0.8f, r.accent, t.primary)
        r.rosette(bx0 + band * 0.36f, by1 - band / 2, band * 0.8f, r.accent, t.primary)
        r.rosette(bx1 - band * 0.36f, by1 - band / 2, band * 0.8f, r.accent, t.primary)
        // watermark monogram (never over a user background photo)
        if (!r.hasBg) r.txt((r.d.org.firstOrNull() ?: 'C').toString().uppercase(), W / 2, H * 0.655f, H * 0.44f,
            r.accent, r.serifB, a = 20)
        val hasLogo = r.logoAt(W / 2, H * 0.128f, W * 0.20f, H * 0.082f)
        r.stack(W / 2, if (hasLogo) H * 0.212f else H * 0.152f, W * 0.82f, t.primary, t.text,
            r.serifB, r.serif, r.serifB, gap = if (hasLogo) 0.87f else 1f)
        r.footer3(W * 0.22f, W * 0.50f, W * 0.78f, H * 0.848f, W * 0.085f, t.text, t.text,
            H * 0.812f, H * 0.056f, r.accent, t.primary, Color.WHITE, ribbon = 0xFF7F1D1D.toInt())
        r.certId(W * 0.078f, H * 0.132f, t.text)
        // microtext fitted inside the frame
        val unit = "CERTIFICATEMITRA • VERIFIED ACHIEVEMENT • "
        val microSize = H * 0.0105f
        val reps = max(1, (W * 0.80f / r.measure(unit, microSize, r.sans)).toInt())
        r.txt(unit.repeat(reps).trim(), W / 2, H * 0.982f, microSize, t.primary, r.sans, a = 120)
    }

    // ---------------------------------------------------------------- 1
    /** Royal Navy: solid left sidebar (logo + seal + ID), left-aligned body. */
    private fun royalNavy(r: Ctx) {
        val (W, H, t) = Triple(r.W, r.H, r.t)
        val side = W * 0.235f
        r.rect(0f, 0f, side, H, t.primary, r.decorAlpha)
        r.rect(side, 0f, side + W * 0.004f, H, r.accent)
        r.rect(side + W * 0.009f, 0f, side + W * 0.0105f, H, r.accent, 140)
        // sidebar ornament column
        r.diamond(side / 2, H * 0.055f, H * 0.011f, r.accent)
        r.line(side * 0.28f, H * 0.055f, side * 0.42f, H * 0.055f, r.accent, H * 0.0018f, 180)
        r.line(side * 0.58f, H * 0.055f, side * 0.72f, H * 0.055f, r.accent, H * 0.0018f, 180)
        if (!r.logoAt(side / 2, H * 0.165f, side * 0.68f, H * 0.125f, plate = Color.WHITE)) {
            r.stroke(r.accent, H * 0.003f); r.c.drawCircle(side / 2, H * 0.165f, H * 0.058f, r.p)
            r.stroke(r.accent, H * 0.0014f, 170); r.c.drawCircle(side / 2, H * 0.165f, H * 0.048f, r.p)
            r.txt((r.d.org.firstOrNull() ?: 'C').toString().uppercase(), side / 2, H * 0.165f + H * 0.026f,
                H * 0.062f, Color.WHITE, r.serifB)
        }
        r.txt("ESTABLISHED", side / 2, H * 0.272f, H * 0.016f, r.accent, r.sansB, spacing = 0.30f, maxW = side * 0.9f)
        r.txt("EXCELLENCE", side / 2, H * 0.298f, H * 0.016f, Color.WHITE, r.sansB, spacing = 0.30f, maxW = side * 0.9f, a = 220)
        r.seal(side / 2, H * 0.565f, H * 0.060f, r.accent, t.primary, Color.WHITE, ribbon = 0xFF7F1D1D.toInt())
        r.txt("VERIFIED", side / 2, H * 0.712f, H * 0.017f, r.accent, r.sansB, spacing = 0.34f, maxW = side * 0.9f)
        r.line(side * 0.34f, H * 0.735f, side * 0.66f, H * 0.735f, r.accent, H * 0.0016f, 180)
        if (r.d.certId.isNotBlank()) {
            r.txt("CERTIFICATE ID", side / 2, H * 0.905f, H * 0.0145f, Color.WHITE, r.sans, spacing = 0.22f, a = 190)
            r.txt(r.d.certId, side / 2, H * 0.935f, H * 0.020f, Color.WHITE, r.sansB, maxW = side * 0.88f)
        }
        // left-aligned content
        val x = W * 0.305f; val maxW = W * 0.635f
        r.txt(r.d.org.uppercase(), x, H * 0.150f, H * 0.031f, t.primary, r.sansB,
            Paint.Align.LEFT, spacing = 0.14f, maxW = maxW)
        r.rect(x, H * 0.172f, x + W * 0.085f, H * 0.1765f, r.accent)
        r.txt(r.d.title, x, H * 0.262f, H * 0.058f, t.primary, r.head(r.serifB), Paint.Align.LEFT, maxW = maxW)
        r.txt("PROUDLY PRESENTED TO", x, H * 0.312f, H * 0.020f, r.mix(r.accent, t.text, 0.25f), r.sansB,
            Paint.Align.LEFT, spacing = 0.28f, maxW = maxW)
        r.txt(r.d.recipient, x, H * 0.402f, H * 0.078f, t.text, r.nameF(r.serifB), Paint.Align.LEFT, maxW = maxW)
        r.line(x, H * 0.426f, x + maxW * 0.72f, H * 0.426f, r.accent, H * 0.0022f)
        r.txt(r.d.achievement, x, H * 0.476f, H * 0.029f, r.mix(r.accent, t.text, 0.20f), r.sansB,
            Paint.Align.LEFT, maxW = maxW)
        r.txt(r.d.course, x, H * 0.526f, H * 0.038f, t.primary, r.head(r.serifB), Paint.Align.LEFT, maxW = maxW)
        r.body(x, H * 0.576f, W * 0.60f, H * 0.0235f, t.text, r.bodyF(r.serif), Paint.Align.LEFT)
        val has2 = r.d.sign2Name.isNotBlank() || r.sig2 != null
        r.sigBlock(x + W * 0.085f, H * 0.852f, W * 0.085f, r.sig1, r.d.sign1Name, r.d.sign1Title, t.text, t.text)
        if (has2) {
            r.sigBlock(W * 0.795f, H * 0.852f, W * 0.085f, r.sig2, r.d.sign2Name, r.d.sign2Title, t.text, t.text)
            r.txt(r.d.date, W * 0.622f, H * 0.852f, H * 0.020f, t.text, r.sans, maxW = W * 0.20f, a = 220)
            r.txt("Date of Issue", W * 0.622f, H * 0.878f, H * 0.0165f, t.text, r.sans, a = 190)
        } else {
            r.dateBlock(W * 0.795f, H * 0.852f, W * 0.085f, t.text, t.text)
        }
    }

    // ---------------------------------------------------------------- 2
    /** Emerald Botanical: concentric corner arcs + leaf sprigs, date-first footer. */
    private fun emerald(r: Ctx) {
        val (W, H, t) = Triple(r.W, r.H, r.t)
        // corner arcs (top-left + bottom-right)
        for ((cx, cy, start) in listOf(Triple(0f, 0f, 0f), Triple(W, H, 180f))) {
            for (i in 0..4) {
                val rad = H * (0.100f + i * 0.0325f)
                r.stroke(if (i % 2 == 0) r.accent else t.primary, H * (0.010f - i * 0.0014f), 235 - i * 28)
                r.c.drawArc(RectF(cx - rad, cy - rad, cx + rad, cy + rad), start, 90f, false, r.p)
            }
        }
        // leaf sprigs along the two arc corners
        fun sprig(ox: Float, oy: Float, dirX: Float, dirY: Float, baseAngle: Float) {
            r.stroke(t.primary, H * 0.0026f, 200)
            val path = Path(); path.moveTo(ox, oy)
            path.quadTo(ox + dirX * W * 0.045f, oy + dirY * H * 0.038f, ox + dirX * W * 0.095f, oy + dirY * H * 0.088f)
            r.c.drawPath(path, r.p)
            for (i in 0..4) {
                val f = 0.18f + i * 0.19f
                val lx = ox + dirX * W * 0.095f * f; val ly = oy + dirY * H * 0.088f * f * f
                r.leaf(lx, ly, H * (0.068f - i * 0.006f), baseAngle + (if (i % 2 == 0) -32f else 32f) * dirX,
                    if (i % 2 == 0) r.accent else t.primary, 235)
            }
        }
        sprig(W * 0.018f, H * 0.030f, 1f, 1f, 38f)
        sprig(W * 0.982f, H * 0.970f, -1f, -1f, 218f)
        // thin inner frame, open at the arc corners
        r.stroke(t.primary, H * 0.0020f, 200)
        r.c.drawRect(W * 0.045f, H * 0.058f, W * 0.955f, H * 0.942f, r.p)
        val hasLogo = r.logoAt(W / 2, H * 0.118f, W * 0.18f, H * 0.075f)
        r.stack(W / 2, if (hasLogo) H * 0.200f else H * 0.148f, W * 0.80f, t.primary, t.text,
            r.serifB, r.sans, r.serifB, gap = if (hasLogo) 0.88f else 1f, divider = 2)
        r.footer3(W * 0.22f, W * 0.50f, W * 0.78f, H * 0.848f, W * 0.085f, t.text, t.primary,
            H * 0.812f, H * 0.054f, r.accent, t.primary, Color.WHITE, ribbon = t.primary, dateFirst = true)
        r.certId(W * 0.925f, H * 0.105f, t.text, Paint.Align.RIGHT)
    }

    // ---------------------------------------------------------------- 3
    /** Crimson Diploma: double-rule border, spaced caps title, seal left / signatures right. */
    private fun crimson(r: Ctx) {
        val (W, H, t) = Triple(r.W, r.H, r.t)
        r.stroke(t.primary, H * 0.009f); r.c.drawRect(W * 0.032f, H * 0.042f, W * 0.968f, H * 0.958f, r.p)
        r.stroke(r.accent, H * 0.0022f); r.c.drawRect(W * 0.046f, H * 0.060f, W * 0.954f, H * 0.940f, r.p)
        r.stroke(t.primary, H * 0.0014f, 170); r.c.drawRect(W * 0.053f, H * 0.069f, W * 0.947f, H * 0.931f, r.p)
        for ((fx, fy) in listOf(0.032f to 0.042f, 0.968f to 0.042f, 0.032f to 0.958f, 0.968f to 0.958f)) {
            if (!r.hasBg) { r.fill(t.bg); r.c.drawRect(W * fx - H * 0.016f, H * fy - H * 0.016f, W * fx + H * 0.016f, H * fy + H * 0.016f, r.p) }
            r.diamond(W * fx, H * fy, H * 0.013f, r.accent)
        }
        val hasLogo = r.logoAt(W / 2, H * 0.122f, W * 0.17f, H * 0.072f)
        val orgY = if (hasLogo) H * 0.198f else H * 0.142f
        r.txt(r.d.org.uppercase(), W / 2, orgY, H * 0.028f, t.primary, r.sansB, spacing = 0.22f, maxW = W * 0.80f)
        // small crest diamond row
        r.line(W * 0.40f, orgY + H * 0.030f, W * 0.472f, orgY + H * 0.030f, r.accent, H * 0.0018f)
        r.line(W * 0.528f, orgY + H * 0.030f, W * 0.60f, orgY + H * 0.030f, r.accent, H * 0.0018f)
        r.diamond(W / 2, orgY + H * 0.030f, H * 0.011f, t.primary)
        r.diamond(W * 0.482f, orgY + H * 0.030f, H * 0.006f, r.accent)
        r.diamond(W * 0.518f, orgY + H * 0.030f, H * 0.006f, r.accent)
        val g = if (hasLogo) 0.88f else 1f
        r.txt(r.d.title.uppercase(), W / 2, orgY + H * 0.112f * g, H * 0.046f, t.primary, r.head(r.serifB),
            spacing = 0.07f, maxW = W * 0.84f)
        r.txt("THIS IS TO CERTIFY THAT", W / 2, orgY + H * 0.160f * g, H * 0.020f, r.accent, r.sansB,
            spacing = 0.30f, maxW = W * 0.80f)
        r.txt(r.d.recipient, W / 2, orgY + H * 0.250f * g, H * 0.080f, t.text, r.nameF(r.serifB), maxW = W * 0.82f)
        r.line(W * 0.32f, orgY + H * 0.272f * g, W * 0.68f, orgY + H * 0.272f * g, r.accent, H * 0.0020f)
        r.txt(r.d.achievement, W / 2, orgY + H * 0.322f * g, H * 0.028f, r.accent, r.sansB, maxW = W * 0.78f)
        r.txt(r.d.course, W / 2, orgY + H * 0.370f * g, H * 0.037f, t.primary, r.head(r.serifB), maxW = W * 0.80f)
        r.body(W / 2, orgY + H * 0.418f * g, W * 0.70f, H * 0.023f, t.text, r.bodyF(r.serif))
        // seal left, signatures right
        r.seal(W * 0.165f, H * 0.815f, H * 0.060f, r.accent, t.primary, Color.WHITE, ribbon = t.primary)
        val has2 = r.d.sign2Name.isNotBlank() || r.sig2 != null
        if (has2) {
            r.sigBlock(W * 0.545f, H * 0.848f, W * 0.105f, r.sig1, r.d.sign1Name, r.d.sign1Title, t.text, t.text)
            r.sigBlock(W * 0.815f, H * 0.848f, W * 0.105f, r.sig2, r.d.sign2Name, r.d.sign2Title, t.text, t.text)
            r.txt(r.d.date, W * 0.075f, H * 0.112f, H * 0.019f, t.text, r.sans, Paint.Align.LEFT, maxW = W * 0.24f, a = 220)
        } else {
            r.dateBlock(W * 0.485f, H * 0.848f, W * 0.095f, t.text, t.text)
            r.sigBlock(W * 0.785f, H * 0.848f, W * 0.115f, r.sig1, r.d.sign1Name, r.d.sign1Title, t.text, t.text)
        }
        r.certId(W * 0.925f, H * 0.112f, t.text, Paint.Align.RIGHT)
    }

    // ---------------------------------------------------------------- 4
    /** Minimal Swiss: no border, huge left-aligned poster type, hairline footer grid. */
    private fun swiss(r: Ctx) {
        val (W, H, t) = Triple(r.W, r.H, r.t)
        val x = W * 0.070f
        r.rect(x, H * 0.072f, x + W * 0.030f, H * 0.080f, r.accent)
        r.txt(r.d.org.uppercase(), x + W * 0.042f, H * 0.088f, H * 0.024f, t.text, r.sansB,
            Paint.Align.LEFT, spacing = 0.16f, maxW = W * 0.55f)
        val hasLogo = r.logoAt(W * 0.930f, H * 0.082f, W * 0.16f, H * 0.070f)
        if (!hasLogo) r.certId(W * 0.930f, H * 0.088f, t.text, Paint.Align.RIGHT)
        // huge title, one word per line (max 3 lines)
        val words = r.d.title.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val titleLines = when {
            words.size <= 3 -> words
            else -> {
                val per = ceil(words.size / 3.0).toInt()
                words.chunked(per).map { it.joinToString(" ") }
            }
        }.ifEmpty { listOf(r.d.title) }
        val headFont = r.head(r.sansB)
        var titleSize = H * 0.118f
        for (l in titleLines) titleSize = min(titleSize, r.fit(l, W * 0.54f, titleSize, headFont))
        var ty = H * 0.128f + titleSize * 0.92f
        for (l in titleLines) { r.txt(l, x, ty, titleSize, t.text, headFont, Paint.Align.LEFT); ty += titleSize * 1.04f }
        val titleBottom = ty - titleSize * 1.04f
        // right meta column aligned with the title block
        val mx = W * 0.845f
        r.txt("ACHIEVEMENT", mx, H * 0.170f, H * 0.017f, r.accent, r.sansB, Paint.Align.RIGHT, spacing = 0.24f)
        r.txt(r.d.achievement, mx, H * 0.205f, H * 0.021f, t.text, r.sansB, Paint.Align.RIGHT, maxW = W * 0.22f)
        r.txt(r.d.course, mx, H * 0.240f, H * 0.021f, t.text, r.sans, Paint.Align.RIGHT, maxW = W * 0.22f, a = 220)
        // recipient, huge, with accent square full-stop
        val nameY = titleBottom + H * 0.128f
        r.txt("PROUDLY PRESENTED TO", x, nameY - H * 0.082f, H * 0.019f, r.accent, r.sansB,
            Paint.Align.LEFT, spacing = 0.30f, maxW = W * 0.70f)
        val nameFont = r.nameF(r.sansB)
        val nameSize = r.fit(r.d.recipient, W * 0.78f, H * 0.088f, nameFont)
        r.txt(r.d.recipient, x, nameY, nameSize, t.text, nameFont, Paint.Align.LEFT)
        val nameW = r.measure(r.d.recipient, nameSize, nameFont)
        r.rect(x + nameW + H * 0.016f, nameY - nameSize * 0.16f, x + nameW + H * 0.016f + nameSize * 0.16f, nameY, r.accent)
        r.body(x, nameY + H * 0.062f, W * 0.56f, H * 0.023f, t.text, r.bodyF(r.sans), Paint.Align.LEFT, maxLines = 3)
        // seal right, above footer
        r.seal(W * 0.875f, H * 0.735f, H * 0.048f, r.accent, t.text, Color.WHITE)
        // hairline footer grid
        val lineY = H * 0.862f
        r.line(x, lineY, W * 0.930f, lineY, t.text, H * 0.0026f)
        // left-aligned footer columns on the hairline grid
        r.txt(r.d.date, x, lineY + H * 0.036f, H * 0.0235f, t.text, r.sansB, Paint.Align.LEFT, maxW = W * 0.24f)
        r.txt("Date of Issue", x, lineY + H * 0.062f, H * 0.0195f, t.text, r.sans, Paint.Align.LEFT, a = 210)
        fun swissSig(colX: Float, bmp: Bitmap?, name: String, title: String) {
            if (bmp != null) {
                val scale = min(W * 0.19f / bmp.width, H * 0.060f / bmp.height)
                val dw = bmp.width * scale; val dh = bmp.height * scale
                r.c.drawBitmap(bmp, null, RectF(colX, lineY - H * 0.008f - dh, colX + dw, lineY - H * 0.008f), r.bmpPaint)
            }
            r.txt(name, colX, lineY + H * 0.036f, H * 0.0235f, t.text, r.sansB, Paint.Align.LEFT, maxW = W * 0.22f)
            r.txt(title, colX, lineY + H * 0.062f, H * 0.0195f, t.text, r.sans, Paint.Align.LEFT, maxW = W * 0.22f, a = 210)
        }
        swissSig(W * 0.360f, r.sig1, r.d.sign1Name, r.d.sign1Title)
        val has2 = r.d.sign2Name.isNotBlank() || r.sig2 != null
        if (has2) swissSig(W * 0.600f, r.sig2, r.d.sign2Name, r.d.sign2Title)
        if (hasLogo) r.certId(W * 0.930f, lineY + H * 0.036f, t.text, Paint.Align.RIGHT)
    }

    // ---------------------------------------------------------------- 5
    /** Corporate Diagonal: diagonal navy/amber geometry, left-aligned sans. */
    private fun corporate(r: Ctx) {
        val (W, H, t) = Triple(r.W, r.H, r.t)
        // top-right diagonal block + amber stripe
        r.poly(listOf(W * 0.60f to 0f, W to 0f, W to H * 0.40f, W * 0.815f to H * 0.155f), t.primary, r.decorAlpha)
        r.poly(listOf(W * 0.575f to 0f, W * 0.60f to 0f, W * 0.815f to H * 0.155f, W * 0.79f to H * 0.155f), r.accent)
        r.poly(listOf(W * 0.79f to H * 0.155f, W * 0.815f to H * 0.155f, W to H * 0.40f, W to H * 0.435f), r.accent, 120)
        // bottom-left diagonal band
        r.poly(listOf(0f to H * 0.905f, W * 0.30f to H, 0f to H), t.primary, r.decorAlpha)
        r.poly(listOf(0f to H * 0.875f, W * 0.315f to H, W * 0.30f to H, 0f to H * 0.905f), r.accent)
        // bottom-right corner triangle behind seal
        r.poly(listOf(W to H * 0.78f, W to H, W * 0.845f to H), t.primary, 14)
        // dot grid, mid-right
        r.fill(t.primary, 60)
        for (row in 0..3) for (col in 0..5)
            r.c.drawCircle(W * (0.845f + col * 0.022f), H * (0.50f + row * 0.038f), H * 0.0045f, r.p)
        val x = W * 0.075f; val maxW = W * 0.66f
        val hasLogo = r.logoAt(x, H * 0.105f, W * 0.18f, H * 0.075f, left = true)
        val orgY = if (hasLogo) H * 0.205f else H * 0.140f
        r.rect(x, orgY - H * 0.026f, x + H * 0.026f, orgY, r.accent)
        r.txt(r.d.org.uppercase(), x + H * 0.040f, orgY, H * 0.030f, t.primary, r.sansB,
            Paint.Align.LEFT, spacing = 0.12f, maxW = maxW - H * 0.04f)
        val g = if (hasLogo) 0.90f else 1f
        r.txt(r.d.title, x, orgY + H * 0.095f * g, H * 0.054f, t.primary, r.head(r.sansB),
            Paint.Align.LEFT, maxW = W * 0.62f)
        r.txt("PROUDLY PRESENTED TO", x, orgY + H * 0.143f * g, H * 0.0195f, r.mix(r.accent, t.text, 0.30f),
            r.sansB, Paint.Align.LEFT, spacing = 0.28f, maxW = maxW)
        r.txt(r.d.recipient, x, orgY + H * 0.232f * g, H * 0.076f, t.text, r.nameF(r.sansB),
            Paint.Align.LEFT, maxW = W * 0.70f)
        r.rect(x, orgY + H * 0.256f * g, x + W * 0.14f, orgY + H * 0.261f * g, r.accent)
        r.txt(r.d.achievement, x, orgY + H * 0.306f * g, H * 0.028f, r.mix(r.accent, t.text, 0.25f), r.sansB,
            Paint.Align.LEFT, maxW = maxW)
        r.txt(r.d.course, x, orgY + H * 0.354f * g, H * 0.037f, t.primary, r.head(r.sansB),
            Paint.Align.LEFT, maxW = maxW)
        r.body(x, orgY + H * 0.404f * g, W * 0.58f, H * 0.023f, t.text, r.bodyF(r.sans), Paint.Align.LEFT)
        r.seal(W * 0.862f, H * 0.795f, H * 0.054f, r.accent, t.primary, Color.WHITE, ribbon = t.primary)
        val has2 = r.d.sign2Name.isNotBlank() || r.sig2 != null
        r.sigBlock(x + W * 0.090f, H * 0.848f, W * 0.090f, r.sig1, r.d.sign1Name, r.d.sign1Title, t.text, t.text)
        if (has2) {
            r.sigBlock(W * 0.470f, H * 0.848f, W * 0.090f, r.sig2, r.d.sign2Name, r.d.sign2Title, t.text, t.text)
            r.txt(r.d.date, W * 0.862f, H * 0.918f, H * 0.019f, t.text, r.sans, maxW = W * 0.22f, a = 220)
        } else {
            r.dateBlock(W * 0.470f, H * 0.848f, W * 0.090f, t.text, t.text)
        }
        r.certId(W * 0.955f, H * 0.075f, Color.WHITE, Paint.Align.RIGHT, a = 235, maxW = W * 0.24f)
    }

    // ---------------------------------------------------------------- 6
    /** Vintage Parchment: vignette, ornate scroll corners, red wax seal. */
    private fun vintage(r: Ctx) {
        val (W, H, t) = Triple(r.W, r.H, r.t)
        // parchment vignette (flat radial shading, no glow)
        r.p.style = Paint.Style.FILL
        r.p.shader = RadialGradient(W / 2, H / 2, W * 0.72f,
            intArrayOf(r.mix(t.bg, Color.WHITE, 0.35f), t.bg, r.mix(t.bg, 0xFF8A6A34.toInt(), 0.45f)),
            floatArrayOf(0f, 0.62f, 1f), Shader.TileMode.CLAMP)
        if (r.hasBg) r.p.alpha = 150
        r.c.drawRect(0f, 0f, W, H, r.p); r.p.shader = null; r.p.alpha = 255
        r.stroke(t.primary, H * 0.0045f); r.c.drawRect(W * 0.038f, H * 0.050f, W * 0.962f, H * 0.950f, r.p)
        r.stroke(r.accent, H * 0.0018f); r.c.drawRect(W * 0.050f, H * 0.066f, W * 0.950f, H * 0.934f, r.p)
        // ornate scroll corners
        fun scroll(cx: Float, cy: Float, sx: Float, sy: Float) {
            r.stroke(t.primary, H * 0.0032f)
            for (i in 0..2) {
                val rad = H * (0.030f + i * 0.020f)
                val start = when { sx > 0 && sy > 0 -> 0f; sx < 0 && sy > 0 -> 90f; sx < 0 && sy < 0 -> 180f; else -> 270f }
                r.c.drawArc(RectF(cx - rad, cy - rad, cx + rad, cy + rad), start, 270f, false, r.p)
            }
            r.fill(r.accent); r.c.drawCircle(cx, cy, H * 0.007f, r.p)
            r.line(cx, cy, cx + sx * W * 0.075f, cy, t.primary, H * 0.0026f)
            r.line(cx, cy, cx, cy + sy * H * 0.095f, t.primary, H * 0.0026f)
            r.diamond(cx + sx * W * 0.088f, cy, H * 0.0075f, r.accent)
            r.diamond(cx, cy + sy * H * 0.110f, H * 0.0075f, r.accent)
        }
        scroll(W * 0.075f, H * 0.100f, 1f, 1f); scroll(W * 0.925f, H * 0.100f, -1f, 1f)
        scroll(W * 0.075f, H * 0.900f, 1f, -1f); scroll(W * 0.925f, H * 0.900f, -1f, -1f)
        val hasLogo = r.logoAt(W / 2, H * 0.125f, W * 0.17f, H * 0.075f)
        r.stack(W / 2, if (hasLogo) H * 0.208f else H * 0.158f, W * 0.78f, t.primary, t.text,
            r.serifB, r.serif, r.serifB, gap = if (hasLogo) 0.88f else 1f, divider = 3,
            presented = "PROUDLY PRESENTED TO")
        r.footer3(W * 0.23f, W * 0.50f, W * 0.77f, H * 0.848f, W * 0.080f, t.text, t.primary,
            H * 0.818f, H * 0.058f, 0xFF8E2323.toInt(), 0xFF5E1414.toInt(), 0xFFF3D9C8.toInt(), wax = true)
        r.certId(W * 0.165f, H * 0.108f, t.text, Paint.Align.LEFT, a = 190)
    }

    // ---------------------------------------------------------------- 7
    /** Modern Violet: dark diagonal gradient, ring geometry, pill achievement. */
    private fun violet(r: Ctx) {
        val (W, H, t) = Triple(r.W, r.H, r.t)
        r.p.style = Paint.Style.FILL
        r.p.shader = LinearGradient(0f, 0f, W, H,
            intArrayOf(0xFF2A0A4A.toInt(), 0xFF1B0733.toInt(), 0xFF12042A.toInt()),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        if (r.hasBg) r.p.alpha = 150
        r.c.drawRect(0f, 0f, W, H, r.p); r.p.shader = null; r.p.alpha = 255
        // concentric rings, top-right + bottom-left (flat strokes)
        for ((cx, cy) in listOf(W * 1.02f to -H * 0.06f, -W * 0.02f to H * 1.06f)) {
            for (i in 0..4) {
                r.stroke(r.accent, H * 0.0022f, 150 - i * 24)
                r.c.drawCircle(cx, cy, H * (0.14f + i * 0.075f), r.p)
            }
        }
        r.fill(r.accent, 26); r.c.drawCircle(W * 0.90f, H * 0.16f, H * 0.20f, r.p)
        // thin frame
        r.stroke(r.accent, H * 0.0022f, 200); r.c.drawRect(W * 0.038f, H * 0.050f, W * 0.962f, H * 0.950f, r.p)
        for ((fx, fy) in listOf(0.038f to 0.050f, 0.962f to 0.050f, 0.038f to 0.950f, 0.962f to 0.950f))
            r.diamond(W * fx, H * fy, H * 0.009f, r.accent)
        val hasLogo = r.logoAt(W / 2, H * 0.128f, W * 0.18f, H * 0.078f, plate = Color.WHITE)
        r.stack(W / 2, if (hasLogo) H * 0.214f else H * 0.160f, W * 0.82f, t.primary, t.text,
            r.sansB, r.sans, r.sansB, gap = if (hasLogo) 0.87f else 1f, pill = true)
        r.footer3(W * 0.22f, W * 0.50f, W * 0.78f, H * 0.848f, W * 0.085f, t.text, r.accent,
            H * 0.812f, H * 0.054f, r.accent, 0xFF4C1D95.toInt(), Color.WHITE,
            ribbon = 0xFF6D28D9.toInt(), plate = Color.WHITE)
        r.certId(W * 0.075f, H * 0.108f, t.text, a = 200)
    }

    // ---------------------------------------------------------------- 8
    /** Ocean Wave: layered waves along the bottom, seal floating above them. */
    private fun ocean(r: Ctx) {
        val (W, H, t) = Triple(r.W, r.H, r.t)
        // top hairlines
        r.line(W * 0.06f, H * 0.058f, W * 0.94f, H * 0.058f, r.accent, H * 0.0026f)
        r.line(W * 0.06f, H * 0.070f, W * 0.94f, H * 0.070f, t.primary, H * 0.0014f, 160)
        // bubbles
        r.stroke(r.accent, H * 0.0018f, 120)
        for ((fx, fy, fr) in listOf(Triple(0.085f, 0.20f, 0.016f), Triple(0.125f, 0.30f, 0.010f),
                Triple(0.915f, 0.22f, 0.014f), Triple(0.875f, 0.34f, 0.009f), Triple(0.945f, 0.42f, 0.008f)))
            r.c.drawCircle(W * fx, H * fy, H * fr, r.p)
        val hasLogo = r.logoAt(W / 2, H * 0.128f, W * 0.17f, H * 0.072f)
        r.stack(W / 2, if (hasLogo) H * 0.202f else H * 0.148f, W * 0.80f, t.primary, t.text,
            r.sansB, r.sans, r.serifB, gap = if (hasLogo) 0.86f else 0.97f, divider = 2)
        // layered waves
        fun wave(baseY: Float, amp: Float, phase: Double, color: Int, a: Int) {
            val path = Path(); path.moveTo(0f, H)
            val steps = 120
            for (i in 0..steps) {
                val f = i.toFloat() / steps
                val y = baseY + sin(f * PI * 3.2 + phase).toFloat() * amp
                path.lineTo(W * f, y)
            }
            path.lineTo(W, H); path.close(); r.fill(color, minOf(a, r.decorAlpha)); r.c.drawPath(path, r.p)
        }
        val deep = if (r.accentOverridden) r.mix(r.accent, Color.BLACK, 0.35f) else t.primary
        wave(H * 0.878f, H * 0.020f, 0.6, r.mix(r.accent, Color.WHITE, 0.45f), 200)
        wave(H * 0.905f, H * 0.018f, 2.4, r.accent, 225)
        wave(H * 0.938f, H * 0.016f, 4.2, deep, 255)
        // footer above the waterline
        r.footer3(W * 0.21f, W * 0.50f, W * 0.79f, H * 0.788f, W * 0.082f, t.text, t.primary,
            H * 0.748f, H * 0.052f, r.accent, deep, Color.WHITE, ribbon = deep, dateAbove = false)
        if (r.d.sign2Name.isNotBlank() || r.sig2 != null)
            r.txt(r.d.date, W * 0.06f, H * 0.108f, H * 0.0175f, t.text, r.sans, Paint.Align.LEFT, maxW = W * 0.26f, a = 200)
        r.certId(W * 0.925f, H * 0.105f, t.text, Paint.Align.RIGHT)
    }

    // ---------------------------------------------------------------- 9
    /** Sunset Arc: concentric dome bands over the top, org inside the arc. */
    private fun sunset(r: Ctx) {
        val (W, H, t) = Triple(r.W, r.H, r.t)
        val cx = W / 2
        val bands = if (r.accentOverridden)
            listOf(r.mix(r.accent, Color.BLACK, 0.45f), r.mix(r.accent, Color.BLACK, 0.22f),
                r.accent, r.mix(r.accent, Color.WHITE, 0.35f))
        else listOf(0xFF6D28D9.toInt(), 0xFFDB2777.toInt(), 0xFFF97316.toInt(), 0xFFFBBF24.toInt())
        val radii = listOf(0.400f, 0.345f, 0.290f, 0.235f)
        for (i in bands.indices) {
            r.fill(bands[i], r.decorAlpha)
            val rad = H * radii[i]
            r.c.drawArc(RectF(cx - rad, -rad, cx + rad, rad), 0f, 180f, true, r.p)
        }
        // sun disc / logo inside the dome
        if (!r.logoAt(cx, H * 0.105f, W * 0.13f, H * 0.095f, plate = Color.WHITE)) {
            r.fill(Color.WHITE, 235); r.c.drawCircle(cx, H * 0.105f, H * 0.052f, r.p)
            r.star(cx, H * 0.105f, H * 0.034f, bands[2])
        }
        r.txt(r.d.org.uppercase(), cx, H * 0.215f, H * 0.029f, Color.WHITE, r.sansB,
            spacing = 0.14f, maxW = W * 0.44f)
        // horizon ticks either side of the dome
        r.line(W * 0.07f, H * 0.400f, cx - H * 0.425f, H * 0.400f, bands[2], H * 0.0026f)
        r.line(cx + H * 0.425f, H * 0.400f, W * 0.93f, H * 0.400f, bands[2], H * 0.0026f)
        r.txt(r.d.title, cx, H * 0.472f, H * 0.050f, t.primary, r.head(r.serifB), maxW = W * 0.84f)
        r.txt("PROUDLY PRESENTED TO", cx, H * 0.518f, H * 0.0195f, bands[1], r.sansB,
            spacing = 0.28f, maxW = W * 0.80f)
        r.txt(r.d.recipient, cx, H * 0.600f, H * 0.076f, t.text, r.nameF(r.serifB), maxW = W * 0.84f)
        r.rect(cx - W * 0.17f, H * 0.620f, cx + W * 0.17f, H * 0.623f, r.accent)
        r.txt(r.d.achievement, cx, H * 0.662f, H * 0.027f, bands[1], r.sansB, maxW = W * 0.80f)
        r.txt(r.d.course, cx, H * 0.704f, H * 0.035f, t.primary, r.head(r.serifB), maxW = W * 0.82f)
        r.body(cx, H * 0.742f, W * 0.68f, H * 0.022f, t.text, r.bodyF(r.sans), maxLines = 2)
        r.footer3(W * 0.21f, W * 0.50f, W * 0.79f, H * 0.888f, W * 0.080f, t.text, t.primary,
            H * 0.862f, H * 0.046f, r.accent, bands[1], Color.WHITE, ribbon = bands[0], dateAbove = false)
        r.certId(W * 0.065f, H * 0.088f, t.text)
        if (r.d.sign2Name.isNotBlank() || r.sig2 != null)
            r.txt(r.d.date, W * 0.935f, H * 0.088f, H * 0.0175f, t.text, r.sans, Paint.Align.RIGHT, maxW = W * 0.26f, a = 200)
    }

    // ---------------------------------------------------------------- 10
    /** Black Gold Luxury: black ground, fine gold frame with corner Ls, gold type. */
    private fun blackGold(r: Ctx) {
        val (W, H, t) = Triple(r.W, r.H, r.t)
        r.p.style = Paint.Style.FILL
        r.p.shader = RadialGradient(W / 2, H * 0.42f, W * 0.68f,
            intArrayOf(0xFF1C1A14.toInt(), t.bg, 0xFF050506.toInt()),
            floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        if (r.hasBg) r.p.alpha = 170
        r.c.drawRect(0f, 0f, W, H, r.p); r.p.shader = null; r.p.alpha = 255
        r.stroke(r.accent, H * 0.0026f); r.c.drawRect(W * 0.040f, H * 0.054f, W * 0.960f, H * 0.946f, r.p)
        r.stroke(r.accent, H * 0.0012f, 150); r.c.drawRect(W * 0.049f, H * 0.066f, W * 0.951f, H * 0.934f, r.p)
        // corner L ornaments
        fun cornerL(cx: Float, cy: Float, sx: Float, sy: Float) {
            r.line(cx, cy, cx + sx * W * 0.055f, cy, r.accent, H * 0.005f)
            r.line(cx, cy, cx, cy + sy * H * 0.075f, r.accent, H * 0.005f)
            r.diamond(cx + sx * W * 0.066f, cy, H * 0.007f, r.accent)
            r.diamond(cx, cy + sy * H * 0.089f, H * 0.007f, r.accent)
        }
        cornerL(W * 0.040f, H * 0.054f, 1f, 1f); cornerL(W * 0.960f, H * 0.054f, -1f, 1f)
        cornerL(W * 0.040f, H * 0.946f, 1f, -1f); cornerL(W * 0.960f, H * 0.946f, -1f, -1f)
        val hasLogo = r.logoAt(W / 2, H * 0.130f, W * 0.17f, H * 0.078f, plate = 0xFFF7F0DC.toInt())
        r.stack(W / 2, if (hasLogo) H * 0.216f else H * 0.164f, W * 0.80f, t.primary, t.text,
            r.serifB, r.serif, r.serifB, gap = if (hasLogo) 0.87f else 1f,
            titleCaps = true, titleSize = H * 0.044f, orgColor = r.accent, divider = 2)
        r.footer3(W * 0.22f, W * 0.50f, W * 0.78f, H * 0.848f, W * 0.085f, t.text, r.accent,
            H * 0.812f, H * 0.054f, r.accent, 0xFF6E5510.toInt(), 0xFF1A1405.toInt(),
            ribbon = 0xFF2A2108.toInt(), plate = 0xFFF7F0DC.toInt())
        r.certId(W * 0.075f, H * 0.105f, r.accent, Paint.Align.LEFT, a = 210)
    }

    // ---------------------------------------------------------------- 11
    /** Academic Crest: drawn shield crest at top, navy/gold frame, formal stack. */
    private fun academic(r: Ctx) {
        val (W, H, t) = Triple(r.W, r.H, r.t)
        r.stroke(t.primary, H * 0.007f); r.c.drawRect(W * 0.034f, H * 0.046f, W * 0.966f, H * 0.954f, r.p)
        r.stroke(r.accent, H * 0.0020f); r.c.drawRect(W * 0.046f, H * 0.062f, W * 0.954f, H * 0.938f, r.p)
        for ((fx, fy) in listOf(0.034f to 0.046f, 0.966f to 0.046f, 0.034f to 0.954f, 0.966f to 0.954f)) {
            if (!r.hasBg) { r.fill(t.bg); r.c.drawRect(W * fx - H * 0.015f, H * fy - H * 0.015f, W * fx + H * 0.015f, H * fy + H * 0.015f, r.p) }
            r.fill(t.primary); r.c.drawRect(W * fx - H * 0.010f, H * fy - H * 0.010f, W * fx + H * 0.010f, H * fy + H * 0.010f, r.p)
            r.diamond(W * fx, H * fy, H * 0.006f, r.accent)
        }
        // crest: shield with chevron, open book and star; logo sits inside it
        val cx = W / 2; val shieldTop = H * 0.078f; val sw = H * 0.150f; val sh = H * 0.185f
        r.fill(t.primary); r.c.drawPath(r.shieldPath(cx, shieldTop, sw, sh), r.p)
        r.stroke(r.accent, H * 0.0032f); r.c.drawPath(r.shieldPath(cx, shieldTop, sw, sh), r.p)
        r.stroke(r.accent, H * 0.0014f, 190)
        r.c.drawPath(r.shieldPath(cx, shieldTop + H * 0.010f, sw * 0.86f, sh * 0.88f), r.p)
        // chevron band
        r.poly(listOf(cx - sw * 0.43f to shieldTop + sh * 0.30f, cx to shieldTop + sh * 0.16f,
            cx + sw * 0.43f to shieldTop + sh * 0.30f, cx + sw * 0.43f to shieldTop + sh * 0.42f,
            cx to shieldTop + sh * 0.28f, cx - sw * 0.43f to shieldTop + sh * 0.42f), r.accent)
        if (!r.logoAt(cx, shieldTop + sh * 0.62f, sw * 0.52f, sh * 0.34f, plate = Color.WHITE)) {
            // open book
            val bw = sw * 0.30f; val by = shieldTop + sh * 0.56f
            r.fill(Color.WHITE)
            val book = Path()
            book.moveTo(cx, by + H * 0.012f)
            book.cubicTo(cx - bw * 0.5f, by - H * 0.006f, cx - bw, by, cx - bw, by + H * 0.004f)
            book.lineTo(cx - bw, by + H * 0.040f)
            book.cubicTo(cx - bw * 0.5f, by + H * 0.030f, cx - bw * 0.2f, by + H * 0.038f, cx, by + H * 0.048f)
            book.cubicTo(cx + bw * 0.2f, by + H * 0.038f, cx + bw * 0.5f, by + H * 0.030f, cx + bw, by + H * 0.040f)
            book.lineTo(cx + bw, by + H * 0.004f)
            book.cubicTo(cx + bw, by, cx + bw * 0.5f, by - H * 0.006f, cx, by + H * 0.012f)
            book.close(); r.c.drawPath(book, r.p)
            r.line(cx, by + H * 0.012f, cx, by + H * 0.048f, t.primary, H * 0.0016f)
            r.star(cx, shieldTop + sh * 0.86f, H * 0.016f, r.accent)
        }
        // banner under crest
        r.poly(listOf(cx - W * 0.132f to H * 0.272f, cx + W * 0.132f to H * 0.272f,
            cx + W * 0.116f to H * 0.302f, cx - W * 0.116f to H * 0.302f), r.accent)
        r.poly(listOf(cx - W * 0.132f to H * 0.272f, cx - W * 0.152f to H * 0.282f, cx - W * 0.132f to H * 0.302f), r.mix(r.accent, Color.BLACK, 0.25f))
        r.poly(listOf(cx + W * 0.132f to H * 0.272f, cx + W * 0.152f to H * 0.282f, cx + W * 0.132f to H * 0.302f), r.mix(r.accent, Color.BLACK, 0.25f))
        r.txt(r.d.org.uppercase(), cx, H * 0.2945f, H * 0.019f, Color.WHITE, r.sansB,
            spacing = 0.10f, maxW = W * 0.240f)
        r.stack(cx, H * 0.330f, W * 0.80f, t.primary, t.text, r.serifB, r.serif, r.serifB,
            gap = 0.78f, titleCaps = true, titleSize = H * 0.042f, nameSize = H * 0.074f,
            divider = 0, showOrg = false)
        r.footer3(W * 0.22f, W * 0.50f, W * 0.78f, H * 0.860f, W * 0.085f, t.text, t.primary,
            H * 0.828f, H * 0.050f, r.accent, t.primary, Color.WHITE, ribbon = t.primary, dateAbove = false)
        r.certId(W * 0.075f, H * 0.108f, t.text)
        if (r.d.sign2Name.isNotBlank() || r.sig2 != null)
            r.txt(r.d.date, W * 0.925f, H * 0.108f, H * 0.0175f, t.text, r.sans, Paint.Align.RIGHT, maxW = W * 0.26f, a = 200)
    }
    // ================= v3 templates 12..39 (original designs) =================
    private fun centred(r: Ctx, cx: Float = r.W / 2, maxW: Float = r.W * 0.80f,
                        head: Typeface = r.serifB, body: Typeface = r.serif, name: Typeface = r.serifB,
                        orgY: Float = 0.155f, divider: Int = 1, pill: Boolean = false,
                        titleCaps: Boolean = false, showOrg: Boolean = true, gap: Float = 1f) {
        val hasLogo = r.logoAt(cx, r.H * 0.118f, r.W * 0.17f, r.H * 0.072f,
            plate = if (r.t.bg == 0xFF111111.toInt() || r.t.style in listOf(19,27,30,32,38)) Color.WHITE else null)
        r.stack(cx, r.H * (if (hasLogo) orgY + 0.052f else orgY), maxW, r.t.primary, r.t.text,
            head, body, name, gap = if (hasLogo) gap * 0.88f else gap,
            divider = divider, pill = pill, titleCaps = titleCaps, showOrg = showOrg)
    }
    private fun stdFooter(r: Ctx, cx: Float = r.W / 2, lineY: Float = 0.848f,
                          halfW: Float = 0.085f, spread: Float = 0.28f, wax: Boolean = false) {
        r.footer3(cx - r.W * spread, cx, cx + r.W * spread, r.H * lineY, r.W * halfW,
            r.t.text, r.t.primary, r.H * (lineY - 0.036f), r.H * 0.054f,
            r.accent, r.t.primary, Color.WHITE, ribbon = r.t.primary, wax = wax,
            plate = if (r.t.style in listOf(12,19,27,30,32,38)) Color.WHITE else null)
    }

    private fun artDeco(r: Ctx) { val W=r.W; val H=r.H
        r.stroke(r.accent,H*0.003f); r.c.drawRect(W*0.04f,H*0.05f,W*0.96f,H*0.95f,r.p)
        r.stroke(r.accent,H*0.0012f,160); r.c.drawRect(W*0.052f,H*0.066f,W*0.948f,H*0.934f,r.p)
        for (dir in listOf(1f,-1f)) { val baseY=if(dir>0) H*0.05f else H*0.95f
            for(i in 0..4){ val wdt=W*(0.34f-i*0.055f); val y=baseY+dir*H*(0.016f+i*0.016f)
                r.rect(W/2-wdt/2, minOf(y,y+dir*H*0.010f), W/2+wdt/2, maxOf(y,y+dir*H*0.010f), r.accent, 235-i*28) }
            r.diamond(W/2, baseY+dir*H*0.112f, H*0.012f, r.accent) }
        centred(r, orgY=0.205f, divider=2, titleCaps=true); stdFooter(r)
        r.certId(W*0.075f,H*0.108f,r.accent)
    }
    private fun bauhaus(r: Ctx) { val W=r.W; val H=r.H
        r.rect(0f,0f,W*0.20f,H,0xFF1D3557.toInt(),r.decorAlpha)
        r.fill(0xFFE63946.toInt(),r.decorAlpha); r.c.drawCircle(W*0.10f,H*0.20f,H*0.105f,r.p)
        r.fill(0xFFF4D35E.toInt(),r.decorAlpha); r.c.drawArc(RectF(W*0.015f,H*0.36f,W*0.185f,H*0.60f),180f,180f,true,r.p)
        r.poly(listOf(W*0.03f to H*0.86f,W*0.17f to H*0.86f,W*0.10f to H*0.66f),0xFF2A9D8F.toInt(),r.decorAlpha)
        r.rect(W*0.20f,0f,W*0.208f,H,r.accent)
        centred(r,cx=W*0.605f,maxW=W*0.70f,head=r.sansB,body=r.sans,name=r.sansB,divider=0)
        stdFooter(r,cx=W*0.605f,spread=0.24f,halfW=0.072f); r.certId(W*0.945f,H*0.09f,r.t.text,Paint.Align.RIGHT)
    }
    private fun corpHeader(r: Ctx) { val W=r.W; val H=r.H
        r.rect(0f,0f,W,H*0.145f,r.t.primary,r.decorAlpha); r.rect(0f,H*0.145f,W,H*0.155f,r.accent)
        r.logoAt(W*0.09f,H*0.072f,W*0.13f,H*0.085f,plate=Color.WHITE)
        r.txt(r.d.org.uppercase(),W*0.54f,H*0.088f,H*0.034f,Color.WHITE,r.sansB,spacing=0.12f,maxW=W*0.72f)
        for((x,y,sx,sy) in listOf(listOf(0.055f,0.205f,1f,1f),listOf(0.945f,0.205f,-1f,1f),listOf(0.055f,0.925f,1f,-1f),listOf(0.945f,0.925f,-1f,-1f))){
            r.line(W*x,H*y,W*x+sx*W*0.055f,H*y,r.accent,H*0.005f); r.line(W*x,H*y,W*x,H*y+sy*H*0.075f,r.accent,H*0.005f) }
        centred(r,orgY=0.225f,head=r.sansB,body=r.sans,name=r.sansB,divider=2,showOrg=false,gap=0.92f)
        stdFooter(r); r.certId(W*0.075f,H*0.205f,r.t.text)
    }
    private fun laurel(r: Ctx) { val W=r.W; val H=r.H
        r.stroke(r.accent,H*0.0022f); r.c.drawRect(W*0.045f,H*0.058f,W*0.955f,H*0.942f,r.p)
        for(side in listOf(-1f,1f)){ val cx=W/2+side*W*0.365f
            r.stroke(r.t.primary,H*0.003f,210); r.c.drawArc(RectF(cx-H*0.16f,H*0.24f,cx+H*0.16f,H*0.76f),
                if(side<0)110f else -70f,140f,false,r.p)
            for(i in 0..8){ val a=(if(side<0)125f else 55f)+i*(if(side<0)14f else -14f)
                val rad=Math.toRadians(a.toDouble()); val lx=cx+cos(rad).toFloat()*H*0.16f; val ly=H*0.50f+sin(rad).toFloat()*H*0.26f
                r.leaf(lx,ly,H*0.062f,a+90f,if(i%2==0)r.accent else r.t.primary,235) } }
        centred(r,maxW=W*0.66f,divider=3); stdFooter(r); r.certId(W*0.075f,H*0.105f,r.t.text)
    }
    private fun ribbonBanner(r: Ctx) { val W=r.W; val H=r.H
        r.poly(listOf(W*0.18f to H*0.07f,W*0.82f to H*0.07f,W*0.82f to H*0.17f,W*0.18f to H*0.17f),r.t.primary,r.decorAlpha)
        r.poly(listOf(W*0.18f to H*0.07f,W*0.115f to H*0.095f,W*0.145f to H*0.12f,W*0.115f to H*0.145f,W*0.18f to H*0.17f),r.mix(r.t.primary,Color.BLACK,0.3f),r.decorAlpha)
        r.poly(listOf(W*0.82f to H*0.07f,W*0.885f to H*0.095f,W*0.855f to H*0.12f,W*0.885f to H*0.145f,W*0.82f to H*0.17f),r.mix(r.t.primary,Color.BLACK,0.3f),r.decorAlpha)
        r.logoAt(W*0.255f,H*0.12f,W*0.09f,H*0.07f,plate=Color.WHITE)
        r.txt(r.d.org.uppercase(),W*0.545f,H*0.132f,H*0.030f,Color.WHITE,r.sansB,spacing=0.10f,maxW=W*0.48f)
        r.stroke(r.accent,H*0.002f); r.c.drawRect(W*0.05f,H*0.225f,W*0.95f,H*0.94f,r.p)
        centred(r,orgY=0.255f,divider=1,showOrg=false,gap=0.90f); stdFooter(r); r.certId(W*0.075f,H*0.265f,r.t.text)
    }
    private fun prism(r: Ctx) { val W=r.W; val H=r.H
        val cols=listOf(r.t.primary,r.accent,0xFF7C3AED.toInt(),0xFFF59E0B.toInt())
        r.poly(listOf(0f to 0f,W*0.34f to 0f,0f to H*0.30f),cols[0],r.decorAlpha)
        r.poly(listOf(0f to 0f,W*0.22f to 0f,0f to H*0.19f),cols[1],r.decorAlpha)
        r.poly(listOf(W to H,W*0.66f to H,W to H*0.70f),cols[2],r.decorAlpha)
        r.poly(listOf(W to H,W*0.78f to H,W to H*0.81f),cols[3],r.decorAlpha)
        r.poly(listOf(W to 0f,W*0.86f to 0f,W to H*0.16f),cols[1],150)
        r.poly(listOf(0f to H,W*0.14f to H,0f to H*0.84f),cols[3],150)
        centred(r,head=r.sansB,body=r.sans,name=r.sansB,divider=2,pill=true); stdFooter(r)
        r.certId(W*0.945f,H*0.09f,r.t.text,Paint.Align.RIGHT)
    }
    private fun memphis(r: Ctx) { val W=r.W; val H=r.H
        val cols=listOf(0xFFFF5D8F.toInt(),0xFF00B4D8.toInt(),0xFFF4D35E.toInt(),0xFF06D6A0.toInt())
        for(i in 0..17){ val x=W*(0.045f+(i%6)*0.182f); val y=if(i<6)H*0.055f else if(i<12)H*0.945f else if(i%2==0)H*0.30f else H*0.70f
            val xx=if(i>=12)(if(i%2==0)W*0.045f else W*0.955f) else x
            when(i%4){0->{r.fill(cols[i%4]);r.c.drawCircle(xx,y,H*0.016f,r.p)}
                1->r.diamond(xx,y,H*0.016f,cols[i%4])
                2->{r.stroke(cols[i%4],H*0.005f);r.c.drawLine(xx-H*0.025f,y+H*0.018f,xx+H*0.025f,y-H*0.018f,r.p)}
                else->{r.stroke(cols[i%4],H*0.004f);r.c.drawCircle(xx,y,H*0.020f,r.p)}} }
        r.stroke(r.t.primary,H*0.0035f); r.c.drawRect(W*0.075f,H*0.095f,W*0.925f,H*0.905f,r.p)
        centred(r,maxW=W*0.74f,head=r.sansB,body=r.sans,name=r.sansB,divider=0,pill=true,orgY=0.175f)
        stdFooter(r,spread=0.25f); r.certId(W*0.10f,H*0.135f,r.t.text)
    }
    private fun blueprint(r: Ctx) { val W=r.W; val H=r.H
        for(i in 1..23) r.line(W*i/24f,0f,W*i/24f,H,r.accent,H*0.0009f,42)
        for(i in 1..16) r.line(0f,H*i/17f,W,H*i/17f,r.accent,H*0.0009f,42)
        r.stroke(r.accent,H*0.003f); r.c.drawRect(W*0.045f,H*0.058f,W*0.955f,H*0.942f,r.p)
        for((x,y) in listOf(0.045f to 0.058f,0.955f to 0.058f,0.045f to 0.942f,0.955f to 0.942f)){
            r.fill(r.accent);r.c.drawCircle(W*x,H*y,H*0.008f,r.p) }
        centred(r,head=r.monoB,body=r.sans,name=r.monoB,divider=2,titleCaps=true); stdFooter(r)
        r.certId(W*0.075f,H*0.105f,r.accent)
    }
    private fun marble(r: Ctx) { val W=r.W; val H=r.H
        val veins=listOf(listOf(0f to 0.18f,0.18f to 0.10f,0.34f to 0.16f,0.52f to 0.04f),
            listOf(0.08f to 1f,0.24f to 0.82f,0.42f to 0.90f,0.62f to 0.78f),
            listOf(1f to 0.28f,0.82f to 0.20f,0.68f to 0.30f,0.55f to 0.18f),
            listOf(0.92f to 1f,0.78f to 0.84f,0.88f to 0.68f))
        for((vi,pts) in veins.withIndex()){ val path=Path(); pts.forEachIndexed{i,(x,y)-> if(i==0)path.moveTo(W*x,H*y) else path.lineTo(W*x,H*y)}
            r.stroke(if(vi%2==0)r.accent else 0xFFA8A29E.toInt(),H*(0.004f-vi*0.0005f),if(vi%2==0)95 else 70); r.c.drawPath(path,r.p) }
        r.stroke(r.accent,H*0.0024f); r.c.drawRect(W*0.05f,H*0.065f,W*0.95f,H*0.935f,r.p)
        r.stroke(r.t.primary,H*0.001f,140); r.c.drawRect(W*0.062f,H*0.080f,W*0.938f,H*0.920f,r.p)
        centred(r,divider=3); stdFooter(r,wax=true); r.certId(W*0.08f,H*0.11f,r.t.text)
    }
    private fun watercolor(r: Ctx) { val W=r.W; val H=r.H
        val cols=listOf(0xFFC4B5FD.toInt(),0xFFFBCFE8.toInt(),0xFFFDE68A.toInt(),0xFFA7F3D0.toInt())
        for(i in 0..11){ val cx=if(i%2==0)W*(0.04f+(i/2)*0.035f) else W*(0.96f-(i/2)*0.035f)
            val cy=if(i<6)H*(0.05f+i*0.025f) else H*(0.95f-(i-6)*0.025f)
            r.fill(cols[i%4],if(r.hasBg)70 else 95); r.c.drawCircle(cx,cy,H*(0.075f+(i%3)*0.028f),r.p) }
        centred(r,head=r.serifB,body=r.sans,name=r.serifB,divider=2,pill=true); stdFooter(r)
        r.certId(W*0.075f,H*0.105f,r.t.text)
    }
    private fun varsity(r: Ctx) { val W=r.W; val H=r.H
        for((y,c) in listOf(0f to r.t.primary,0.045f to r.accent,0.955f to r.accent,1f to r.t.primary))
            r.rect(0f,H*(y-0.022f),W,H*(y+0.022f),c,r.decorAlpha)
        r.stroke(r.t.primary,H*0.0024f); r.c.drawRect(W*0.05f,H*0.085f,W*0.95f,H*0.915f,r.p)
        r.fill(r.t.primary,r.decorAlpha); r.c.drawPath(r.shieldPath(W/2,H*0.105f,H*0.115f,H*0.135f),r.p)
        r.stroke(r.accent,H*0.003f); r.c.drawPath(r.shieldPath(W/2,H*0.105f,H*0.115f,H*0.135f),r.p)
        if(!r.logoAt(W/2,H*0.165f,W*0.07f,H*0.07f,plate=Color.WHITE)) r.star(W/2,H*0.165f,H*0.030f,Color.WHITE)
        centred(r,orgY=0.275f,head=r.sansB,body=r.sans,name=r.serifB,divider=1,titleCaps=true,gap=0.88f)
        stdFooter(r); r.certId(W*0.075f,H*0.115f,r.t.text)
    }
    private fun portico(r: Ctx) { val W=r.W; val H=r.H
        r.poly(listOf(W*0.16f to H*0.16f,W*0.84f to H*0.16f,W/2 to H*0.045f),r.t.primary,r.decorAlpha)
        r.rect(W*0.14f,H*0.16f,W*0.86f,H*0.185f,r.accent)
        for(side in listOf(0.105f,0.895f)){ r.rect(W*(side-0.028f),H*0.20f,W*(side+0.028f),H*0.90f,r.mix(r.t.bg,r.t.primary,0.18f),r.decorAlpha)
            for(i in 0..3) r.line(W*(side-0.018f+i*0.012f),H*0.22f,W*(side-0.018f+i*0.012f),H*0.88f,r.t.primary,H*0.0014f,130)
            r.rect(W*(side-0.04f),H*0.19f,W*(side+0.04f),H*0.215f,r.accent); r.rect(W*(side-0.04f),H*0.885f,W*(side+0.04f),H*0.91f,r.accent) }
        r.logoAt(W/2,H*0.115f,W*0.10f,H*0.06f,plate=Color.WHITE)
        centred(r,maxW=W*0.62f,orgY=0.225f,divider=3,titleCaps=true,gap=0.90f); stdFooter(r,spread=0.23f)
        r.certId(W*0.16f,H*0.215f,r.t.text)
    }
    private fun ticket(r: Ctx) { val W=r.W; val H=r.H
        r.stroke(r.t.primary,H*0.003f); r.c.drawRoundRect(RectF(W*0.04f,H*0.06f,W*0.96f,H*0.94f),H*0.035f,H*0.035f,r.p)
        r.rect(W*0.78f,H*0.06f,W*0.96f,H*0.94f,r.mix(r.t.bg,r.accent,0.20f),r.decorAlpha)
        var y=H*0.085f; while(y<H*0.925f){ r.line(W*0.78f,y,W*0.78f,y+H*0.022f,r.t.primary,H*0.003f,190); y+=H*0.042f }
        for(cy in listOf(H*0.06f,H*0.94f)){ r.fill(r.t.bg); r.c.drawCircle(W*0.78f,cy,H*0.028f,r.p)
            r.stroke(r.t.primary,H*0.0024f); r.c.drawArc(RectF(W*0.78f-H*0.028f,cy-H*0.028f,W*0.78f+H*0.028f,cy+H*0.028f),if(cy<H/2)0f else 180f,180f,false,r.p) }
        centred(r,cx=W*0.41f,maxW=W*0.62f,head=r.sansB,body=r.sans,name=r.serifB,divider=2)
        stdFooter(r,cx=W*0.41f,spread=0.20f,halfW=0.064f)
        r.seal(W*0.87f,H*0.30f,H*0.055f,r.accent,r.t.primary,Color.WHITE,ribbon=r.t.primary)
        r.c.save(); r.c.translate(W*0.87f,H*0.62f); r.c.rotate(-90f)
        r.txt("VERIFIED CREDENTIAL",0f,0f,H*0.020f,r.t.primary,r.sansB,spacing=0.22f,maxW=H*0.42f); r.c.restore()
        r.txt(r.d.certId,W*0.87f,H*0.875f,H*0.019f,r.t.text,r.sansB,maxW=W*0.15f)
        r.txt(r.d.date,W*0.87f,H*0.905f,H*0.016f,r.t.text,r.sans,maxW=W*0.15f,a=210)
    }
    private fun hexagon(r: Ctx) { val W=r.W; val H=r.H
        fun hex(cx:Float,cy:Float,rad:Float):Path{val p=Path();for(i in 0..5){val a=Math.toRadians((60*i-30).toDouble());val x=cx+cos(a).toFloat()*rad;val y=cy+sin(a).toFloat()*rad;if(i==0)p.moveTo(x,y)else p.lineTo(x,y)};p.close();return p}
        r.fill(r.t.primary,r.decorAlpha); r.c.drawPath(hex(W*0.17f,H*0.42f,H*0.30f),r.p)
        r.stroke(r.accent,H*0.004f); r.c.drawPath(hex(W*0.17f,H*0.42f,H*0.265f),r.p)
        r.fill(r.accent,160); r.c.drawPath(hex(W*0.17f,H*0.82f,H*0.11f),r.p)
        if(!r.logoAt(W*0.17f,H*0.36f,W*0.13f,H*0.13f,plate=Color.WHITE)) r.star(W*0.17f,H*0.36f,H*0.065f,Color.WHITE)
        r.txt("VERIFIED",W*0.17f,H*0.545f,H*0.021f,Color.WHITE,r.sansB,spacing=0.24f)
        centred(r,cx=W*0.625f,maxW=W*0.62f,head=r.sansB,body=r.sans,name=r.sansB,divider=2,pill=true)
        stdFooter(r,cx=W*0.625f,spread=0.21f,halfW=0.068f); r.certId(W*0.945f,H*0.09f,r.t.text,Paint.Align.RIGHT)
    }
    private fun isometric(r: Ctx) { val W=r.W; val H=r.H
        fun cube(cx:Float,cy:Float,s:Float,c1:Int,c2:Int,c3:Int){
            r.poly(listOf(cx to cy-s,cx+s to cy-s*0.5f,cx to cy,cx-s to cy-s*0.5f),c1,r.decorAlpha)
            r.poly(listOf(cx-s to cy-s*0.5f,cx to cy,cx to cy+s,cx-s to cy+s*0.5f),c2,r.decorAlpha)
            r.poly(listOf(cx+s to cy-s*0.5f,cx to cy,cx to cy+s,cx+s to cy+s*0.5f),c3,r.decorAlpha) }
        cube(W*0.92f,H*0.85f,H*0.075f,0xFF5EEAD4.toInt(),r.t.primary,0xFF115E59.toInt())
        cube(W*0.83f,H*0.93f,H*0.050f,0xFFFDE68A.toInt(),r.accent,0xFFB45309.toInt())
        cube(W*0.93f,H*0.58f,H*0.060f,0xFFBAE6FD.toInt(),0xFF0284C7.toInt(),0xFF075985.toInt())
        r.line(W*0.06f,H*0.07f,W*0.94f,H*0.07f,r.t.primary,H*0.003f)
        centred(r,cx=W*0.46f,maxW=W*0.74f,head=r.sansB,body=r.sans,name=r.sansB,divider=2)
        stdFooter(r,cx=W*0.44f,spread=0.24f,halfW=0.072f); r.certId(W*0.06f,H*0.105f,r.t.text)
    }
    private fun chalkboard(r: Ctx) { val W=r.W; val H=r.H
        r.stroke(Color.WHITE,H*0.003f,220); r.c.drawRect(W*0.045f,H*0.06f,W*0.955f,H*0.94f,r.p)
        r.stroke(r.accent,H*0.0014f,190); r.c.drawRect(W*0.058f,H*0.076f,W*0.942f,H*0.924f,r.p)
        for(i in 0..26){ val x=W*(0.07f+i*0.033f); r.fill(Color.WHITE,55); r.c.drawCircle(x,H*(0.10f+(i%3)*0.012f),H*0.0028f,r.p) }
        r.txt("★  ★  ★",W/2,H*0.105f,H*0.022f,r.accent,r.sansB,spacing=0.3f)
        centred(r,orgY=0.175f,divider=2); stdFooter(r); r.certId(W*0.08f,H*0.115f,Color.WHITE)
    }
    private fun riso(r: Ctx) { val W=r.W; val H=r.H
        r.fill(r.t.primary,if(r.hasBg)120 else 190); r.c.drawCircle(W*0.06f,H*0.08f,H*0.20f,r.p)
        r.fill(r.accent,if(r.hasBg)120 else 175); r.c.drawCircle(W*0.11f,H*0.13f,H*0.17f,r.p)
        r.fill(r.accent,if(r.hasBg)110 else 165); r.c.drawCircle(W*0.96f,H*0.92f,H*0.22f,r.p)
        r.fill(r.t.primary,if(r.hasBg)110 else 175); r.c.drawCircle(W*0.90f,H*0.86f,H*0.18f,r.p)
        for(row in 0..5) for(col in 0..7){ r.fill(r.t.primary,90); r.c.drawCircle(W*(0.82f+col*0.020f),H*(0.08f+row*0.032f),H*0.0045f,r.p) }
        centred(r,head=r.sansB,body=r.sans,name=r.sansB,divider=0,pill=true); stdFooter(r)
        r.certId(W*0.945f,H*0.30f,r.t.text,Paint.Align.RIGHT)
    }
    private fun mountain(r: Ctx) { val W=r.W; val H=r.H
        r.fill(r.accent,235); r.c.drawCircle(W*0.84f,H*0.16f,H*0.065f,r.p)
        r.stroke(r.accent,H*0.003f,170); r.c.drawCircle(W*0.84f,H*0.16f,H*0.088f,r.p)
        r.poly(listOf(0f to H,0f to H*0.88f,W*0.22f to H*0.76f,W*0.42f to H*0.89f,W*0.62f to H*0.78f,W*0.82f to H*0.90f,W to H*0.82f,W to H),0xFF7DD3FC.toInt(),r.decorAlpha)
        r.poly(listOf(0f to H,0f to H*0.94f,W*0.28f to H*0.85f,W*0.52f to H*0.95f,W*0.76f to H*0.87f,W to H*0.93f,W to H),r.t.primary,r.decorAlpha)
        centred(r,orgY=0.135f,head=r.sansB,body=r.sans,name=r.serifB,divider=2,gap=0.92f)
        stdFooter(r,lineY=0.775f); r.certId(W*0.06f,H*0.09f,r.t.text)
    }
    private fun circuit(r: Ctx) { val W=r.W; val H=r.H
        r.stroke(r.accent,H*0.0024f,200); r.c.drawRect(W*0.04f,H*0.055f,W*0.96f,H*0.945f,r.p)
        for(i in 0..6){ val y=H*(0.14f+i*0.12f); val x0=W*0.74f; val x1=W*(0.86f+(i%3)*0.035f)
            r.line(x0,y,x1,y,r.accent,H*0.0026f,190); r.line(x1,y,x1,y+H*0.055f,r.accent,H*0.0026f,190)
            r.fill(r.accent); r.c.drawCircle(x1,y+H*0.055f,H*0.009f,r.p)
            r.stroke(r.accent,H*0.002f,170); r.c.drawCircle(x0,y,H*0.012f,r.p) }
        centred(r,cx=W*0.43f,maxW=W*0.68f,head=r.monoB,body=r.sans,name=r.sansB,divider=2,pill=true)
        stdFooter(r,cx=W*0.43f,spread=0.23f,halfW=0.070f); r.certId(W*0.065f,H*0.095f,r.accent)
    }
    private fun patchwork(r: Ctx) { val W=r.W; val H=r.H
        val cols=listOf(0xFFDC2626.toInt(),0xFFF59E0B.toInt(),0xFF059669.toInt(),0xFF2563EB.toInt(),0xFF7C3AED.toInt(),0xFFDB2777.toInt()); val pa=if(r.hasBg)55 else 255
        val sw=W/24f; val sh=H/17f
        for(i in 0..23){ r.rect(i*sw,0f,(i+1)*sw,sh*0.72f,cols[i%6],pa); r.rect(i*sw,H-sh*0.72f,(i+1)*sw,H,cols[(i+4)%6],pa) }
        for(i in 1..15){ r.rect(0f,i*sh,sw*0.72f,(i+1)*sh,cols[(i+1)%6],pa); r.rect(W-sw*0.72f,i*sh,W,(i+1)*sh,cols[(i+4)%6],pa) }
        centred(r,orgY=0.165f,divider=2,pill=true); stdFooter(r); r.certId(W*0.075f,H*0.105f,r.t.text)
    }
    private fun astrolabe(r: Ctx) { val W=r.W; val H=r.H
        for(i in 0..5){ r.stroke(r.accent,H*0.0018f,150-i*16); r.c.drawCircle(W/2,H*0.48f,H*(0.16f+i*0.075f),r.p) }
        for(i in 0..47){ val a=Math.toRadians(i*7.5); val r1=H*0.515f; val r2=H*(if(i%4==0)0.555f else 0.535f)
            r.line(W/2+cos(a).toFloat()*r1,H*0.48f+sin(a).toFloat()*r1,W/2+cos(a).toFloat()*r2,H*0.48f+sin(a).toFloat()*r2,r.accent,H*0.0018f,170) }
        r.star(W*0.14f,H*0.16f,H*0.020f,r.accent); r.star(W*0.86f,H*0.20f,H*0.015f,r.accent); r.star(W*0.82f,H*0.78f,H*0.018f,r.accent)
        centred(r,divider=2,titleCaps=true); stdFooter(r); r.certId(W*0.07f,H*0.10f,r.accent)
    }
    private fun brushstroke(r: Ctx) { val W=r.W; val H=r.H
        fun brush(x0:Float,y0:Float,x1:Float,y1:Float,wdt:Float,c:Int,a:Int){
            r.stroke(c,wdt,a); r.p.strokeCap=Paint.Cap.ROUND; r.c.drawLine(x0,y0,x1,y1,r.p); r.p.strokeCap=Paint.Cap.BUTT }
        brush(-W*0.03f,H*0.16f,W*0.42f,H*0.035f,H*0.075f,r.accent,225)
        brush(-W*0.02f,H*0.23f,W*0.30f,H*0.12f,H*0.045f,r.t.primary,210)
        brush(W*1.03f,H*0.92f,W*0.72f,H*1.0f,H*0.065f,r.t.primary,225)
        brush(W*1.02f,H*0.87f,W*0.80f,H*0.95f,H*0.040f,r.accent,210)
        centred(r,head=r.sansB,body=r.sans,name=r.serifB,divider=0,pill=true); stdFooter(r)
        r.certId(W*0.945f,H*0.09f,r.t.text,Paint.Align.RIGHT)
    }
    private fun chevron(r: Ctx) { val W=r.W; val H=r.H
        for(row in 0..2){ val y=H*(0.045f+row*0.045f); val c=listOf(r.t.primary,r.accent,0xFF38BDF8.toInt())[row]
            for(i in 0..7){ val x=W*(0.06f+i*0.125f); r.poly(listOf(x to y+H*0.035f,x+W*0.055f to y,x+W*0.11f to y+H*0.035f,x+W*0.11f to y+H*0.055f,x+W*0.055f to y+H*0.020f,x to y+H*0.055f),c,r.decorAlpha) } }
        for(row in 0..2){ val y=H*(0.895f+row*0.036f); val c=listOf(0xFF38BDF8.toInt(),r.accent,r.t.primary)[row]
            for(i in 0..7){ val x=W*(0.06f+i*0.125f); r.poly(listOf(x to y,x+W*0.055f to y+H*0.035f,x+W*0.11f to y,x+W*0.11f to y+H*0.020f,x+W*0.055f to y+H*0.055f,x to y+H*0.020f),c,r.decorAlpha) } }
        centred(r,orgY=0.205f,head=r.sansB,body=r.sans,name=r.sansB,divider=2,gap=0.90f)
        stdFooter(r,lineY=0.800f); r.certId(W*0.06f,H*0.185f,r.t.text)
    }
    private fun archWindow(r: Ctx) { val W=r.W; val H=r.H
        val path=Path(); path.moveTo(W*0.16f,H*0.94f); path.lineTo(W*0.16f,H*0.38f)
        path.arcTo(RectF(W*0.16f,H*0.04f,W*0.84f,H*0.72f),180f,180f); path.lineTo(W*0.84f,H*0.94f)
        r.stroke(r.accent,H*0.006f); r.c.drawPath(path,r.p)
        val inner=Path(); inner.moveTo(W*0.185f,H*0.94f); inner.lineTo(W*0.185f,H*0.38f)
        inner.arcTo(RectF(W*0.185f,H*0.065f,W*0.815f,H*0.695f),180f,180f); inner.lineTo(W*0.815f,H*0.94f)
        r.stroke(r.t.primary,H*0.0018f,180); r.c.drawPath(inner,r.p)
        r.diamond(W/2,H*0.075f,H*0.014f,r.accent)
        centred(r,maxW=W*0.58f,orgY=0.175f,divider=3,gap=0.92f); stdFooter(r,spread=0.22f,halfW=0.068f)
        r.certId(W*0.06f,H*0.09f,r.t.text)
    }
    private fun splitDuo(r: Ctx) { val W=r.W; val H=r.H
        r.rect(0f,0f,W*0.36f,H,r.t.primary,r.decorAlpha); r.rect(W*0.36f,0f,W*0.368f,H,r.accent)
        r.txt((r.d.org.firstOrNull() ?: 'C').toString().uppercase(),W*0.18f,H*0.34f,H*0.24f,r.accent,r.serifB,a=235)
        if(!r.logoAt(W*0.18f,H*0.52f,W*0.20f,H*0.11f,plate=Color.WHITE)){ r.stroke(r.accent,H*0.003f); r.c.drawCircle(W*0.18f,H*0.52f,H*0.055f,r.p); r.star(W*0.18f,H*0.52f,H*0.032f,r.accent) }
        r.txt("CERTIFICATE",W*0.18f,H*0.70f,H*0.026f,Color.WHITE,r.sansB,spacing=0.30f,maxW=W*0.30f)
        r.txt("OF EXCELLENCE",W*0.18f,H*0.74f,H*0.020f,r.accent,r.sansB,spacing=0.30f,maxW=W*0.30f)
        r.seal(W*0.18f,H*0.86f,H*0.048f,r.accent,0xFF713F12.toInt(),Color.WHITE,ribbon=0xFF7F1D1D.toInt())
        centred(r,cx=W*0.685f,maxW=W*0.54f,head=r.sansB,body=r.sans,name=r.serifB,divider=2)
        stdFooter(r,cx=W*0.685f,spread=0.17f,halfW=0.062f); r.certId(W*0.945f,H*0.09f,r.t.text,Paint.Align.RIGHT)
    }
    private fun topo(r: Ctx) { val W=r.W; val H=r.H
        for((cx,cy) in listOf(W*0.02f to H*0.02f,W*0.98f to H*0.98f,W*0.96f to H*0.08f))
            for(i in 0..6){ r.stroke(if(i%2==0)r.accent else r.t.primary,H*0.0018f,150-i*14)
                r.c.drawOval(RectF(cx-H*(0.08f+i*0.055f),cy-H*(0.055f+i*0.038f),cx+H*(0.08f+i*0.055f),cy+H*(0.055f+i*0.038f)),r.p) }
        r.stroke(r.t.primary,H*0.002f,170); r.c.drawRect(W*0.055f,H*0.068f,W*0.945f,H*0.932f,r.p)
        centred(r,head=r.sansB,body=r.sans,name=r.serifB,divider=2,pill=true); stdFooter(r)
        r.certId(W*0.075f,H*0.105f,r.t.text)
    }
    private fun starburst(r: Ctx) { val W=r.W; val H=r.H
        for(i in 0..23){ val a=Math.toRadians(i*15.0); val a2=Math.toRadians(i*15.0+7.5)
            r.poly(listOf(W/2 to H*0.02f,W/2+cos(a).toFloat()*W*0.62f to H*0.02f+sin(a).toFloat()*W*0.62f,
                W/2+cos(a2).toFloat()*W*0.62f to H*0.02f+sin(a2).toFloat()*W*0.62f),
                if(i%2==0)r.accent else Color.WHITE,if(i%2==0)42 else 20) }
        r.stroke(r.accent,H*0.0026f,210); r.c.drawRect(W*0.045f,H*0.058f,W*0.955f,H*0.942f,r.p)
        r.star(W/2,H*0.085f,H*0.030f,r.accent)
        centred(r,orgY=0.155f,head=r.sansB,body=r.sans,name=r.serifB,divider=2,pill=true); stdFooter(r)
        r.certId(W*0.07f,H*0.10f,r.accent)
    }
    private fun editorial(r: Ctx) { val W=r.W; val H=r.H
        r.line(W*0.06f,H*0.075f,W*0.94f,H*0.075f,r.t.text,H*0.006f)
        r.line(W*0.06f,H*0.088f,W*0.94f,H*0.088f,r.accent,H*0.002f)
        r.txt("ISSUE 01",W*0.06f,H*0.065f,H*0.018f,r.accent,r.sansB,Paint.Align.LEFT,spacing=0.22f)
        r.txt(r.d.date.uppercase(),W*0.94f,H*0.065f,H*0.018f,r.t.text,r.sansB,Paint.Align.RIGHT,spacing=0.12f,maxW=W*0.30f)
        r.line(W*0.20f,H*0.13f,W*0.20f,H*0.82f,r.t.text,H*0.0014f,120)
        r.line(W*0.80f,H*0.13f,W*0.80f,H*0.82f,r.t.text,H*0.0014f,120)
        r.c.save(); r.c.translate(W*0.115f,H*0.48f); r.c.rotate(-90f)
        r.txt("ACHIEVEMENT · EXCELLENCE · RECOGNITION",0f,0f,H*0.018f,r.t.text,r.sansB,spacing=0.24f,maxW=H*0.62f); r.c.restore()
        r.txt("No.",W*0.885f,H*0.24f,H*0.026f,r.accent,r.serifB)
        r.txt("01",W*0.885f,H*0.34f,H*0.085f,r.t.text,r.serifB)
        centred(r,maxW=W*0.54f,orgY=0.145f,head=r.serifB,body=r.sans,name=r.serifB,divider=0,titleCaps=true)
        stdFooter(r,spread=0.25f); r.certId(W*0.06f,H*0.925f,r.t.text)
    }

}
