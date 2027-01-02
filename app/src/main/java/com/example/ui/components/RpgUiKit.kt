package com.example.ui.components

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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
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
    modifier: Modifier = Modifier.size(116.dp)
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
            brush = Brush.radialGradient(listOf(glow.copy(alpha = glowPulse * 0.62f), glow.copy(alpha = glowPulse * 0.14f), Color.Transparent), center = Offset(cx, cy), radius = w * 0.58f),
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
        drawPath(egg, brush = Brush.linearGradient(listOf(shellTop, shellBottom), start = Offset(cx - eggW * 0.5f, cy - eggH * 0.4f), end = Offset(cx + eggW * 0.4f, cy + eggH * 0.5f)))
        // A soft curved band and shell glints make the egg read as a crafted game item.
        drawArc(accent.copy(alpha = 0.82f), 18f, 144f, false, Offset(cx - eggW * 0.40f, cy - eggH * 0.05f), Size(eggW * 0.80f, eggH * 0.42f))
        drawOval(color = Color.White.copy(alpha = 0.55f), topLeft = Offset(cx - eggW * 0.24f, cy - eggH * 0.30f), size = Size(eggW * 0.12f, eggH * 0.20f))
        drawCircle(accent, radius = w * 0.035f, center = Offset(cx + eggW * 0.22f, cy - eggH * 0.12f))
        drawCircle(accent.copy(alpha = 0.75f), radius = w * 0.025f, center = Offset(cx - eggW * 0.20f, cy + eggH * 0.18f))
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

@Composable
fun RpgCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardShape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier,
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
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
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
