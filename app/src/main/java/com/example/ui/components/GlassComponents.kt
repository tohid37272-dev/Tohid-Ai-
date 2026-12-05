package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.model.AssistantStatus
import com.example.ui.theme.DeepAmethyst
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.LocalTohidColors
import com.example.ui.theme.MidnightPlum
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnlineEmerald
import com.example.ui.theme.SleepIndigo
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun TohidBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ObsidianVoid,
                        DeepAmethyst,
                        MidnightPlum.copy(alpha = 0.85f),
                        ObsidianVoid
                    )
                )
            )
    ) {
        // Ambient radial neon glow orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonPurple.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.18f, size.height * 0.14f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.18f, size.height * 0.14f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonPink.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.86f, size.height * 0.78f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.86f, size.height * 0.78f)
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    containerColor: Color = LocalTohidColors.current.glassSurface,
    borderBrush: Brush = LocalTohidColors.current.subtleBorderBrush,
    borderWidth: Dp = 1.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val cardModifier = modifier
        .clip(shape)
        .background(containerColor, shape)
        .border(BorderStroke(borderWidth, borderBrush), shape)
        .then(
            if (onClick != null) {
                Modifier.clickable(onClick = onClick)
            } else {
                Modifier
            }
        )
    Box(modifier = cardModifier, content = content)
}

@Composable
fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
    isGlowing: Boolean = false,
    tint: Color = TextPrimary,
    containerColor: Color = LocalTohidColors.current.glassDark
) {
    val extended = LocalTohidColors.current
    val borderBrush = if (isGlowing) extended.neonBorderBrush else extended.subtleBorderBrush

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(if (isGlowing) 1.5.dp else 1.dp, borderBrush),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .then(
                if (isGlowing) {
                    Modifier.shadow(
                        elevation = 16.dp,
                        shape = CircleShape,
                        ambientColor = NeonPink,
                        spotColor = NeonPurple
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
fun AudioWaveGlyph(
    modifier: Modifier = Modifier,
    barColorStart: Color = NeonPurple,
    barColorEnd: Color = NeonPink,
    isAnimated: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "logo_wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "logo_wave_phase"
    )

    Canvas(modifier = modifier) {
        val barCount = 5
        val spacing = size.width * 0.1f
        val barWidth = (size.width - spacing * (barCount - 1)) / barCount
        val baseHeights = listOf(0.42f, 0.78f, 1.0f, 0.72f, 0.45f)

        for (i in 0 until barCount) {
            val animFactor = if (isAnimated) {
                0.78f + 0.22f * sin(phase + i * 0.9f)
            } else {
                1f
            }
            val barHeight = size.height * baseHeights[i] * animFactor
            val left = i * (barWidth + spacing)
            val top = (size.height - barHeight) / 2f
            val fraction = i.toFloat() / (barCount - 1)
            val color = Color(
                red = barColorStart.red + (barColorEnd.red - barColorStart.red) * fraction,
                green = barColorStart.green + (barColorEnd.green - barColorStart.green) * fraction,
                blue = barColorStart.blue + (barColorEnd.blue - barColorStart.blue) * fraction,
                alpha = 1f
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun AudioWaveVisualizer(
    status: AssistantStatus,
    modifier: Modifier = Modifier,
    barCount: Int = 24,
    voiceRmsLevel: Float = 0f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "audio_visualizer")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (status) {
                    AssistantStatus.SPEAKING -> 850
                    AssistantStatus.GENERATING_VOICE -> 920
                    AssistantStatus.PROCESSING -> 1050
                    AssistantStatus.LISTENING -> 1180
                    AssistantStatus.IDLE, AssistantStatus.ERROR -> 2400
                    AssistantStatus.SLEEP -> 3600
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "visualizer_phase"
    )

    Canvas(modifier = modifier) {
        val gap = size.width / (barCount * 2.2f)
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        val centerIdx = (barCount - 1) / 2f
        val rmsBoost = 0.45f + 0.55f * voiceRmsLevel.coerceIn(0f, 1f)

        for (i in 0 until barCount) {
            val distNorm = kotlin.math.abs(i - centerIdx) / centerIdx
            val envelope = 1f - distNorm * 0.65f
            val wave = when (status) {
                AssistantStatus.SPEAKING ->
                    0.35f + 0.65f * kotlin.math.abs(sin(phase * 1.4f + i * 0.55f))
                AssistantStatus.GENERATING_VOICE ->
                    0.28f + 0.48f * kotlin.math.abs(sin(phase * 1.15f + i * 0.46f))
                AssistantStatus.PROCESSING ->
                    0.30f + 0.52f * kotlin.math.abs(sin(phase * 1.2f + i * 0.48f))
                AssistantStatus.LISTENING ->
                    (0.24f + 0.68f * kotlin.math.abs(sin(phase + i * 0.42f))) * rmsBoost
                AssistantStatus.IDLE, AssistantStatus.ERROR ->
                    0.18f + 0.22f * kotlin.math.abs(sin(phase + i * 0.3f))
                AssistantStatus.SLEEP ->
                    0.10f + 0.06f * kotlin.math.abs(sin(phase + i * 0.25f))
            }
            val barHeight = (size.height * envelope * wave).coerceAtLeast(4.dp.toPx())
            val x = i * (barWidth + gap)
            val y = (size.height - barHeight) / 2f
            val brush = when (status) {
                AssistantStatus.SLEEP -> Brush.verticalGradient(
                    listOf(SleepIndigo.copy(alpha = 0.7f), NeonPurple.copy(alpha = 0.4f))
                )
                AssistantStatus.ERROR -> Brush.verticalGradient(
                    listOf(Color(0xFFFB7185), NeonPink)
                )
                AssistantStatus.GENERATING_VOICE -> Brush.verticalGradient(
                    listOf(NeonCyan, NeonPink)
                )
                AssistantStatus.LISTENING -> Brush.verticalGradient(
                    listOf(NeonCyan, NeonPurple)
                )
                AssistantStatus.PROCESSING -> Brush.verticalGradient(
                    listOf(NeonPurple, NeonCyan)
                )
                else -> Brush.verticalGradient(
                    listOf(NeonPink, NeonPurple)
                )
            }
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun TohidWordmarkLogo(
    modifier: Modifier = Modifier,
    showTagline: Boolean = true
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            AudioWaveGlyph(
                modifier = Modifier
                    .width(22.dp)
                    .height(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "TOHID AI",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.5.sp,
                letterSpacing = 1.4.sp,
                color = TextPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
        if (showTagline) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "আপনার কণ্ঠ, আমার জগৎ",
                fontFamily = HindSiliguriFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.5.sp,
                color = TextSecondary.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OnlineDot(
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "online_dot")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "online_dot_alpha"
    )
    Box(
        modifier = modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(
                if (isOnline) OnlineEmerald.copy(alpha = pulse) else TextSecondary.copy(alpha = 0.4f)
            )
            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
    )
}

@Composable
fun TohidScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBackClick: () -> Unit,
    onMenuClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassCircleButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Navigate back",
            onClick = onBackClick,
            modifier = Modifier.testTag("top_bar_back_button")
        )
        Spacer(modifier = Modifier.width(12.dp))
        Image(
            painter = painterResource(id = R.drawable.img_tohid_avatar_1796309081534),
            contentDescription = "TOHID AI companion avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .border(1.5.dp, LocalTohidColors.current.neonBorderBrush, CircleShape)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                OnlineDot(isOnline = true)
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailingContent != null) {
            trailingContent()
        } else if (onMenuClick != null) {
            GlassCircleButton(
                icon = Icons.Rounded.Menu,
                contentDescription = "Open navigation menu",
                onClick = onMenuClick,
                modifier = Modifier.testTag("top_bar_menu_button")
            )
        }
    }
}
