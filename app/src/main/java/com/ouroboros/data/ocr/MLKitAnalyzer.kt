package com.ouroboros.data.ocr

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

/**
 * Ekrandaki resmi okuyup metne çeviren sınıf.
 * Manga baloncuklarını akıllıca birleştiren "Smart Merging" algoritması içerir.
 */
data class TextBlockResult(
    val text: String,
    val boundingBox: Rect
)

class MLKitAnalyzer {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    
    // Blok birleştirme hassasiyeti (Piksel cinsinden dikey/yatay mesafe)
    private val MERGE_THRESHOLD_PX = 50 

    suspend fun analyzeTextFromBitmap(bitmap: Bitmap): List<TextBlockResult> {
        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = recognizer.process(image).await()
            
            val rawBlocks = result.textBlocks.map { block ->
                TextBlockResult(
                    text = block.text.replace("\n", " "), // Satır sonlarını boşluk yap
                    boundingBox = block.boundingBox ?: Rect(0, 0, 0, 0)
                )
            }
            
            // Akıllı birleştirme algoritmasını çalıştır
            mergeNearbyBlocks(rawBlocks)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    /**
     * Birbirine çok yakın olan metin bloklarını (konuşma balonlarını) birleştirir.
     */
    private fun mergeNearbyBlocks(blocks: List<TextBlockResult>): List<TextBlockResult> {
        if (blocks.isEmpty()) return emptyList()

        val mergedBlocks = mutableListOf<MutableList<TextBlockResult>>()

        for (block in blocks) {
            var addedToGroup = false
            for (group in mergedBlocks) {
                if (shouldMerge(block, group)) {
                    group.add(block)
                    addedToGroup = true
                    break
                }
            }
            if (!addedToGroup) {
                mergedBlocks.add(mutableListOf(block))
            }
        }

        // Grupları tek bir bloğa dönüştür
        return mergedBlocks.map { group ->
            val combinedText = group.joinToString(" ") { it.text }
            
            var minLeft = Int.MAX_VALUE
            var minTop = Int.MAX_VALUE
            var maxRight = Int.MIN_VALUE
            var maxBottom = Int.MIN_VALUE

            for (b in group) {
                minLeft = minOf(minLeft, b.boundingBox.left)
                minTop = minOf(minTop, b.boundingBox.top)
                maxRight = maxOf(maxRight, b.boundingBox.right)
                maxBottom = maxOf(maxBottom, b.boundingBox.bottom)
            }

            TextBlockResult(
                text = combinedText,
                boundingBox = Rect(minLeft, minTop, maxRight, maxBottom)
            )
        }
    }

    /**
     * Bir bloğun mevcut bir gruptaki herhangi bir blokla "birleşmeye uygun" olup olmadığını kontrol eder.
     */
    private fun shouldMerge(block: TextBlockResult, group: List<TextBlockResult>): Boolean {
        return group.any { other ->
            // Dikdörtgenler arasındaki mesafeyi kontrol et
            val horizontalGap = maxOf(0, maxOf(block.boundingBox.left - other.boundingBox.right, other.boundingBox.left - block.boundingBox.right))
            val verticalGap = maxOf(0, maxOf(block.boundingBox.top - other.boundingBox.bottom, other.boundingBox.top - block.boundingBox.bottom))
            
            // Eğer hem yatayda hem dikeyde mesafe eşik değerinin altındaysa birleştir
            horizontalGap < MERGE_THRESHOLD_PX && verticalGap < MERGE_THRESHOLD_PX
        }
    }
}