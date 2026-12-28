package com.example.deepfocus.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.deepfocus.ui.theme.VioletGlow

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Animated tick ring. 60 ticks, lit ticks show [progress] 0→1.
 * A soft violet glow pulses behind the ring while progress > 0.
 */
@Composable
fun FocusRing(progress: Float, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val on  = MaterialTheme.colorScheme.primary
    val off = MaterialTheme.colorScheme.surfaceContainerHighest
    val shown by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "ring",
    )
    // Pulse animation for the glow radius
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.85f,
        targetValue  = 1.15f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow",
    )

    Box(modifier.widthIn(max = 300.dp).fillMaxWidth().aspectRatio(1f), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            // Soft glow circle behind ticks
            if (shown > 0f) {
                drawCircle(
                    color = VioletGlow,
                    radius = (size.minDimension / 2f - 30.dp.toPx()) * pulse,
                )
            }
            repeat(60) { i ->
                rotate(i * 6f) {
                    val lit = i < shown * 60
                    drawLine(
                        color = if (lit) on else off,
                        start = Offset(center.x, if (lit) 2.dp.toPx() else 4.dp.toPx()),
                        end   = Offset(center.x, if (lit) 24.dp.toPx() else 20.dp.toPx()),
                        strokeWidth = if (lit) 4.dp.toPx() else 2.5f.dp.toPx(),
                        cap   = StrokeCap.Round,
                    )
                }
            }
        }
        content()
    }
}

/** Small badge used to show Pomodoro cycle count. */
@Composable
fun PomoBadge(cycle: Int, total: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { i ->
            Surface(
                shape = RoundedCornerShape(50),
                color = if (i < cycle) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.size(10.dp),
            ) {}
        }
    }
}
