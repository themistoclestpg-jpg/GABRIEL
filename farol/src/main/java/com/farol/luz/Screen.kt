package com.farol.luz

import android.content.Context
import android.graphics.RectF
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display

/** Furo da câmera informado pelo aparelho (Android 10+), na orientação atual. */
fun screenHole(ctx: Context): Hole? {
    if (Build.VERSION.SDK_INT < 29) return null
    val cut = ctx.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)?.cutout ?: return null
    val box = RectF(cut.boundingRectTop)
    if (box.isEmpty) return null
    if (Build.VERSION.SDK_INT >= 31) cut.cutoutPath?.let { p ->
        // O contorno exato, quando existe, é mais fiel que o retângulo.
        val exact = RectF().also { p.computeBounds(it, true) }
        if (!exact.isEmpty && RectF.intersects(exact, box)) return holeFrom(exact.left, exact.top, exact.right, exact.bottom)
    }
    return holeFrom(box.left, box.top, box.right, box.bottom)
}
