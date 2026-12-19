package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.Formatters
import com.example.model.StatusIndicator
import com.example.model.StudioState
import com.example.model.VideoItem
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.DashboardRefreshSkeleton
import com.example.ui.components.EditValueDialog
import com.example.ui.components.MonetizationDollarIcon
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioPullToRefreshBox
import com.example.ui.components.VideoThumbnailBox
import com.example.ui.theme.LocalStudioColors
import com.example.viewmodel.DashboardMetricField
import com.example.viewmodel.StudioViewModel
import com.example.viewmodel.VideoRowField

private sealed interface ActiveEditPrompt {
    data class ChannelMetric(val field: DashboardMetricField, val label: String, val current: String, val isNumeric: Boolean) : ActiveEditPrompt
    data class VideoMetric(val videoId: String, val field: VideoRowField, val label: String, val current: String) : ActiveEditPrompt
    data class VideoTitle(val videoId: String, val current: String) : ActiveEditPrompt
    data class VideoTimeLabel(val videoId: String, val current: String) : ActiveEditPrompt
    data class VideoRankLabel(val videoId: String, val current: String) : ActiveEditPrompt
    data class CustomText(val key: String, val label: String, val current: String) : ActiveEditPrompt
}

@Composable
fun DashboardScreen(
    state: StudioState,
    viewModel: StudioViewModel,
    onOpenChannelViewer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val context = LocalContext.current
    val channel = state.channel
    val expandedState = remember(channel.videos) {
        mutableStateMapOf<String, Boolean>().apply {
            channel.videos.firstOrNull()?.let { put(it.id, true) }
        }
    }
    var activeEdit by remember { mutableStateOf<ActiveEditPrompt?>(null) }
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    val rankedIds = remember(channel.videos) {
        channel.videos.sortedByDescending { it.views }.mapIndexed { index, v -> v.id to (index + 1) }.toMap()
    }
    val latestVideos = remember(channel.videos) { channel.videos.take(10) }

    StudioPullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.refreshStudioData() },
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            if (isRefreshing) {
                DashboardRefreshSkeleton(modifier = Modifier.widthIn(max = 600.dp))
            } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .testTag("dashboard_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            // Channel Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ChannelAvatar(
                        url = channel.thumbUrl,
                        size = 72.dp,
                        contentDescription = channel.title,
                        modifier = Modifier
                            .clip(RoundedCornerShape(36.dp))
                            .clickable(onClick = onOpenChannelViewer)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = channel.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (state.editMode) studio.crimson else studio.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .then(
                                    if (state.editMode) Modifier.clickable {
                                        activeEdit = ActiveEditPrompt.ChannelMetric(
                                            DashboardMetricField.CHANNEL_TITLE,
                                            "Channel Name",
                                            channel.title,
                                            isNumeric = false
                                        )
                                    } else Modifier
                                )
                        )
                        Text(
                            text = if (channel.hiddenSubs) "Hidden" else Formatters.formatCount(channel.subscribers),
                            style = MaterialTheme.typography.displaySmall,
                            color = if (state.editMode) studio.crimson else studio.textPrimary,
                            modifier = Modifier
                                .testTag("dashboard_subs_count")
                                .then(
                                    if (state.editMode) Modifier.clickable {
                                        activeEdit = ActiveEditPrompt.ChannelMetric(
                                            DashboardMetricField.SUBSCRIBERS,
                                            "Subscribers",
                                            channel.subscribers.toString(),
                                            isNumeric = true
                                        )
                                    } else Modifier
                                )
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val totalSubsLabel = state.text("dash_total_subs", stringResource(R.string.total_subscribers))
                            Text(
                                text = totalSubsLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (state.editMode) studio.crimson else studio.textMuted,
                                modifier = Modifier.then(
                                    if (state.editMode) Modifier.clickable {
                                        activeEdit = ActiveEditPrompt.CustomText("dash_total_subs", "Subscribers Label", totalSubsLabel)
                                    } else Modifier
                                )
                            )
                            if (channel.isSampleData) {
                                val sampleBadgeText = state.text("dash_sample_pill", "Sample • Load Channel")
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = studio.surfaceMuted,
                                    modifier = Modifier.clickable {
                                        if (state.editMode) {
                                            activeEdit = ActiveEditPrompt.CustomText("dash_sample_pill", "Sample Badge", sampleBadgeText)
                                        } else {
                                            onOpenChannelViewer()
                                        }
                                    }
                                ) {
                                    Text(
                                        text = sampleBadgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (state.editMode) studio.crimson else studio.linkBlue,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Channel Analytics Heading
            item {
                val analyticsHeading = state.text("dash_analytics_title", stringResource(R.string.channel_analytics))
                val last28dLabel = state.text("dash_last_28d", stringResource(R.string.last_28_days))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = analyticsHeading,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (state.editMode) studio.crimson else studio.textPrimary,
                        modifier = Modifier.then(
                            if (state.editMode) Modifier.clickable {
                                activeEdit = ActiveEditPrompt.CustomText("dash_analytics_title", "Section Title", analyticsHeading)
                            } else Modifier
                        )
                    )
                    Text(
                        text = last28dLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.editMode) studio.crimson else studio.textMuted,
                        modifier = Modifier.then(
                            if (state.editMode) Modifier.clickable {
                                activeEdit = ActiveEditPrompt.CustomText("dash_last_28d", "Time Period", last28dLabel)
                            } else Modifier
                        )
                    )
                }
            }

            // 2x2 Metrics Grid
            item {
                val viewsCardLabel = state.text("dash_lbl_views", "Views")
                val watchCardLabel = state.text("dash_lbl_watch_time", "Watch time (hours)")
                val subsCardLabel = state.text("dash_lbl_subs", "Subscribers")
                val revCardLabel = state.text("dash_lbl_revenue", "Estimated revenue")
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardMetricCard(
                            label = viewsCardLabel,
                            value = Formatters.formatCount(channel.totalViews, compact = true),
                            status = channel.viewsStatus,
                            editMode = state.editMode,
                            onStatusClick = { viewModel.cycleDashboardStatus(DashboardMetricField.VIEWS) },
                            onLabelClick = {
                                activeEdit = ActiveEditPrompt.CustomText("dash_lbl_views", "Card Label", viewsCardLabel)
                            },
                            onValueClick = {
                                activeEdit = ActiveEditPrompt.ChannelMetric(
                                    DashboardMetricField.VIEWS,
                                    "Total Views",
                                    channel.totalViews.toString(),
                                    isNumeric = true
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("metric_card_views")
                        )
                        DashboardMetricCard(
                            label = watchCardLabel,
                            value = Formatters.formatCount(channel.watchTimeHours, compact = true),
                            status = channel.watchTimeStatus,
                            editMode = state.editMode,
                            onStatusClick = { viewModel.cycleDashboardStatus(DashboardMetricField.WATCH_TIME) },
                            onLabelClick = {
                                activeEdit = ActiveEditPrompt.CustomText("dash_lbl_watch_time", "Card Label", watchCardLabel)
                            },
                            onValueClick = {
                                activeEdit = ActiveEditPrompt.ChannelMetric(
                                    DashboardMetricField.WATCH_TIME,
                                    "Watch Time (Hours)",
                                    channel.watchTimeHours.toString(),
                                    isNumeric = true
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("metric_card_watch_time")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardMetricCard(
                            label = subsCardLabel,
                            value = if (channel.hiddenSubs) "Hidden" else "+${Formatters.formatCount(channel.subscribers, compact = true)}",
                            status = channel.subsStatus,
                            editMode = state.editMode,
                            onStatusClick = { viewModel.cycleDashboardStatus(DashboardMetricField.SUBSCRIBERS) },
                            onLabelClick = {
                                activeEdit = ActiveEditPrompt.CustomText("dash_lbl_subs", "Card Label", subsCardLabel)
                            },
                            onValueClick = {
                                activeEdit = ActiveEditPrompt.ChannelMetric(
                                    DashboardMetricField.SUBSCRIBERS,
                                    "Subscribers",
                                    channel.subscribers.toString(),
                                    isNumeric = true
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("metric_card_subscribers")
                        )
                        DashboardMetricCard(
                            label = revCardLabel,
                            value = Formatters.formatCurrency(channel.estimatedRevenue),
                            status = channel.revenueStatus,
                            editMode = state.editMode,
                            onStatusClick = { viewModel.cycleDashboardStatus(DashboardMetricField.ESTIMATED_REVENUE) },
                            onLabelClick = {
                                activeEdit = ActiveEditPrompt.CustomText("dash_lbl_revenue", "Card Label", revCardLabel)
                            },
                            onValueClick = {
                                activeEdit = ActiveEditPrompt.ChannelMetric(
                                    DashboardMetricField.ESTIMATED_REVENUE,
                                    "Estimated Revenue ($)",
                                    String.format(java.util.Locale.US, "%.2f", channel.estimatedRevenue),
                                    isNumeric = true
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("metric_card_revenue")
                        )
                    }
                }
            }

            // Latest Published Content Heading
            item {
                val latestTitle = state.text("dash_latest_title", stringResource(R.string.latest_published_content))
                Text(
                    text = latestTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (state.editMode) studio.crimson else studio.textPrimary,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .then(
                            if (state.editMode) Modifier.clickable {
                                activeEdit = ActiveEditPrompt.CustomText("dash_latest_title", "Section Title", latestTitle)
                            } else Modifier
                        )
                )
            }

            if (latestVideos.isEmpty()) {
                item {
                    StudioCard {
                        Text(
                            text = "No videos found for this channel.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = studio.textMuted
                        )
                    }
                }
            } else {
                itemsIndexed(latestVideos, key = { _, v -> v.id }) { _, video ->
                    val isExpanded = expandedState[video.id] == true
                    val rankPos = rankedIds[video.id] ?: 1
                    val defaultRank = "$rankPos of ${channel.videos.size}"
                    val defaultTime = Formatters.formatFirstWindow(video.publishedAt)
                    val rankRowLabel = state.text("dash_row_ranking", "Ranking by views")
                    val viewsRowLabel = state.text("dash_row_views", "Views")
                    val avgPctRowLabel = state.text("dash_row_avg_pct", "Average percentage viewed")
                    val likesRowLabel = state.text("dash_row_likes", "Likes")
                    val commentsRowLabel = state.text("dash_row_comments", "Comments")
                    LatestVideoCard(
                        video = video,
                        rankLabel = video.customRankLabel ?: defaultRank,
                        timeLabel = video.customTimeLabel ?: defaultTime,
                        rankRowLabel = rankRowLabel,
                        viewsRowLabel = viewsRowLabel,
                        avgPctRowLabel = avgPctRowLabel,
                        likesRowLabel = likesRowLabel,
                        commentsRowLabel = commentsRowLabel,
                        expanded = isExpanded,
                        editMode = state.editMode,
                        onToggleExpand = { expandedState[video.id] = !isExpanded },
                        onOpenVideo = {
                            if (!video.id.startsWith("sample_")) {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=${video.id}"))
                                context.startActivity(intent)
                            }
                        },
                        onCycleRowStatus = { field -> viewModel.cycleVideoRowStatus(video.id, field) },
                        onEditTitle = {
                            activeEdit = ActiveEditPrompt.VideoTitle(video.id, video.title)
                        },
                        onEditTimeLabel = {
                            activeEdit = ActiveEditPrompt.VideoTimeLabel(video.id, video.customTimeLabel ?: defaultTime)
                        },
                        onEditRankLabel = {
                            activeEdit = ActiveEditPrompt.VideoRankLabel(video.id, video.customRankLabel ?: defaultRank)
                        },
                        onEditStaticRowLabel = { key, lbl, cur ->
                            activeEdit = ActiveEditPrompt.CustomText(key, lbl, cur)
                        },
                        onEditRowMetric = { field, label, current ->
                            activeEdit = ActiveEditPrompt.VideoMetric(video.id, field, label, current)
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
            }
        }
    }

    activeEdit?.let { prompt ->
        when (prompt) {
            is ActiveEditPrompt.ChannelMetric -> EditValueDialog(
                title = prompt.label,
                initialValue = prompt.current,
                isNumeric = prompt.isNumeric,
                onDismiss = { activeEdit = null },
                onConfirm = { newVal -> viewModel.updateDashboardMetric(prompt.field, newVal) }
            )
            is ActiveEditPrompt.VideoMetric -> EditValueDialog(
                title = prompt.label,
                initialValue = prompt.current,
                isNumeric = true,
                onDismiss = { activeEdit = null },
                onConfirm = { newVal -> viewModel.updateVideoMetric(prompt.videoId, prompt.field, newVal) }
            )
            is ActiveEditPrompt.VideoTitle -> EditValueDialog(
                title = "Video Title",
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { newVal -> viewModel.updateVideoTitle(prompt.videoId, newVal) }
            )
            is ActiveEditPrompt.VideoTimeLabel -> EditValueDialog(
                title = "Time Label",
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { newVal -> viewModel.updateVideoTimeLabel(prompt.videoId, newVal) }
            )
            is ActiveEditPrompt.VideoRankLabel -> EditValueDialog(
                title = "Ranking Label",
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { newVal -> viewModel.updateVideoRankLabel(prompt.videoId, newVal) }
            )
            is ActiveEditPrompt.CustomText -> EditValueDialog(
                title = prompt.label,
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { newVal -> viewModel.updateCustomText(prompt.key, newVal) }
            )
        }
    }
}

@Composable
private fun DashboardMetricCard(
    label: String,
    value: String,
    status: StatusIndicator,
    editMode: Boolean,
    onStatusClick: () -> Unit,
    onLabelClick: () -> Unit,
    onValueClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    StudioCard(
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (editMode) studio.crimson else studio.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onLabelClick) else Modifier)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (editMode) studio.crimson else studio.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onValueClick) else Modifier)
            )
            StatusBadge(status = status, onClick = onStatusClick)
        }
    }
}

@Composable
private fun LatestVideoCard(
    video: VideoItem,
    rankLabel: String,
    timeLabel: String,
    rankRowLabel: String,
    viewsRowLabel: String,
    avgPctRowLabel: String,
    likesRowLabel: String,
    commentsRowLabel: String,
    expanded: Boolean,
    editMode: Boolean,
    onToggleExpand: () -> Unit,
    onOpenVideo: () -> Unit,
    onCycleRowStatus: (VideoRowField) -> Unit,
    onEditTitle: () -> Unit,
    onEditTimeLabel: () -> Unit,
    onEditRankLabel: () -> Unit,
    onEditStaticRowLabel: (String, String, String) -> Unit,
    onEditRowMetric: (VideoRowField, String, String) -> Unit
) {
    val studio = LocalStudioColors.current
    StudioCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VideoThumbnailBox(
                thumbUrl = video.thumbUrl,
                durationSeconds = video.durationSeconds,
                width = 100.dp,
                height = 56.dp,
                cornerRadius = 6.dp,
                showDurationBadge = false,
                modifier = Modifier.clickable(onClick = onOpenVideo)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (editMode) studio.crimson else studio.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditTitle) else Modifier)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (editMode) studio.crimson else studio.textMuted,
                    modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditTimeLabel) else Modifier)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = studio.cardBorder)

        // Accordion Summary Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MonetizationDollarIcon(
                    tint = studio.positiveGreen,
                    contentDescription = "Monetization enabled",
                    modifier = Modifier.size(19.dp)
                )
                SummaryStatChip(
                    icon = Icons.Filled.BarChart,
                    text = Formatters.formatCount(video.views, compact = true),
                    editMode = editMode,
                    onClick = { onEditRowMetric(VideoRowField.VIEWS, "Video Views", video.views.toString()) }
                )
                SummaryStatChip(
                    icon = Icons.Outlined.ThumbUp,
                    text = Formatters.formatCount(video.likes, compact = true),
                    editMode = editMode,
                    onClick = { onEditRowMetric(VideoRowField.LIKES, "Video Likes", video.likes.toString()) }
                )
                SummaryStatChip(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    text = Formatters.formatCount(video.comments, compact = true),
                    editMode = editMode,
                    onClick = { onEditRowMetric(VideoRowField.COMMENTS, "Video Comments", video.comments.toString()) }
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse details" else "Expand details",
                tint = studio.textMuted
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(color = studio.cardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = rankRowLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (editMode) studio.crimson else studio.textPrimary,
                        modifier = Modifier.then(
                            if (editMode) Modifier.clickable {
                                onEditStaticRowLabel("dash_row_ranking", "Row Label", rankRowLabel)
                            } else Modifier
                        )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditRankLabel) else Modifier)
                    ) {
                        Text(
                            text = rankLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (editMode) studio.crimson else studio.textPrimary
                        )
                        Box(
                            modifier = Modifier.size(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = studio.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                VideoDetailRow(
                    label = viewsRowLabel,
                    value = Formatters.formatCount(video.views),
                    status = video.viewsStatus,
                    editMode = editMode,
                    onStatusClick = { onCycleRowStatus(VideoRowField.VIEWS) },
                    onLabelClick = { onEditStaticRowLabel("dash_row_views", "Row Label", viewsRowLabel) },
                    onValueClick = { onEditRowMetric(VideoRowField.VIEWS, "Video Views", video.views.toString()) }
                )
                VideoDetailRow(
                    label = avgPctRowLabel,
                    value = String.format(java.util.Locale.US, "%.1f%%", video.avgPercentageViewed),
                    status = video.avgViewStatus,
                    editMode = editMode,
                    onStatusClick = { onCycleRowStatus(VideoRowField.AVG_PERCENT) },
                    onLabelClick = { onEditStaticRowLabel("dash_row_avg_pct", "Row Label", avgPctRowLabel) },
                    onValueClick = { onEditRowMetric(VideoRowField.AVG_PERCENT, "Avg % Viewed", video.avgPercentageViewed.toString()) }
                )
                VideoDetailRow(
                    label = likesRowLabel,
                    value = Formatters.formatCount(video.likes),
                    status = video.likesStatus,
                    editMode = editMode,
                    onStatusClick = { onCycleRowStatus(VideoRowField.LIKES) },
                    onLabelClick = { onEditStaticRowLabel("dash_row_likes", "Row Label", likesRowLabel) },
                    onValueClick = { onEditRowMetric(VideoRowField.LIKES, "Video Likes", video.likes.toString()) }
                )

                HorizontalDivider(color = studio.cardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = commentsRowLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (editMode) studio.crimson else studio.textPrimary,
                        modifier = Modifier.then(
                            if (editMode) Modifier.clickable {
                                onEditStaticRowLabel("dash_row_comments", "Row Label", commentsRowLabel)
                            } else Modifier
                        )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = Formatters.formatCount(video.comments),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (editMode) studio.crimson else studio.textPrimary,
                            modifier = Modifier.then(
                                if (editMode) Modifier.clickable {
                                    onEditRowMetric(VideoRowField.COMMENTS, "Video Comments", video.comments.toString())
                                } else Modifier
                            )
                        )
                        Spacer(modifier = Modifier.width(32.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    editMode: Boolean,
    onClick: () -> Unit
) {
    val studio = LocalStudioColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = studio.textPrimary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            fontSize = 13.sp,
            color = if (editMode) studio.crimson else studio.textPrimary
        )
    }
}

@Composable
private fun VideoDetailRow(
    label: String,
    value: String,
    status: StatusIndicator,
    editMode: Boolean,
    onStatusClick: () -> Unit,
    onLabelClick: () -> Unit,
    onValueClick: () -> Unit
) {
    val studio = LocalStudioColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (editMode) studio.crimson else studio.textPrimary,
            modifier = Modifier
                .weight(1f)
                .then(if (editMode) Modifier.clickable(onClick = onLabelClick) else Modifier)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = if (editMode) studio.crimson else studio.textPrimary,
                modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onValueClick) else Modifier)
            )
            StatusBadge(status = status, onClick = onStatusClick)
        }
    }
}
