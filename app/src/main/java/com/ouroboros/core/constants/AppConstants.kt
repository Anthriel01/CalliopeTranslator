package com.ouroboros.core.constants

/**
 * Uygulama genelinde kullanılacak sabit değerleri tutar.
 * Magic number (ne olduğu belirsiz sayılar) veya hardcoded string kullanımını engeller.
 */
object AppConstants {
    // Çeviri balonu için bildirim kanalı ID'si (Android 8.0+ için zorunlu)
    const val NOTIFICATION_CHANNEL_ID = "manga_translator_channel"
    const val NOTIFICATION_CHANNEL_NAME = "Manga Translator Service"
    
    // Foreground Service (Arka Plan Servisi) ID'si
    const val FOREGROUND_SERVICE_ID = 101

    // Ekran yakalama (MediaProjection) için kullanılacak intent kodu
    const val SCREEN_CAPTURE_REQUEST_CODE = 1001

    // Çeviri Motoru Seçenekleri (Şu an için en optimize olan Google)
    const val ENGINE_GOOGLE = "GOOGLE_ML_KIT"
}