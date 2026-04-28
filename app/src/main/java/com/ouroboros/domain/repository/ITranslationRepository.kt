package com.ouroboros.domain.repository

/**
 * SOLID - I: Interface Segregation. 
 * Çeviri motoru değişse bile (Google'dan DeepL'e geçsek bile) uygulama etkilenmez.
 */
interface ITranslationRepository {
    suspend fun translateText(text: String, sourceLang: String = "en", targetLang: String = "tr"): String
}