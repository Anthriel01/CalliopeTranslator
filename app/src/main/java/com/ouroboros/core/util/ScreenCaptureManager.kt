package com.ouroboros.core.util

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.util.DisplayMetrics
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Ekranı yakalayan ve istenirse sadece belirli bir bölgeyi kırpan sınıf.
 * Android 14 uyumluluğu için "Kalıcı Yakalama" (Persistent) mimarisi kullanır.
 */
class ScreenCaptureManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    
    private var screenWidth = 0
    private var screenHeight = 0

    /**
     * Yakalama istasyonunu kurar. Bu sadece servis başladığında 1 kez çağrılmalıdır.
     */
    @SuppressLint("WrongConstant")
    fun setupCapture(mediaProjection: MediaProjection) {
        if (virtualDisplay != null) return // Zaten kurulu

        val metrics = DisplayMetrics()
        windowManager.defaultDisplay.getRealMetrics(metrics)
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels
        val density = metrics.densityDpi

        Log.d("DAO", "Yakalama istasyonu kuruluyor... (${screenWidth}x${screenHeight})")

        // ImageReader oluştur (RGBA_8888 hızı artırır)
        imageReader = ImageReader.newInstance(screenWidth, screenHeight, PixelFormat.RGBA_8888, 2)

        // ANDROID 14 FIX: Register a callback before createVirtualDisplay
        mediaProjection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                Log.d("DAO", "MediaProjection durduruldu, kaynaklar temizleniyor.")
                stopCapture()
            }
        }, Handler(Looper.getMainLooper()))

        virtualDisplay = mediaProjection.createVirtualDisplay(
            "MangaScreenCapture",
            screenWidth, screenHeight, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface, null, null
        )
        
        Log.d("DAO", "VirtualDisplay kuruldu ve yakalamaya hazır.")
    }

    /**
     * O anki ekran görüntüsünü (frame) yakalar.
     */
    suspend fun captureScreen(cropRect: Rect? = null): Bitmap? = withContext(Dispatchers.IO) {
        if (imageReader == null) {
            Log.e("DAO", "HATA: setupCapture çağrılmamış!")
            return@withContext null
        }

        // ImageReader'dan en güncel görüntüyü çekmeye çalış
        var image: Image? = null
        for (i in 0..10) { 
            image = imageReader?.acquireLatestImage()
            if (image != null) break
            delay(10) // 10ms bekle ve tekrar dene
        }

        if (image == null) {
            Log.e("DAO", "HATA: ImageReader'dan görüntü gelmedi (Frame Boş)")
            return@withContext null
        }

        var finalBitmap: Bitmap? = null

        image.use { img ->
            try {
                val planes = img.planes
                val buffer = planes[0].buffer
                val pixelStride = planes[0].pixelStride
                val rowStride = planes[0].rowStride
                val rowPadding = rowStride - pixelStride * screenWidth

                // Bitmap oluştur
                var bitmap = Bitmap.createBitmap(screenWidth + rowPadding / pixelStride, screenHeight, Bitmap.Config.ARGB_8888)
                bitmap.copyPixelsFromBuffer(buffer)
                
                // Kenar boşluklarından kurtul
                bitmap = Bitmap.createBitmap(bitmap, 0, 0, screenWidth, screenHeight)

                if (cropRect != null) {
                    val safeLeft = cropRect.left.coerceIn(0, screenWidth - 1)
                    val safeTop = cropRect.top.coerceIn(0, screenHeight - 1)
                    val safeRight = cropRect.right.coerceIn(safeLeft + 1, screenWidth)
                    val safeBottom = cropRect.bottom.coerceIn(safeTop + 1, screenHeight)
                    
                    finalBitmap = Bitmap.createBitmap(bitmap, safeLeft, safeTop, safeRight - safeLeft, safeBottom - safeTop)
                } else {
                    finalBitmap = bitmap
                }
            } catch (e: Exception) {
                Log.e("DAO", "Bitmap dönüştürme hatası: ${e.message}")
            }
        }

        return@withContext finalBitmap
    }

    /**
     * Kaynakları serbest bırakır.
     */
    fun stopCapture() {
        Log.d("DAO", "Yakalama istasyonu kapatılıyor.")
        virtualDisplay?.release()
        imageReader?.close()
        virtualDisplay = null
        imageReader = null
    }
}