package com.ouroboros.presentation.floating

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ouroboros.presentation.theme.Primary

@Composable
fun SelectionBoxUI(
    onSelectionComplete: (Rect) -> Unit
) {
    var startPoint by remember { mutableStateOf<Offset?>(null) }
    var endPoint by remember { mutableStateOf<Offset?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            startPoint = offset
                            endPoint = offset
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            endPoint = endPoint?.plus(dragAmount)
                        },
                        onDragEnd = {
                            if (startPoint != null && endPoint != null) {
                                val left = minOf(startPoint!!.x, endPoint!!.x)
                                val top = minOf(startPoint!!.y, endPoint!!.y)
                                val right = maxOf(startPoint!!.x, endPoint!!.x)
                                val bottom = maxOf(startPoint!!.y, endPoint!!.y)
                                
                                val rect = Rect(left, top, right, bottom)
                                if (rect.width > 10 && rect.height > 10) {
                                    onSelectionComplete(rect)
                                } else {
                                    startPoint = null
                                    endPoint = null
                                }
                            }
                        }
                    )
                }
        ) {
            if (startPoint != null && endPoint != null) {
                val left = minOf(startPoint!!.x, endPoint!!.x)
                val top = minOf(startPoint!!.y, endPoint!!.y)
                val right = maxOf(startPoint!!.x, endPoint!!.x)
                val bottom = maxOf(startPoint!!.y, endPoint!!.y)
                val rect = Rect(left, top, right, bottom)

                // Background dimming with hole
                val path = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRect(Rect(0f, 0f, size.width, size.height))
                    addRect(rect)
                }
                
                drawPath(
                    path = path,
                    color = Color.Black.copy(alpha = 0.6f)
                )

                // Selection Border
                drawRect(
                    color = Primary,
                    topLeft = Offset(rect.left, rect.top),
                    size = rect.size,
                    style = Stroke(width = 4f)
                )
                
                // Corner Indicators (Modern look)
                val cornerLen = 20.dp.toPx()
                // Top Left
                drawLine(Primary, Offset(rect.left, rect.top), Offset(rect.left + cornerLen, rect.top), 10f)
                drawLine(Primary, Offset(rect.left, rect.top), Offset(rect.left, rect.top + cornerLen), 10f)
                // Top Right
                drawLine(Primary, Offset(rect.right, rect.top), Offset(rect.right - cornerLen, rect.top), 10f)
                drawLine(Primary, Offset(rect.right, rect.top), Offset(rect.right, rect.top + cornerLen), 10f)
                // Bottom Left
                drawLine(Primary, Offset(rect.left, rect.bottom), Offset(rect.left + cornerLen, rect.bottom), 10f)
                drawLine(Primary, Offset(rect.left, rect.bottom), Offset(rect.left, rect.bottom - cornerLen), 10f)
                // Bottom Right
                drawLine(Primary, Offset(rect.right, rect.bottom), Offset(rect.right - cornerLen, rect.bottom), 10f)
                drawLine(Primary, Offset(rect.right, rect.bottom), Offset(rect.right, rect.bottom - cornerLen), 10f)
            }
        }

        // Instruction Text
        if (startPoint == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Çevrilecek alanı seçmek için ekrana dokunup sürükleyin",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}