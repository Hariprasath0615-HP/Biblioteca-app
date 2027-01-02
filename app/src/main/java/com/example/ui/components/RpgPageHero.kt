package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MutedGold

/**
 * Screen-specific cinematic header for Bibliotica's academy destinations.
 *
 * Each page supplies its own icon and accent colour so the app feels like a
 * collection of connected RPG locations rather than one repeated template.
 * Motion is deliberately ambient and automatically becomes static when the
 * user's reduced-motion preference is enabled.
 */
@Composable
fun RpgPageHero(
    eyebrow: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "page_hero_$title")
    val drift by transition.animateFloat(
        initialValue = if (reducedMotion) 0f else -2.5f,
        targetValue = if (reducedMotion) 0f else 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (reducedMotion) 1 else 2800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "page_hero_drift"
    )
    val aura by transition.animateFloat(
        initialValue = if (reducedMotion) 0.26f else 0.14f,
        targetValue = if (reducedMotion) 0.26f else 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (reducedMotion) 1 else 1900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "page_hero_aura"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFF211A3A),
        shadowElevation = 7.dp,
        border = BorderStroke(1.25.dp, accent.copy(alpha = 0.72f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF30234D),
                            Color(0xFF211A3A),
                            Color(0xFF19162C)
                        )
                    )
                )
                .padding(horizontal = 18.dp, vertical = 17.dp)
        ) {
            Canvas(Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    color = accent.copy(alpha = aura),
                    radius = h * 0.88f,
                    center = androidx.compose.ui.geometry.Offset(w * 0.94f, h * 0.48f)
                )
                drawCircle(
                    color = accent.copy(alpha = 0.18f),
                    radius = h * 0.58f,
                    center = androidx.compose.ui.geometry.Offset(w * 0.91f, h * 0.48f),
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawCircle(
                    color = MutedGold.copy(alpha = 0.16f),
                    radius = h * 0.37f,
                    center = androidx.compose.ui.geometry.Offset(w * 0.91f, h * 0.48f),
                    style = Stroke(width = 1.dp.toPx())
                )
                val sparkles = listOf(
                    androidx.compose.ui.geometry.Offset(w * 0.69f, h * 0.22f),
                    androidx.compose.ui.geometry.Offset(w * 0.80f, h * 0.78f),
                    androidx.compose.ui.geometry.Offset(w * 0.57f, h * 0.70f),
                    androidx.compose.ui.geometry.Offset(w * 0.96f, h * 0.16f)
                )
                sparkles.forEachIndexed { index, point ->
                    val radius = if (index % 2 == 0) 2.1.dp.toPx() else 1.4.dp.toPx()
                    drawCircle(MutedGold.copy(alpha = 0.42f), radius, point)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = eyebrow.uppercase(),
                        color = MutedGold,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = Color(0xFFE2DDF0),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .graphicsLayer {
                            translationY = drift.dp.toPx()
                            rotationZ = if (reducedMotion) 0f else drift * 0.8f
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.42f),
                                    accent.copy(alpha = 0.15f),
                                    Color(0xFF30234D)
                                )
                            )
                        )
                        .border(1.4.dp, accent.copy(alpha = 0.72f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(35.dp)
                    )
                }
            }
        }
    }
}
