package com.ouroboros.presentation.floating

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.view.WindowManager
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import com.ouroboros.core.util.ScreenCaptureManager
import com.ouroboros.data.ocr.MLKitAnalyzer
import com.ouroboros.data.repository.TranslationRepositoryImpl

class FloatingBubbleService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var screenCaptureManager: ScreenCaptureManager
    private lateinit var mlKitAnalyzer: MLKitAnalyzer
    private lateinit var translationRepository: TranslationRepositoryImpl
    private lateinit var overlayManager: OverlayViewManager
    
    private var mediaProjection: MediaProjection? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundService()

        screenCaptureManager = ScreenCaptureManager(this)
        mlKitAnalyzer = MLKitAnalyzer()
        translationRepository = TranslationRepositoryImpl()
        
        overlayManager = OverlayViewManager(this, getSystemService(WINDOW_SERVICE) as WindowManager)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val engineType = intent?.getStringExtra("ENGINE_TYPE") ?: "GOOGLE"
        translationRepository.setEngine(engineType)

        val projectionData = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra("PROJECTION_DATA", Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra("PROJECTION_DATA")
        }

        projectionData?.let { data ->
            val projectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            mediaProjection = projectionManager.getMediaProjection(android.app.Activity.RESULT_OK, data)
            
            // Kalıcı yakalama istasyonunu kur (Android 14 fix)
            mediaProjection?.let { 
                Log.d("DAO", "MediaProjection BAŞARIYLA ALINDI. Yakalama istasyonu kuruluyor...")
                screenCaptureManager.setupCapture(it) 
            } ?: Log.e("DAO", "HATA: MediaProjection nesnesi NULL döndü!")
            
            showBubble()
        }
        return START_NOT_STICKY
    }

    private fun showBubble() {
        overlayManager.showBubble(
            onTranslateClick = {
                Log.d("DAO", "Tam ekran çeviri butonu tıklandı.")
                processTranslation(null)
            },
            onAreaSelectClick = {
                Log.d("DAO", "Alan seçimi butonu tıklandı.")
                overlayManager.showSelectionOverlay { rect ->
                    // Status bar yüksekliğini al (Seçim kutusu status bar altında kaldığı için ofset eklemeliyiz)
                    val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
                    val statusBarHeight = if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 0
                    
                    // Compose'dan gelen koordinatlar zaten Piksel cinsinden (ancak pencereye göre).
                    // Ekranın en tepesine göre (Capture için) Y koordinatını kaydırıyoruz.
                    val androidRect = android.graphics.Rect(
                        rect.left.toInt(),
                        (rect.top.toInt() + statusBarHeight),
                        rect.right.toInt(),
                        (rect.bottom.toInt() + statusBarHeight)
                    )
                    
                    Log.d("DAO", "Alan seçimi tamamlandı (StatusBar Ofset: $statusBarHeight px): $androidRect")
                    serviceScope.launch {
                        delay(300)
                        processTranslation(androidRect)
                    }
                }
            },
            onCloseClick = {
                Log.d("DAO", "Kapatma tıklandı, sonuçlar temizleniyor.")
                overlayManager.clearResult()
            },
            onLongClick = {
                Log.d("DAO", "Baloncuğa basılı tutuldu, servis DURDURULUYOR.")
                stopSelf()
            }
        )
    }

    private fun processTranslation(cropRect: android.graphics.Rect?) {
        if (mediaProjection == null) {
            Log.e("DAO", "KRİTİK HATA: MediaProjection nesnesi NULL. Servis düzgün başlatılamamış olabilir.")
            return
        }

        Log.d("DAO", "Çeviri süreci başlatıldı. Tarama durumu aktif ediliyor.")
        overlayManager.setScanningState(true)

        serviceScope.launch {
            try {
                Log.d("DAO", "Ekran görüntüsü yakalama aşamasına geçiliyor...")
                val bitmap = screenCaptureManager.captureScreen(cropRect)
                
                if (bitmap != null) {
                    Log.d("DAO", "Görüntü başarıyla Bitmap'e dönüştürüldü. OCR (ML Kit) başlatılıyor...")
                    val blocks = mlKitAnalyzer.analyzeTextFromBitmap(bitmap)
                    
                    if (blocks.isNotEmpty()) {
                        Log.d("DAO", "OCR Başarılı: ${blocks.size} metin bloğu tespit edildi. Çeviri motoruna gönderiliyor...")
                        
                        val combinedText = blocks.joinToString("\n---\n") { it.text }
                        val translatedCombined = translationRepository.translateText(combinedText, "en", "tr")
                        
                        val translatedLines = translatedCombined.split(Regex("\\s*---\\s*"))
                        Log.d("DAO", "Çeviri motoru yanıt verdi. Satır bazlı eşleştirme yapılıyor.")

                        val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
                        val statusBarHeightPx = if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 0

                        val translatedBlocks = blocks.mapIndexed { index, block ->
                            val translatedText = translatedLines.getOrNull(index) ?: block.text
                            
                            val finalRect = if (cropRect != null) {
                                android.graphics.Rect(
                                    block.boundingBox.left + (cropRect.left),
                                    block.boundingBox.top + (cropRect.top - statusBarHeightPx),
                                    block.boundingBox.right + (cropRect.left),
                                    block.boundingBox.bottom + (cropRect.top - statusBarHeightPx)
                                )
                            } else {
                                android.graphics.Rect(
                                    block.boundingBox.left,
                                    block.boundingBox.top - statusBarHeightPx,
                                    block.boundingBox.right,
                                    block.boundingBox.bottom - statusBarHeightPx
                                )
                            }
                            
                            TranslatedBlock(translatedText, finalRect)
                        }

                        withContext(Dispatchers.Main) {
                            Log.d("DAO", "Yerinde çeviri (Overlay) ekrana basılıyor. İşlem TAMAMLANDI.")
                            overlayManager.showInPlaceTranslation(translatedBlocks)
                        }
                    } else {
                        Log.w("DAO", "OCR UYARISI: Resim üzerinde okunabilir metin bulunamadı.")
                        withContext(Dispatchers.Main) {
                            overlayManager.setScanningState(false)
                        }
                    }
                } else {
                    Log.e("DAO", "YAKALAMA HATASI: Bitmap oluşturulamadı. (Boş veya yetki sorunu)")
                    withContext(Dispatchers.Main) {
                        overlayManager.setScanningState(false)
                    }
                }
            } catch (e: Exception) {
                Log.e("DAO", "BEKLENMEDİK HATA: ${e.message}")
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    overlayManager.setScanningState(false)
                }
            }
        }
    }

    private fun startForegroundService() {
        val channelId = "manga_translator_service"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Manga Translator Service", NotificationManager.IMPORTANCE_LOW)
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Manga Translator")
            .setContentText("Servis Çalışıyor...")
            .setSmallIcon(android.R.drawable.ic_menu_help)
            .build()

        startForeground(1, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d("DAO", "Servis durduruluyor, tüm kaynaklar (MediaProjection & HUD) temizleniyor.")
        overlayManager.hideOverlay()
        screenCaptureManager.stopCapture()
        mediaProjection?.stop()
        mediaProjection = null
        serviceScope.cancel()
    }
}