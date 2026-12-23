package com.fundovivo.app

import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder

class LiveWallpaper : WallpaperService() {
    override fun onCreateEngine(): Engine = FundoEngine()

    inner class FundoEngine : Engine() {
        private val prefs = Prefs(this@LiveWallpaper)
        private val loop = GlLoop(this@LiveWallpaper) { prefs.current }.apply { start() }

        override fun onCreate(holder: SurfaceHolder) { super.onCreate(holder); setOffsetNotificationsEnabled(true) }
        override fun onSurfaceChanged(h: SurfaceHolder, f: Int, w: Int, he: Int) { super.onSurfaceChanged(h, f, w, he); loop.setSurface(h.surface, w, he) }
        override fun onSurfaceDestroyed(h: SurfaceHolder) { loop.clearSurface(); super.onSurfaceDestroyed(h) }
        override fun onOffsetsChanged(x: Float, y: Float, sx: Float, sy: Float, px: Int, py: Int) {
            loop.page = if (sx > 0f && sx < 1f) (x - .5f) * .9f else 0f
        }

        override fun onVisibilityChanged(v: Boolean) {
            if (v) {
                val now = System.currentTimeMillis()
                if (!isPreview && Prefs.shuffleDue(prefs.shuffle, prefs.lastShuffle, now)) {
                    prefs.lastShuffle = now
                    prefs.current = Catalog.next(Catalog.load(this@LiveWallpaper), prefs.current, prefs.favs).id
                }
                loop.refresh()
            }
            loop.setVisible(v)
        }

        override fun onDestroy() { loop.finish(); super.onDestroy() }
    }
}
