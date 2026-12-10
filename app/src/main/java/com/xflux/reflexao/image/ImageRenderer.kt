package com.xflux.reflexao.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.xflux.reflexao.data.PostContent
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import kotlin.random.Random

/** Desenha a imagem do dia (1080x1920, formato de status) com o versículo escrito. */
object ImageRenderer {
    const val WIDTH = 1080
    const val HEIGHT = 1920

    private class Palette(val top: Int, val bottom: Int, val glow: Int)

    private val palettes: List<Palette> = listOf(
        Palette(0xFF0F2027.toInt(), 0xFF2C5364.toInt(), 0xFF7FD1E8.toInt()),
        Palette(0xFF2B1055.toInt(), 0xFF7597DE.toInt(), 0xFFB9C6FF.toInt()),
        Palette(0xFF3A1C71.toInt(), 0xFFD76D77.toInt(), 0xFFFFAF7B.toInt()),
        Palette(0xFF134E5E.toInt(), 0xFF71B280.toInt(), 0xFFC6F7D0.toInt()),
        Palette(0xFF141E30.toInt(), 0xFF243B55.toInt(), 0xFF8FB8ED.toInt()),
        Palette(0xFF4B134F.toInt(), 0xFFC94B4B.toInt(), 0xFFFFB4A2.toInt()),
        Palette(0xFF1D2B64.toInt(), 0xFFF8CDDA.toInt(), 0xFFFFE9B0.toInt())
    )

    fun render(content: PostContent, date: LocalDate): Bitmap {
        val w = WIDTH.toFloat()
        val h = HEIGHT.toFloat()
        val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        // A arte acompanha o conteúdo: mensagens diferentes podem receber fundos diferentes,
        // mesmo quando são geradas no mesmo dia.
        val contentSeed = (content.theme + "|" + content.text + "|" + content.reference)
            .hashCode().toLong() and 0x7FFFFFFF
        val rnd = Random(contentSeed)
        val themeKey = content.theme.lowercase()
        val paletteIndex = when {
            themeKey.contains("amor") || themeKey.contains("casamento") || themeKey.contains("relacion") -> 2
            themeKey.contains("alegria") || themeKey.contains("conquista") || themeKey.contains("prosper") -> 5
            themeKey.contains("paz") || themeKey.contains("saúde") || themeKey.contains("saude") -> 3
            themeKey.contains("esperança") || themeKey.contains("esperanca") || themeKey.contains("recome") -> 1
            themeKey.contains("trabalho") || themeKey.contains("sabedoria") || themeKey.contains("propósito") -> 4
            themeKey.contains("saudade") || themeKey.contains("solidão") || themeKey.contains("solidao") -> 6
            else -> (contentSeed % palettes.size).toInt()
        }
        val pal = palettes[paletteIndex]

        // Fundo em degradê
        val bg = Paint(Paint.ANTI_ALIAS_FLAG)
        bg.shader = LinearGradient(0f, 0f, w * 0.4f, h, pal.top, pal.bottom, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, bg)

        // Brilhos suaves
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rgb = pal.glow and 0x00FFFFFF
        repeat(5) {
            val cx = rnd.nextFloat() * w
            val cy = rnd.nextFloat() * h
            val r = 180f + rnd.nextFloat() * 340f
            glowPaint.shader = RadialGradient(cx, cy, r, rgb or 0x55000000, rgb, Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy, r, glowPaint)
        }

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        linePaint.color = 0x99FFFFFF.toInt()

        // Tema do dia (rótulo pequeno no topo)
        if (content.theme.isNotBlank()) {
            val lp = TextPaint(Paint.ANTI_ALIAS_FLAG)
            lp.color = 0xCCFFFFFF.toInt()
            lp.textSize = 44f
            lp.letterSpacing = 0.25f
            lp.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            lp.textAlign = Paint.Align.CENTER
            canvas.drawText(content.theme.take(40).uppercase(), w / 2f, 230f, lp)
        }
        canvas.drawRect(w / 2f - 60f, 290f, w / 2f + 60f, 294f, linePaint)

        // Texto principal, reduzindo a fonte até caber
        val textWidth = 900
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)
        tp.color = 0xFFFFFFFF.toInt()
        tp.typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        tp.setShadowLayer(8f, 0f, 3f, 0x66000000)
        val display = content.displayText()
        var size = 84f
        var layout = layoutFor(display, tp, size, textWidth)
        while (layout.height > 960 && size > 28f) {
            size -= 4f
            layout = layoutFor(display, tp, size, textWidth)
        }

        val areaTop = 340f
        val areaHeight = 1220f
        val block = layout.height + 110f
        val top = areaTop + maxOf(0f, (areaHeight - block) / 2f)

        canvas.save()
        canvas.translate((w - textWidth) / 2f, top)
        layout.draw(canvas)
        canvas.restore()

        // Referência
        if (content.reference.isNotBlank()) {
            val rp = TextPaint(Paint.ANTI_ALIAS_FLAG)
            rp.color = 0xFFFFD98A.toInt()
            rp.textSize = 52f
            rp.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            rp.textAlign = Paint.Align.CENTER
            canvas.drawText(content.reference, w / 2f, top + layout.height + 100f, rp)
        }

        // Marca discreta
        val bp = TextPaint(Paint.ANTI_ALIAS_FLAG)
        bp.color = 0x88FFFFFF.toInt()
        bp.textSize = 40f
        bp.letterSpacing = 0.3f
        bp.textAlign = Paint.Align.CENTER
        canvas.drawRect(w / 2f - 60f, h - 200f, w / 2f + 60f, h - 196f, linePaint)
        canvas.drawText("REFLEXÃO", w / 2f, h - 130f, bp)

        return bmp
    }

    private fun layoutFor(text: String, paint: TextPaint, size: Float, width: Int): StaticLayout {
        paint.textSize = size
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.18f)
            .setIncludePad(false)
            .build()
    }

    /** Gera a imagem e salva na pasta de cache compartilhável (FileProvider). */
    fun renderToFile(context: Context, content: PostContent, date: LocalDate): File {
        val bmp = render(content, date)
        val dir = File(context.cacheDir, "shared")
        dir.mkdirs()
        val file = File(dir, "reflexao-" + date.toString() + ".png")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
        return file
    }
}