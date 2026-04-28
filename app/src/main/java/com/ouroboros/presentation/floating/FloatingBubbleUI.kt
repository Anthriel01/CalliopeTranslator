package com.ouroboros.presentation.floating

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ouroboros.presentation.theme.*

@Composable
fun FloatingBubbleUI(
    isScanning: Boolean,
    translationResult: String?,
    onTranslateClick: () -> Unit,
    onAreaSelectClick: () -> Unit,
    onCloseClick: () -> Unit,
    onLongClick: () -> Unit,
    onDrag: (Float, Float) -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(targetValue = if (isExpanded) 45f else 0f)

    // Lag Optimizasyonu: Sabit bir kutu içerisinde konumlandırma.
    // Bu Box tüm Overlay penceresini temsil eder (350dp x 400dp)
    Box(
        modifier = Modifier
            .wrapContentSize()
            .padding(4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start
        ) {
            // Çeviri Sonuç Kartı
            AnimatedVisibility(
                visible = translationResult != null,
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut()
            ) {
                ResultCard(text = translationResult ?: "", onClose = onCloseClick)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Kontrol Paneli (Sabit genişlikli bir Row yan yana açılmayı kolaylaştırır)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.x, dragAmount.y)
                        }
                    }
            ) {
                // Ana Baloncuk
                MainBubble(
                    isScanning = isScanning,
                    rotation = rotation,
                    onClick = { isExpanded = !isExpanded },
                    onLongClick = onLongClick
                )

                // Menü Butonları
                AnimatedVisibility(
                    visible = isExpanded && !isScanning,
                    enter = expandHorizontally() + fadeIn(),
                    exit = shrinkHorizontally() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ActionButton(
                            icon = Icons.Rounded.CropSquare,
                            onClick = { 
                                onTranslateClick()
                                isExpanded = false 
                            }
                        )
                        ActionButton(
                            icon = Icons.Rounded.TouchApp,
                            onClick = { 
                                onAreaSelectClick()
                                isExpanded = false 
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MainBubble(isScanning: Boolean, rotation: Float, onClick: () -> Unit, onLongClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(60.dp)
            .shadow(12.dp, CircleShape, spotColor = Primary)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(SurfaceContainerHigh, SurfaceContainerLow)
                )
            )
            .border(1.dp, Primary.copy(alpha = 0.3f), CircleShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isScanning) {
            CircularProgressIndicator(
                color = Primary,
                modifier = Modifier.size(28.dp),
                strokeWidth = 3.dp
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(32.dp).rotate(rotation)
            )
        }
    }
}

@Composable
fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(SurfaceContainerHighest.copy(alpha = 0.9f))
            .border(1.dp, Primary.copy(alpha = 0.2f), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = OnSurface, modifier = Modifier.size(24.dp))
    }
}

@Composable
fun ResultCard(text: String, onClose: () -> Unit) {
    Box(
        modifier = Modifier
            .widthIn(max = 280.dp)
            .shadow(24.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(SurfaceContainerHigh.copy(alpha = 0.98f))
            .border(1.dp, Primary.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TRANSLATION",
                    color = Primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = OnSurfaceVariant,
                    modifier = Modifier.size(18.dp).clickable { onClose() }
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = text,
                color = OnSurface,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}