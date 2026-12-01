package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NovaBackground
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaBorderSubtle
import com.example.ui.theme.NovaPrimary
import com.example.ui.theme.NovaPrimaryContainer
import com.example.ui.theme.NovaSecondary
import com.example.ui.theme.NovaSurface
import com.example.ui.theme.NovaSurfaceElevated
import com.example.ui.theme.NovaSurfaceVariant
import com.example.ui.theme.NovaTertiary
import com.example.ui.theme.NovaTextMuted
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary

@Composable
fun ZeXaNWaveBackground(
    modifier: Modifier = Modifier,
    glowColor: Color = NovaPrimary,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF09132E), NovaBackground, Color(0xFF060C1D))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle radial top & bottom atmospheric glows
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.14f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.5f, h * 0.14f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NovaTertiary.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.2f, h * 0.85f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.2f, h * 0.85f)
            )

            // Upper sweeping wave lines (ZeXaN style)
            val upperWave1 = Path().apply {
                moveTo(0f, h * 0.10f)
                cubicTo(w * 0.30f, h * 0.18f, w * 0.68f, h * 0.26f, w, h * 0.20f)
            }
            drawPath(
                path = upperWave1,
                brush = Brush.horizontalGradient(
                    listOf(glowColor.copy(alpha = 0.35f), NovaSecondary.copy(alpha = 0.22f))
                ),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            val upperWave2 = Path().apply {
                moveTo(0f, h * 0.16f)
                cubicTo(w * 0.36f, h * 0.24f, w * 0.72f, h * 0.12f, w, h * 0.27f)
            }
            drawPath(
                path = upperWave2,
                brush = Brush.horizontalGradient(
                    listOf(NovaTertiary.copy(alpha = 0.25f), glowColor.copy(alpha = 0.14f))
                ),
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // Lower layered ribbon waves
            val lowerWaveFill = Path().apply {
                moveTo(0f, h * 0.76f)
                cubicTo(w * 0.32f, h * 0.70f, w * 0.65f, h * 0.84f, w, h * 0.75f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = lowerWaveFill,
                brush = Brush.verticalGradient(
                    listOf(glowColor.copy(alpha = 0.10f), Color.Transparent)
                )
            )

            val lowerWaveStroke = Path().apply {
                moveTo(0f, h * 0.76f)
                cubicTo(w * 0.32f, h * 0.70f, w * 0.65f, h * 0.84f, w, h * 0.75f)
            }
            drawPath(
                path = lowerWaveStroke,
                brush = Brush.horizontalGradient(
                    listOf(NovaSecondary.copy(alpha = 0.32f), glowColor.copy(alpha = 0.26f))
                ),
                style = Stroke(width = 1.5.dp.toPx())
            )

            val lowerWaveStroke2 = Path().apply {
                moveTo(0f, h * 0.86f)
                cubicTo(w * 0.42f, h * 0.80f, w * 0.72f, h * 0.90f, w, h * 0.84f)
            }
            drawPath(
                path = lowerWaveStroke2,
                color = NovaBorder.copy(alpha = 0.45f),
                style = Stroke(width = 1.dp.toPx())
            )
        }
        content()
    }
}

@Composable
fun NovaCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val bgBrush = if (highlighted) {
        Brush.linearGradient(
            listOf(NovaPrimaryContainer.copy(alpha = 0.85f), NovaSurfaceVariant.copy(alpha = 0.95f))
        )
    } else {
        Brush.linearGradient(
            listOf(NovaSurfaceVariant.copy(alpha = 0.92f), NovaSurface.copy(alpha = 0.96f))
        )
    }
    val borderBrush = if (highlighted) {
        Brush.linearGradient(listOf(NovaSecondary.copy(alpha = 0.75f), NovaPrimary.copy(alpha = 0.55f)))
    } else {
        Brush.linearGradient(listOf(NovaBorder.copy(alpha = 0.65f), NovaBorderSubtle))
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderBrush)
        ) {
            Column(
                modifier = Modifier
                    .background(bgBrush)
                    .padding(14.dp),
                content = content
            )
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderBrush)
        ) {
            Column(
                modifier = Modifier
                    .background(bgBrush)
                    .padding(14.dp),
                content = content
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    dotColor: Color,
    containerColor: Color = NovaSurfaceElevated,
    textColor: Color = NovaTextPrimary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = NovaTextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = NovaTextSecondary
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    NovaCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
                color = NovaPrimaryContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, NovaSecondary.copy(alpha = 0.5f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = NovaSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = NovaTextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = NovaTextMuted,
                textAlign = TextAlign.Center
            )
            if (action != null) {
                action()
            }
        }
    }
}

@Composable
fun FaviconBadge(
    faviconBase64: String?,
    fallbackTitle: String,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(faviconBase64) {
        if (faviconBase64.isNullOrBlank()) null
        else try {
            val bytes = Base64.decode(faviconBase64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            bmp?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    Surface(
        modifier = modifier.size(34.dp),
        shape = CircleShape,
        color = NovaPrimaryContainer,
        border = BorderStroke(1.dp, NovaBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = fallbackTitle,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            } else {
                Text(
                    text = fallbackTitle.ifBlank { "?" }.take(1).uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = NovaSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
