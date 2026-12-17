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
        val cx = w / 2; val cy = h * .52f; val r = minOf(w * .40f, h * .26f)
        val gold = Color.rgb(232, 193, 90)
        c.drawColor(if (aligned) Color.rgb(20, 110, 70) else Color.rgb(14, 59, 54))
        text(c, title, cx, h * .12f, w * .075f, Color.WHITE)
        text(c, hint, cx, h * .17f, w * .042f, gold)

        // fixed marker: the top of the phone
        p.style = Paint.Style.FILL; p.color = Color.WHITE
        c.drawRect(cx - w * .008f, cy - r * 1.3f, cx + w * .008f, cy - r * 1.08f, p)

        c.save(); c.rotate(-heading, cx, cy)
        p.style = Paint.Style.STROKE; p.strokeWidth = w * .008f; p.color = Color.WHITE
        c.drawCircle(cx, cy, r, p)
        for (d in 0 until 360 step 15) {
            c.save(); c.rotate(d.toFloat(), cx, cy)
            c.drawLine(cx, cy - r, cx, cy - r * .93f, p); c.restore()
        }
        listOf("N", "E", "S", "W").forEachIndexed { i, s ->
            c.save(); c.rotate(i * 90f, cx, cy)
            text(c, s, cx, cy - r * .77f, w * .055f, Color.WHITE); c.restore()
        }
        bearing?.let {
            c.rotate(it, cx, cy)
            p.style = Paint.Style.STROKE; p.strokeWidth = w * .025f; p.color = gold
            c.drawLine(cx, cy, cx, cy - r * .62f, p)
            p.style = Paint.Style.FILL; p.color = Color.BLACK
            val k = r * .14f
            c.drawRect(cx - k, cy - r - k, cx + k, cy - r + k, p)
            p.color = gold
            c.drawRect(cx - k, cy - r - k * .45f, cx + k, cy - r - k * .1f, p)
        }
        c.restore()
        text(c, info, cx, h * .90f, w * .042f, Color.WHITE)
    }
}
