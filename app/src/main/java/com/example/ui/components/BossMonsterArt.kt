package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.BossMonster
import com.example.ui.theme.LocalReducedMotion

@Composable
fun BossMonsterIllustration(
    boss: BossMonster,
    sizeDp: Dp = 118.dp,
    modifier: Modifier = Modifier,
    isSilhouette: Boolean = false
) {
    val reducedMotion = LocalReducedMotion.current
    val (pulse, bob) = if (reducedMotion) {
        1f to 0f
    } else {
        val transition = rememberInfiniteTransition(label = "boss_idle_${boss.id}")
        val p by transition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.045f,
            animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "boss_aura"
        )
        val b by transition.animateFloat(
            initialValue = -2.2f,
            targetValue = 2.2f,
            animationSpec = infiniteRepeatable(tween(2300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "boss_breathe"
        )
        p to b
    }

    Canvas(
        modifier = modifier.size(sizeDp).graphicsLayer {
            scaleX = pulse
            scaleY = pulse
            translationY = bob
        }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.57f
        val r = w * 0.28f
        val main = if (isSilhouette) Color(0xFF282438) else boss.element.color
        val secondary = if (isSilhouette) Color(0xFF282438) else (boss.secondaryElement?.color ?: main.copy(alpha = 0.72f))
        val ink = Color(0xFF171425)
        val glow = Brush.radialGradient(
            colors = if (isSilhouette) listOf(Color(0xFF302B40).copy(alpha = 0.18f), Color.Transparent) else listOf(main.copy(alpha = 0.38f), secondary.copy(alpha = 0.13f), Color.Transparent),
            center = Offset(cx, cy),
            radius = w * 0.58f
        )
        drawCircle(glow, radius = w * 0.49f, center = Offset(cx, cy))
        if (!isSilhouette) {
            drawCircle(main.copy(alpha = 0.45f), radius = r * 1.58f, center = Offset(cx, cy), style = Stroke(width = w * 0.018f))
            drawCircle(secondary.copy(alpha = 0.52f), radius = r * 1.38f, center = Offset(cx, cy), style = Stroke(width = w * 0.009f))
        }

        // Individual silhouette families: horned beast, winged guardian, plated golem, serpent or warden.
        val silhouette = Path().apply {
            when (boss.artForm % 8) {
                0 -> { // Broad, horned guardian
                    moveTo(cx - r * 1.05f, cy + r * 0.78f)
                    quadraticTo(cx - r * 1.28f, cy - r * 0.72f, cx, cy - r * 0.92f)
                    quadraticTo(cx + r * 1.28f, cy - r * 0.72f, cx + r * 1.05f, cy + r * 0.78f)
                    quadraticTo(cx, cy + r * 1.3f, cx - r * 1.05f, cy + r * 0.78f)
                }
                1 -> { // Winged storm beast
                    moveTo(cx - r * 0.98f, cy + r * 0.8f)
                    lineTo(cx - r * 1.55f, cy - r * 0.25f)
                    lineTo(cx - r * 0.52f, cy - r * 0.55f)
                    lineTo(cx, cy - r * 1.12f)
                    lineTo(cx + r * 0.52f, cy - r * 0.55f)
                    lineTo(cx + r * 1.55f, cy - r * 0.25f)
                    lineTo(cx + r * 0.98f, cy + r * 0.8f)
                    quadraticTo(cx, cy + r * 1.18f, cx - r * 0.98f, cy + r * 0.8f)
                }
                2 -> { // Armoured colossus
                    moveTo(cx - r * 1.12f, cy - r * 0.54f)
                    lineTo(cx - r * 0.72f, cy - r * 1.05f)
                    lineTo(cx + r * 0.72f, cy - r * 1.05f)
                    lineTo(cx + r * 1.12f, cy - r * 0.54f)
                    lineTo(cx + r * 0.92f, cy + r * 0.86f)
                    lineTo(cx - r * 0.92f, cy + r * 0.86f)
                    close()
                }
                3 -> { // Serpentine warden
                    moveTo(cx - r * 1.2f, cy - r * 0.35f)
                    quadraticTo(cx - r * 0.65f, cy - r * 1.28f, cx + r * 0.62f, cy - r * 0.75f)
                    quadraticTo(cx + r * 1.55f, cy - r * 0.15f, cx + r * 0.95f, cy + r * 0.9f)
                    quadraticTo(cx, cy + r * 1.28f, cx - r * 1.2f, cy - r * 0.35f)
                }
                4 -> { // Four-legged plated predator
                    moveTo(cx - r * 0.88f, cy - r * 0.42f)
                    quadraticTo(cx - r * 0.4f, cy - r * 1.08f, cx + r * 0.52f, cy - r * 0.72f)
                    lineTo(cx + r * 1.02f, cy - r * 0.12f)
                    lineTo(cx + r * 1.35f, cy + r * 0.65f)
                    lineTo(cx + r * 0.78f, cy + r * 0.48f)
                    lineTo(cx + r * 0.62f, cy + r * 1.04f)
                    lineTo(cx + r * 0.08f, cy + r * 0.62f)
                    lineTo(cx - r * 0.55f, cy + r * 1.02f)
                    lineTo(cx - r * 0.68f, cy + r * 0.48f)
                    lineTo(cx - r * 1.3f, cy + r * 0.62f)
                    close()
                }
                5 -> { // Manta-like deep-current guardian
                    moveTo(cx, cy - r * 0.95f)
                    quadraticTo(cx + r * 0.52f, cy - r * 0.18f, cx + r * 1.62f, cy - r * 0.66f)
                    quadraticTo(cx + r * 1.25f, cy + r * 0.54f, cx + r * 0.44f, cy + r * 0.52f)
                    lineTo(cx, cy + r * 1.18f)
                    lineTo(cx - r * 0.44f, cy + r * 0.52f)
                    quadraticTo(cx - r * 1.25f, cy + r * 0.54f, cx - r * 1.62f, cy - r * 0.66f)
                    quadraticTo(cx - r * 0.52f, cy - r * 0.18f, cx, cy - r * 0.95f)
                }
                6 -> { // Segmented crystal insect
                    moveTo(cx - r * 0.9f, cy - r * 0.6f)
                    quadraticTo(cx, cy - r * 1.35f, cx + r * 0.9f, cy - r * 0.6f)
                    lineTo(cx + r * 0.66f, cy + r * 0.2f)
                    lineTo(cx + r * 0.42f, cy + r * 1.05f)
                    lineTo(cx, cy + r * 0.7f)
                    lineTo(cx - r * 0.42f, cy + r * 1.05f)
                    lineTo(cx - r * 0.66f, cy + r * 0.2f)
                    close()
                }
                else -> { // Crowned bloom / arcane flower beast
                    moveTo(cx, cy - r * 1.28f)
                    quadraticTo(cx + r * 0.28f, cy - r * 0.72f, cx + r * 0.98f, cy - r * 0.88f)
                    quadraticTo(cx + r * 0.72f, cy - r * 0.22f, cx + r * 1.22f, cy + r * 0.18f)
                    quadraticTo(cx + r * 0.55f, cy + r * 0.28f, cx + r * 0.62f, cy + r * 1.02f)
                    quadraticTo(cx, cy + r * 0.65f, cx - r * 0.62f, cy + r * 1.02f)
                    quadraticTo(cx - r * 0.55f, cy + r * 0.28f, cx - r * 1.22f, cy + r * 0.18f)
                    quadraticTo(cx - r * 0.72f, cy - r * 0.22f, cx - r * 0.98f, cy - r * 0.88f)
                    quadraticTo(cx - r * 0.28f, cy - r * 0.72f, cx, cy - r * 1.28f)
                }
            }
            close()
        }
        drawPath(silhouette, Brush.linearGradient(listOf(main.copy(alpha = 0.96f), secondary.copy(alpha = 0.92f), main.copy(alpha = 0.72f)), Offset(0f, 0f), Offset(w, h)))
        drawPath(silhouette, ink, style = Stroke(width = w * 0.035f))

        // Horns, fins and crest fragments change with the boss seed.
        val horns = Path().apply {
            val spread = 0.62f + (boss.artForm % 4) * 0.16f
            moveTo(cx - r * 0.5f, cy - r * 0.55f)
            quadraticTo(cx - r * spread, cy - r * 1.8f, cx - r * 1.03f, cy - r * 1.05f)
            lineTo(cx - r * 0.2f, cy - r * 0.55f)
            moveTo(cx + r * 0.5f, cy - r * 0.55f)
            quadraticTo(cx + r * spread, cy - r * 1.8f, cx + r * 1.03f, cy - r * 1.05f)
            lineTo(cx + r * 0.2f, cy - r * 0.55f)
        }
        drawPath(horns, secondary, style = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(horns, ink, style = Stroke(width = w * 0.023f, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Layered armour plates make each generated boss read as a heavyweight creature.
        repeat(3) { plate ->
            val px = cx + (plate - 1) * r * 0.55f
            val py = cy + r * (0.13f + (plate % 2) * 0.12f)
            val platePath = Path().apply {
                moveTo(px, py - r * 0.31f)
                lineTo(px + r * 0.27f, py - r * 0.05f)
                lineTo(px + r * 0.14f, py + r * 0.28f)
                lineTo(px - r * 0.14f, py + r * 0.28f)
                lineTo(px - r * 0.27f, py - r * 0.05f)
                close()
            }
            drawPath(platePath, secondary.copy(alpha = 0.68f))
            drawPath(platePath, ink.copy(alpha = 0.65f), style = Stroke(width = w * 0.012f))
        }

        // Eyes, core and a species-specific forehead crest.
        val eyeY = cy - r * 0.08f
        drawCircle(Color(0xFFFFF1C2), r * 0.16f, Offset(cx - r * 0.38f, eyeY))
        drawCircle(Color(0xFFFFF1C2), r * 0.16f, Offset(cx + r * 0.38f, eyeY))
        drawCircle(ink, r * 0.075f, Offset(cx - r * 0.38f, eyeY))
        drawCircle(ink, r * 0.075f, Offset(cx + r * 0.38f, eyeY))
        drawCircle(main, r * 0.2f, Offset(cx, cy + r * 0.5f))
        drawCircle(Color.White.copy(alpha = 0.8f), r * 0.07f, Offset(cx - r * 0.04f, cy + r * 0.44f))

        // Elemental sparks and a rune-like arena crown.
        if (!isSilhouette) {
            repeat(5) { i ->
                val x = cx + (i - 2) * r * 0.54f
                val y = cy - r * (1.15f + (i % 2) * 0.22f)
                drawCircle(secondary.copy(alpha = 0.82f), radius = w * 0.022f, center = Offset(x, y))
            }
            drawArc(main.copy(alpha = 0.78f), 205f, 130f, false, Offset(cx - r * 1.22f, cy - r * 1.23f), Size(r * 2.44f, r * 2.1f), style = Stroke(width = w * 0.018f))
        }
    }
}
