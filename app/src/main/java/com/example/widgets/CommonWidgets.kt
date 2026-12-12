package com.example.widgets

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.models.AppLanguage
import com.example.models.Difficulty
import com.example.models.SubjectId
import com.example.ui.theme.AccentCrimson
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentRoyalPlum
import com.example.ui.theme.AccentSaffron
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.MarkedAmber
import com.example.ui.theme.PalashTerracottaLight
import com.example.ui.theme.SalEmeraldLight
import com.example.ui.theme.WrongRed

/**
 * Single source of truth for identical Block (card/tile) and Button geometry across every screen.
 */
object AppDesignTokens {
    val BlockCornerRadius: Dp = 18.dp
    val BlockShape = RoundedCornerShape(18.dp)
    val BlockBorderWidth: Dp = 1.dp
    val BlockPadding: Dp = 16.dp
    val BlockSpacing: Dp = 12.dp

    val GridTileHeight: Dp = 132.dp
    val CompactBlockHeight: Dp = 60.dp
    val CompactStatHeight: Dp = 68.dp
    val MetricTileHeight: Dp = 74.dp
    val FeatureBannerHeight: Dp = 84.dp

    val IconBadgeSize: Dp = 44.dp
    val IconBadgeSmallSize: Dp = 36.dp
    val IconBadgeShape = RoundedCornerShape(12.dp)
    val IconBadgeSmallShape = RoundedCornerShape(10.dp)
    val IconSize: Dp = 22.dp

    val ButtonHeight: Dp = 48.dp
    val ButtonCornerRadius: Dp = 14.dp
    val ButtonShape = RoundedCornerShape(14.dp)
    val ButtonIconSize: Dp = 18.dp
    val ButtonIconSpacing: Dp = 6.dp
    val ButtonContentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)

    val OptionBlockShape = RoundedCornerShape(14.dp)
    val OptionMinHeight: Dp = 58.dp
}

/**
 * Computes a refined, opaque, theme-aware tonal fill color for any block from its semantic
 * [accentColor], preserving crisp WCAG AA contrast in both Light and Dark themes.
 */
@Composable
fun blockFillColor(
    accentColor: Color,
    intensity: Float = 0.13f
): Color {
    val baseSurface = MaterialTheme.colorScheme.surfaceContainerLowest
    val isDark = baseSurface.luminance() < 0.5f
    val blendFraction = if (isDark) (intensity * 1.5f).coerceAtMost(0.28f) else intensity.coerceAtMost(0.19f)
    return accentColor.copy(alpha = blendFraction).compositeOver(baseSurface)
}

/**
 * Computes a crisp matching border color for a semantically tinted block.
 */
@Composable
fun blockBorderColor(
    accentColor: Color,
    alpha: Float = 0.34f
): Color {
    val isDark = MaterialTheme.colorScheme.surfaceContainerLowest.luminance() < 0.5f
    return accentColor.copy(alpha = if (isDark) (alpha * 1.25f).coerceAtMost(0.48f) else alpha)
}

/**
 * Semantic category accent color for every Jharkhand GK subject.
 */
fun subjectAccentColor(subjectId: SubjectId): Color = when (subjectId) {
    SubjectId.HISTORY -> AccentCrimson
    SubjectId.GEOGRAPHY -> SalEmeraldLight
    SubjectId.POLITY -> AccentIndigo
    SubjectId.ECONOMY -> AccentSaffron
    SubjectId.CULTURE -> AccentRoyalPlum
    SubjectId.DISTRICTS -> AccentTeal
    SubjectId.CURRENT_AFFAIRS -> PalashTerracottaLight
    SubjectId.PYQ -> Color(0xFF5D4037)
}

/**
 * Identical Block container used across all screens for cards, list rows, and section containers.
 * When [accentColor] is provided, automatically fills the block with a matching contextual tint.
 */
@Composable
fun AppBlockSurface(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    fillIntensity: Float = 0.11f,
    containerColor: Color = accentColor?.let { blockFillColor(it, fillIntensity) }
        ?: MaterialTheme.colorScheme.surfaceContainerLowest,
    borderColor: Color = accentColor?.let { blockBorderColor(it) }
        ?: MaterialTheme.colorScheme.outlineVariant,
    tonalElevation: Dp = 1.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(AppDesignTokens.BlockPadding),
    content: @Composable ColumnScope.() -> Unit
) {
    val clickableModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }
    Surface(
        modifier = clickableModifier.fillMaxWidth(),
        shape = AppDesignTokens.BlockShape,
        color = containerColor,
        tonalElevation = tonalElevation,
        border = BorderStroke(AppDesignTokens.BlockBorderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Uniform rounded-square icon badge used identically inside every block and tile.
 */
@Composable
fun AppIconBadge(
    icon: ImageVector,
    contentDescription: String?,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = AppDesignTokens.IconBadgeSize,
    iconSize: Dp = AppDesignTokens.IconSize,
    filled: Boolean = false
) {
    val bgColor = if (filled) accentColor else accentColor.copy(alpha = 0.18f)
    val tintColor = if (filled) Color.White else accentColor
    val shape = if (size <= AppDesignTokens.IconBadgeSmallSize) {
        AppDesignTokens.IconBadgeSmallShape
    } else {
        AppDesignTokens.IconBadgeShape
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tintColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Identical fixed-height 2-column grid block used across dashboard sections, quick actions, and subjects.
 */
@Composable
fun AppGridBlockTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = blockFillColor(accentColor, intensity = 0.14f),
    borderColor: Color = blockBorderColor(accentColor, alpha = 0.36f),
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    subtitleMaxLines: Int = 1
) {
    Surface(
        modifier = modifier
            .height(AppDesignTokens.GridTileHeight)
            .clickable(onClick = onClick),
        shape = AppDesignTokens.BlockShape,
        color = containerColor,
        tonalElevation = 1.dp,
        border = BorderStroke(AppDesignTokens.BlockBorderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            AppIconBadge(
                icon = icon,
                contentDescription = title,
                accentColor = accentColor
            )
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = if (subtitleMaxLines > 1) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleColor,
                    maxLines = subtitleMaxLines,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Identical fixed-height compact 2-column shortcut block (e.g., Bookmarks & History).
 */
@Composable
fun AppCompactBlockTile(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = blockFillColor(accentColor, intensity = 0.14f),
    borderColor: Color = blockBorderColor(accentColor, alpha = 0.36f)
) {
    Surface(
        modifier = modifier
            .height(AppDesignTokens.CompactBlockHeight)
            .clickable(onClick = onClick),
        shape = AppDesignTokens.BlockShape,
        color = containerColor,
        tonalElevation = 1.dp,
        border = BorderStroke(AppDesignTokens.BlockBorderWidth, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconBadge(
                icon = icon,
                contentDescription = title,
                accentColor = accentColor,
                size = AppDesignTokens.IconBadgeSmallSize,
                iconSize = 18.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Identical fixed-height full-width feature banner/menu block (84dp height, 18dp radius, 44dp icon badge).
 */
@Composable
fun AppFeatureBannerBlock(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: ImageVector? = null,
    filledBadge: Boolean = false,
    containerColor: Color = blockFillColor(accentColor, intensity = 0.13f),
    borderColor: Color = blockBorderColor(accentColor, alpha = 0.34f),
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trailingTint: Color = subtitleColor
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(AppDesignTokens.FeatureBannerHeight)
            .clickable(onClick = onClick),
        shape = AppDesignTokens.BlockShape,
        color = containerColor,
        tonalElevation = 1.dp,
        border = BorderStroke(AppDesignTokens.BlockBorderWidth, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconBadge(
                icon = icon,
                contentDescription = title,
                accentColor = accentColor,
                filled = filledBadge
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = trailingTint
                )
            }
        }
    }
}

/**
 * Identical primary filled action button (48dp height, 14dp radius, uniform icon & bold label).
 */
@Composable
fun AppPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier.height(AppDesignTokens.ButtonHeight),
        shape = AppDesignTokens.ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        contentPadding = AppDesignTokens.ButtonContentPadding
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(AppDesignTokens.ButtonIconSize),
                strokeWidth = 2.dp,
                color = contentColor
            )
            Spacer(modifier = Modifier.width(AppDesignTokens.ButtonIconSpacing))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(AppDesignTokens.ButtonIconSize)
            )
            Spacer(modifier = Modifier.width(AppDesignTokens.ButtonIconSpacing))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (trailingIcon != null) {
            Spacer(modifier = Modifier.width(AppDesignTokens.ButtonIconSpacing))
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                modifier = Modifier.size(AppDesignTokens.ButtonIconSize)
            )
        }
    }
}

/**
 * Identical secondary outlined action button (48dp height, 14dp radius, crisp border & bold label).
 */
@Composable
fun AppSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true,
    iconTint: Color? = null
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val borderColor = if (enabled) {
        activeColor.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(AppDesignTokens.ButtonHeight),
        shape = AppDesignTokens.ButtonShape,
        border = BorderStroke(1.25.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = activeColor),
        contentPadding = AppDesignTokens.ButtonContentPadding
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (enabled) (iconTint ?: activeColor) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                modifier = Modifier.size(AppDesignTokens.ButtonIconSize)
            )
            Spacer(modifier = Modifier.width(AppDesignTokens.ButtonIconSpacing))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (trailingIcon != null) {
            Spacer(modifier = Modifier.width(AppDesignTokens.ButtonIconSpacing))
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                modifier = Modifier.size(AppDesignTokens.ButtonIconSize)
            )
        }
    }
}

fun subjectIconFor(subjectId: SubjectId): ImageVector = when (subjectId) {
    SubjectId.HISTORY -> Icons.Filled.HistoryEdu
    SubjectId.GEOGRAPHY -> Icons.Filled.Terrain
    SubjectId.POLITY -> Icons.Filled.AccountBalance
    SubjectId.ECONOMY -> Icons.Filled.Factory
    SubjectId.CULTURE -> Icons.Filled.Palette
    SubjectId.DISTRICTS -> Icons.Filled.Map
    SubjectId.CURRENT_AFFAIRS -> Icons.Filled.Newspaper
    SubjectId.PYQ -> Icons.AutoMirrored.Filled.MenuBook
}

@Composable
fun SectionHeaderRow(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                shape = AppDesignTokens.ButtonShape
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun LanguageSelectorPill(
    current: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        AppLanguage.BILINGUAL to "हिं + EN",
        AppLanguage.HINDI to "हिन्दी",
        AppLanguage.ENGLISH to "English"
    )
    Surface(
        modifier = modifier,
        shape = AppDesignTokens.ButtonShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(AppDesignTokens.BlockBorderWidth, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            options.forEach { (lang, label) ->
                val selected = current == lang
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                        )
                        .clickable { onSelect(lang) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("lang_pill_${lang.key}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ScoreGaugeRing(
    percentage: Int,
    label: String,
    size: Dp = 148.dp,
    modifier: Modifier = Modifier
) {
    val clamped = percentage.coerceIn(0, 100)
    val animatedSweep by animateFloatAsState(
        targetValue = (clamped / 100f) * 360f,
        animationSpec = tween(durationMillis = 850),
        label = "score_gauge_sweep"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val progressColor = when {
        clamped >= 70 -> CorrectGreen
        clamped >= 45 -> MarkedAmber
        else -> WrongRed
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                style = stroke
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clamped%",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DifficultyBadge(
    difficulty: Difficulty,
    modifier: Modifier = Modifier
) {
    val (bg, fg, label) = when (difficulty) {
        Difficulty.EASY -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            "Easy"
        )
        Difficulty.MEDIUM -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            "Medium"
        )
        Difficulty.HARD -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            "Hard"
        )
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    description: String,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(AppDesignTokens.BlockShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (ctaLabel != null && onCtaClick != null) {
            Spacer(modifier = Modifier.height(20.dp))
            AppPrimaryButton(
                text = ctaLabel,
                onClick = onCtaClick,
                modifier = Modifier.fillMaxWidth(0.7f)
            )
        }
    }
}

@Composable
fun MetricChipTile(
    icon: ImageVector,
    value: String,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    containerColor: Color = blockFillColor(accentColor, intensity = 0.14f),
    borderColor: Color = blockBorderColor(accentColor, alpha = 0.36f)
) {
    Surface(
        modifier = modifier.height(AppDesignTokens.MetricTileHeight),
        shape = AppDesignTokens.BlockShape,
        color = containerColor,
        tonalElevation = 1.dp,
        border = BorderStroke(AppDesignTokens.BlockBorderWidth, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconBadge(
                icon = icon,
                contentDescription = label,
                accentColor = accentColor,
                size = AppDesignTokens.IconBadgeSmallSize,
                iconSize = 18.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
