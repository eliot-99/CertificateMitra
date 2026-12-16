package com.certificatemintra.app

import android.graphics.*
import kotlin.math.*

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

data class Template(val name: String, val bg: Int, val primary: Int, val accent: Int, val text: Int, val style: Int)

object Templates {
    val all = listOf(
        Template("Classic Gold", 0xFFFFFBF0.toInt(), 0xFF0B1F3A.toInt(), 0xFFC9A227.toInt(), 0xFF1A1A1A.toInt(), 0),
        Template("Royal Navy", 0xFFF4F7FC.toInt(), 0xFF0B2A5B.toInt(), 0xFF2E7CD6.toInt(), 0xFF14213D.toInt(), 1),
        Template("Emerald", 0xFFF5FBF7.toInt(), 0xFF064E3B.toInt(), 0xFF10B981.toInt(), 0xFF10231C.toInt(), 2),
        Template("Crimson", 0xFFFFF7F5.toInt(), 0xFF7F1D1D.toInt(), 0xFFDC2626.toInt(), 0xFF2B1212.toInt(), 3),
        Template("Minimal", 0xFFFFFFFF.toInt(), 0xFF111827.toInt(), 0xFF9CA3AF.toInt(), 0xFF111827.toInt(), 4),
        Template("Corporate", 0xFFF8FAFC.toInt(), 0xFF0F3B57.toInt(), 0xFFF59E0B.toInt(), 0xFF17202A.toInt(), 5),
        Template("Vintage", 0xFFF7ECD2.toInt(), 0xFF5B3A1E.toInt(), 0xFFA16207.toInt(), 0xFF3B2A18.toInt(), 6),
        Template("Modern Violet", 0xFFF8F5FF.toInt(), 0xFF3B0764.toInt(), 0xFF8B5CF6.toInt(), 0xFF1E1033.toInt(), 7)
    )
}

object CertRenderer {
    fun render(d: CertData, t: Template, logo: Bitmap?, sig1: Bitmap?, sig2: Bitmap?,
               fontStyle: Int = 0, accentOverride: Int? = null, w: Int = 1754, h: Int = 1240, badge: Bitmap? = null): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); val accent = accentOverride ?: t.accent
        c.drawColor(t.bg)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // decorative style bands
        when (t.style) {
            1, 5 -> { p.color = t.primary; c.drawRect(0f, 0f, w.toFloat(), h * 0.055f, p); c.drawRect(0f, h * 0.945f, w.toFloat(), h.toFloat(), p)
                      p.color = accent; c.drawRect(0f, h * 0.055f, w.toFloat(), h * 0.068f, p); c.drawRect(0f, h * 0.932f, w.toFloat(), h * 0.945f, p) }
            2, 7 -> { p.color = accent; p.alpha = 40; c.drawCircle(w * 0.97f, h * 0.03f, w * 0.20f, p); c.drawCircle(w * 0.03f, h * 0.97f, w * 0.16f, p); p.alpha = 255 }
            3 -> { p.color = t.primary; val path = Path(); path.moveTo(0f, 0f); path.lineTo(w * 0.22f, 0f); path.lineTo(0f, h * 0.30f); path.close(); c.drawPath(path, p)
                   val p2 = Path(); p2.moveTo(w.toFloat(), h.toFloat()); p2.lineTo(w * 0.78f, h.toFloat()); p2.lineTo(w.toFloat(), h * 0.70f); p2.close(); c.drawPath(p2, p) }
            6 -> { p.color = accent; p.alpha = 55; for (i in 0..7) { c.drawCircle(w * (0.08f + i * 0.12f), h * 0.06f, 7f, p); c.drawCircle(w * (0.08f + i * 0.12f), h * 0.94f, 7f, p) }; p.alpha = 255 }
        }
        // borders
        p.style = Paint.Style.STROKE; p.color = accent; p.strokeWidth = h * 0.006f
        c.drawRect(w * 0.035f, h * 0.045f, w * 0.965f, h * 0.955f, p)
        p.color = t.primary; p.strokeWidth = h * 0.0022f
        c.drawRect(w * 0.047f, h * 0.062f, w * 0.953f, h * 0.938f, p)
        // corner ornaments
        p.color = accent; p.style = Paint.Style.FILL
        for ((cx, cy) in listOf(0.035f to 0.045f, 0.965f to 0.045f, 0.035f to 0.955f, 0.965f to 0.955f)) {
            c.save(); c.translate(w * cx, h * cy); c.rotate(45f); val s = h * 0.016f; c.drawRect(-s, -s, s, s, p); c.restore()
        }

        // ---- premium engraved ornament: guilloche bands, rosettes, watermark, microtext ----
        fun guillocheBand(x0: Float, y0: Float, x1: Float, y1: Float, horizontal: Boolean) {
            p.style = Paint.Style.STROKE; p.strokeWidth = 1.4f
            for (phase in 0..2) {
                p.color = if (phase == 1) t.primary else accent; p.alpha = if (phase == 1) 120 else 170
                val path = Path(); val len = if (horizontal) x1 - x0 else y1 - y0; val amp = (if (horizontal) y1 - y0 else x1 - x0) * 0.32f
                val mid = if (horizontal) (y0 + y1) / 2 else (x0 + x1) / 2; val waves = (len / (h * 0.055f)).roundToInt().coerceAtLeast(6)
                var i = 0; val steps = waves * 24
                while (i <= steps) {
                    val f = i.toFloat() / steps; val off = sin(f * waves * 2 * PI + phase * 2.1).toFloat() * amp
                    val px = if (horizontal) x0 + len * f else mid + off
                    val py = if (horizontal) mid + off else y0 + len * f
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py); i++
                }
                c.drawPath(path, p)
            }
            p.alpha = 255
        }
        fun rosette(cx: Float, cy: Float, r: Float) {
            p.style = Paint.Style.STROKE; p.strokeWidth = 1.3f
            for (ring in 0..2) {
                p.color = if (ring == 1) t.primary else accent; p.alpha = 200 - ring * 45
                val path = Path(); val R = r * (1f - ring * 0.22f); val rr = R * 0.38f; val dd = R * 0.62f
                var i = 0; val steps = 360
                while (i <= steps) {
                    val a = i.toFloat() / steps * 2 * PI
                    val px = cx + ((R - rr) * cos(a) + dd * cos((R - rr) / rr * a)).toFloat()
                    val py = cy + ((R - rr) * sin(a) - dd * sin((R - rr) / rr * a)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py); i++
                }
                c.drawPath(path, p)
            }
            p.alpha = 255; p.style = Paint.Style.FILL; p.color = accent; c.drawCircle(cx, cy, r * 0.10f, p)
        }
        if (t.style != 4) {
            val bx0 = w * 0.052f; val bx1 = w * 0.948f; val by0 = h * 0.072f; val by1 = h * 0.928f; val band = h * 0.026f
            guillocheBand(bx0, by0, bx1, by0 + band, true); guillocheBand(bx0, by1 - band, bx1, by1, true)
            guillocheBand(bx0, by0, bx0 + band * 0.72f, by1, false); guillocheBand(bx1 - band * 0.72f, by0, bx1, by1, false)
            rosette(bx0 + band * 0.36f, by0 + band / 2, band * 0.85f); rosette(bx1 - band * 0.36f, by0 + band / 2, band * 0.85f)
            rosette(bx0 + band * 0.36f, by1 - band / 2, band * 0.85f); rosette(bx1 - band * 0.36f, by1 - band / 2, band * 0.85f)
        }
        // faint watermark monogram behind name
        p.style = Paint.Style.FILL; p.color = accent; p.alpha = 22; p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); p.textSize = h * 0.46f
        c.drawText((d.org.firstOrNull() ?: 'C').toString().uppercase(), w / 2f, h * 0.66f, p); p.alpha = 255
        // microtext along bottom inner rule
        p.color = t.primary; p.alpha = 130; p.textSize = h * 0.011f; p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        val micro = ("CERTIFICATEMITRA • VERIFIED ACHIEVEMENT • ").repeat(6)
        c.drawText(micro, w / 2f, h * 0.941f, p); p.alpha = 255
        val serif = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        val serifB = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        val sans = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        val sansB = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val headFont = when (fontStyle) { 1 -> sansB; 2 -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD); else -> serifB }
        val bodyFont = if (fontStyle == 1) sans else serif
        fun text(s: String, x: Float, y: Float, size: Float, color: Int, font: Typeface, align: Paint.Align = Paint.Align.CENTER, spacing: Float = 0f) {
            if (s.isBlank()) return
            p.style = Paint.Style.FILL; p.color = color; p.textSize = size; p.typeface = font; p.textAlign = align; p.letterSpacing = spacing
            c.drawText(s, x, y, p); p.letterSpacing = 0f
        }
        fun fit(s: String, maxW: Float, size: Float, font: Typeface): Float {
            p.typeface = font; p.textSize = size; val tw = p.measureText(s)
            return if (tw > maxW) size * maxW / tw else size
        }
        // logo
        var topY = h * 0.150f
        if (logo != null) {
            val lh = h * 0.105f; val lw = min(w * 0.22f, lh * logo.width / logo.height)
            c.drawBitmap(logo, null, RectF(w / 2 - lw / 2, h * 0.085f, w / 2 + lw / 2, h * 0.085f + lh), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            topY = h * 0.255f
        }
        text(d.org.uppercase(), w / 2f, topY, fit(d.org.uppercase(), w * 0.8f, h * 0.034f, sansB), t.primary, sansB, spacing = 0.12f)
        // divider
        p.color = accent; p.style = Paint.Style.FILL
        c.drawRect(w * 0.42f, topY + h * 0.018f, w * 0.58f, topY + h * 0.022f, p)
        c.save(); c.translate(w / 2f, topY + h * 0.020f); c.rotate(45f); val ds = h * 0.011f; c.drawRect(-ds, -ds, ds, ds, p); c.restore()
        text(d.title, w / 2f, topY + h * 0.115f, fit(d.title, w * 0.84f, h * 0.052f, headFont), t.primary, headFont)
        text("PROUDLY PRESENTED TO", w / 2f, topY + h * 0.165f, h * 0.021f, accent, sansB, spacing = 0.28f)
        val nameFont = if (fontStyle == 3) Typeface.create("cursive", Typeface.BOLD) else headFont
        text(d.recipient, w / 2f, topY + h * 0.255f, fit(d.recipient, w * 0.82f, h * 0.082f, nameFont), t.text, nameFont)
        p.color = accent; c.drawRect(w * 0.30f, topY + h * 0.278f, w * 0.70f, topY + h * 0.281f, p)
        text(d.achievement, w / 2f, topY + h * 0.330f, fit(d.achievement, w * 0.8f, h * 0.030f, sansB), accent, sansB)
        text(d.course, w / 2f, topY + h * 0.378f, fit(d.course, w * 0.82f, h * 0.040f, serifB), t.primary, serifB)
        // body wrap
        p.typeface = bodyFont; p.textSize = h * 0.0235f; p.color = t.text; p.textAlign = Paint.Align.CENTER
        val words = d.body.split(" "); var line = ""; var ly = topY + h * 0.428f; var lines = 0
        for (word in words) {
            val test = if (line.isEmpty()) word else "$line $word"
            if (p.measureText(test) > w * 0.72f && line.isNotEmpty()) { c.drawText(line, w / 2f, ly, p); ly += h * 0.034f; line = word; if (++lines >= 2) break }
            else line = test
        }
        if (line.isNotEmpty() && lines < 3) c.drawText(line, w / 2f, ly, p)
        // seal
        val sealX = w * 0.50f; val sealY = h * 0.810f; val sr = h * 0.058f
        if (badge != null) {
            val bh = h * 0.205f; val bw = bh
            c.drawBitmap(badge, null, RectF(sealX - bw / 2, sealY - bh * 0.42f, sealX + bw / 2, sealY + bh * 0.58f), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
        // serrated foil seal with radial gradient
        val serr = Path(); var si = 0
        while (si <= 72) { val a = si.toFloat() / 72 * 2 * PI; val rad = sr * if (si % 2 == 0) 1.06f else 0.97f
            val px = sealX + cos(a).toFloat() * rad; val py = sealY + sin(a).toFloat() * rad
            if (si == 0) serr.moveTo(px, py) else serr.lineTo(px, py); si++ }
        serr.close()
        p.shader = RadialGradient(sealX - sr * 0.35f, sealY - sr * 0.35f, sr * 1.7f,
            intArrayOf(Color.WHITE, accent, t.primary), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
        c.drawPath(serr, p); p.shader = null
        p.style = Paint.Style.STROKE; p.color = Color.WHITE; p.strokeWidth = 2.5f; c.drawCircle(sealX, sealY, sr * 0.80f, p)
        p.strokeWidth = 1.2f; c.drawCircle(sealX, sealY, sr * 0.68f, p)
        text("★", sealX, sealY + sr * 0.38f, sr * 0.95f, Color.WHITE, sansB)
        p.style = Paint.Style.FILL; p.color = accent
        val rib = Path(); rib.moveTo(sealX - sr * 0.55f, sealY + sr * 0.75f); rib.lineTo(sealX - sr * 0.95f, sealY + sr * 1.75f); rib.lineTo(sealX - sr * 0.30f, sealY + sr * 1.45f); rib.lineTo(sealX, sealY + sr * 1.75f); rib.lineTo(sealX + sr * 0.30f, sealY + sr * 1.45f); rib.lineTo(sealX + sr * 0.95f, sealY + sr * 1.75f); rib.lineTo(sealX + sr * 0.55f, sealY + sr * 0.75f); rib.close(); c.drawPath(rib, p)
        }
        // signatures + date
        fun signature(cx: Float, sig: Bitmap?, name: String, title: String) {
            if (sig != null) {
                val sh = h * 0.075f; val sw = min(w * 0.20f, sh * sig.width / sig.height)
                c.drawBitmap(sig, null, RectF(cx - sw / 2, h * 0.762f, cx + sw / 2, h * 0.762f + sh), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            }
            p.color = t.text; p.style = Paint.Style.FILL; c.drawRect(cx - w * 0.085f, h * 0.845f, cx + w * 0.085f, h * 0.847f, p)
            text(name, cx, h * 0.875f, fit(name, w * 0.19f, h * 0.024f, sansB), t.text, sansB)
            text(title, cx, h * 0.902f, fit(title, w * 0.19f, h * 0.020f, sans), t.text, sans)
        }
        signature(w * 0.22f, sig1, d.sign1Name, d.sign1Title)
        if (d.sign2Name.isNotBlank() || sig2 != null) signature(w * 0.78f, sig2, d.sign2Name, d.sign2Title)
        else {
            text(d.date, w * 0.78f, h * 0.875f, h * 0.024f, t.text, sansB)
            text("Date of Issue", w * 0.78f, h * 0.902f, h * 0.020f, t.text, sans)
            p.color = t.text; c.drawRect(w * 0.695f, h * 0.845f, w * 0.865f, h * 0.847f, p)
        }
        if (d.sign2Name.isNotBlank()) text(d.date, w * 0.50f, h * 0.765f, h * 0.021f, t.text, sans)
        if (t.style == 3) text("Certificate ID: ${d.certId}", w * 0.925f, h * 0.135f, h * 0.017f, t.text, sans, Paint.Align.RIGHT) else text("Certificate ID: ${d.certId}", w * 0.075f, h * 0.135f, h * 0.017f, t.text, sans, Paint.Align.LEFT)
        return bmp
    }
}
