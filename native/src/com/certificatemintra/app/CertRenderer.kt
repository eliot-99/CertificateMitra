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
    var sign2Title: String = "",
    /** "", "1", "2", "3" (or free text) — place/position award. */
    var position: String = ""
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
            d.position.isNotBlank() && v.equals(CertRenderer.positionLabel(d.position), true) -> "position"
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
            val size = r * 4.35f
            c.drawBitmap(badge, null, RectF(cx - size / 2, cy - r * 0.18f - size / 2, cx + size / 2, cy - r * 0.18f + size / 2), bmpPaint)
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
        val serr = Path(); val teeth = 96
        for (i in 0..teeth) {
            val ang = i.toFloat() / teeth * 2 * PI
            val rad = r * if (i % 2 == 0) 1.045f else 0.985f
            val x = cx + cos(ang).toFloat() * rad; val y = cy + sin(ang).toFloat() * rad
            if (i == 0) serr.moveTo(x, y) else serr.lineTo(x, y)
        }
        serr.close()
        p.style = Paint.Style.FILL
        p.shader = RadialGradient(cx - r * 0.35f, cy - r * 0.35f, r * 1.8f,
            intArrayOf(mix(outer, Color.WHITE, 0.55f), outer, inner),
            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
        c.drawPath(serr, p); p.shader = null
        stroke(Color.WHITE, max(1.2f, H * 0.0022f), 235); c.drawCircle(cx, cy, r * 0.82f, p)
        // dotted engraved ring between the two rules
        fill(Color.WHITE, 215)
        for (i in 0 until 40) { val a = i / 40.0 * 2 * PI
            c.drawCircle(cx + cos(a).toFloat() * r * 0.735f, cy + sin(a).toFloat() * r * 0.735f, max(1f, r * 0.022f), p) }
        stroke(Color.WHITE, max(1f, H * 0.0012f), 200); c.drawCircle(cx, cy, r * 0.65f, p)
        star(cx, cy, r * 0.38f, starColor)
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


    /** Precise double-rule frame: outer rule + inner hairline, exact insets. */
    fun frameDouble(insetX: Float, insetY: Float, outer: Int, inner: Int, outerW: Float = H * 0.0032f) {
        stroke(outer, outerW); c.drawRect(W * insetX, H * insetY, W * (1 - insetX), H * (1 - insetY), p)
        stroke(inner, H * 0.0012f, 190)
        c.drawRect(W * insetX + H * 0.011f, H * insetY + H * 0.011f,
            W * (1 - insetX) - H * 0.011f, H * (1 - insetY) - H * 0.011f, p)
    }
    /** Engineered corner ornament: stepped double L, quarter arc, end diamonds.
     *  (cx,cy) is the frame corner; sx/sy point INTO the page. All arms share
     *  the frame baseline so corners align perfectly with the border rules. */
    fun cornerOrnament(cx: Float, cy: Float, sx: Float, sy: Float, color: Int, accentC: Int, arm: Float = H * 0.115f) {
        val step = H * 0.016f
        // stepped L (two parallel arms, exact offset)
        line(cx, cy, cx + sx * arm, cy, color, H * 0.0042f)
        line(cx, cy, cx, cy + sy * arm * 0.78f, color, H * 0.0042f)
        line(cx + sx * step, cy + sy * step, cx + sx * arm * 0.72f, cy + sy * step, accentC, H * 0.0016f)
        line(cx + sx * step, cy + sy * step, cx + sx * step, cy + sy * arm * 0.55f, accentC, H * 0.0016f)
        // quarter arc joining the inner arms
        val ar = arm * 0.42f
        stroke(accentC, H * 0.0016f, 220)
        val start = when { sx > 0 && sy > 0 -> 0f; sx < 0 && sy > 0 -> 90f; sx < 0 && sy < 0 -> 180f; else -> 270f }
        c.drawArc(RectF(cx + sx * step - ar, cy + sy * step - ar, cx + sx * step + ar, cy + sy * step + ar),
            start, 90f, false, p)
        diamond(cx, cy, H * 0.0095f, accentC)
        diamond(cx + sx * (arm + H * 0.016f), cy, H * 0.006f, color)
        diamond(cx, cy + sy * (arm * 0.78f + H * 0.016f), H * 0.006f, color)
    }
    fun cornerSet(insetX: Float, insetY: Float, color: Int, accentC: Int, arm: Float = H * 0.115f) {
        cornerOrnament(W * insetX, H * insetY, 1f, 1f, color, accentC, arm)
        cornerOrnament(W * (1 - insetX), H * insetY, -1f, 1f, color, accentC, arm)
        cornerOrnament(W * insetX, H * (1 - insetY), 1f, -1f, color, accentC, arm)
        cornerOrnament(W * (1 - insetX), H * (1 - insetY), -1f, -1f, color, accentC, arm)
    }
    /** Fine bracket corners (modern/corporate): single-weight L + end tick. */
    fun bracketSet(insetX: Float, insetY: Float, color: Int, arm: Float = W * 0.052f, wdt: Float = H * 0.0045f) {
        for ((fx, fy, sx, sy) in listOf(listOf(insetX, insetY, 1f, 1f), listOf(1 - insetX, insetY, -1f, 1f),
                listOf(insetX, 1 - insetY, 1f, -1f), listOf(1 - insetX, 1 - insetY, -1f, -1f))) {
            line(W * fx, H * fy, W * fx + sx * arm, H * fy, color, wdt)
            line(W * fx, H * fy, W * fx, H * fy + sy * arm * 0.72f, color, wdt)
        }
    }
    /** Proper laurel branch: curved stem, paired tapered leaves along it. */
    fun laurelBranch(cx: Float, cy: Float, side: Float, color: Int, accentC: Int) {
        val rx = H * 0.135f; val ry = H * 0.265f
        stroke(color, H * 0.0028f, 215)
        c.drawArc(RectF(cx - rx, cy - ry, cx + rx, cy + ry), if (side < 0) 105f else -75f, 150f, false, p)
        for (i in 0..12) {
            val f = i / 12f
            val angDeg = if (side < 0) 112f + f * 136f else 68f - f * 136f
            val a = Math.toRadians(angDeg.toDouble())
            val lx = cx + cos(a).toFloat() * rx; val ly = cy + sin(a).toFloat() * ry
            val len = H * (0.046f + sin(f * PI).toFloat() * 0.026f)
            leaf(lx, ly, len, angDeg + (if (side < 0) 128f else 52f), if (i % 3 == 2) accentC else color, 232)
        }
        diamond(cx, cy + ry + H * 0.018f, H * 0.007f, accentC)
    }
    /** Hairline dot row (restrained texture, exact pitch). */
    fun dotRow(x0: Float, x1: Float, y: Float, color: Int, a: Int = 150, pitch: Float = H * 0.030f, rad: Float = H * 0.0032f) {
        fill(color, a); var x = x0
        while (x <= x1 + 0.5f) { c.drawCircle(x, y, rad, p); x += pitch }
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
        drawPosition(r)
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


    /** "1" -> "1ST PLACE", "2" -> "2ND PLACE", "3" -> "3RD PLACE", else as typed. */
    fun positionLabel(raw: String): String = when (raw.trim().lowercase()) {
        "1", "1st", "first", "first place", "1st place" -> "1ST PLACE"
        "2", "2nd", "second", "second place", "2nd place" -> "2ND PLACE"
        "3", "3rd", "third", "third place", "3rd place" -> "3RD PLACE"
        else -> raw.trim().uppercase()
    }
    fun positionRank(raw: String): Int = when (positionLabel(raw)) {
        "1ST PLACE" -> 1; "2ND PLACE" -> 2; "3RD PLACE" -> 3; else -> 0
    }

    /** Metallic place pill, top-right inside the frame on every template. */
    private fun drawPosition(r: Ctx) {
        val raw = r.d.position.trim(); if (raw.isEmpty()) return
        val label = positionLabel(raw)
        val rank = positionRank(raw)
        val (light, mid, dark) = when (rank) {
            1 -> Triple(0xFFFFE082.toInt(), 0xFFD4A020.toInt(), 0xFF92680A.toInt())
            2 -> Triple(0xFFF5F7FA.toInt(), 0xFFB0BAC7.toInt(), 0xFF697687.toInt())
            3 -> Triple(0xFFFFCDA0.toInt(), 0xFFC4763E.toInt(), 0xFF7A421C.toInt())
            else -> Triple(r.mix(r.accent, Color.WHITE, 0.45f), r.accent, r.mix(r.accent, Color.BLACK, 0.3f))
        }
        val size = r.H * 0.021f
        val tw = r.measure(label, size, r.sansB, 0.14f)
        val pw = tw + r.H * 0.085f; val ph = r.H * 0.046f
        val x1 = r.W * 0.962f; val x0 = x1 - pw; val y0 = r.H * 0.128f
        r.p.style = Paint.Style.FILL
        r.p.shader = LinearGradient(x0, y0, x1, y0 + ph, intArrayOf(light, mid, dark), null, Shader.TileMode.CLAMP)
        r.c.drawRoundRect(RectF(x0, y0, x1, y0 + ph), ph / 2, ph / 2, r.p); r.p.shader = null
        r.stroke(Color.WHITE, max(1f, r.H * 0.0018f), 230)
        r.c.drawRoundRect(RectF(x0, y0, x1, y0 + ph), ph / 2, ph / 2, r.p)
        r.star(x0 + ph * 0.55f, y0 + ph / 2, ph * 0.26f, Color.WHITE)
        r.txt(label, x0 + ph * 0.95f + tw / 2, y0 + ph * 0.68f, size, Color.WHITE, r.sansB, spacing = 0.14f)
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
        r.cornerSet(0.035f, 0.045f, t.primary, r.accent, H * 0.095f)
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
        // refined botanical: double frame, engineered corners, small sprigs
        // tucked INSIDE two corners only (restraint), exact alignment
        r.frameDouble(0.038f, 0.050f, t.primary, r.accent, H * 0.0034f)
        r.cornerSet(0.038f, 0.050f, t.primary, r.accent, H * 0.105f)
        fun sprig(ox: Float, oy: Float, sx: Float, sy: Float) {
            r.stroke(t.primary, H * 0.0024f, 205)
            val path = Path(); path.moveTo(ox, oy)
            path.quadTo(ox + sx * W * 0.030f, oy + sy * H * 0.024f, ox + sx * W * 0.064f, oy + sy * H * 0.056f)
            r.c.drawPath(path, r.p)
            for (i in 0..4) {
                val f = 0.16f + i * 0.20f
                val lx = ox + sx * W * 0.064f * f; val ly = oy + sy * H * 0.056f * f * f
                r.leaf(lx, ly, H * (0.042f - i * 0.004f),
                    (if (sx > 0) 40f else 140f) + (if (i % 2 == 0) -30f else 30f) * sx * sy,
                    if (i % 2 == 0) r.accent else t.primary, 235)
            }
        }
        sprig(W * 0.070f, H * 0.092f, 1f, 1f)
        sprig(W * 0.930f, H * 0.908f, -1f, -1f)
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
        r.cornerSet(0.032f, 0.042f, t.primary, r.accent, H * 0.105f)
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
        r.rect(x, H * 0.092f, x + W * 0.030f, H * 0.100f, r.accent)
        r.txt(r.d.org.uppercase(), x + W * 0.042f, H * 0.108f, H * 0.024f, t.text, r.sansB,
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
        var ty = H * 0.148f + titleSize * 0.92f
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
        // fine dot column, mid-right (exact pitch)
        r.fill(t.primary, 70)
        for (row in 0..5) r.c.drawCircle(W * 0.930f, H * (0.50f + row * 0.042f), H * 0.0042f, r.p)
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
        r.p.style = Paint.Style.FILL
        r.p.shader = RadialGradient(W / 2, H / 2, W * 0.72f,
            intArrayOf(r.mix(t.bg, Color.WHITE, 0.30f), t.bg, r.mix(t.bg, 0xFF8A6A34.toInt(), 0.38f)),
            floatArrayOf(0f, 0.62f, 1f), Shader.TileMode.CLAMP)
        if (r.hasBg) r.p.alpha = 150
        r.c.drawRect(0f, 0f, W, H, r.p); r.p.shader = null; r.p.alpha = 255
        // engraved double frame + precise corner ornaments (no loose scrolls)
        r.frameDouble(0.036f, 0.048f, t.primary, r.accent, H * 0.0042f)
        r.cornerSet(0.036f, 0.048f, t.primary, r.accent, H * 0.125f)
        // fine guilloche strip inside top/bottom rules
        r.guilloche(W * 0.20f, H * 0.066f, W * 0.80f, H * 0.086f, true, r.accent, t.primary)
        r.guilloche(W * 0.20f, H * 0.914f, W * 0.80f, H * 0.934f, true, r.accent, t.primary)
        val hasLogo = r.logoAt(W / 2, H * 0.138f, W * 0.17f, H * 0.072f)
        r.stack(W / 2, if (hasLogo) H * 0.216f else H * 0.168f, W * 0.78f, t.primary, t.text,
            r.serifB, r.serif, r.serifB, gap = if (hasLogo) 0.86f else 0.97f, divider = 3)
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
                r.stroke(r.accent, H * 0.0018f, 120 - i * 18)
                r.c.drawCircle(cx, cy, H * (0.14f + i * 0.075f), r.p)
            }
        }
        r.fill(r.accent, 26); r.c.drawCircle(W * 0.90f, H * 0.16f, H * 0.20f, r.p)
        // thin frame
        r.stroke(r.accent, H * 0.0022f, 200); r.c.drawRect(W * 0.038f, H * 0.050f, W * 0.962f, H * 0.950f, r.p)
        r.cornerSet(0.038f, 0.050f, r.accent, r.accent, H * 0.090f)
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
        // restrained: fine top rules, bracket corners, layered wave footer
        r.bracketSet(0.045f, 0.058f, t.primary, W * 0.046f, H * 0.004f)
        r.line(W * 0.11f, H * 0.058f, W * 0.89f, H * 0.058f, r.accent, H * 0.0016f, 170)
        val hasLogo = r.logoAt(W / 2, H * 0.128f, W * 0.17f, H * 0.072f)
        r.stack(W / 2, if (hasLogo) H * 0.202f else H * 0.148f, W * 0.80f, t.primary, t.text,
            r.sansB, r.sans, r.serifB, gap = if (hasLogo) 0.86f else 0.97f, divider = 2)
        fun wave(baseY: Float, amp: Float, phase: Double, color: Int, a: Int) {
            val path = Path(); path.moveTo(0f, H)
            for (i in 0..140) { val f = i.toFloat() / 140
                path.lineTo(W * f, baseY + sin(f * PI * 2.6 + phase).toFloat() * amp) }
            path.lineTo(W, H); path.close(); r.fill(color, minOf(a, r.decorAlpha)); r.c.drawPath(path, r.p)
        }
        val deep = if (r.accentOverridden) r.mix(r.accent, Color.BLACK, 0.35f) else t.primary
        wave(H * 0.892f, H * 0.014f, 0.6, r.mix(r.accent, Color.WHITE, 0.55f), 190)
        wave(H * 0.918f, H * 0.013f, 2.4, r.accent, 220)
        wave(H * 0.948f, H * 0.011f, 4.2, deep, 255)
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
        // refined arch header: thin concentric arch lines over a soft dome,
        // not solid rainbow bands
        val cx = W / 2
        val dome = if (r.accentOverridden) r.accent else 0xFFF97316.toInt()
        r.fill(r.mix(dome, Color.WHITE, 0.82f), r.decorAlpha)
        r.c.drawArc(RectF(cx - H * 0.275f, -H * 0.275f, cx + H * 0.275f, H * 0.275f), 0f, 180f, true, r.p)
        for (i in 0..3) {
            val rad = H * (0.275f - i * 0.022f)
            r.stroke(listOf(0xFF6D28D9.toInt(), 0xFFDB2777.toInt(), dome, 0xFFFBBF24.toInt())[i],
                H * 0.0075f, 235 - i * 18)
            r.c.drawArc(RectF(cx - rad, -rad, cx + rad, rad), 0f, 180f, false, r.p)
        }
        if (!r.logoAt(cx, H * 0.098f, W * 0.12f, H * 0.088f, plate = Color.WHITE)) {
            r.fill(Color.WHITE, 240); r.c.drawCircle(cx, H * 0.098f, H * 0.048f, r.p)
            r.stroke(dome, H * 0.0024f); r.c.drawCircle(cx, H * 0.098f, H * 0.048f, r.p)
            r.star(cx, H * 0.098f, H * 0.030f, dome)
        }
        r.txt(r.d.org.uppercase(), cx, H * 0.205f, H * 0.028f, t.primary, r.sansB,
            spacing = 0.14f, maxW = W * 0.50f)
        r.line(W * 0.07f, H * 0.305f, cx - H * 0.305f, H * 0.305f, dome, H * 0.0022f, 190)
        r.line(cx + H * 0.305f, H * 0.305f, W * 0.93f, H * 0.305f, dome, H * 0.0022f, 190)
        r.bracketSet(0.045f, 0.955f, t.primary, W * 0.042f, H * 0.0036f)
        r.txt(r.d.title, cx, H * 0.425f, H * 0.050f, t.primary, r.head(r.serifB), maxW = W * 0.84f)
        r.txt("PROUDLY PRESENTED TO", cx, H * 0.470f, H * 0.0195f, 0xFFDB2777.toInt(), r.sansB,
            spacing = 0.28f, maxW = W * 0.80f)
        r.txt(r.d.recipient, cx, H * 0.556f, H * 0.078f, t.text, r.nameF(r.serifB), maxW = W * 0.84f)
        r.rect(cx - W * 0.17f, H * 0.578f, cx + W * 0.17f, H * 0.581f, r.accent)
        r.txt(r.d.achievement, cx, H * 0.622f, H * 0.027f, 0xFFDB2777.toInt(), r.sansB, maxW = W * 0.80f)
        r.txt(r.d.course, cx, H * 0.666f, H * 0.036f, t.primary, r.head(r.serifB), maxW = W * 0.82f)
        r.body(cx, H * 0.706f, W * 0.68f, H * 0.0225f, t.text, r.bodyF(r.sans), maxLines = 2)
        r.footer3(W * 0.21f, W * 0.50f, W * 0.79f, H * 0.878f, W * 0.080f, t.text, t.primary,
            H * 0.850f, H * 0.047f, r.accent, 0xFFDB2777.toInt(), Color.WHITE, ribbon = 0xFF6D28D9.toInt(), dateAbove = false)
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
        r.cornerSet(0.040f, 0.054f, r.accent, r.accent, H * 0.115f)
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
        r.cornerSet(0.034f, 0.046f, t.primary, r.accent, H * 0.090f)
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
        // true deco: stepped corner fans + double frame, sunburst crest top-centre
        r.frameDouble(0.040f, 0.052f, r.accent, r.accent, H * 0.0030f)
        fun fan(cx: Float, cy: Float, sx: Float, sy: Float) {
            for (i in 0..4) {
                val a = Math.toRadians((i * 22.5).toDouble())
                val len = H * 0.105f
                r.line(cx, cy, cx + sx * cos(a).toFloat() * len, cy + sy * sin(a).toFloat() * len,
                    r.accent, H * 0.0026f, 235 - i * 22)
            }
            for (i in 1..3) { val rad = H * (0.034f * i)
                r.stroke(r.accent, H * 0.0016f, 210 - i * 30)
                val start = when { sx > 0 && sy > 0 -> 0f; sx < 0 && sy > 0 -> 90f; sx < 0 && sy < 0 -> 180f; else -> 270f }
                r.c.drawArc(RectF(cx - rad, cy - rad, cx + rad, cy + rad), start, 90f, false, r.p) }
            r.diamond(cx, cy, H * 0.009f, r.accent)
        }
        fan(W * 0.040f, H * 0.052f, 1f, 1f); fan(W * 0.960f, H * 0.052f, -1f, 1f)
        fan(W * 0.040f, H * 0.948f, 1f, -1f); fan(W * 0.960f, H * 0.948f, -1f, -1f)
        // stepped crest above org
        for (i in 0..2) { val wdt = W * (0.20f - i * 0.05f); val y = H * (0.088f + i * 0.020f)
            r.rect(W / 2 - wdt / 2, y, W / 2 + wdt / 2, y + H * 0.008f, r.accent, 240 - i * 35) }
        r.diamond(W / 2, H * 0.165f, H * 0.011f, r.accent)
        centred(r, orgY = 0.205f, divider = 2, titleCaps = true); stdFooter(r)
        r.certId(W * 0.075f, H * 0.108f, r.accent)
    }
    private fun bauhaus(r: Ctx) { val W=r.W; val H=r.H
        // bauhaus composition, refined scale: sidebar with circle / semicircle /
        // triangle aligned on one axis, thin rules between
        r.rect(0f, 0f, W * 0.185f, H, 0xFF1D3557.toInt(), r.decorAlpha)
        r.rect(W * 0.185f, 0f, W * 0.192f, H, r.accent)
        val ax = W * 0.0925f
        r.fill(0xFFE63946.toInt(), r.decorAlpha); r.c.drawCircle(ax, H * 0.185f, H * 0.062f, r.p)
        r.stroke(Color.WHITE, H * 0.0022f, 210); r.c.drawCircle(ax, H * 0.185f, H * 0.082f, r.p)
        r.stroke(0xFFF4D35E.toInt(), H * 0.0016f, 190); r.c.drawCircle(ax, H * 0.185f, H * 0.098f, r.p)
        r.line(ax - W * 0.055f, H * 0.325f, ax + W * 0.055f, H * 0.325f, Color.WHITE, H * 0.0016f, 170)
        r.fill(0xFFF4D35E.toInt(), r.decorAlpha)
        r.c.drawArc(RectF(ax - H * 0.062f, H * 0.395f, ax + H * 0.062f, H * 0.519f), 180f, 180f, true, r.p)
        r.stroke(Color.WHITE, H * 0.0022f, 210)
        r.c.drawArc(RectF(ax - H * 0.082f, H * 0.375f, ax + H * 0.082f, H * 0.539f), 180f, 180f, false, r.p)
        r.line(ax - W * 0.055f, H * 0.600f, ax + W * 0.055f, H * 0.600f, Color.WHITE, H * 0.0016f, 170)
        r.poly(listOf(ax - H * 0.062f to H * 0.800f, ax + H * 0.062f to H * 0.800f, ax to H * 0.680f),
            0xFF2A9D8F.toInt(), r.decorAlpha)
        r.stroke(Color.WHITE, H * 0.0022f, 210)
        val tri = Path(); tri.moveTo(ax - H * 0.082f, H * 0.815f); tri.lineTo(ax + H * 0.082f, H * 0.815f)
        tri.lineTo(ax, H * 0.655f); tri.close(); r.c.drawPath(tri, r.p)
        r.diamond(ax, H * 0.895f, H * 0.010f, 0xFFF4D35E.toInt())
        centred(r, cx = W * 0.600f, maxW = W * 0.70f, head = r.sansB, body = r.sans, name = r.sansB, divider = 0)
        stdFooter(r, cx = W * 0.600f, spread = 0.24f, halfW = 0.072f)
        r.certId(W * 0.945f, H * 0.09f, r.t.text, Paint.Align.RIGHT)
    }
    private fun corpHeader(r: Ctx) { val W=r.W; val H=r.H
        r.rect(0f, 0f, W, H * 0.140f, r.t.primary, r.decorAlpha)
        r.rect(0f, H * 0.140f, W, H * 0.148f, r.accent)
        r.logoAt(W * 0.095f, H * 0.070f, W * 0.13f, H * 0.082f, plate = Color.WHITE)
        r.txt(r.d.org.uppercase(), W * 0.545f, H * 0.086f, H * 0.033f, Color.WHITE, r.sansB, spacing = 0.12f, maxW = W * 0.70f)
        r.line(W * 0.050f, H * 0.205f, W * 0.098f, H * 0.205f, r.accent, H * 0.0042f)
        r.line(W * 0.050f, H * 0.205f, W * 0.050f, H * 0.240f, r.accent, H * 0.0042f)
        r.line(W * 0.950f, H * 0.205f, W * 0.902f, H * 0.205f, r.accent, H * 0.0042f)
        r.line(W * 0.950f, H * 0.205f, W * 0.950f, H * 0.240f, r.accent, H * 0.0042f)
        // bottom brackets only (top pair would collide with header band)
        r.line(W * 0.050f, H * 0.930f, W * 0.098f, H * 0.930f, r.accent, H * 0.0042f)
        r.line(W * 0.050f, H * 0.930f, W * 0.050f, H * 0.895f, r.accent, H * 0.0042f)
        r.line(W * 0.950f, H * 0.930f, W * 0.902f, H * 0.930f, r.accent, H * 0.0042f)
        r.line(W * 0.950f, H * 0.930f, W * 0.950f, H * 0.895f, r.accent, H * 0.0042f)
        centred(r, orgY = 0.230f, head = r.sansB, body = r.sans, name = r.sansB, divider = 2, showOrg = false, gap = 0.92f)
        stdFooter(r); r.certId(W * 0.075f, H * 0.205f, r.t.text)
    }
    private fun laurel(r: Ctx) { val W=r.W; val H=r.H
        r.frameDouble(0.042f, 0.056f, r.accent, r.t.primary, H * 0.0026f)
        r.cornerSet(0.042f, 0.056f, r.t.primary, r.accent, H * 0.085f)
        r.laurelBranch(W * 0.135f, H * 0.50f, -1f, r.t.primary, r.accent)
        r.laurelBranch(W * 0.865f, H * 0.50f, 1f, r.t.primary, r.accent)
        centred(r, maxW = W * 0.62f, divider = 3); stdFooter(r, spread = 0.24f)
        r.certId(W * 0.075f, H * 0.105f, r.t.text)
    }
    private fun ribbonBanner(r: Ctx) { val W=r.W; val H=r.H
        // folded ribbon with shaded tails + stitch lines, frame below
        val y0 = H * 0.068f; val y1 = H * 0.168f
        r.poly(listOf(W * 0.185f to y0, W * 0.125f to y0 + H * 0.022f, W * 0.152f to (y0 + y1) / 2,
            W * 0.125f to y1 - H * 0.022f, W * 0.185f to y1), r.mix(r.t.primary, Color.BLACK, 0.32f), r.decorAlpha)
        r.poly(listOf(W * 0.815f to y0, W * 0.875f to y0 + H * 0.022f, W * 0.848f to (y0 + y1) / 2,
            W * 0.875f to y1 - H * 0.022f, W * 0.815f to y1), r.mix(r.t.primary, Color.BLACK, 0.32f), r.decorAlpha)
        r.rect(W * 0.185f, y0, W * 0.815f, y1, r.t.primary, r.decorAlpha)
        r.line(W * 0.185f, y0 + H * 0.010f, W * 0.815f, y0 + H * 0.010f, r.accent, H * 0.0022f, 220)
        r.line(W * 0.185f, y1 - H * 0.010f, W * 0.815f, y1 - H * 0.010f, r.accent, H * 0.0022f, 220)
        r.logoAt(W * 0.255f, (y0 + y1) / 2, W * 0.09f, H * 0.068f, plate = Color.WHITE)
        r.txt(r.d.org.uppercase(), W * 0.550f, (y0 + y1) / 2 + H * 0.012f, H * 0.030f, Color.WHITE, r.sansB,
            spacing = 0.10f, maxW = W * 0.47f)
        r.frameDouble(0.050f, 0.225f, r.accent, r.t.primary, H * 0.0024f)
        r.cornerOrnament(W * 0.050f, H * 0.950f, 1f, -1f, r.t.primary, r.accent, H * 0.085f)
        r.cornerOrnament(W * 0.950f, H * 0.950f, -1f, -1f, r.t.primary, r.accent, H * 0.085f)
        centred(r, orgY = 0.260f, divider = 1, showOrg = false, gap = 0.90f); stdFooter(r)
        r.certId(W * 0.075f, H * 0.268f, r.t.text)
    }
    private fun prism(r: Ctx) { val W=r.W; val H=r.H
        // faceted corner prisms: layered translucent triangles, small + precise
        fun facet(sx: Float, sy: Float) {
            val ox = if (sx > 0) 0f else W; val oy = if (sy > 0) 0f else H
            val cols = listOf(r.t.primary, 0xFF7C3AED.toInt(), r.accent)
            for (i in 0..2) {
                val a = W * (0.205f - i * 0.052f); val b = H * (0.258f - i * 0.066f)
                r.poly(listOf(ox to oy, ox + sx * a to oy, ox to oy + sy * b), cols[i], if (r.hasBg) 34 - i * 8 else if (i == 0) 255 else 205 - i * 25)
            }
            r.line(ox + sx * W * 0.205f, oy, ox, oy + sy * H * 0.258f, r.accent, H * 0.0026f, 230)
        }
        facet(1f, 1f); facet(-1f, -1f)
        r.bracketSet(0.050f, 0.062f, r.t.primary, W * 0.040f, H * 0.0034f)
        centred(r, head = r.sansB, body = r.sans, name = r.sansB, divider = 2, pill = true); stdFooter(r)
        r.certId(W * 0.945f, H * 0.09f, r.t.text, Paint.Align.RIGHT)
    }
    private fun memphis(r: Ctx) { val W=r.W; val H=r.H
        // memphis, disciplined: confetti only in the margin band, muted palette,
        // exact grid positions outside the inner frame
        val cols = listOf(0xFFD64570.toInt(), 0xFF1D7A8C.toInt(), 0xFFE0A526.toInt(), 0xFF2E8C6B.toInt())
        r.stroke(r.t.primary, H * 0.0032f); r.c.drawRect(W * 0.078f, H * 0.098f, W * 0.922f, H * 0.902f, r.p)
        r.stroke(r.accent, H * 0.0012f, 190); r.c.drawRect(W * 0.088f, H * 0.112f, W * 0.912f, H * 0.888f, r.p)
        var idx = 0
        fun confetti(x: Float, y: Float) {
            when (idx % 4) {
                0 -> { r.fill(cols[idx % 4]); r.c.drawCircle(x, y, H * 0.013f, r.p) }
                1 -> r.diamond(x, y, H * 0.013f, cols[idx % 4])
                2 -> { r.stroke(cols[idx % 4], H * 0.0042f); r.c.drawLine(x - H * 0.020f, y + H * 0.014f, x + H * 0.020f, y - H * 0.014f, r.p) }
                else -> { r.stroke(cols[idx % 4], H * 0.0034f); r.c.drawCircle(x, y, H * 0.016f, r.p) }
            }; idx++
        }
        for (i in 0..9) { confetti(W * (0.055f + i * 0.098f), H * 0.052f) }
        for (i in 0..9) { confetti(W * (0.055f + i * 0.098f), H * 0.948f) }
        for (i in 0..4) { confetti(W * 0.040f, H * (0.20f + i * 0.15f)); confetti(W * 0.960f, H * (0.20f + i * 0.15f)) }
        centred(r, maxW = W * 0.72f, head = r.sansB, body = r.sans, name = r.sansB, divider = 0, pill = true, orgY = 0.175f)
        stdFooter(r, spread = 0.24f); r.certId(W * 0.105f, H * 0.140f, r.t.text)
    }
    private fun blueprint(r: Ctx) { val W=r.W; val H=r.H
        for (i in 1..23) r.line(W * i / 24f, 0f, W * i / 24f, H, r.accent, H * 0.0009f, 36)
        for (i in 1..16) r.line(0f, H * i / 17f, W, H * i / 17f, r.accent, H * 0.0009f, 36)
        r.frameDouble(0.045f, 0.058f, r.accent, r.accent, H * 0.0028f)
        // drafting registration marks at frame corners
        for ((fx, fy) in listOf(0.045f to 0.058f, 0.955f to 0.058f, 0.045f to 0.942f, 0.955f to 0.942f)) {
            r.stroke(r.accent, H * 0.002f); r.c.drawCircle(W * fx, H * fy, H * 0.013f, r.p)
            r.line(W * fx - H * 0.020f, H * fy, W * fx + H * 0.020f, H * fy, r.accent, H * 0.0016f)
            r.line(W * fx, H * fy - H * 0.020f, W * fx, H * fy + H * 0.020f, r.accent, H * 0.0016f)
        }
        centred(r, head = r.monoB, body = r.sans, name = r.monoB, divider = 2, titleCaps = true); stdFooter(r)
        r.certId(W * 0.075f, H * 0.105f, r.accent)
    }
    private fun marble(r: Ctx) { val W=r.W; val H=r.H
        // soft marble: smooth bezier veins, low alpha, gold frame + corners
        fun vein(pts: List<Pair<Float, Float>>, color: Int, wdt: Float, a: Int) {
            val path = Path(); path.moveTo(W * pts[0].first, H * pts[0].second)
            for (i in 1 until pts.size) {
                val (x0, y0) = pts[i - 1]; val (x1, y1) = pts[i]
                path.quadTo(W * x0, H * y0, W * (x0 + x1) / 2, H * (y0 + y1) / 2)
            }
            path.lineTo(W * pts.last().first, H * pts.last().second)
            r.stroke(color, wdt, a); r.p.strokeCap = Paint.Cap.ROUND; r.c.drawPath(path, r.p); r.p.strokeCap = Paint.Cap.BUTT
        }
        vein(listOf(0f to 0.22f, 0.16f to 0.12f, 0.34f to 0.18f, 0.54f to 0.05f), 0xFFB8B0A4.toInt(), H * 0.005f, 80)
        vein(listOf(0f to 0.30f, 0.20f to 0.20f, 0.40f to 0.26f), r.accent, H * 0.0022f, 75)
        vein(listOf(1f to 0.34f, 0.84f to 0.24f, 0.70f to 0.34f, 0.58f to 0.22f), 0xFFB8B0A4.toInt(), H * 0.0045f, 75)
        vein(listOf(0.06f to 1f, 0.24f to 0.84f, 0.44f to 0.92f, 0.64f to 0.80f), 0xFFB8B0A4.toInt(), H * 0.005f, 70)
        vein(listOf(0.94f to 1f, 0.80f to 0.86f, 0.90f to 0.70f), r.accent, H * 0.0022f, 70)
        r.frameDouble(0.048f, 0.062f, r.accent, r.t.primary, H * 0.0026f)
        r.cornerSet(0.048f, 0.062f, r.t.primary, r.accent, H * 0.095f)
        centred(r, divider = 3); stdFooter(r, wax = true); r.certId(W * 0.08f, H * 0.11f, r.t.text)
    }
    private fun watercolor(r: Ctx) { val W=r.W; val H=r.H
        // watercolor washes confined to corners, layered translucent blobs
        // with soft edges (concentric alpha), centre stays clean paper
        val cols = listOf(0xFFC4B5FD.toInt(), 0xFFF9A8D4.toInt(), 0xFFFCD34D.toInt(), 0xFF6EE7B7.toInt())
        fun wash(cx: Float, cy: Float, baseR: Float, color: Int) {
            for (i in 3 downTo 0) {
                r.fill(color, if (r.hasBg) 26 else 40)
                r.c.drawCircle(cx + (i - 1.5f) * H * 0.012f, cy + (1.5f - i) * H * 0.010f,
                    baseR * (0.55f + i * 0.20f), r.p)
            }
        }
        wash(W * 0.045f, H * 0.045f, H * 0.17f, cols[0]); wash(W * 0.13f, H * 0.02f, H * 0.12f, cols[1])
        wash(W * 0.955f, H * 0.055f, H * 0.15f, cols[2]); wash(W * 0.04f, H * 0.95f, H * 0.15f, cols[3])
        wash(W * 0.96f, H * 0.95f, H * 0.17f, cols[0]); wash(W * 0.87f, H * 0.98f, H * 0.11f, cols[1])
        r.bracketSet(0.055f, 0.070f, r.t.primary, W * 0.042f, H * 0.0032f)
        centred(r, head = r.serifB, body = r.sans, name = r.serifB, divider = 2, pill = true); stdFooter(r)
        r.certId(W * 0.075f, H * 0.105f, r.t.text)
    }
    private fun varsity(r: Ctx) { val W=r.W; val H=r.H
        // varsity stripes top/bottom with exact band heights + shield crest
        r.rect(0f, 0f, W, H * 0.030f, r.t.primary, r.decorAlpha)
        r.rect(0f, H * 0.030f, W, H * 0.042f, r.accent, r.decorAlpha)
        r.rect(0f, H * 0.958f, W, H * 0.970f, r.accent, r.decorAlpha)
        r.rect(0f, H * 0.970f, W, H, r.t.primary, r.decorAlpha)
        r.frameDouble(0.050f, 0.082f, r.t.primary, r.accent, H * 0.0026f)
        r.cornerSet(0.050f, 0.082f, r.t.primary, r.accent, H * 0.080f)
        r.fill(r.t.primary, r.decorAlpha); r.c.drawPath(r.shieldPath(W / 2, H * 0.108f, H * 0.110f, H * 0.130f), r.p)
        r.stroke(r.accent, H * 0.003f); r.c.drawPath(r.shieldPath(W / 2, H * 0.108f, H * 0.110f, H * 0.130f), r.p)
        r.stroke(Color.WHITE, H * 0.0014f, 190); r.c.drawPath(r.shieldPath(W / 2, H * 0.117f, H * 0.094f, H * 0.113f), r.p)
        if (!r.logoAt(W / 2, H * 0.168f, W * 0.068f, H * 0.068f, plate = Color.WHITE)) r.star(W / 2, H * 0.168f, H * 0.029f, Color.WHITE)
        centred(r, orgY = 0.278f, head = r.sansB, body = r.sans, name = r.serifB, divider = 1, titleCaps = true, gap = 0.88f)
        stdFooter(r); r.certId(W * 0.075f, H * 0.118f, r.t.text)
    }
    private fun portico(r: Ctx) { val W=r.W; val H=r.H
        // classical portico: pediment, entablature, fluted columns with
        // capital + base, all on exact verticals
        r.poly(listOf(W * 0.175f to H * 0.155f, W * 0.825f to H * 0.155f, W / 2 to H * 0.048f),
            r.mix(r.t.bg, r.t.primary, 0.16f), r.decorAlpha)
        r.stroke(r.accent, H * 0.0034f)
        r.c.drawLine(W * 0.175f, H * 0.155f, W / 2, H * 0.048f, r.p)
        r.c.drawLine(W / 2, H * 0.048f, W * 0.825f, H * 0.155f, r.p)
        r.rect(W * 0.155f, H * 0.155f, W * 0.845f, H * 0.180f, r.accent, r.decorAlpha)
        r.rect(W * 0.155f, H * 0.180f, W * 0.845f, H * 0.188f, r.t.primary, 200)
        r.diamond(W / 2, H * 0.112f, H * 0.013f, r.accent)
        for (side in listOf(0.115f, 0.885f)) {
            val cx = W * side; val cw = W * 0.026f
            r.rect(cx - cw, H * 0.205f, cx + cw, H * 0.885f, r.mix(r.t.bg, r.t.primary, 0.13f), r.decorAlpha)
            for (i in -2..2) r.line(cx + i * cw * 0.36f, H * 0.225f, cx + i * cw * 0.36f, H * 0.865f,
                r.t.primary, H * 0.0013f, 120)
            r.rect(cx - cw * 1.35f, H * 0.188f, cx + cw * 1.35f, H * 0.205f, r.accent, r.decorAlpha)
            r.rect(cx - cw * 1.35f, H * 0.885f, cx + cw * 1.35f, H * 0.902f, r.accent, r.decorAlpha)
            r.rect(cx - cw * 1.55f, H * 0.902f, cx + cw * 1.55f, H * 0.914f, r.t.primary, 210)
        }
        r.line(W * 0.155f, H * 0.914f, W * 0.845f, H * 0.914f, r.t.primary, H * 0.0026f, 200)
        r.logoAt(W / 2, H * 0.112f, W * 0.09f, H * 0.055f, plate = Color.WHITE)
        centred(r, maxW = W * 0.62f, orgY = 0.228f, divider = 3, titleCaps = true, gap = 0.90f)
        stdFooter(r, spread = 0.23f); r.certId(W * 0.165f, H * 0.218f, r.t.text)
    }
    private fun ticket(r: Ctx) { val W=r.W; val H=r.H
        // credential ticket: rounded frame, perforated stub, punch notches
        r.stroke(r.t.primary, H * 0.0032f)
        r.c.drawRoundRect(RectF(W * 0.040f, H * 0.060f, W * 0.960f, H * 0.940f), H * 0.032f, H * 0.032f, r.p)
        r.stroke(r.accent, H * 0.0012f, 190)
        r.c.drawRoundRect(RectF(W * 0.052f, H * 0.074f, W * 0.948f, H * 0.926f), H * 0.026f, H * 0.026f, r.p)
        // stub tint clipped inside frame right section
        r.c.save(); val clip = Path()
        clip.addRoundRect(RectF(W * 0.040f, H * 0.060f, W * 0.960f, H * 0.940f), H * 0.032f, H * 0.032f, Path.Direction.CW)
        r.c.clipPath(clip)
        r.rect(W * 0.785f, H * 0.060f, W * 0.960f, H * 0.940f, r.mix(r.t.bg, r.accent, 0.18f), r.decorAlpha)
        r.c.restore()
        var y = H * 0.088f
        while (y < H * 0.920f) { r.line(W * 0.785f, y, W * 0.785f, y + H * 0.020f, r.t.primary, H * 0.003f, 200); y += H * 0.040f }
        for (cy in listOf(H * 0.060f, H * 0.940f)) {
            r.fill(r.t.bg); r.c.drawCircle(W * 0.785f, cy, H * 0.026f, r.p)
            r.stroke(r.t.primary, H * 0.0026f)
            r.c.drawArc(RectF(W * 0.785f - H * 0.026f, cy - H * 0.026f, W * 0.785f + H * 0.026f, cy + H * 0.026f),
                if (cy < H / 2) 0f else 180f, 180f, false, r.p)
        }
        centred(r, cx = W * 0.412f, maxW = W * 0.62f, head = r.sansB, body = r.sans, name = r.serifB, divider = 2)
        stdFooter(r, cx = W * 0.412f, spread = 0.20f, halfW = 0.064f)
        r.seal(W * 0.872f, H * 0.295f, H * 0.054f, r.accent, r.t.primary, Color.WHITE, ribbon = r.t.primary)
        r.c.save(); r.c.translate(W * 0.872f, H * 0.615f); r.c.rotate(-90f)
        r.txt("VERIFIED CREDENTIAL", 0f, 0f, H * 0.020f, r.t.primary, r.sansB, spacing = 0.22f, maxW = H * 0.42f); r.c.restore()
        r.txt(r.d.certId, W * 0.872f, H * 0.872f, H * 0.019f, r.t.text, r.sansB, maxW = W * 0.15f)
        r.txt(r.d.date, W * 0.872f, H * 0.902f, H * 0.016f, r.t.text, r.sans, maxW = W * 0.15f, a = 210)
    }
    private fun hexagon(r: Ctx) { val W=r.W; val H=r.H
        // hex medallion sidebar: nested hexagons, small satellite hex outline
        fun hex(cx: Float, cy: Float, rad: Float): Path { val p = Path()
            for (i in 0..5) { val a = Math.toRadians((60 * i - 30).toDouble())
                val x = cx + cos(a).toFloat() * rad; val y = cy + sin(a).toFloat() * rad
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }; p.close(); return p }
        r.rect(0f, 0f, W * 0.335f, H, r.mix(r.t.bg, r.t.primary, 0.10f), r.decorAlpha)
        r.line(W * 0.335f, 0f, W * 0.335f, H, r.accent, H * 0.003f, 200)
        r.fill(r.t.primary, r.decorAlpha); r.c.drawPath(hex(W * 0.167f, H * 0.40f, H * 0.235f), r.p)
        r.stroke(r.accent, H * 0.0036f); r.c.drawPath(hex(W * 0.167f, H * 0.40f, H * 0.205f), r.p)
        r.stroke(Color.WHITE, H * 0.0014f, 170); r.c.drawPath(hex(W * 0.167f, H * 0.40f, H * 0.178f), r.p)
        if (!r.logoAt(W * 0.167f, H * 0.345f, W * 0.12f, H * 0.12f, plate = Color.WHITE))
            r.star(W * 0.167f, H * 0.345f, H * 0.058f, Color.WHITE)
        r.txt("VERIFIED", W * 0.167f, H * 0.505f, H * 0.020f, Color.WHITE, r.sansB, spacing = 0.26f)
        r.stroke(r.accent, H * 0.0028f, 220); r.c.drawPath(hex(W * 0.167f, H * 0.775f, H * 0.085f), r.p)
        r.fill(r.accent, 200); r.c.drawPath(hex(W * 0.167f, H * 0.775f, H * 0.038f), r.p)
        centred(r, cx = W * 0.665f, maxW = W * 0.58f, head = r.sansB, body = r.sans, name = r.sansB, divider = 2, pill = true)
        stdFooter(r, cx = W * 0.665f, spread = 0.195f, halfW = 0.064f)
        r.certId(W * 0.945f, H * 0.09f, r.t.text, Paint.Align.RIGHT)
    }
    private fun isometric(r: Ctx) { val W=r.W; val H=r.H
        // isometric steps: ascending platform bars bottom-right, precise edges
        val baseY = H * 0.945f
        for (i in 0..3) {
            val x0 = W * (0.745f + i * 0.054f); val top = H * (0.885f - i * 0.052f)
            val wdt = W * 0.052f; val depth = H * 0.022f
            r.poly(listOf(x0 to top, x0 + wdt to top, x0 + wdt + depth * 0.7f to top - depth, x0 + depth * 0.7f to top - depth),
                r.mix(r.t.primary, Color.WHITE, 0.45f), r.decorAlpha)
            r.rect(x0, top, x0 + wdt, baseY, r.mix(r.t.primary, r.accent, i * 0.28f), r.decorAlpha)
            r.poly(listOf(x0 + wdt to top, x0 + wdt + depth * 0.7f to top - depth,
                x0 + wdt + depth * 0.7f to baseY - depth, x0 + wdt to baseY),
                r.mix(r.mix(r.t.primary, r.accent, i * 0.28f), Color.BLACK, 0.28f), r.decorAlpha)
        }
        r.line(W * 0.06f, H * 0.07f, W * 0.94f, H * 0.07f, r.t.primary, H * 0.003f)
        r.line(W * 0.06f, H * 0.082f, W * 0.94f, H * 0.082f, r.accent, H * 0.0014f, 180)
        r.bracketSet(0.055f, 0.925f, r.t.primary, W * 0.040f, H * 0.0034f)
        centred(r, cx = W * 0.44f, maxW = W * 0.72f, head = r.sansB, body = r.sans, name = r.sansB, divider = 2)
        stdFooter(r, cx = W * 0.42f, spread = 0.23f, halfW = 0.070f); r.certId(W * 0.06f, H * 0.108f, r.t.text)
    }
    private fun chalkboard(r: Ctx) { val W=r.W; val H=r.H
        // chalkboard: double chalk frame, corner stars, fine dust texture
        r.stroke(Color.WHITE, H * 0.0032f, 225); r.c.drawRect(W * 0.045f, H * 0.060f, W * 0.955f, H * 0.940f, r.p)
        r.stroke(r.accent, H * 0.0014f, 195); r.c.drawRect(W * 0.058f, H * 0.076f, W * 0.942f, H * 0.924f, r.p)
        for ((fx, fy) in listOf(0.045f to 0.060f, 0.955f to 0.060f, 0.045f to 0.940f, 0.955f to 0.940f)) {
            r.fill(r.t.bg); r.c.drawCircle(W * fx, H * fy, H * 0.018f, r.p)
            r.star(W * fx, H * fy, H * 0.014f, r.accent)
        }
        for (i in 0..40) { val x = W * (0.07f + (i * 37 % 86) / 100f); val y = H * (0.09f + (i * 53 % 82) / 100f)
            r.fill(Color.WHITE, 26); r.c.drawCircle(x, y, H * 0.0026f, r.p) }
        centred(r, orgY = 0.160f, divider = 2); stdFooter(r); r.certId(W * 0.08f, H * 0.115f, Color.WHITE)
    }
    private fun riso(r: Ctx) { val W=r.W; val H=r.H
        // riso print: offset registration circles in corners only, halftone
        // dot field top-right, everything else clean
        fun reg(cx: Float, cy: Float, rad: Float) {
            r.stroke(r.t.primary, H * 0.004f, if (r.hasBg) 130 else 200); r.c.drawCircle(cx, cy, rad, r.p)
            r.stroke(r.accent, H * 0.004f, if (r.hasBg) 130 else 200)
            r.c.drawCircle(cx + H * 0.016f, cy + H * 0.012f, rad, r.p)
        }
        reg(W * 0.065f, H * 0.085f, H * 0.052f)
        reg(W * 0.935f, H * 0.915f, H * 0.052f)
        for (row in 0..4) for (col in 0..6) {
            r.fill(r.t.primary, 80)
            r.c.drawCircle(W * (0.835f + col * 0.019f), H * (0.075f + row * 0.030f), H * 0.0042f, r.p)
        }
        for (row in 0..3) for (col in 0..6) {
            r.fill(r.accent, 70)
            r.c.drawCircle(W * (0.075f + col * 0.019f), H * (0.820f + row * 0.030f), H * 0.0042f, r.p)
        }
        r.stroke(r.t.primary, H * 0.0016f, 150); r.c.drawRect(W * 0.045f, H * 0.055f, W * 0.955f, H * 0.945f, r.p)
        r.bracketSet(0.060f, 0.078f, r.t.primary, W * 0.040f, H * 0.0036f)
        centred(r, head = r.sansB, body = r.sans, name = r.sansB, divider = 0, pill = true); stdFooter(r)
        r.certId(W * 0.945f, H * 0.28f, r.t.text, Paint.Align.RIGHT)
    }
    private fun mountain(r: Ctx) { val W=r.W; val H=r.H
        // layered ridgelines with snow caps, sun disc top-right, clean sky
        r.fill(r.accent, 240); r.c.drawCircle(W * 0.845f, H * 0.155f, H * 0.052f, r.p)
        r.stroke(r.accent, H * 0.0026f, 170); r.c.drawCircle(W * 0.845f, H * 0.155f, H * 0.072f, r.p)
        fun ridge(pts: List<Pair<Float, Float>>, color: Int, a: Int) {
            val path = Path(); path.moveTo(0f, H)
            pts.forEach { (x, y) -> path.lineTo(W * x, H * y) }
            path.lineTo(W, H); path.close(); r.fill(color, minOf(a, r.decorAlpha)); r.c.drawPath(path, r.p)
        }
        ridge(listOf(0f to 0.90f, 0.20f to 0.78f, 0.40f to 0.90f, 0.60f to 0.80f, 0.80f to 0.91f, 1f to 0.84f),
            r.mix(r.t.primary, Color.WHITE, 0.55f), 220)
        ridge(listOf(0f to 0.96f, 0.26f to 0.86f, 0.50f to 0.96f, 0.74f to 0.88f, 1f to 0.95f), r.t.primary, 255)
        // snow caps on front peaks
        for ((px, py) in listOf(0.26f to 0.86f, 0.74f to 0.88f))
            r.poly(listOf(W * (px - 0.022f) to H * (py + 0.028f), W * px to H * py, W * (px + 0.022f) to H * (py + 0.028f),
                W * (px + 0.008f) to H * (py + 0.020f), W * px to H * (py + 0.032f), W * (px - 0.008f) to H * (py + 0.020f)),
                Color.WHITE, 240)
        r.bracketSet(0.050f, 0.068f, r.t.primary, W * 0.042f, H * 0.0036f)
        centred(r, orgY = 0.135f, head = r.sansB, body = r.sans, name = r.serifB, divider = 2, gap = 0.92f)
        stdFooter(r, lineY = 0.775f); r.certId(W * 0.06f, H * 0.09f, r.t.text)
    }
    private fun circuit(r: Ctx) { val W=r.W; val H=r.H
        r.frameDouble(0.040f, 0.055f, r.accent, r.accent, H * 0.0026f)
        // circuit traces right side: orthogonal runs, pads, one chip outline
        for (i in 0..5) { val y = H * (0.16f + i * 0.125f); val x0 = W * 0.755f; val x1 = W * (0.855f + (i % 3) * 0.030f)
            r.line(x0, y, x1, y, r.accent, H * 0.0026f, 195)
            r.line(x1, y, x1, y + H * 0.052f, r.accent, H * 0.0026f, 195)
            r.fill(r.accent); r.c.drawCircle(x1, y + H * 0.052f, H * 0.0085f, r.p)
            r.stroke(r.accent, H * 0.002f, 180); r.c.drawCircle(x0, y, H * 0.011f, r.p) }
        r.stroke(r.accent, H * 0.0026f, 220)
        r.c.drawRoundRect(RectF(W * 0.815f, H * 0.440f, W * 0.905f, H * 0.560f), H * 0.010f, H * 0.010f, r.p)
        r.fill(r.accent); r.c.drawCircle(W * 0.838f, H * 0.465f, H * 0.007f, r.p)
        for (i in 0..3) { val py = H * (0.465f + i * 0.028f)
            r.line(W * 0.795f, py, W * 0.815f, py, r.accent, H * 0.0024f, 200)
            r.line(W * 0.905f, py, W * 0.925f, py, r.accent, H * 0.0024f, 200) }
        for (i in 0..2) { val y = H * (0.22f + i * 0.28f)
            r.line(W * 0.065f, y, W * 0.115f, y, r.accent, H * 0.0022f, 130)
            r.stroke(r.accent, H * 0.0018f, 130); r.c.drawCircle(W * 0.065f, y, H * 0.009f, r.p) }
        centred(r, cx = W * 0.425f, maxW = W * 0.66f, head = r.monoB, body = r.sans, name = r.sansB, divider = 2, pill = true)
        stdFooter(r, cx = W * 0.425f, spread = 0.225f, halfW = 0.068f); r.certId(W * 0.065f, H * 0.095f, r.accent)
    }
    private fun patchwork(r: Ctx) { val W=r.W; val H=r.H
        // woven border: muted jewel segments, thin band, white keyline inside
        val cols = listOf(0xFF9B2C3D.toInt(), 0xFFC07A1E.toInt(), 0xFF1E6B52.toInt(),
            0xFF24507E.toInt(), 0xFF5B3A8E.toInt(), 0xFFA63D63.toInt())
        val pa = if (r.hasBg) 70 else 255
        val band = H * 0.026f; val seg = W / 28f
        for (i in 0..27) { r.rect(i * seg, 0f, (i + 1) * seg, band, cols[i % 6], pa)
            r.rect(i * seg, H - band, (i + 1) * seg, H, cols[(i + 3) % 6], pa) }
        val segY = (H - band * 2) / 20f
        for (i in 0..19) { r.rect(0f, band + i * segY, band * 0.78f, band + (i + 1) * segY, cols[(i + 2) % 6], pa)
            r.rect(W - band * 0.78f, band + i * segY, W, band + (i + 1) * segY, cols[(i + 5) % 6], pa) }
        r.stroke(r.t.primary, H * 0.0016f, 200)
        r.c.drawRect(band * 0.78f + H * 0.008f, band + H * 0.008f, W - band * 0.78f - H * 0.008f, H - band - H * 0.008f, r.p)
        centred(r, orgY = 0.160f, divider = 2, pill = true); stdFooter(r)
        r.certId(W * 0.075f, H * 0.105f, r.t.text)
    }
    private fun astrolabe(r: Ctx) { val W=r.W; val H=r.H
        // astrolabe: fine concentric rings + degree ticks behind text, frame
        r.frameDouble(0.042f, 0.056f, r.accent, r.accent, H * 0.0024f)
        r.cornerSet(0.042f, 0.056f, r.accent, r.accent, H * 0.080f)
        for (i in 0..4) { r.stroke(r.accent, H * 0.0016f, 105 - i * 14)
            r.c.drawCircle(W / 2, H * 0.50f, H * (0.17f + i * 0.072f), r.p) }
        for (i in 0..71) { val a = Math.toRadians(i * 5.0)
            val r1 = H * 0.458f; val r2 = H * (if (i % 6 == 0) 0.492f else 0.474f)
            r.line(W / 2 + cos(a).toFloat() * r1, H * 0.50f + sin(a).toFloat() * r1,
                W / 2 + cos(a).toFloat() * r2, H * 0.50f + sin(a).toFloat() * r2, r.accent, H * 0.0016f, 130) }
        r.star(W * 0.135f, H * 0.165f, H * 0.016f, r.accent)
        r.star(W * 0.865f, H * 0.205f, H * 0.012f, r.accent)
        centred(r, divider = 2, titleCaps = true); stdFooter(r); r.certId(W * 0.07f, H * 0.10f, r.accent)
    }
    private fun brushstroke(r: Ctx) { val W=r.W; val H=r.H
        // tapered brush strokes in two corners, layered alpha, clean centre
        fun brush(x0: Float, y0: Float, x1: Float, y1: Float, wdt: Float, c: Int, a: Int) {
            for (i in 0..2) {
                r.stroke(c, wdt * (1f - i * 0.26f), a - i * 45); r.p.strokeCap = Paint.Cap.ROUND
                r.c.drawLine(x0 + i * H * 0.010f, y0 + i * H * 0.008f, x1, y1, r.p)
            }
            r.p.strokeCap = Paint.Cap.BUTT
        }
        brush(-W * 0.02f, H * 0.125f, W * 0.26f, H * 0.050f, H * 0.026f, r.accent, 205)
        brush(-W * 0.02f, H * 0.175f, W * 0.19f, H * 0.110f, H * 0.017f, r.t.primary, 190)
        brush(W * 1.02f, H * 0.925f, W * 0.80f, H * 0.990f, H * 0.025f, r.t.primary, 205)
        brush(W * 1.02f, H * 0.875f, W * 0.86f, H * 0.930f, H * 0.016f, r.accent, 190)
        r.bracketSet(0.055f, 0.070f, r.t.primary, W * 0.040f, H * 0.0034f)
        centred(r, head = r.sansB, body = r.sans, name = r.serifB, divider = 0, pill = true); stdFooter(r)
        r.certId(W * 0.945f, H * 0.09f, r.t.text, Paint.Align.RIGHT)
    }
    private fun chevron(r: Ctx) { val W=r.W; val H=r.H
        // fine line chevrons in top/bottom bands only, exact repeat pitch
        fun band(y: Float, dir: Float) {
            val cols = listOf(r.t.primary, r.accent, 0xFF38BDF8.toInt())
            for (row in 0..2) {
                val yy = y + dir * row * H * 0.030f
                r.stroke(cols[row], H * 0.0055f, 235 - row * 30); r.p.strokeCap = Paint.Cap.SQUARE
                val path = Path(); val n = 16; val step = W * 0.92f / n
                for (i in 0..n) { val x = W * 0.04f + i * step
                    val py = yy + if (i % 2 == 0) 0f else dir * H * 0.026f
                    if (i == 0) path.moveTo(x, py) else path.lineTo(x, py) }
                r.c.drawPath(path, r.p); r.p.strokeCap = Paint.Cap.BUTT
            }
        }
        band(H * 0.045f, 1f); band(H * 0.955f, -1f)
        centred(r, orgY = 0.190f, head = r.sansB, body = r.sans, name = r.sansB, divider = 2, gap = 0.92f)
        stdFooter(r, lineY = 0.805f); r.certId(W * 0.06f, H * 0.175f, r.t.text)
    }
    private fun archWindow(r: Ctx) { val W=r.W; val H=r.H
        // double arch window, keystone diamond, sill line at base
        fun arch(inset: Float, top: Float): Path { val path = Path()
            path.moveTo(W * inset, H * 0.94f); path.lineTo(W * inset, H * 0.40f)
            path.arcTo(RectF(W * inset, H * top, W * (1 - inset), H * (top + 0.66f)), 180f, 180f)
            path.lineTo(W * (1 - inset), H * 0.94f); return path }
        r.stroke(r.accent, H * 0.0055f); r.c.drawPath(arch(0.165f, 0.045f), r.p)
        r.stroke(r.t.primary, H * 0.0016f, 190); r.c.drawPath(arch(0.188f, 0.068f), r.p)
        r.line(W * 0.135f, H * 0.94f, W * 0.865f, H * 0.94f, r.accent, H * 0.004f)
        r.diamond(W / 2, H * 0.062f, H * 0.013f, r.accent)
        r.diamond(W * 0.165f, H * 0.94f, H * 0.008f, r.t.primary)
        r.diamond(W * 0.835f, H * 0.94f, H * 0.008f, r.t.primary)
        centred(r, maxW = W * 0.56f, orgY = 0.180f, divider = 3, gap = 0.92f)
        stdFooter(r, spread = 0.215f, halfW = 0.066f); r.certId(W * 0.06f, H * 0.09f, r.t.text)
    }
    private fun splitDuo(r: Ctx) { val W=r.W; val H=r.H
        // split panel: monogram, ring seal mark, vertical caption, gold rule
        r.rect(0f, 0f, W * 0.345f, H, r.t.primary, r.decorAlpha)
        r.rect(W * 0.345f, 0f, W * 0.352f, H, r.accent)
        r.stroke(Color.WHITE, H * 0.0014f, 110); r.c.drawRect(W * 0.022f, H * 0.038f, W * 0.323f, H * 0.962f, r.p)
        r.txt((r.d.org.firstOrNull() ?: 'C').toString().uppercase(), W * 0.172f, H * 0.325f, H * 0.205f, r.accent, r.serifB, a = 240)
        r.line(W * 0.105f, H * 0.375f, W * 0.240f, H * 0.375f, r.accent, H * 0.0022f, 220)
        if (!r.logoAt(W * 0.172f, H * 0.475f, W * 0.19f, H * 0.10f, plate = Color.WHITE)) {
            r.stroke(r.accent, H * 0.003f); r.c.drawCircle(W * 0.172f, H * 0.475f, H * 0.052f, r.p)
            r.stroke(r.accent, H * 0.0014f, 180); r.c.drawCircle(W * 0.172f, H * 0.475f, H * 0.042f, r.p)
            r.star(W * 0.172f, H * 0.475f, H * 0.028f, r.accent)
        }
        r.txt("CERTIFICATE", W * 0.172f, H * 0.645f, H * 0.025f, Color.WHITE, r.sansB, spacing = 0.30f, maxW = W * 0.29f)
        r.txt("OF EXCELLENCE", W * 0.172f, H * 0.683f, H * 0.019f, r.accent, r.sansB, spacing = 0.30f, maxW = W * 0.29f)
        r.seal(W * 0.172f, H * 0.835f, H * 0.046f, r.accent, 0xFF713F12.toInt(), Color.WHITE, ribbon = 0xFF7F1D1D.toInt())
        centred(r, cx = W * 0.678f, maxW = W * 0.53f, head = r.sansB, body = r.sans, name = r.serifB, divider = 2)
        stdFooter(r, cx = W * 0.678f, spread = 0.165f, halfW = 0.060f)
        r.certId(W * 0.945f, H * 0.09f, r.t.text, Paint.Align.RIGHT)
    }
    private fun topo(r: Ctx) { val W=r.W; val H=r.H
        // topographic contours in corners, fine alpha, framed centre
        for ((cx, cy) in listOf(W * 0.0f to H * 0.0f, W * 1.0f to H * 1.0f))
            for (i in 0..6) { r.stroke(if (i % 2 == 0) r.accent else r.t.primary, H * 0.0017f, 135 - i * 13)
                r.c.drawOval(RectF(cx - H * (0.09f + i * 0.058f), cy - H * (0.062f + i * 0.040f),
                    cx + H * (0.09f + i * 0.058f), cy + H * (0.062f + i * 0.040f)), r.p) }
        r.frameDouble(0.052f, 0.066f, r.t.primary, r.accent, H * 0.0024f)
        r.cornerSet(0.052f, 0.066f, r.t.primary, r.accent, H * 0.080f)
        centred(r, head = r.sansB, body = r.sans, name = r.serifB, divider = 2, pill = true); stdFooter(r)
        r.certId(W * 0.075f, H * 0.105f, r.t.text)
    }
    private fun starburst(r: Ctx) { val W=r.W; val H=r.H
        // subtle sunburst from top-centre, very low alpha, gold frame
        for (i in 0..35) { val a = Math.toRadians(i * 10.0); val a2 = Math.toRadians(i * 10.0 + 5.0)
            r.poly(listOf(W / 2 to -H * 0.05f,
                W / 2 + cos(a).toFloat() * W * 0.70f to -H * 0.05f + sin(a).toFloat() * W * 0.70f,
                W / 2 + cos(a2).toFloat() * W * 0.70f to -H * 0.05f + sin(a2).toFloat() * W * 0.70f),
                if (i % 2 == 0) r.accent else Color.WHITE, if (i % 2 == 0) 19 else 9) }
        r.frameDouble(0.045f, 0.058f, r.accent, r.accent, H * 0.0026f)
        r.cornerSet(0.045f, 0.058f, r.accent, r.accent, H * 0.080f)
        r.star(W / 2, H * 0.095f, H * 0.026f, r.accent)
        centred(r, orgY = 0.160f, head = r.sansB, body = r.sans, name = r.serifB, divider = 2, pill = true)
        stdFooter(r); r.certId(W * 0.07f, H * 0.10f, r.accent)
    }
    private fun editorial(r: Ctx) { val W=r.W; val H=r.H
        // editorial grid: masthead rules, column hairlines, issue number
        r.line(W * 0.06f, H * 0.078f, W * 0.94f, H * 0.078f, r.t.text, H * 0.006f)
        r.line(W * 0.06f, H * 0.091f, W * 0.94f, H * 0.091f, r.accent, H * 0.002f)
        r.txt("ISSUE 01", W * 0.06f, H * 0.066f, H * 0.018f, r.accent, r.sansB, Paint.Align.LEFT, spacing = 0.22f)
        r.txt(r.d.date.uppercase(), W * 0.94f, H * 0.066f, H * 0.018f, r.t.text, r.sansB, Paint.Align.RIGHT,
            spacing = 0.12f, maxW = W * 0.30f)
        r.line(W * 0.205f, H * 0.135f, W * 0.205f, H * 0.815f, r.t.text, H * 0.0013f, 110)
        r.line(W * 0.795f, H * 0.135f, W * 0.795f, H * 0.815f, r.t.text, H * 0.0013f, 110)
        r.c.save(); r.c.translate(W * 0.118f, H * 0.48f); r.c.rotate(-90f)
        r.txt("ACHIEVEMENT · EXCELLENCE · RECOGNITION", 0f, 0f, H * 0.018f, r.t.text, r.sansB, spacing = 0.24f, maxW = H * 0.62f)
        r.c.restore()
        r.txt("No.", W * 0.882f, H * 0.235f, H * 0.026f, r.accent, r.serifB)
        r.txt("01", W * 0.882f, H * 0.335f, H * 0.082f, r.t.text, r.serifB)
        r.line(W * 0.835f, H * 0.365f, W * 0.930f, H * 0.365f, r.accent, H * 0.0026f)
        centred(r, maxW = W * 0.53f, orgY = 0.150f, head = r.serifB, body = r.sans, name = r.serifB, divider = 0, titleCaps = true)
        stdFooter(r, spread = 0.24f); r.certId(W * 0.06f, H * 0.925f, r.t.text)
    }

}
