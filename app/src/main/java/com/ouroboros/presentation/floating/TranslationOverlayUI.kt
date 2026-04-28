package com.ouroboros.presentation.floating

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ouroboros.presentation.theme.Primary

data class TranslatedBlock(
    val text: String,
    val rect: android.graphics.Rect
)

@Composable
fun TranslationOverlayUI(
    blocks: List<TranslatedBlock>,
    onClose: () -> Unit
) {
    val density = LocalDensity.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f)) // Ekranı hafif karart
    ) {
        // Her bir çeviri bloğunu koordinatlarına göre çiz
        blocks.forEach { block ->
            val left = with(density) { block.rect.left.toDp() }
            val top = with(density) { block.rect.top.toDp() }
            val width = with(density) { (block.rect.right - block.rect.left).toDp() }
            val height = with(density) { (block.rect.bottom - block.rect.top).toDp() }

            Box(
                modifier = Modifier
                    .offset(x = left, y = top)
                    .size(width = width, height = height)
                    .background(
                        color = Color.Black.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(4.dp)
                    )
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                // Her blok için kendi scroll state'ini oluştur
                val scrollState = rememberScrollState()
                
                // Akıllı Font Ölçeklendirme: Kutunun yüksekliğine göre font ayarla (Minimum 10sp)
                val fontSizeValue = (height.value * 0.65f).coerceIn(10f, 24f)
                val finalFontSize = fontSizeValue.sp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 2.dp)
                        .verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = block.text,
                        color = Color.White,
                        fontSize = finalFontSize,
                        lineHeight = finalFontSize * 1.25f,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        softWrap = true
                    )
                }
            }
        }

        // Kapatma Butonu (Sağ Üst)
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(24.dp)
                .background(Primary, RoundedCornerShape(12.dp))
        ) {
            Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.Black)
        }
    }
}
