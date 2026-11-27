package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.ui.theme.MoonBgSecondary
import com.example.ui.theme.MoonBorder
import com.example.ui.theme.MoonPrimaryBlue
import com.example.ui.theme.MoonSurface
import com.example.ui.theme.MoonTextMuted
import com.example.ui.theme.MoonTextPrimary
import com.example.ui.theme.MoonTextSecondary

const val MOON_STUDIO_LOGO_URL = "https://moonstudio.us.ci/logo.jpg"

/**
 * Loads and renders the exact official Moon Studio brand logo from https://moonstudio.us.ci/logo.jpg.
 * Preserves aspect ratio and original artwork. Shows a clean fallback + retry action if unavailable.
 */
@Composable
fun MoonStudioLogo(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    retryLabel: String = "Retry",
    unavailableLabel: String = "Moon Studio"
) {
    var retryKey by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    val request = remember(retryKey) {
        ImageRequest.Builder(context)
            .data(MOON_STUDIO_LOGO_URL)
            .setParameter("retry", retryKey)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(true)
            .build()
    }

    SubcomposeAsyncImage(
        model = request,
        contentDescription = "Moon Studio official brand logo",
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .testTag("moon_studio_logo"),
        loading = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MoonBgSecondary),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = MoonPrimaryBlue,
                    strokeWidth = 2.dp
                )
            }
        },
        error = {
            Surface(
                color = MoonBgSecondary,
                border = BorderStroke(1.dp, MoonBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { retryKey++ }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.BrokenImage,
                        contentDescription = unavailableLabel,
                        tint = MoonTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = retryLabel,
                            tint = MoonPrimaryBlue,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = retryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MoonPrimaryBlue
                        )
                    }
                }
            }
        }
    )
}

/**
 * Exact Moon Studio wordmark: "Moon" in white and "Studio" in #2F8BFF on one horizontal line.
 */
@Composable
fun MoonStudioWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 22.sp
) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = MoonTextPrimary, fontWeight = FontWeight.Bold)) {
                append("Moon ")
            }
            withStyle(SpanStyle(color = MoonPrimaryBlue, fontWeight = FontWeight.Bold)) {
                append("Studio")
            }
        },
        fontSize = fontSize,
        modifier = modifier.testTag("moon_studio_wordmark")
    )
}

@Composable
fun MoonCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MoonBgSecondary,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MoonBorder.copy(alpha = 0.7f)),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
fun TelemetryChip(
    label: String,
    value: String,
    accentColor: Color = MoonPrimaryBlue,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MoonBgSecondary.copy(alpha = 0.85f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MoonBorder.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MoonTextMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 0
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MoonTextSecondary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MoonPrimaryBlue
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = MoonPrimaryBlue,
                activeTrackColor = MoonPrimaryBlue,
                inactiveTrackColor = MoonSurface
            )
        )
    }
}

/**
 * Determines Phone vs Tablet layout strictly from actual available viewport dimensions.
 */
@Composable
fun AdaptiveViewportBox(
    modifier: Modifier = Modifier,
    content: @Composable (isTablet: Boolean, isLandscape: Boolean, maxWidth: Dp, maxHeight: Dp) -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val minDim = if (maxWidth < maxHeight) maxWidth else maxHeight
        val isTablet = minDim >= 580.dp || maxWidth >= 820.dp
        val isLandscape = maxWidth > maxHeight
        content(isTablet, isLandscape, maxWidth, maxHeight)
    }
}
