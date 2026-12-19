package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.Formatters
import com.example.model.StatusIndicator
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.StudioBrandStyle

object StudioRoutes {
    const val DASHBOARD = "dashboard"
    const val CONTENT = "content"
    const val ANALYTICS = "analytics"
    const val COMMUNITY = "community"
    const val EARN = "earn"
    const val CHANNEL_VIEWER = "channel_viewer"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val studio = LocalStudioColors.current
    val pullState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = pullState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
                containerColor = studio.cardBackground,
                color = studio.crimson
            )
        },
        modifier = modifier,
        content = content
    )
}

@Composable
fun StudioTopBar(
    brandTitle: String,
    avatarUrl: String,
    editMode: Boolean,
    showSearchAction: Boolean = false,
    isSearchActive: Boolean = false,
    onSearchClick: () -> Unit = {},
    onEditBrandTitle: () -> Unit,
    onToggleEditMode: () -> Unit,
    onNotificationsClick: () -> Unit,
    onThemeToggleClick: () -> Unit,
    onChannelViewerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val actionBtnModifier = if (showSearchAction) Modifier.width(42.dp).height(48.dp) else Modifier
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(studio.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = if (showSearchAction) 10.dp else 14.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_header_logo),
                contentDescription = brandTitle,
                modifier = Modifier.size(if (showSearchAction) 32.dp else 34.dp),
                contentScale = ContentScale.Fit
            )
            Text(
                text = brandTitle,
                style = StudioBrandStyle,
                color = if (editMode) studio.crimson else studio.textPrimary,
                modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditBrandTitle) else Modifier)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            IconButton(
                onClick = onToggleEditMode,
                modifier = actionBtnModifier.testTag("edit_mode_button")
            ) {
                Icon(
                    imageVector = if (editMode) Icons.Filled.AddCircle else Icons.Outlined.AddCircleOutline,
                    contentDescription = stringResource(R.string.cd_edit_mode),
                    tint = if (editMode) studio.crimson else studio.textPrimary
                )
            }

            if (showSearchAction) {
                IconButton(
                    onClick = onSearchClick,
                    modifier = actionBtnModifier.testTag("top_bar_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search videos",
                        tint = if (isSearchActive) studio.crimson else studio.textPrimary
                    )
                }
            }

            Box {
                IconButton(
                    onClick = onNotificationsClick,
                    modifier = actionBtnModifier.testTag("notifications_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = stringResource(R.string.cd_notifications),
                        tint = studio.textPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = if (showSearchAction) (-8).dp else (-10).dp, y = 10.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(studio.crimson)
                        .border(1.5.dp, studio.background, CircleShape)
                )
            }

            IconButton(
                onClick = onThemeToggleClick,
                modifier = actionBtnModifier.testTag("theme_toggle_button")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_header_ai),
                    contentDescription = stringResource(R.string.cd_theme_toggle),
                    modifier = Modifier.size(25.dp),
                    contentScale = ContentScale.Fit
                )
            }

            Box(
                modifier = Modifier
                    .size(if (showSearchAction) 40.dp else 44.dp)
                    .testTag("channel_avatar_button")
                    .clip(CircleShape)
                    .clickable(onClick = onChannelViewerClick),
                contentAlignment = Alignment.Center
            ) {
                ChannelAvatar(
                    url = avatarUrl,
                    size = 28.dp,
                    contentDescription = stringResource(R.string.cd_channel_viewer)
                )
            }
        }
    }
}

@Composable
fun ChannelAvatar(
    url: String,
    size: Dp,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    if (url.isNotBlank()) {
        AsyncImage(
            model = url,
            contentDescription = contentDescription,
            placeholder = painterResource(id = R.drawable.img_default_avatar_1796773699196),
            error = painterResource(id = R.drawable.img_default_avatar_1796773699196),
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.img_default_avatar_1796773699196),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
        )
    }
}

@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val studio = LocalStudioColors.current
    val cardShape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (studio.isDark) 4.dp else 6.dp,
                shape = cardShape,
                clip = false,
                ambientColor = if (studio.isDark) Color.Black else Color(0x38000000),
                spotColor = if (studio.isDark) Color.Black else Color(0x2E000000)
            )
            .then(
                if (onClick != null) Modifier.clip(cardShape).clickable(onClick = onClick) else Modifier
            ),
        shape = cardShape,
        color = studio.cardBackground,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(0.75.dp, studio.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun StatusBadge(
    status: StatusIndicator,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val desc = when (status) {
        StatusIndicator.UP -> "Trending up, tap to change"
        StatusIndicator.CHECK -> "Normal range, tap to change"
        StatusIndicator.DOWN -> "Trending down, tap to change"
    }
    Box(
        modifier = modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center
    ) {
        when (status) {
            StatusIndicator.UP -> {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(studio.emerald),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ArrowUpward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            StatusIndicator.CHECK -> {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .border(2.dp, studio.emerald, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = studio.emerald,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            StatusIndicator.DOWN -> {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(studio.neutralGrey),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ArrowDownward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MonetizationDollarIcon(
    tint: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val semanticsModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }
    Canvas(modifier = semanticsModifier) {
        val w = size.width
        val h = size.height
        val strokePx = 1.35.dp.toPx()
        val leftX = w * 0.29f
        val rightX = w * 0.71f
        val centerX = w * 0.50f
        val topBarY = h * 0.24f
        val midBarY = h * 0.50f
        val bottomBarY = h * 0.76f

        // Top and bottom vertical ticks
        drawLine(
            color = tint,
            start = Offset(centerX, h * 0.11f),
            end = Offset(centerX, topBarY),
            strokeWidth = strokePx,
            cap = StrokeCap.Butt
        )
        drawLine(
            color = tint,
            start = Offset(centerX, bottomBarY),
            end = Offset(centerX, h * 0.89f),
            strokeWidth = strokePx,
            cap = StrokeCap.Butt
        )

        // Angular geometric S outline matching YouTube Studio monetization icon
        val sPath = Path().apply {
            moveTo(rightX, topBarY)
            lineTo(leftX, topBarY)
            lineTo(leftX, midBarY)
            lineTo(rightX, midBarY)
            lineTo(rightX, bottomBarY)
            lineTo(leftX, bottomBarY)
        }
        drawPath(
            path = sPath,
            color = tint,
            style = Stroke(
                width = strokePx,
                cap = StrokeCap.Square,
                join = StrokeJoin.Miter
            )
        )
    }
}

@Composable
fun VideoThumbnailBox(
    thumbUrl: String,
    durationSeconds: Int,
    width: Dp,
    height: Dp,
    cornerRadius: Dp = 8.dp,
    showDurationBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(width = width, height = height)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFD97706), Color(0xFF7C2D12))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (thumbUrl.isNotBlank()) {
            AsyncImage(
                model = thumbUrl,
                contentDescription = "Video thumbnail",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(28.dp)
            )
        }

        if (showDurationBadge && durationSeconds > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.8f))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = Formatters.formatDuration(durationSeconds),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun AnalyticsNavIcon(
    selected: Boolean,
    tint: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val semanticsMod = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Canvas(
        modifier = modifier
            .size(22.dp)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .then(semanticsMod)
    ) {
        val w = size.width
        val h = size.height
        val boxLeft = w * 0.08f
        val boxTop = h * 0.08f
        val boxSize = Size(w * 0.84f, h * 0.84f)
        val corner = CornerRadius(w * 0.16f, w * 0.16f)

        val barWidth = w * 0.095f
        val bottomY = h * 0.72f
        val leftBarX = w * 0.255f
        val leftBarTop = h * 0.40f
        val midBarX = w * 0.50f - barWidth / 2f
        val midBarTop = h * 0.26f
        val rightBarX = w * 0.745f - barWidth
        val rightBarTop = h * 0.53f

        if (selected) {
            drawRoundRect(
                color = tint,
                topLeft = Offset(boxLeft, boxTop),
                size = boxSize,
                cornerRadius = corner,
                style = Fill
            )
            // Three continuous solid bars (no gap in the middle bar)
            drawRect(
                color = Color.Transparent,
                topLeft = Offset(leftBarX, leftBarTop),
                size = Size(barWidth, bottomY - leftBarTop),
                blendMode = BlendMode.Clear
            )
            drawRect(
                color = Color.Transparent,
                topLeft = Offset(midBarX, midBarTop),
                size = Size(barWidth, bottomY - midBarTop),
                blendMode = BlendMode.Clear
            )
            drawRect(
                color = Color.Transparent,
                topLeft = Offset(rightBarX, rightBarTop),
                size = Size(barWidth, bottomY - rightBarTop),
                blendMode = BlendMode.Clear
            )
        } else {
            drawRoundRect(
                color = tint,
                topLeft = Offset(boxLeft, boxTop),
                size = boxSize,
                cornerRadius = corner,
                style = Stroke(width = 1.65.dp.toPx())
            )
            drawRect(
                color = tint,
                topLeft = Offset(leftBarX, leftBarTop),
                size = Size(barWidth, bottomY - leftBarTop)
            )
            drawRect(
                color = tint,
                topLeft = Offset(midBarX, midBarTop),
                size = Size(barWidth, bottomY - midBarTop)
            )
            drawRect(
                color = tint,
                topLeft = Offset(rightBarX, rightBarTop),
                size = Size(barWidth, bottomY - rightBarTop)
            )
        }
    }
}

@Composable
fun CommunityNavIcon(
    selected: Boolean,
    tint: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val semanticsMod = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Canvas(
        modifier = modifier
            .size(24.dp)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .then(semanticsMod)
    ) {
        val w = size.width
        val h = size.height
        val strokePx = 1.5.dp.toPx()

        val centerHeadCenter = Offset(w * 0.50f, h * 0.34f)
        val centerHeadRadius = w * 0.135f
        val centerTorso = Path().apply {
            moveTo(w * 0.25f, h * 0.82f)
            lineTo(w * 0.25f, h * 0.69f)
            cubicTo(w * 0.25f, h * 0.56f, w * 0.36f, h * 0.53f, w * 0.50f, h * 0.53f)
            cubicTo(w * 0.64f, h * 0.53f, w * 0.75f, h * 0.56f, w * 0.75f, h * 0.69f)
            lineTo(w * 0.75f, h * 0.82f)
            close()
        }

        val leftHeadCenter = Offset(w * 0.20f, h * 0.41f)
        val sideHeadRadius = w * 0.10f
        val leftTorso = Path().apply {
            moveTo(w * 0.04f, h * 0.78f)
            lineTo(w * 0.04f, h * 0.69f)
            cubicTo(w * 0.04f, h * 0.59f, w * 0.12f, h * 0.56f, w * 0.21f, h * 0.56f)
            cubicTo(w * 0.26f, h * 0.56f, w * 0.30f, h * 0.57f, w * 0.33f, h * 0.60f)
            lineTo(w * 0.33f, h * 0.78f)
            close()
        }
        val leftShoulderLine = Path().apply {
            moveTo(w * 0.04f, h * 0.78f)
            lineTo(w * 0.04f, h * 0.69f)
            cubicTo(w * 0.04f, h * 0.59f, w * 0.12f, h * 0.56f, w * 0.21f, h * 0.56f)
            cubicTo(w * 0.25f, h * 0.56f, w * 0.28f, h * 0.57f, w * 0.30f, h * 0.59f)
        }

        val rightHeadCenter = Offset(w * 0.80f, h * 0.41f)
        val rightTorso = Path().apply {
            moveTo(w * 0.96f, h * 0.78f)
            lineTo(w * 0.96f, h * 0.69f)
            cubicTo(w * 0.96f, h * 0.59f, w * 0.88f, h * 0.56f, w * 0.79f, h * 0.56f)
            cubicTo(w * 0.74f, h * 0.56f, w * 0.70f, h * 0.57f, w * 0.67f, h * 0.60f)
            lineTo(w * 0.67f, h * 0.78f)
            close()
        }
        val rightShoulderLine = Path().apply {
            moveTo(w * 0.96f, h * 0.78f)
            lineTo(w * 0.96f, h * 0.69f)
            cubicTo(w * 0.96f, h * 0.59f, w * 0.88f, h * 0.56f, w * 0.79f, h * 0.56f)
            cubicTo(w * 0.75f, h * 0.56f, w * 0.72f, h * 0.57f, w * 0.70f, h * 0.59f)
        }

        if (selected) {
            // Side people in background
            drawCircle(color = tint, radius = sideHeadRadius, center = leftHeadCenter)
            drawPath(path = leftTorso, color = tint, style = Fill)
            drawCircle(color = tint, radius = sideHeadRadius, center = rightHeadCenter)
            drawPath(path = rightTorso, color = tint, style = Fill)

            // Crisp separation halo around foreground center person
            drawCircle(
                color = Color.Transparent,
                radius = centerHeadRadius + 1.2.dp.toPx(),
                center = centerHeadCenter,
                blendMode = BlendMode.Clear
            )
            drawPath(
                path = centerTorso,
                color = Color.Transparent,
                style = Stroke(width = 2.4.dp.toPx(), join = StrokeJoin.Round),
                blendMode = BlendMode.Clear
            )
            drawPath(path = centerTorso, color = Color.Transparent, style = Fill, blendMode = BlendMode.Clear)

            // Foreground center person filled
            drawCircle(color = tint, radius = centerHeadRadius, center = centerHeadCenter)
            drawPath(path = centerTorso, color = tint, style = Fill)
        } else {
            // Left and right background people in crisp outline
            drawCircle(
                color = tint,
                radius = sideHeadRadius,
                center = leftHeadCenter,
                style = Stroke(width = strokePx)
            )
            drawPath(
                path = leftShoulderLine,
                color = tint,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawCircle(
                color = tint,
                radius = sideHeadRadius,
                center = rightHeadCenter,
                style = Stroke(width = strokePx)
            )
            drawPath(
                path = rightShoulderLine,
                color = tint,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Clear center interior before drawing center person so side curves never bleed in
            drawCircle(
                color = Color.Transparent,
                radius = centerHeadRadius,
                center = centerHeadCenter,
                blendMode = BlendMode.Clear
            )
            drawPath(path = centerTorso, color = Color.Transparent, style = Fill, blendMode = BlendMode.Clear)

            // Foreground center person in crisp outline
            drawCircle(
                color = tint,
                radius = centerHeadRadius,
                center = centerHeadCenter,
                style = Stroke(width = strokePx)
            )
            drawPath(
                path = centerTorso,
                color = tint,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
fun StudioBottomNavBar(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    val studio = LocalStudioColors.current
    val items = listOf(
        StudioRoutes.DASHBOARD to stringResource(R.string.nav_dashboard),
        StudioRoutes.CONTENT to stringResource(R.string.nav_content),
        StudioRoutes.ANALYTICS to stringResource(R.string.nav_analytics),
        StudioRoutes.COMMUNITY to stringResource(R.string.nav_community),
        StudioRoutes.EARN to stringResource(R.string.nav_earn)
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = studio.cardBorder, thickness = 1.dp)
        NavigationBar(
            containerColor = studio.background,
            contentColor = studio.textPrimary,
            tonalElevation = 0.dp
        ) {
            items.forEach { (route, label) ->
                val selected = currentRoute == route
                val iconTint = if (selected) studio.textPrimary else studio.textMuted
                NavigationBarItem(
                    selected = selected,
                    onClick = { onNavigate(route) },
                    modifier = Modifier.testTag("nav_$route"),
                    icon = {
                        when (route) {
                            StudioRoutes.ANALYTICS -> AnalyticsNavIcon(
                                selected = selected,
                                tint = iconTint,
                                contentDescription = label
                            )
                            StudioRoutes.COMMUNITY -> CommunityNavIcon(
                                selected = selected,
                                tint = iconTint,
                                contentDescription = label
                            )
                            StudioRoutes.DASHBOARD -> Icon(
                                imageVector = if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard,
                                contentDescription = label
                            )
                            StudioRoutes.CONTENT -> Icon(
                                imageVector = if (selected) Icons.Filled.VideoLibrary else Icons.Outlined.VideoLibrary,
                                contentDescription = label
                            )
                            else -> Icon(
                                imageVector = if (selected) Icons.Filled.MonetizationOn else Icons.Outlined.MonetizationOn,
                                contentDescription = label
                            )
                        }
                    },
                    label = {
                        Text(
                            text = label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = studio.textPrimary,
                        selectedTextColor = studio.textPrimary,
                        indicatorColor = Color.Transparent,
                        unselectedIconColor = studio.textMuted,
                        unselectedTextColor = studio.textMuted
                    )
                )
            }
        }
    }
}

@Composable
fun EditValueDialog(
    title: String,
    initialValue: String,
    isNumeric: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(initialValue) { mutableStateOf(initialValue) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val textToolbar = LocalTextToolbar.current

    val cleanupAndDismiss = {
        runCatching { textToolbar.hide() }
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onDismiss()
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { textToolbar.hide() }
            keyboardController?.hide()
        }
    }

    AlertDialog(
        onDismissRequest = cleanupAndDismiss,
        title = { Text(text = "Edit $title") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text(title) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (isNumeric) KeyboardType.Decimal else KeyboardType.Text
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_value_input")
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(text)
                    cleanupAndDismiss()
                },
                modifier = Modifier.testTag("edit_value_save")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = cleanupAndDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    channelTitle: String,
    onDismiss: () -> Unit
) {
    val studio = LocalStudioColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = studio.cardBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = null,
                    tint = studio.crimson
                )
                Text(
                    text = "Studio Notifications",
                    style = MaterialTheme.typography.titleLarge,
                    color = studio.textPrimary
                )
            }
            HorizontalDivider(color = studio.cardBorder)

            NotificationRow(
                title = "Weekly analytics recap is ready",
                subtitle = "Review how $channelTitle performed over the last 7 days.",
                time = "2h ago"
            )
            NotificationRow(
                title = "Comment milestone",
                subtitle = "New audience engagement on your latest upload.",
                time = "1d ago"
            )
            NotificationRow(
                title = "Channel Viewer available",
                subtitle = "Tap your top-right avatar anytime to load a public channel.",
                time = "Tip"
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun NotificationRow(title: String, subtitle: String, time: String) {
    val studio = LocalStudioColors.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = studio.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = time,
                style = MaterialTheme.typography.bodySmall,
                color = studio.textMuted
            )
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = studio.textMuted
        )
    }
}

@Composable
fun rememberStudioShimmerBrush(): Brush {
    val studio = LocalStudioColors.current
    val transition = rememberInfiniteTransition(label = "studio_shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val baseColor = if (studio.isDark) Color(0xFF282A2F) else Color(0xFFECEEF1)
    val highlightColor = if (studio.isDark) Color(0xFF363940) else Color(0xFFFAFAFC)
    return Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(translateAnim, 0f),
        end = Offset(translateAnim + 350f, 150f)
    )
}

@Composable
fun SkeletonBox(
    brush: Brush,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(6.dp)
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}

@Composable
fun DashboardRefreshSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberStudioShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SkeletonBox(brush = brush, shape = CircleShape, modifier = Modifier.size(72.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.55f).height(16.dp))
                SkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.38f).height(26.dp))
                SkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.45f).height(12.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SkeletonBox(brush = brush, modifier = Modifier.width(160.dp).height(20.dp))
            SkeletonBox(brush = brush, modifier = Modifier.width(80.dp).height(12.dp))
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    repeat(2) {
                        StudioCard(modifier = Modifier.weight(1f)) {
                            SkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.65f).height(12.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            SkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.5f).height(20.dp))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
        SkeletonBox(brush = brush, modifier = Modifier.width(210.dp).height(20.dp))

        repeat(2) { idx ->
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SkeletonBox(
                        brush = brush,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.width(100.dp).height(56.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.9f).height(14.dp))
                        SkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.5f).height(12.dp))
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    repeat(4) {
                        SkeletonBox(brush = brush, modifier = Modifier.width(42.dp).height(14.dp))
                    }
                }
                if (idx == 0) {
                    Spacer(modifier = Modifier.height(14.dp))
                    repeat(3) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SkeletonBox(brush = brush, modifier = Modifier.width(140.dp).height(13.dp))
                            SkeletonBox(brush = brush, modifier = Modifier.width(56.dp).height(13.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContentRefreshSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberStudioShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        repeat(5) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                SkeletonBox(
                    brush = brush,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.width(140.dp).height(79.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.92f).height(14.dp))
                    SkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.68f).height(14.dp))
                    SkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.55f).height(12.dp))
                    SkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.45f).height(12.dp))
                }
            }
        }
    }
}

@Composable
fun AnalyticsRefreshSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberStudioShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StudioCard {
            SkeletonBox(brush = brush, modifier = Modifier.width(90.dp).height(12.dp))
            Spacer(modifier = Modifier.height(8.dp))
            SkeletonBox(brush = brush, modifier = Modifier.width(120.dp).height(28.dp))
            Spacer(modifier = Modifier.height(6.dp))
            SkeletonBox(brush = brush, modifier = Modifier.width(150.dp).height(12.dp))
            Spacer(modifier = Modifier.height(14.dp))
            SkeletonBox(
                brush = brush,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().height(130.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SkeletonBox(brush = brush, modifier = Modifier.width(50.dp).height(10.dp))
                SkeletonBox(brush = brush, modifier = Modifier.width(50.dp).height(10.dp))
            }
        }

        StudioCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonBox(brush = brush, modifier = Modifier.width(190.dp).height(18.dp))
                SkeletonBox(brush = brush, shape = RoundedCornerShape(8.dp), modifier = Modifier.size(32.dp))
            }
        }

        StudioCard {
            SkeletonBox(brush = brush, modifier = Modifier.width(120.dp).height(20.dp))
            Spacer(modifier = Modifier.height(6.dp))
            SkeletonBox(brush = brush, modifier = Modifier.width(130.dp).height(12.dp))
            Spacer(modifier = Modifier.height(14.dp))
            repeat(3) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SkeletonBox(brush = brush, shape = RoundedCornerShape(6.dp), modifier = Modifier.width(88.dp).height(50.dp))
                    SkeletonBox(brush = brush, modifier = Modifier.weight(1f).height(14.dp))
                    SkeletonBox(brush = brush, modifier = Modifier.width(42.dp).height(14.dp))
                }
            }
        }
    }
}

@Composable
fun CommunityRefreshSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberStudioShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            repeat(2) {
                StudioCard(modifier = Modifier.weight(1f)) {
                    SkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.65f).height(12.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    SkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.45f).height(22.dp))
                }
            }
        }
        SkeletonBox(brush = brush, modifier = Modifier.width(150.dp).height(11.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SkeletonBox(brush = brush, modifier = Modifier.width(110.dp).height(20.dp))
            SkeletonBox(brush = brush, shape = RoundedCornerShape(20.dp), modifier = Modifier.width(72.dp).height(30.dp))
        }
        StudioCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonBox(brush = brush, modifier = Modifier.weight(1f).height(16.dp))
                Spacer(modifier = Modifier.width(12.dp))
                SkeletonBox(brush = brush, shape = RoundedCornerShape(4.dp), modifier = Modifier.width(64.dp).height(36.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            repeat(2) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SkeletonBox(brush = brush, shape = CircleShape, modifier = Modifier.size(34.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.55f).height(12.dp))
                        SkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.95f).height(14.dp))
                        SkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.75f).height(14.dp))
                    }
                }
            }
        }
        SkeletonBox(brush = brush, modifier = Modifier.width(180.dp).height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(2) {
                StudioCard(modifier = Modifier.width(156.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SkeletonBox(brush = brush, shape = CircleShape, modifier = Modifier.size(52.dp))
                        SkeletonBox(brush = brush, modifier = Modifier.width(90.dp).height(14.dp))
                        SkeletonBox(brush = brush, modifier = Modifier.width(70.dp).height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun EarnRefreshSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberStudioShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SkeletonBox(brush = brush, modifier = Modifier.width(90.dp).height(30.dp))
        StudioCard {
            SkeletonBox(brush = brush, modifier = Modifier.width(140.dp).height(16.dp))
            Spacer(modifier = Modifier.height(6.dp))
            SkeletonBox(brush = brush, modifier = Modifier.width(210.dp).height(12.dp))
            Spacer(modifier = Modifier.height(14.dp))
            SkeletonBox(brush = brush, modifier = Modifier.width(100.dp).height(24.dp))
            Spacer(modifier = Modifier.height(12.dp))
            SkeletonBox(brush = brush, shape = RoundedCornerShape(4.dp), modifier = Modifier.fillMaxWidth().height(8.dp))
        }
        SkeletonBox(brush = brush, modifier = Modifier.width(170.dp).height(20.dp))
        repeat(4) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SkeletonBox(brush = brush, shape = CircleShape, modifier = Modifier.size(24.dp))
                SkeletonBox(brush = brush, modifier = Modifier.weight(1f).height(16.dp))
            }
        }
    }
}
