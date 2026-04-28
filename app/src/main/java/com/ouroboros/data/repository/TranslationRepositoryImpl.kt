package com.ouroboros.data.repository

import android.util.Log
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.ouroboros.data.remote.DeepLApiService
import com.ouroboros.data.remote.DeepLRequest
import com.ouroboros.data.remote.TranslationApiService
import com.ouroboros.domain.repository.ITranslationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Kontrollü Çeviri Motoru: Kullanıcının seçtiği motora (Google veya DeepL) 
 * sadık kalır, otomatik geçiş yapmaz.
 */
class TranslationRepositoryImpl : ITranslationRepository {

    private val deepLService = DeepLApiService.create()
    private val googleService = TranslationApiService.create()

    private var selectedEngine = "GOOGLE"

    // Offline (Fallback - Sadece internet tamamen yoksa manuel tetiklenebilir)
    private val options = TranslatorOptions.Builder()
        .setSourceLanguage(TranslateLanguage.ENGLISH)
        .setTargetLanguage(TranslateLanguage.TURKISH)
        .build()

    private val offlineTranslator = Translation.getClient(options)
    private var isOfflineModelDownloaded = false

    fun setEngine(engine: String) {
        selectedEngine = engine
        Log.d("DAO", "Çeviri motoru kilitlendi: $selectedEngine")
    }

    override suspend fun translateText(text: String, sourceLang: String, targetLang: String): String = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext ""

        if (selectedEngine == "DEEPL") {
            try {
                Log.d("DAO", "Sadece DeepL kullanılıyor...")
                val response = deepLService.translate(DeepLRequest(text = listOf(text), target_lang = "TR"))
                return@withContext response.translations.firstOrNull()?.text ?: "DeepL Yanıt Vermedi"
            } catch (e: Exception) {
                Log.e("DAO", "DeepL HATASI: ${e.message}")
                return@withContext "DeepL Hatası: ${e.message}"
            }
        } else {
            try {
                Log.d("DAO", "Sadece Google Online kullanılıyor...")
                val response = googleService.translate(text, sourceLang, targetLang)
                return@withContext parseGoogleResponse(response)
            } catch (e: Exception) {
                Log.e("DAO", "Google HATASI: ${e.message}")
                return@withContext "Google Hatası: ${e.message}"
            }
        }
    }

    private fun parseGoogleResponse(response: List<Any>): String {
        return try {
            val sections = response.firstOrNull() as? List<*> ?: return ""
            val result = StringBuilder()
            for (section in sections) {
                val contents = section as? List<*> ?: continue
                val text = contents.firstOrNull() as? String ?: continue
                result.append(text)
            }
            result.toString()
        } catch (e: Exception) { "" }
    }

    fun close() {
        offlineTranslator.close()
    }
}