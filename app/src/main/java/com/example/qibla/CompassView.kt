package com.example.qibla

import android.content.Context
import android.graphics.*
import android.view.View

class CompassView(c: Context) : View(c) {
    var heading = 0f
    var bearing: Float? = null
    var aligned = false
    var title = "Finding your location…"
    var hint = ""
    var info = ""
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

    private fun text(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int) {
        p.style = Paint.Style.FILL; p.color = color; p.textSize = size
        val w = p.measureText(s)
        if (w > width * .92f) p.textSize = size * width * .92f / w
        c.drawText(s, x, y, p)
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val cx = w / 2; val cy = h * .50f; val r = minOf(w * .41f, h * .26f)
        val gold = Color.rgb(232, 193, 90)
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, 0f, 0f, h,
            if (aligned) Color.rgb(24, 140, 88) else Color.rgb(16, 72, 66), Color.rgb(4, 22, 24), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, p)
        p.shader = null
        text(c, title, cx, h * .11f, w * .072f, Color.WHITE)
        text(c, hint, cx, h * .16f, w * .04f, gold)

        // dial face with a gold rim
        p.style = Paint.Style.FILL; p.color = Color.argb(150, 0, 0, 0); c.drawCircle(cx, cy, r, p)
        p.style = Paint.Style.STROKE; p.color = gold; p.strokeWidth = r * .05f; c.drawCircle(cx, cy, r, p)
        p.strokeWidth = r * .008f; c.drawCircle(cx, cy, r * 1.07f, p)

        // fixed pointer at the top of the phone
        p.style = Paint.Style.FILL; p.color = Color.WHITE
        c.drawPath(Path().apply {
            moveTo(cx, cy - r * 1.07f); lineTo(cx - r * .08f, cy - r * 1.24f); lineTo(cx + r * .08f, cy - r * 1.24f); close()
        }, p)

        c.save(); c.rotate(-heading, cx, cy)
        for (d in 0 until 360 step 5) {
            val major = d % 30 == 0
            p.style = Paint.Style.STROKE; p.color = if (major) gold else Color.GRAY
            p.strokeWidth = r * if (major) .016f else .006f
            c.save(); c.rotate(d.toFloat(), cx, cy)
            c.drawLine(cx, cy - r * .94f, cx, cy - r * if (major) .84f else .89f, p); c.restore()
        }
        listOf("N", "E", "S", "W").forEachIndexed { i, s ->
            c.save(); c.rotate(i * 90f, cx, cy)
            text(c, s, cx, cy - r * .67f, r * .15f, if (i == 0) Color.rgb(255, 110, 90) else Color.WHITE); c.restore()
        }
        bearing?.let {
            c.rotate(it, cx, cy)
            p.style = Paint.Style.FILL; p.color = gold
            c.drawPath(Path().apply {
                moveTo(cx, cy - r * .58f); lineTo(cx + r * .09f, cy); lineTo(cx, cy + r * .2f); lineTo(cx - r * .09f, cy); close()
            }, p)
            // Kaaba marker on the rim
            val k = r * .13f; val y = cy - r
            p.color = Color.BLACK; c.drawRect(cx - k, y - k, cx + k, y + k, p)
            p.color = gold; c.drawRect(cx - k, y - k * .5f, cx + k, y - k * .2f, p)
            c.drawRect(cx + k * .2f, y + k * .2f, cx + k * .6f, y + k, p)
        }
        c.restore()
        p.style = Paint.Style.FILL; p.color = Color.WHITE; c.drawCircle(cx, cy, r * .05f, p)
        text(c, info, cx, h * .82f, w * .04f, Color.WHITE)
    }
}
