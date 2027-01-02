package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.theme.*


/**
 * Original rarity-coded egg artwork drawn with Compose Canvas.
 * Each tier has its own shell palette, markings and magical accents.
 */
@Composable
fun EggRarityIllustration(
    rarity: PetRarity,
    modifier: Modifier = Modifier.size(116.dp),
    element: CreatureElement? = null,
    species: CreatureSpecies? = null
) {
    val reducedMotion = LocalReducedMotion.current
    val floatTransition = rememberInfiniteTransition(label = "egg-idle-float")
    val floatOffset by floatTransition.animateFloat(
        initialValue = if (reducedMotion) 0f else -3f,
        targetValue = if (reducedMotion) 0f else 3f,
        animationSpec = infiniteRepeatable(animation = tween(1800), repeatMode = RepeatMode.Reverse),
        label = "egg-idle-float-offset"
    )
    val glowPulse by floatTransition.animateFloat(
        initialValue = if (reducedMotion) 0.72f else 0.48f,
        targetValue = if (reducedMotion) 0.72f else 0.92f,
        animationSpec = infiniteRepeatable(animation = tween(1250), repeatMode = RepeatMode.Reverse),
        label = "egg-rarity-glow-pulse"
    )
    val (shellTop, shellBottom, accent, glow) = when (rarity) {
        PetRarity.COMMON -> listOf(Color(0xFFFFE7B8), Color(0xFFB97945), Color(0xFFFFF4D6), Color(0xFFE7A85C))
        PetRarity.UNCOMMON -> listOf(Color(0xFFD9F7D5), Color(0xFF4E9B70), Color(0xFFF2FFE7), Color(0xFF76D69A))
        PetRarity.RARE -> listOf(Color(0xFFD6EDFF), Color(0xFF477BC8), Color(0xFFF2FAFF), Color(0xFF75C7FF))
        PetRarity.EPIC -> listOf(Color(0xFFEBD9FF), Color(0xFF8050C8), Color(0xFFFFF0FF), Color(0xFFCB8BFF))
        PetRarity.LEGENDARY -> listOf(Color(0xFFFFE9A8), Color(0xFFB66B27), Color(0xFFFFF9D9), Color(0xFFFFD45E))
    }
    // The creature's element changes the shell glaze, markings and aura while rarity keeps its trim.
    val eggMain = species?.primaryColor ?: element?.color ?: shellTop
    val eggDeep = species?.secondaryColor ?: element?.color?.copy(alpha = 0.72f) ?: shellBottom
    val eggAccent = species?.accentColor ?: element?.color?.copy(alpha = 0.86f) ?: accent
    val eggGlow = element?.color ?: species?.accentColor ?: glow
    Canvas(
        modifier = modifier
            .offset(y = floatOffset.dp)
            .graphicsLayer {
                // A tiny shell tilt gives the egg a living, collectible feel.
                // Reduced-motion mode keeps the artwork completely still.
                rotationZ = if (reducedMotion) 0f else floatOffset * 0.13f
            }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.51f
        val eggW = w * 0.57f
        val eggH = h * 0.72f
        drawCircle(
            brush = Brush.radialGradient(listOf(eggGlow.copy(alpha = glowPulse * 0.62f), eggGlow.copy(alpha = glowPulse * 0.14f), Color.Transparent), center = Offset(cx, cy), radius = w * 0.58f),
            radius = w * 0.58f,
            center = Offset(cx, cy)
        )
        drawOval(
            color = Color(0xFF342344).copy(alpha = 0.16f),
            topLeft = Offset(cx - eggW * 0.46f, cy + eggH * 0.40f),
            size = Size(eggW * 0.92f, eggH * 0.13f)
        )
        val egg = Path().apply {
            moveTo(cx, cy - eggH * 0.52f)
            cubicTo(cx + eggW * 0.42f, cy - eggH * 0.46f, cx + eggW * 0.61f, cy + eggH * 0.06f, cx + eggW * 0.46f, cy + eggH * 0.35f)
            cubicTo(cx + eggW * 0.34f, cy + eggH * 0.59f, cx - eggW * 0.34f, cy + eggH * 0.59f, cx - eggW * 0.46f, cy + eggH * 0.35f)
            cubicTo(cx - eggW * 0.61f, cy + eggH * 0.06f, cx - eggW * 0.42f, cy - eggH * 0.46f, cx, cy - eggH * 0.52f)
            close()
        }
        drawPath(egg, brush = Brush.linearGradient(listOf(eggMain, eggDeep), start = Offset(cx - eggW * 0.5f, cy - eggH * 0.4f), end = Offset(cx + eggW * 0.4f, cy + eggH * 0.5f)))
        // A soft curved band and shell glints make the egg read as a crafted game item.
        drawArc(eggAccent.copy(alpha = 0.82f), 18f, 144f, false, Offset(cx - eggW * 0.40f, cy - eggH * 0.05f), Size(eggW * 0.80f, eggH * 0.42f))
        drawOval(color = Color.White.copy(alpha = 0.55f), topLeft = Offset(cx - eggW * 0.24f, cy - eggH * 0.30f), size = Size(eggW * 0.12f, eggH * 0.20f))
        drawCircle(eggAccent, radius = w * 0.035f, center = Offset(cx + eggW * 0.22f, cy - eggH * 0.12f))
        drawCircle(eggAccent.copy(alpha = 0.75f), radius = w * 0.025f, center = Offset(cx - eggW * 0.20f, cy + eggH * 0.18f))
        if (element != null) {
            // Each monster egg carries a small elemental crest in its shell.
            drawArc(element.color.copy(alpha = 0.88f), 205f, 130f, false,
                Offset(cx - eggW * 0.25f, cy - eggH * 0.05f), Size(eggW * 0.50f, eggH * 0.42f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.018f)
            )
            drawCircle(Color.White.copy(alpha = 0.74f), radius = w * 0.022f, center = Offset(cx, cy + eggH * 0.30f))
        }
        species?.let { creature ->
            // Species-specific shell markings make the egg a visual hint of its hidden companion.
            val mark = creature.accentColor.copy(alpha = 0.9f)
            when (creature.markingPattern) {
                MarkingPattern.SOLID -> drawArc(mark, 205f, 120f, false, Offset(cx - eggW * 0.22f, cy - eggH * 0.12f), Size(eggW * 0.44f, eggH * 0.42f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.018f))
                MarkingPattern.BELLY_PATCH -> drawOval(mark.copy(alpha = 0.72f), Offset(cx - eggW * 0.16f, cy + eggH * 0.11f), Size(eggW * 0.32f, eggH * 0.19f))
                MarkingPattern.STRIPES -> repeat(3) { n ->
                    val x = cx - eggW * 0.25f + n * eggW * 0.17f
                    drawLine(mark, Offset(x, cy - eggH * 0.05f), Offset(x + eggW * 0.13f, cy + eggH * 0.23f), w * 0.018f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                }
                MarkingPattern.STAR_SPOTS -> listOf(-0.20f, 0f, 0.20f).forEachIndexed { index, x ->
                    drawCircle(mark, radius = w * (0.022f + (index % 2) * 0.006f), center = Offset(cx + eggW * x, cy + eggH * (0.10f + (index % 2) * 0.11f)))
                }
                MarkingPattern.CRYSTAL_RUNES -> repeat(3) { n ->
                    val x = cx + (n - 1) * eggW * 0.20f
                    val y = cy + eggH * 0.10f
                    val rune = Path().apply {
                        moveTo(x, y - w * 0.035f)
                        lineTo(x + w * 0.028f, y)
                        lineTo(x, y + w * 0.035f)
                        lineTo(x - w * 0.028f, y)
                        close()
                    }
                    drawPath(rune, mark)
                }
                MarkingPattern.CHEEK_BLUSH_RUNES -> {
                    drawCircle(mark, w * 0.035f, Offset(cx - eggW * 0.20f, cy + eggH * 0.12f))
                    drawCircle(mark, w * 0.035f, Offset(cx + eggW * 0.20f, cy + eggH * 0.12f))
                    drawArc(mark, 200f, 140f, false, Offset(cx - eggW * 0.12f, cy + eggH * 0.17f), Size(eggW * 0.24f, eggH * 0.16f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.016f))
                }
            }
            // A tiny category glyph is replaced by a colour-coded crown mark from the creature's accent.
            drawCircle(mark, radius = w * 0.024f, center = Offset(cx, cy - eggH * 0.02f))
        }
        // High-rarity eggs receive a restrained magical sparkle; reduced-motion keeps it static.
        if (rarity == PetRarity.EPIC || rarity == PetRarity.LEGENDARY) {
            val sparkleAlpha = if (reducedMotion) 0.72f else glowPulse
            val sparkleSize = if (rarity == PetRarity.LEGENDARY) w * 0.045f else w * 0.032f
            val sparkles = listOf(
                Offset(cx - eggW * 0.55f, cy - eggH * 0.22f),
                Offset(cx + eggW * 0.53f, cy + eggH * 0.02f),
                Offset(cx + eggW * 0.34f, cy - eggH * 0.43f)
            )
            sparkles.forEach { point ->
                drawCircle(Color.White.copy(alpha = sparkleAlpha), radius = sparkleSize, center = point)
                drawLine(Color.White.copy(alpha = sparkleAlpha), Offset(point.x - sparkleSize * 1.8f, point.y), Offset(point.x + sparkleSize * 1.8f, point.y), sparkleSize * 0.28f)
                drawLine(Color.White.copy(alpha = sparkleAlpha), Offset(point.x, point.y - sparkleSize * 1.8f), Offset(point.x, point.y + sparkleSize * 1.8f), sparkleSize * 0.28f)
            }
        }
        when (rarity) {
            PetRarity.COMMON -> {
                drawCircle(accent, w * 0.035f, Offset(cx, cy + eggH * 0.02f))
                drawCircle(accent, w * 0.022f, Offset(cx + eggW * 0.20f, cy + eggH * 0.27f))
            }
            PetRarity.UNCOMMON -> {
                drawOval(accent, Offset(cx - eggW * 0.10f, cy - eggH * 0.02f), Size(eggW * 0.20f, eggH * 0.12f))
                drawLine(shellTop, Offset(cx, cy - eggH * 0.08f), Offset(cx, cy + eggH * 0.09f), w * 0.018f)
            }
            PetRarity.RARE -> {
                drawLine(accent, Offset(cx - eggW * 0.18f, cy + eggH * 0.04f), Offset(cx + eggW * 0.18f, cy + eggH * 0.04f), w * 0.025f)
                drawLine(accent, Offset(cx, cy - eggH * 0.08f), Offset(cx, cy + eggH * 0.16f), w * 0.025f)
            }
            PetRarity.EPIC -> {
                drawCircle(accent, w * 0.055f, Offset(cx, cy + eggH * 0.08f))
                drawCircle(shellTop, w * 0.022f, Offset(cx, cy + eggH * 0.08f))
                drawLine(accent, Offset(cx - eggW * 0.25f, cy + eggH * 0.24f), Offset(cx + eggW * 0.25f, cy + eggH * 0.24f), w * 0.022f)
            }
            PetRarity.LEGENDARY -> {
                drawCircle(accent, w * 0.07f, Offset(cx, cy + eggH * 0.08f))
                drawCircle(shellTop, w * 0.03f, Offset(cx, cy + eggH * 0.08f))
                drawLine(accent, Offset(cx, cy - eggH * 0.22f), Offset(cx, cy - eggH * 0.40f), w * 0.025f)
                drawLine(accent, Offset(cx - eggW * 0.12f, cy - eggH * 0.30f), Offset(cx + eggW * 0.12f, cy - eggH * 0.30f), w * 0.025f)
            }
        }
    }
}


/** A collectible rarity chest, drawn in original Bibliotica artwork. */
@Composable
fun ChestRarityIllustration(
    rarity: PetRarity,
    modifier: Modifier = Modifier.size(116.dp)
) {
    val reducedMotion = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "rarity_chest_idle")
    val glow by transition.animateFloat(
        initialValue = 0.20f,
        targetValue = if (reducedMotion) 0.20f else 0.58f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (reducedMotion) 1 else 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chest_glow"
    )
    val rock by transition.animateFloat(
        initialValue = -1.2f,
        targetValue = if (reducedMotion) -1.2f else 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (reducedMotion) 1 else 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chest_rock"
    )
    Canvas(modifier = modifier.graphicsLayer { rotationZ = if (reducedMotion) 0f else rock }) {
        val w = size.width
        val h = size.height
        val main = rarity.color
        val dark = main.copy(alpha = 0.82f)
        val gold = Color(0xFFFFD978)
        val ink = Color(0xFF30243F)
        val center = Offset(w * 0.5f, h * 0.49f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(gold.copy(alpha = glow * 0.62f), main.copy(alpha = glow * 0.18f), Color.Transparent),
                center = center,
                radius = w * 0.58f
            ),
            radius = w * 0.58f,
            center = center
        )
        drawOval(Color.Black.copy(alpha = 0.18f), Offset(w * 0.12f, h * 0.83f), Size(w * 0.76f, h * 0.09f))
        // Chest body with a shaded front panel and metallic corner fittings.
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(main, dark, main.copy(alpha = 0.92f))),
            topLeft = Offset(w * 0.13f, h * 0.39f),
            size = Size(w * 0.74f, h * 0.43f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.10f)
        )
        drawRoundRect(
            color = ink,
            topLeft = Offset(w * 0.13f, h * 0.39f),
            size = Size(w * 0.74f, h * 0.43f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.10f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.027f)
        )
        drawRoundRect(gold.copy(alpha = 0.82f), Offset(w * 0.17f, h * 0.43f), Size(w * 0.07f, h * 0.34f), androidx.compose.ui.geometry.CornerRadius(w * 0.025f))
        drawRoundRect(gold.copy(alpha = 0.82f), Offset(w * 0.76f, h * 0.43f), Size(w * 0.07f, h * 0.34f), androidx.compose.ui.geometry.CornerRadius(w * 0.025f))
        // Curved lid, raised-looking highlight and bright hinge trim.
        val lid = Path().apply {
            moveTo(w * 0.10f, h * 0.42f)
            lineTo(w * 0.17f, h * 0.22f)
            quadraticTo(w * 0.50f, h * 0.08f, w * 0.83f, h * 0.22f)
            lineTo(w * 0.90f, h * 0.42f)
            close()
        }
        drawPath(lid, Brush.verticalGradient(listOf(main.copy(alpha = 1f), gold.copy(alpha = 0.58f), dark)))
        drawPath(lid, ink, style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.027f))
        drawArc(Color.White.copy(alpha = 0.42f), 198f, 144f, false, Offset(w * 0.22f, h * 0.17f), Size(w * 0.56f, h * 0.25f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.018f))
        drawRoundRect(gold, Offset(w * 0.43f, h * 0.38f), Size(w * 0.14f, h * 0.43f), androidx.compose.ui.geometry.CornerRadius(w * 0.025f))
        drawRoundRect(ink.copy(alpha = 0.68f), Offset(w * 0.47f, h * 0.52f), Size(w * 0.06f, h * 0.15f), androidx.compose.ui.geometry.CornerRadius(w * 0.02f))
        drawCircle(gold, w * 0.085f, Offset(w * 0.50f, h * 0.60f))
        drawCircle(Color.White.copy(alpha = 0.72f), w * 0.035f, Offset(w * 0.31f, h * 0.49f))
        drawCircle(Color.White.copy(alpha = 0.52f), w * 0.022f, Offset(w * 0.70f, h * 0.55f))
        // Floating motes make rarity readable even in a small market tile.
        for (i in 0..4) {
            val angle = (i * 72f) * (Math.PI / 180.0)
            val x = w * 0.5f + (w * 0.43f * kotlin.math.cos(angle)).toFloat()
            val y = h * 0.48f + (h * 0.39f * kotlin.math.sin(angle)).toFloat()
            drawCircle(gold.copy(alpha = glow), w * (0.018f + (i % 2) * 0.008f), Offset(x, y))
        }
    }
}

/** Bird nest cradle placed directly beneath incubating eggs. */

/** Cinematic chest with a separately animated lid and rarity light escaping from inside. */
@Composable
fun ChestOpeningIllustration(
    rarity: PetRarity,
    openProgress: Float,
    modifier: Modifier = Modifier.size(172.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val p = openProgress.coerceIn(0f, 1f)
        val gold = Color(0xFFFFD978)
        val ink = Color(0xFF30243F)
        val main = rarity.color
        val hinge = Offset(w * 0.5f, h * 0.46f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(gold.copy(alpha = 0.32f + p * 0.38f), main.copy(alpha = 0.20f + p * 0.22f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.47f),
                radius = w * (0.38f + p * 0.34f)
            ),
            radius = w * (0.38f + p * 0.34f),
            center = Offset(w * 0.5f, h * 0.47f)
        )
        if (p > 0f) {
            val beam = Path().apply {
                moveTo(w * 0.27f, h * 0.48f)
                lineTo(w * 0.40f, h * (0.12f - p * 0.08f))
                lineTo(w * 0.60f, h * (0.12f - p * 0.08f))
                lineTo(w * 0.73f, h * 0.48f)
                close()
            }
            drawPath(beam, Brush.verticalGradient(listOf(gold.copy(alpha = p * 0.52f), Color.Transparent)))
        }
        // Raised lid pivots backwards from the rear hinge.
        val lid = Path().apply {
            moveTo(w * 0.12f, h * 0.47f)
            lineTo(w * 0.19f, h * 0.27f)
            quadraticTo(w * 0.50f, h * 0.11f, w * 0.81f, h * 0.27f)
            lineTo(w * 0.88f, h * 0.47f)
            close()
        }
        rotate(degrees = -52f * p, pivot = hinge) {
            drawPath(lid, Brush.verticalGradient(listOf(gold, main, main.copy(alpha = 0.82f))))
            drawPath(lid, ink, style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.025f))
            drawArc(Color.White.copy(alpha = 0.55f), 198f, 144f, false, Offset(w * 0.22f, h * 0.19f), Size(w * 0.56f, h * 0.25f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.018f))
        }
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(main, main.copy(alpha = 0.72f))),
            topLeft = Offset(w * 0.15f, h * 0.44f),
            size = Size(w * 0.70f, h * 0.39f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.07f)
        )
        drawRoundRect(ink, Offset(w * 0.15f, h * 0.44f), Size(w * 0.70f, h * 0.39f), androidx.compose.ui.geometry.CornerRadius(w * 0.07f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.026f))
        drawRoundRect(gold, Offset(w * 0.43f, h * 0.43f), Size(w * 0.14f, h * 0.40f), androidx.compose.ui.geometry.CornerRadius(w * 0.025f))
        drawCircle(gold, w * 0.075f, Offset(w * 0.50f, h * 0.62f))
        drawCircle(Color.White.copy(alpha = 0.65f), w * 0.025f, Offset(w * 0.29f, h * 0.53f))
        drawCircle(Color.White.copy(alpha = 0.48f), w * 0.020f, Offset(w * 0.70f, h * 0.58f))
        for (i in 0..5) {
            val angle = (i * 60f) * (Math.PI / 180.0)
            val x = w * 0.5f + (w * 0.43f * kotlin.math.cos(angle)).toFloat()
            val y = h * 0.45f + (h * 0.39f * kotlin.math.sin(angle)).toFloat()
            drawCircle(gold.copy(alpha = p * 0.88f), w * 0.018f, Offset(x, y))
        }
    }
}

@Composable
fun BirdNestIllustration(modifier: Modifier = Modifier.size(width = 176.dp, height = 58.dp)) {
    val reducedMotion = LocalReducedMotion.current
    val nestTransition = rememberInfiniteTransition(label = "nest_warmth")
    val nestGlow by nestTransition.animateFloat(
        initialValue = 0.14f,
        targetValue = if (reducedMotion) 0.14f else 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (reducedMotion) 1 else 1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "nest_glow"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val twig = Color(0xFF80543C)
        val twigLight = Color(0xFFB98255)
        val shadow = Color(0xFF4A302C)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFD978).copy(alpha = nestGlow), Color(0xFFFFD978).copy(alpha = nestGlow * 0.24f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.54f),
                radius = w * 0.58f
            ),
            radius = w * 0.58f,
            center = Offset(w * 0.5f, h * 0.54f)
        )
        drawOval(Color.Black.copy(alpha = 0.14f), Offset(w * 0.12f, h * 0.72f), Size(w * 0.76f, h * 0.20f))
        // Interwoven lower twigs.
        for (i in 0..8) {
            val x = w * (0.16f + i * 0.085f)
            val y = h * (0.45f + (i % 3) * 0.055f)
            drawLine(twig, Offset(x - w * 0.08f, y + h * 0.28f), Offset(x + w * 0.10f, y - h * 0.10f), w * 0.025f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(twigLight, Offset(x - w * 0.11f, y + h * 0.10f), Offset(x + w * 0.09f, y + h * 0.24f), w * 0.018f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        val bowl = Path().apply {
            moveTo(w * 0.12f, h * 0.40f)
            quadraticTo(w * 0.50f, h * 1.08f, w * 0.88f, h * 0.40f)
            quadraticTo(w * 0.80f, h * 0.91f, w * 0.50f, h * 0.92f)
            quadraticTo(w * 0.20f, h * 0.91f, w * 0.12f, h * 0.40f)
            close()
        }
        drawPath(bowl, Brush.verticalGradient(listOf(twigLight, shadow)))
        drawPath(bowl, twig, style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.018f))
        for (i in 0..6) {
            val x = w * (0.18f + i * 0.105f)
            val y = h * (0.56f + (i % 2) * 0.07f)
            drawLine(twigLight, Offset(x - w * 0.06f, y), Offset(x + w * 0.07f, y + h * 0.13f), w * 0.018f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        // A few fresh leaves make the nest feel cared for.
        val leaf = Path().apply {
            moveTo(w * 0.16f, h * 0.53f)
            quadraticTo(w * 0.02f, h * 0.28f, w * 0.28f, h * 0.38f)
            quadraticTo(w * 0.25f, h * 0.55f, w * 0.16f, h * 0.53f)
        }
        drawPath(leaf, Color(0xFF78A66A))
        drawPath(leaf, Color(0xFF456A47), style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.012f))
        drawLine(Color(0xFFD8BE82), Offset(w * 0.30f, h * 0.16f), Offset(w * 0.42f, h * 0.30f), w * 0.025f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(Color(0xFFD8BE82), Offset(w * 0.58f, h * 0.30f), Offset(w * 0.73f, h * 0.12f), w * 0.025f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

@Composable
fun HatchingBoosterIllustration(modifier: Modifier = Modifier.size(116.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val glass = Color(0xFF8DC8D6)
        val ink = Color(0xFF34405B)
        val gold = Color(0xFFFFD978)
        drawCircle(gold.copy(alpha = 0.18f), w * 0.42f, Offset(w * 0.5f, h * 0.5f))
        drawRoundRect(ink, Offset(w * 0.34f, h * 0.34f), Size(w * 0.32f, h * 0.50f), androidx.compose.ui.geometry.CornerRadius(w * 0.08f))
        drawRoundRect(glass, Offset(w * 0.37f, h * 0.42f), Size(w * 0.26f, h * 0.36f), androidx.compose.ui.geometry.CornerRadius(w * 0.06f))
        drawRoundRect(gold, Offset(w * 0.40f, h * 0.25f), Size(w * 0.20f, h * 0.12f), androidx.compose.ui.geometry.CornerRadius(w * 0.025f))
        val feather = Path().apply {
            moveTo(w * 0.52f, h * 0.18f)
            quadraticTo(w * 0.88f, h * 0.02f, w * 0.74f, h * 0.42f)
            quadraticTo(w * 0.58f, h * 0.38f, w * 0.52f, h * 0.18f)
        }
        drawPath(feather, gold)
        drawLine(ink, Offset(w * 0.54f, h * 0.20f), Offset(w * 0.68f, h * 0.40f), w * 0.015f)
        drawCircle(Color.White.copy(alpha = 0.72f), w * 0.028f, Offset(w * 0.44f, h * 0.53f))
    }
}

/** Shared magical ambience for login and all academy destinations. */
@Composable
fun RpgAmbientBackdrop(modifier: Modifier = Modifier) {
    val reducedMotion = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "academy_ambient")
    val glow by transition.animateFloat(
        initialValue = 0.10f,
        targetValue = if (reducedMotion) 0.10f else 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (reducedMotion) 1 else 4200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "academy_glow"
    )
    val palette = MaterialTheme.colorScheme
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    palette.primary.copy(alpha = 0.025f),
                    Color.Transparent,
                    palette.tertiary.copy(alpha = 0.035f)
                )
            )
        )
        drawCircle(palette.primary.copy(alpha = glow), size.minDimension * 0.20f, Offset(size.width * 0.04f, size.height * 0.18f))
        drawCircle(palette.tertiary.copy(alpha = glow * 0.7f), size.minDimension * 0.24f, Offset(size.width * 0.98f, size.height * 0.70f))
        drawCircle(MutedGold.copy(alpha = glow * 0.45f), size.minDimension * 0.13f, Offset(size.width * 0.82f, size.height * 0.12f))
    }
}

@Composable
fun RpgCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardShape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier.animateContentSize(animationSpec = spring(stiffness = 420f)),
        shape = cardShape,
        color = containerColor,
        tonalElevation = 4.dp,
        shadowElevation = 5.dp,
        border = BorderStroke(
            1.6.dp,
            Brush.linearGradient(
                colors = listOf(
                    borderColor.copy(alpha = 0.98f),
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.62f),
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.72f),
                    borderColor.copy(alpha = 0.76f)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.075f),
                            containerColor.copy(alpha = 0.99f),
                            containerColor.copy(alpha = 0.92f)
                        )
                    )
                )
                .padding(18.dp),
            content = content
        )
    }
}

@Composable
fun RpgButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    testTag: String = ""
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.965f else 1f,
        animationSpec = if (reducedMotion) snap() else spring(stiffness = 620f, dampingRatio = 0.72f),
        label = "rpg_button_press"
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .heightIn(min = 48.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
        shape = RoundedCornerShape(17.dp),
        border = BorderStroke(1.dp, containerColor.copy(alpha = 0.75f)),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp, pressedElevation = 1.dp, disabledElevation = 0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun RarityBadge(rarity: PetRarity, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = rarity.color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, rarity.color.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (rarity == PetRarity.LEGENDARY || rarity == PetRarity.EPIC) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = rarity.color, modifier = Modifier.size(12.dp))
            }
            Text(
                text = rarity.label,
                style = MaterialTheme.typography.labelSmall,
                color = rarity.color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StarRatingRow(stars: Int, maxStars: Int = 5, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 1..maxStars) {
            Icon(
                imageVector = if (i <= stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = if (i <= stars) "Earned star" else "Empty star",
                tint = if (i <= stars) MutedGold else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun StatMeterBar(
    label: String,
    value: Int,
    maxValue: Int,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val ratio = (value.toFloat() / maxValue.coerceAtLeast(1)).coerceIn(0f, 1f)
    val reducedMotion = LocalReducedMotion.current
    val displayedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 520),
        label = "stat-meter-progress"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$value / $maxValue", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(displayedRatio)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(barColor.copy(alpha = 0.8f), barColor)))
            )
        }
    }
}

@Composable
fun CurrencyStrip(user: UserAccount, modifier: Modifier = Modifier) {
    val totalGems = user.gems.values.sum()
    Row(modifier = modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(50),
            color = SoftGoldBg.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, MutedGold)
        ) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.MonetizationOn, contentDescription = "Gold coins", tint = MutedGold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("${user.goldCoins}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF4F380E))
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = PowderBlue.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, ArcaneBlue.copy(alpha = 0.5f))
        ) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF9CA3AF)).border(1.dp, Color(0xFF4B5563), CircleShape))
                Spacer(Modifier.width(5.dp))
                Text("${user.silverCoins}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF1E3A5F))
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = LavenderMist,
            border = BorderStroke(1.dp, RoyalLavender.copy(alpha = 0.5f))
        ) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = "Gems", tint = RoyalLavender, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("$totalGems Gems", style = MaterialTheme.typography.labelMedium, color = Color(0xFF2B1C54))
            }
        }
    }
}

fun houseColor(houseId: String): Color = when (houseId.lowercase()) {
    "embercrest" -> HouseEmbercrest
    "thornvale" -> HouseThornvale
    "aetherwing" -> HouseAetherwing
    "goldenshade" -> HouseGoldenshade
    else -> RoyalLavender
}

@Composable
fun HouseCrestBadge(houseId: String, modifier: Modifier = Modifier) {
    val clr = houseColor(houseId)
    val label = houseId.ifBlank { "Unassigned" }.replaceFirstChar { it.uppercase() }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = clr.copy(alpha = 0.16f),
        border = BorderStroke(1.2.dp, clr)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = clr,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable

@Composable
fun RpgCinematicAtmosphere(modifier: Modifier = Modifier, intensity: Float = 0.72f) {
    val reducedMotion = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "cinematic-atmosphere")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (reducedMotion) 0f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (reducedMotion) 1 else 7200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cinematic-phase"
    )
    Canvas(modifier = modifier) {
        val power = intensity.coerceIn(0f, 1f)
        val w = size.width
        val h = size.height
        // Cool shadows and warm highlights provide a restrained colour grade.
        drawRect(brush = Brush.verticalGradient(
            0f to Color(0xFF263B70).copy(alpha = 0.10f * power),
            0.48f to Color.Transparent,
            1f to Color(0xFF160D2B).copy(alpha = 0.20f * power)
        ))
        drawRect(brush = Brush.linearGradient(
            listOf(Color(0xFFFFD58A).copy(alpha = 0.055f * power), Color.Transparent, Color(0xFF9B78FF).copy(alpha = 0.045f * power)),
            start = Offset.Zero, end = Offset(w, h)
        ))
        // Layered translucent shafts create a volumetric-light impression.
        val drift = if (reducedMotion) 0f else phase * w * 0.045f
        for (i in 0..3) {
            val x = w * (0.12f + i * 0.235f) + drift
            val beam = Path().apply {
                moveTo(x, 0f); lineTo(x + w * 0.075f, 0f)
                lineTo(x + w * 0.30f, h); lineTo(x + w * 0.19f, h); close()
            }
            drawPath(beam, Brush.linearGradient(
                listOf(Color(0xFFFFE7B0).copy(alpha = 0.075f * power), Color(0xFFB6A0FF).copy(alpha = 0.012f * power), Color.Transparent),
                start = Offset(x, 0f), end = Offset(x + w * 0.24f, h)
            ))
        }
        // Procedural motes share a single Canvas pass for low-overhead rendering.
        for (i in 0 until 22) {
            val x = ((i * 0.6180339f) % 1f) * w
            val baseY = ((i * 0.381966f) % 1f) * h
            val travel = if (reducedMotion) 0f else phase * h * (0.025f + (i % 4) * 0.009f)
            val y = (baseY - travel + h) % h
            val radius = (1.4f + (i % 3) * 0.75f) * density
            val tint = if (i % 3 == 0) Color(0xFFFFD978) else Color(0xFFB9D5FF)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(tint.copy(alpha = 0.34f * power), tint.copy(alpha = 0.07f * power), Color.Transparent),
                    center = Offset(x, y), radius = radius * 4.2f
                ),
                radius = radius * 4.2f, center = Offset(x, y)
            )
            drawCircle(tint.copy(alpha = 0.52f * power), radius, Offset(x, y))
        }
        // Soft emissive-style bloom behind the focal scene.
        val bloomRadius = maxOf(w, h) * 0.58f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFD978).copy(alpha = 0.12f * power), Color(0xFF9C7BFF).copy(alpha = 0.035f * power), Color.Transparent),
                center = Offset(w * 0.52f, h * 0.46f), radius = bloomRadius
            ),
            radius = bloomRadius, center = Offset(w * 0.52f, h * 0.46f)
        )
    }
}

fun EmptyStateRpg(
    animal: MessengerAnimal,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    RpgCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MessengerAnimalIllustration(animal = animal, sizeDp = 64.dp)
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
