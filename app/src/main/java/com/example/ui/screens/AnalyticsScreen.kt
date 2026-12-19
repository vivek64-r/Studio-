package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AnalyticsSubTab
import com.example.model.ChartDateRange
import com.example.model.Formatters
import com.example.model.MonthlyEarning
import com.example.model.SampleStudioData
import com.example.model.StatusIndicator
import com.example.model.StudioState
import com.example.model.VideoItem
import com.example.ui.components.AnalyticsRefreshSkeleton
import com.example.ui.components.EditValueDialog
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioPullToRefreshBox
import com.example.ui.components.VideoThumbnailBox
import com.example.ui.theme.LocalStudioColors
import com.example.viewmodel.DashboardMetricField
import com.example.viewmodel.StudioViewModel
import com.example.viewmodel.VideoRowField
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private sealed interface AnalyticsEditPrompt {
    data class ChannelMetric(val field: DashboardMetricField, val label: String, val current: String) : AnalyticsEditPrompt
    data class OverviewNote(val key: String, val current: String) : AnalyticsEditPrompt
    data class ChartDate(val key: String, val isStart: Boolean, val current: String) : AnalyticsEditPrompt
    data class MonthlyAudience(val current: String) : AnalyticsEditPrompt
    data class AudienceSegment(val index: Int, val label: String, val current: String) : AnalyticsEditPrompt
    data class RevenueHeader(val current: String) : AnalyticsEditPrompt
    data class RevenueNote(val current: String) : AnalyticsEditPrompt
    data class MonthlyEarningAmt(val index: Int, val month: String, val current: String) : AnalyticsEditPrompt
    data class MonthlyEarningLabel(val index: Int, val current: String) : AnalyticsEditPrompt
    data class VideoTitle(val videoId: String, val current: String) : AnalyticsEditPrompt
    data class VideoViews(val videoId: String, val current: String) : AnalyticsEditPrompt
    data class CustomText(val key: String, val label: String, val current: String) : AnalyticsEditPrompt
}

@Composable
fun AnalyticsScreen(
    state: StudioState,
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    var selectedTab by remember { mutableStateOf(AnalyticsSubTab.OVERVIEW) }
    var showRecapDialog by remember { mutableStateOf(false) }
    var activeEdit by remember { mutableStateOf<AnalyticsEditPrompt?>(null) }
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val tabListState = rememberLazyListState()

    LaunchedEffect(selectedTab) {
        tabListState.animateScrollToItem(selectedTab.ordinal)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
        ) {
            // Subtabs Strip
            LazyRow(
                state = tabListState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                itemsIndexed(AnalyticsSubTab.entries) { _, tab ->
                    val isSelected = selectedTab == tab
                    Column(
                        modifier = Modifier
                            .width(IntrinsicSize.Max)
                            .testTag("analytics_tab_${tab.name.lowercase()}")
                            .clickable { selectedTab = tab }
                            .padding(top = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 15.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) studio.textPrimary else studio.textMuted,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .background(if (isSelected) studio.textPrimary else Color.Transparent)
                        )
                    }
                }
            }
            HorizontalDivider(color = studio.cardBorder)

            StudioPullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.refreshStudioData() },
                modifier = Modifier.fillMaxSize()
            ) {
                if (isRefreshing) {
                    AnalyticsRefreshSkeleton()
                } else {
                    when (selectedTab) {
                        AnalyticsSubTab.OVERVIEW -> OverviewTabContent(
                            state = state,
                            viewModel = viewModel,
                            onRecapClick = { showRecapDialog = true },
                            onPromptEdit = { activeEdit = it }
                        )
                        AnalyticsSubTab.CONTENT -> AnalyticsContentTab(
                            state = state,
                            onPromptEdit = { activeEdit = it }
                        )
                        AnalyticsSubTab.AUDIENCE -> AudienceTabContent(
                            state = state,
                            viewModel = viewModel,
                            onPromptEdit = { activeEdit = it }
                        )
                        AnalyticsSubTab.REVENUE -> RevenueTabContent(
                            state = state,
                            viewModel = viewModel,
                            onPromptEdit = { activeEdit = it }
                        )
                        AnalyticsSubTab.TRENDS -> TrendsTabContent(
                            state = state,
                            onPromptEdit = { activeEdit = it }
                        )
                    }
                }
            }
        }
    }

    if (showRecapDialog) {
        AlertDialog(
            onDismissRequest = { showRecapDialog = false },
            title = { Text("Weekly Recap") },
            text = {
                val topVid = state.channel.videos.maxByOrNull { it.views }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${state.channel.title} reached ${Formatters.formatCount(state.channel.totalViews, compact = true)} total views across ${state.channel.videos.size} published videos.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (topVid != null) {
                        Text(
                            text = "Top video: ${topVid.title} (${Formatters.formatCount(topVid.views, compact = true)} views)",
                            style = MaterialTheme.typography.bodySmall,
                            color = studio.textMuted
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRecapDialog = false }) { Text("Done") }
            }
        )
    }

    activeEdit?.let { prompt ->
        when (prompt) {
            is AnalyticsEditPrompt.ChannelMetric -> EditValueDialog(
                title = prompt.label,
                initialValue = prompt.current,
                isNumeric = true,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateDashboardMetric(prompt.field, it) }
            )
            is AnalyticsEditPrompt.OverviewNote -> EditValueDialog(
                title = "Note",
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateOverviewNote(prompt.key, it) }
            )
            is AnalyticsEditPrompt.ChartDate -> EditValueDialog(
                title = if (prompt.isStart) "Start Date" else "End Date",
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateChartDateRange(prompt.key, prompt.isStart, it) }
            )
            is AnalyticsEditPrompt.MonthlyAudience -> EditValueDialog(
                title = "Monthly Audience",
                initialValue = prompt.current,
                isNumeric = true,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateCommunityStats(isComments = false, rawValue = it) }
            )
            is AnalyticsEditPrompt.AudienceSegment -> EditValueDialog(
                title = "${prompt.label} (%)",
                initialValue = prompt.current,
                isNumeric = true,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateAudienceSegment(prompt.index, it) }
            )
            is AnalyticsEditPrompt.RevenueHeader -> EditValueDialog(
                title = "Estimated Revenue ($)",
                initialValue = prompt.current,
                isNumeric = true,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateRevenueHeader(it) }
            )
            is AnalyticsEditPrompt.RevenueNote -> EditValueDialog(
                title = "Revenue Note",
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateRevenueNote(it) }
            )
            is AnalyticsEditPrompt.MonthlyEarningAmt -> EditValueDialog(
                title = "${prompt.month} ($)",
                initialValue = prompt.current,
                isNumeric = true,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateMonthlyEarningAmount(prompt.index, it) }
            )
            is AnalyticsEditPrompt.MonthlyEarningLabel -> EditValueDialog(
                title = "Month Label",
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateMonthlyEarningLabel(prompt.index, it) }
            )
            is AnalyticsEditPrompt.VideoTitle -> EditValueDialog(
                title = "Video Title",
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateVideoTitle(prompt.videoId, it) }
            )
            is AnalyticsEditPrompt.VideoViews -> EditValueDialog(
                title = "Video Views",
                initialValue = prompt.current,
                isNumeric = true,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateVideoMetric(prompt.videoId, VideoRowField.VIEWS, it) }
            )
            is AnalyticsEditPrompt.CustomText -> EditValueDialog(
                title = prompt.label,
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateCustomText(prompt.key, it) }
            )
        }
    }
}

private data class OverviewChartSpec(
    val key: String,
    val title: String,
    val value: String,
    val rawEditValue: String,
    val note: String,
    val status: StatusIndicator,
    val field: DashboardMetricField
)

@Composable
private fun OverviewTabContent(
    state: StudioState,
    viewModel: StudioViewModel,
    onRecapClick: () -> Unit,
    onPromptEdit: (AnalyticsEditPrompt) -> Unit
) {
    val studio = LocalStudioColors.current
    val ch = state.channel
    val defaultNotes = remember { SampleStudioData.defaultOverviewNotes() }
    val charts = remember(ch, state.overviewNotes) {
        listOf(
            OverviewChartSpec(
                key = "views",
                title = "Views",
                value = Formatters.formatCount(ch.totalViews, compact = true),
                rawEditValue = ch.totalViews.toString(),
                note = state.overviewNotes["views"] ?: defaultNotes["views"].orEmpty(),
                status = ch.viewsStatus,
                field = DashboardMetricField.VIEWS
            ),
            OverviewChartSpec(
                key = "watch_time",
                title = "Watch time (hours)",
                value = Formatters.formatCount(ch.watchTimeHours, compact = true),
                rawEditValue = ch.watchTimeHours.toString(),
                note = state.overviewNotes["watch_time"] ?: defaultNotes["watch_time"].orEmpty(),
                status = ch.watchTimeStatus,
                field = DashboardMetricField.WATCH_TIME
            ),
            OverviewChartSpec(
                key = "subs",
                title = "Subscribers",
                value = if (ch.hiddenSubs) "Hidden" else "+${Formatters.formatCount(ch.subscribers, compact = true)}",
                rawEditValue = ch.subscribers.toString(),
                note = state.overviewNotes["subs"] ?: defaultNotes["subs"].orEmpty(),
                status = ch.subsStatus,
                field = DashboardMetricField.SUBSCRIBERS
            ),
            OverviewChartSpec(
                key = "revenue",
                title = "Estimated revenue",
                value = Formatters.formatCurrency(ch.estimatedRevenue),
                rawEditValue = String.format(Locale.US, "%.2f", ch.estimatedRevenue),
                note = state.overviewNotes["revenue"] ?: defaultNotes["revenue"].orEmpty(),
                status = ch.revenueStatus,
                field = DashboardMetricField.ESTIMATED_REVENUE
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { charts.size })
    val scope = rememberCoroutineScope()
    val topVideos = remember(ch.videos) { ch.videos.sortedByDescending { it.views }.take(10) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("analytics_overview_list"),
        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !state.editMode,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                pageSpacing = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val spec = charts[page]
                val points = state.chartCurves[spec.key]
                    ?: SampleStudioData.defaultChartCurves()[spec.key]
                    ?: List(8) { 0.5f }
                val dates = state.chartDateRanges[spec.key]
                    ?: SampleStudioData.defaultChartDateRanges()[spec.key]
                    ?: ChartDateRange("28 Apr", "25 May")
                val cardTitle = state.text("an_title_${spec.key}", spec.title)
                val yLabels = listOf("8", "4", "0", "-4").mapIndexed { yIdx, def ->
                    state.text("an_ylabel_${spec.key}_$yIdx", def)
                }

                StudioCard {
                    Text(
                        text = cardTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.editMode) studio.crimson else studio.textMuted,
                        modifier = Modifier.then(
                            if (state.editMode) Modifier.clickable {
                                onPromptEdit(AnalyticsEditPrompt.CustomText("an_title_${spec.key}", "Metric Title", cardTitle))
                            } else Modifier
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = spec.value,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.editMode) studio.crimson else studio.textPrimary,
                            modifier = Modifier.then(
                                if (state.editMode) Modifier.clickable {
                                    onPromptEdit(AnalyticsEditPrompt.ChannelMetric(spec.field, cardTitle, spec.rawEditValue))
                                } else Modifier
                            )
                        )
                        StatusBadge(
                            status = spec.status,
                            onClick = { viewModel.cycleDashboardStatus(spec.field) }
                        )
                    }
                    Text(
                        text = spec.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.editMode) studio.crimson else studio.positiveGreen,
                        modifier = Modifier.then(
                            if (state.editMode) Modifier.clickable {
                                onPromptEdit(AnalyticsEditPrompt.OverviewNote(spec.key, spec.note))
                            } else Modifier
                        )
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    InteractiveCurveChart(
                        points = points,
                        lineColor = studio.skyBlue,
                        yLabels = yLabels,
                        startDate = dates.start,
                        endDate = dates.end,
                        editMode = state.editMode,
                        onPointDrag = { idx, y -> viewModel.updateChartPoint(spec.key, idx, y) },
                        onEditYLabel = { yIdx, cur ->
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_ylabel_${spec.key}_$yIdx", "Axis Label", cur))
                        },
                        onEditDate = { isStart ->
                            onPromptEdit(
                                AnalyticsEditPrompt.ChartDate(
                                    spec.key,
                                    isStart,
                                    if (isStart) dates.start else dates.end
                                )
                            )
                        }
                    )
                }
            }
        }

        // Dot Indicators
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(charts.size) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (active) 8.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (active) studio.textPrimary else studio.cardBorder)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            }
                    )
                }
            }
        }

        // Weekly Recap Banner
        item {
            val recapText = state.text("an_weekly_recap", "Your weekly recap is here")
            StudioCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                onClick = {
                    if (state.editMode) {
                        onPromptEdit(AnalyticsEditPrompt.CustomText("an_weekly_recap", "Recap Title", recapText))
                    } else {
                        onRecapClick()
                    }
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = recapText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (state.editMode) studio.crimson else studio.textMuted
                    )
                    Icon(
                        imageVector = Icons.Filled.DateRange,
                        contentDescription = "Weekly recap",
                        tint = studio.purpleChart,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        // Top Content List
        item {
            val topContentHeading = state.text("an_top_content", "Top content")
            val topContentSub = state.text("an_views_28d", "Views · Last 28 days")
            StudioCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = topContentHeading,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (state.editMode) studio.crimson else studio.textPrimary,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_top_content", "Section Title", topContentHeading))
                        } else Modifier
                    )
                )
                Text(
                    text = topContentSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.editMode) studio.crimson else studio.textMuted,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_views_28d", "Subtitle", topContentSub))
                        } else Modifier
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    topVideos.forEach { video ->
                        TopContentCompactRow(
                            video = video,
                            editMode = state.editMode,
                            onEditTitle = { onPromptEdit(AnalyticsEditPrompt.VideoTitle(video.id, video.title)) },
                            onEditViews = { onPromptEdit(AnalyticsEditPrompt.VideoViews(video.id, video.views.toString())) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsContentTab(
    state: StudioState,
    onPromptEdit: (AnalyticsEditPrompt) -> Unit
) {
    val studio = LocalStudioColors.current
    val videos = state.channel.videos
    val shortsCount = videos.count { it.isShort }
    val longCount = videos.size - shortsCount
    val topFive = remember(videos) { videos.sortedByDescending { it.views }.take(5) }

    val longLabel = state.text("an_long_videos", "Long videos")
    val longValueText = state.text("an_long_count", "$longCount")
    val shortsLabel = state.text("an_shorts", "Shorts")
    val shortsValueText = state.text("an_shorts_count", "$shortsCount")
    val topHeading = state.text("an_top_content", "Top content")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudioCard(modifier = Modifier.weight(1f)) {
                    Text(
                        text = longLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.editMode) studio.crimson else studio.textMuted,
                        modifier = Modifier.then(
                            if (state.editMode) Modifier.clickable {
                                onPromptEdit(AnalyticsEditPrompt.CustomText("an_long_videos", "Card Label", longLabel))
                            } else Modifier
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = longValueText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (state.editMode) studio.crimson else studio.textPrimary,
                        modifier = Modifier.then(
                            if (state.editMode) Modifier.clickable {
                                onPromptEdit(AnalyticsEditPrompt.CustomText("an_long_count", "Long Videos Count", longValueText))
                            } else Modifier
                        )
                    )
                }
                StudioCard(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shortsLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.editMode) studio.crimson else studio.textMuted,
                        modifier = Modifier.then(
                            if (state.editMode) Modifier.clickable {
                                onPromptEdit(AnalyticsEditPrompt.CustomText("an_shorts", "Card Label", shortsLabel))
                            } else Modifier
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = shortsValueText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (state.editMode) studio.crimson else studio.textPrimary,
                        modifier = Modifier.then(
                            if (state.editMode) Modifier.clickable {
                                onPromptEdit(AnalyticsEditPrompt.CustomText("an_shorts_count", "Shorts Count", shortsValueText))
                            } else Modifier
                        )
                    )
                }
            }
        }
        item {
            StudioCard {
                Text(
                    text = topHeading,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (state.editMode) studio.crimson else studio.textPrimary,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_top_content", "Section Title", topHeading))
                        } else Modifier
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    topFive.forEach { video ->
                        TopContentCompactRow(
                            video = video,
                            editMode = state.editMode,
                            onEditTitle = { onPromptEdit(AnalyticsEditPrompt.VideoTitle(video.id, video.title)) },
                            onEditViews = { onPromptEdit(AnalyticsEditPrompt.VideoViews(video.id, video.views.toString())) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudienceTabContent(
    state: StudioState,
    viewModel: StudioViewModel,
    onPromptEdit: (AnalyticsEditPrompt) -> Unit
) {
    val studio = LocalStudioColors.current
    val points = state.chartCurves["audience_monthly"]
        ?: SampleStudioData.defaultChartCurves()["audience_monthly"]
        ?: List(8) { 0.5f }
    val dates = state.chartDateRanges["audience_monthly"]
        ?: SampleStudioData.defaultChartDateRanges()["audience_monthly"]
        ?: ChartDateRange("3 Nov", "30 Nov")
    val popular = remember(state.channel.videos) {
        state.channel.videos.sortedByDescending { it.views }.take(3)
    }
    val monthlyAudVal = state.monthlyAudienceOverride ?: state.channel.totalViews
    val monthlyAudTitle = state.text("an_monthly_aud_title", "Monthly audience")
    val yLabels = listOf("30.0K", "20.0K", "10.0K", "0").mapIndexed { yIdx, def ->
        state.text("an_ylabel_audience_$yIdx", def)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioCard {
                Text(
                    text = monthlyAudTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (state.editMode) studio.crimson else studio.textMuted,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_monthly_aud_title", "Card Title", monthlyAudTitle))
                        } else Modifier
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = Formatters.formatCount(monthlyAudVal, compact = true),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.editMode) studio.crimson else studio.textPrimary,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            onPromptEdit(AnalyticsEditPrompt.MonthlyAudience(monthlyAudVal.toString()))
                        } else Modifier
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
                InteractiveCurveChart(
                    points = points,
                    lineColor = studio.purpleChart,
                    yLabels = yLabels,
                    startDate = dates.start,
                    endDate = dates.end,
                    editMode = state.editMode,
                    onPointDrag = { idx, y -> viewModel.updateChartPoint("audience_monthly", idx, y) },
                    onEditYLabel = { yIdx, cur ->
                        onPromptEdit(AnalyticsEditPrompt.CustomText("an_ylabel_audience_$yIdx", "Axis Label", cur))
                    },
                    onEditDate = { isStart ->
                        onPromptEdit(
                            AnalyticsEditPrompt.ChartDate(
                                "audience_monthly",
                                isStart,
                                if (isStart) dates.start else dates.end
                            )
                        )
                    }
                )
            }
        }

        item {
            val totalSeg = (state.newViewersPct + state.casualViewersPct + state.regularViewersPct).coerceAtLeast(1f)
            val wNew = (state.newViewersPct / totalSeg).coerceAtLeast(0.01f)
            val wCas = (state.casualViewersPct / totalSeg).coerceAtLeast(0.01f)
            val wReg = (state.regularViewersPct / totalSeg).coerceAtLeast(0.01f)

            val watchBehavTitle = state.text("an_watch_behav_title", "Audience by watch behaviour")
            val watchBehavSub = state.text("an_watch_behav_sub", "Monthly audience · 30 Nov 2026")
            val segNewLbl = state.text("an_seg_new", "New viewers")
            val segCasLbl = state.text("an_seg_casual", "Casual viewers")
            val segRegLbl = state.text("an_seg_regular", "Regular viewers")

            StudioCard {
                Text(
                    text = watchBehavTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (state.editMode) studio.crimson else studio.textPrimary,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_watch_behav_title", "Section Title", watchBehavTitle))
                        } else Modifier
                    )
                )
                Text(
                    text = watchBehavSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.editMode) studio.crimson else studio.textMuted,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_watch_behav_sub", "Subtitle", watchBehavSub))
                        } else Modifier
                    )
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                ) {
                    Box(modifier = Modifier.weight(wNew).fillMaxHeight().background(studio.purpleDeep))
                    Box(modifier = Modifier.weight(wCas).fillMaxHeight().background(studio.purpleMid))
                    Box(modifier = Modifier.weight(wReg).fillMaxHeight().background(studio.purpleLight))
                }
                Spacer(modifier = Modifier.height(18.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AudienceLegendRow(
                        label = segNewLbl,
                        pct = String.format(Locale.US, "%.1f%%", state.newViewersPct),
                        dotColor = studio.purpleDeep,
                        editMode = state.editMode,
                        onLabelClick = {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_seg_new", "Segment Label", segNewLbl))
                        },
                        onClick = {
                            onPromptEdit(AnalyticsEditPrompt.AudienceSegment(0, segNewLbl, state.newViewersPct.toString()))
                        }
                    )
                    AudienceLegendRow(
                        label = segCasLbl,
                        pct = String.format(Locale.US, "%.1f%%", state.casualViewersPct),
                        dotColor = studio.purpleMid,
                        editMode = state.editMode,
                        onLabelClick = {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_seg_casual", "Segment Label", segCasLbl))
                        },
                        onClick = {
                            onPromptEdit(AnalyticsEditPrompt.AudienceSegment(1, segCasLbl, state.casualViewersPct.toString()))
                        }
                    )
                    AudienceLegendRow(
                        label = segRegLbl,
                        pct = String.format(Locale.US, "%.1f%%", state.regularViewersPct),
                        dotColor = studio.purpleLight,
                        editMode = state.editMode,
                        onLabelClick = {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_seg_regular", "Segment Label", segRegLbl))
                        },
                        onClick = {
                            onPromptEdit(AnalyticsEditPrompt.AudienceSegment(2, segRegLbl, state.regularViewersPct.toString()))
                        }
                    )
                }
            }
        }

        item {
            val popTitle = state.text("an_pop_new_title", "Popular with new viewers")
            val popSub = state.text("an_views_28d", "Views · Last 28 days")
            StudioCard {
                Text(
                    text = popTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (state.editMode) studio.crimson else studio.textPrimary,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_pop_new_title", "Section Title", popTitle))
                        } else Modifier
                    )
                )
                Text(
                    text = popSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.editMode) studio.crimson else studio.textMuted,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_views_28d", "Subtitle", popSub))
                        } else Modifier
                    )
                )
                Spacer(modifier = Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    popular.forEach { video ->
                        TopContentCompactRow(
                            video = video,
                            editMode = state.editMode,
                            onEditTitle = { onPromptEdit(AnalyticsEditPrompt.VideoTitle(video.id, video.title)) },
                            onEditViews = { onPromptEdit(AnalyticsEditPrompt.VideoViews(video.id, video.views.toString())) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudienceLegendRow(
    label: String,
    pct: String,
    dotColor: Color,
    editMode: Boolean,
    onLabelClick: () -> Unit,
    onClick: () -> Unit
) {
    val studio = LocalStudioColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onLabelClick) else Modifier)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (editMode) studio.crimson else studio.textPrimary
            )
        }
        Text(
            text = pct,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (editMode) studio.crimson else studio.textPrimary,
            modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onClick) else Modifier)
        )
    }
}

@Composable
private fun RevenueTabContent(
    state: StudioState,
    viewModel: StudioViewModel,
    onPromptEdit: (AnalyticsEditPrompt) -> Unit
) {
    val studio = LocalStudioColors.current
    val defaultFilters = listOf("All", "Watch page ads", "Shorts Feed ads", "Supers")
    val filters = defaultFilters.mapIndexed { idx, def -> state.text("an_rev_filter_$idx", def) }
    var selectedFilter by remember { mutableIntStateOf(0) }
    val multiplier = when (selectedFilter) {
        1 -> 0.68
        2 -> 0.24
        3 -> 0.08
        else -> 1.0
    }
    val baseRevenue = (state.revenueHeaderOverride ?: 23_500.0) * multiplier
    val revNote = state.revenueNoteOverride ?: "${Formatters.formatCompactCurrency(4_800.0 * multiplier)} more than usual"
    val points = state.chartCurves["rev_detail"]
        ?: SampleStudioData.defaultChartCurves()["rev_detail"]
        ?: List(8) { 0.5f }
    val dates = state.chartDateRanges["rev_detail"]
        ?: SampleStudioData.defaultChartDateRanges()["rev_detail"]
        ?: ChartDateRange("13 May", "9 Jun")
    val yLabels = listOf("$1K", "$720", "$360", "$0").mapIndexed { yIdx, def ->
        state.text("an_ylabel_rev_$yIdx", def)
    }
    val revTitle = state.text("an_rev_detail_title", "Estimated revenue")
    val earningTitle = state.text("an_earning_months_title", "How much you're earning")
    val earningSub = state.text("an_earning_months_sub", "Estimated · Last 6 months")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filters.forEachIndexed { idx, label ->
                    val active = selectedFilter == idx
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) studio.textPrimary else studio.surfaceMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                if (state.editMode) {
                                    onPromptEdit(AnalyticsEditPrompt.CustomText("an_rev_filter_$idx", "Filter Label", label))
                                } else {
                                    selectedFilter = idx
                                }
                            }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = when {
                                state.editMode && !active -> studio.crimson
                                active -> studio.background
                                else -> studio.textPrimary
                            },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        item {
            StudioCard {
                Text(
                    text = revTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (state.editMode) studio.crimson else studio.textMuted,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_rev_detail_title", "Card Title", revTitle))
                        } else Modifier
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = Formatters.formatCompactCurrency(baseRevenue),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.editMode) studio.crimson else studio.textPrimary,
                        modifier = Modifier.then(
                            if (state.editMode) Modifier.clickable {
                                onPromptEdit(AnalyticsEditPrompt.RevenueHeader((state.revenueHeaderOverride ?: 23_500.0).toString()))
                            } else Modifier
                        )
                    )
                    StatusBadge(
                        status = state.channel.revenueStatus,
                        onClick = { viewModel.cycleDashboardStatus(DashboardMetricField.ESTIMATED_REVENUE) }
                    )
                }
                Text(
                    text = revNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.editMode) studio.crimson else studio.positiveGreen,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            onPromptEdit(AnalyticsEditPrompt.RevenueNote(revNote))
                        } else Modifier
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
                InteractiveCurveChart(
                    points = points,
                    lineColor = studio.skyBlue,
                    yLabels = yLabels,
                    startDate = dates.start,
                    endDate = dates.end,
                    editMode = state.editMode,
                    onPointDrag = { idx, y -> viewModel.updateChartPoint("rev_detail", idx, y) },
                    onEditYLabel = { yIdx, cur ->
                        onPromptEdit(AnalyticsEditPrompt.CustomText("an_ylabel_rev_$yIdx", "Axis Label", cur))
                    },
                    onEditDate = { isStart ->
                        onPromptEdit(
                            AnalyticsEditPrompt.ChartDate(
                                "rev_detail",
                                isStart,
                                if (isStart) dates.start else dates.end
                            )
                        )
                    }
                )
            }
        }

        item {
            StudioCard {
                Text(
                    text = earningTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (state.editMode) studio.crimson else studio.textPrimary,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_earning_months_title", "Section Title", earningTitle))
                        } else Modifier
                    )
                )
                Text(
                    text = earningSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.editMode) studio.crimson else studio.textMuted,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_earning_months_sub", "Subtitle", earningSub))
                        } else Modifier
                    )
                )
                Spacer(modifier = Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    state.monthlyEarnings.forEachIndexed { idx, entry ->
                        MonthlyEarningBarRow(
                            entry = entry,
                            multiplier = multiplier,
                            editMode = state.editMode,
                            onDragProgress = { frac -> viewModel.updateMonthlyEarningProgress(idx, frac) },
                            onEditMonthLabel = {
                                onPromptEdit(AnalyticsEditPrompt.MonthlyEarningLabel(idx, entry.month))
                            },
                            onEditExactAmount = {
                                onPromptEdit(
                                    AnalyticsEditPrompt.MonthlyEarningAmt(
                                        idx,
                                        entry.month,
                                        String.format(Locale.US, "%.2f", entry.amount)
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyEarningBarRow(
    entry: MonthlyEarning,
    multiplier: Double,
    editMode: Boolean,
    onDragProgress: (Float) -> Unit,
    onEditMonthLabel: () -> Unit,
    onEditExactAmount: () -> Unit
) {
    val studio = LocalStudioColors.current
    var barWidthPx by remember { mutableIntStateOf(1) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = entry.month,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (editMode) studio.crimson else studio.textPrimary,
                modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditMonthLabel) else Modifier)
            )
            Text(
                text = Formatters.formatCurrency(entry.amount * multiplier),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (editMode) studio.crimson else studio.textPrimary,
                modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditExactAmount) else Modifier)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (editMode) 18.dp else 8.dp)
                .onSizeChanged { barWidthPx = it.width.coerceAtLeast(1) }
                .then(
                    if (editMode) {
                        Modifier.pointerInput(Unit) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val frac = (change.position.x / barWidthPx.toFloat()).coerceIn(0f, 1f)
                                onDragProgress(frac)
                            }
                        }
                    } else Modifier
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(studio.cardBorder)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(entry.progress.coerceIn(0.02f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(studio.positiveGreen)
            )
            if (editMode) {
                val thumbX = (entry.progress * barWidthPx).roundToInt()
                Box(
                    modifier = Modifier
                        .offset { IntOffset(x = (thumbX - 18).coerceAtLeast(0), y = 0) }
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(studio.positiveGreen)
                )
            }
        }
    }
}

@Composable
private fun TrendsTabContent(
    state: StudioState,
    onPromptEdit: (AnalyticsEditPrompt) -> Unit
) {
    val studio = LocalStudioColors.current
    val topics = remember(state.channel.videos) {
        val base = listOf(
            "Creator workflow & productivity" to "+142% search interest",
            "Short-form hooks under 3 seconds" to "+96% viewer retention",
            "Mobile studio lighting setups" to "+78% breakout topic"
        )
        val fromVideos = state.channel.videos.take(2).map {
            it.title.take(36) to "${Formatters.formatCount(it.views, compact = true)} views momentum"
        }
        fromVideos + base
    }
    val trendsTitle = state.text("an_trends_title", "What viewers are searching for")
    val trendsSub = state.text(
        "an_trends_sub",
        "Trending topics inspired by your channel's top uploads and creator niche."
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.TrendingUp,
                        contentDescription = null,
                        tint = studio.skyBlue
                    )
                    Text(
                        text = trendsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (state.editMode) studio.crimson else studio.textPrimary,
                        modifier = Modifier.then(
                            if (state.editMode) Modifier.clickable {
                                onPromptEdit(AnalyticsEditPrompt.CustomText("an_trends_title", "Trends Title", trendsTitle))
                            } else Modifier
                        )
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = trendsSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.editMode) studio.crimson else studio.textMuted,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_trends_sub", "Trends Subtitle", trendsSub))
                        } else Modifier
                    )
                )
            }
        }
        items(topics.size) { idx ->
            val (defTopic, defMetric) = topics[idx]
            val topicText = state.text("an_trend_title_$idx", defTopic)
            val metricText = state.text("an_trend_metric_$idx", defMetric)
            StudioCard {
                Text(
                    text = topicText,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (state.editMode) studio.crimson else studio.textPrimary,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_trend_title_$idx", "Topic Title", topicText))
                        } else Modifier
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = metricText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.editMode) studio.crimson else studio.positiveGreen,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            onPromptEdit(AnalyticsEditPrompt.CustomText("an_trend_metric_$idx", "Topic Metric", metricText))
                        } else Modifier
                    )
                )
            }
        }
    }
}

@Composable
private fun TopContentCompactRow(
    video: VideoItem,
    editMode: Boolean,
    onEditTitle: () -> Unit,
    onEditViews: () -> Unit
) {
    val studio = LocalStudioColors.current
    val isShort = video.isShort
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        VideoThumbnailBox(
            thumbUrl = video.thumbUrl,
            durationSeconds = video.durationSeconds,
            width = if (isShort) 42.dp else 88.dp,
            height = if (isShort) 58.dp else 50.dp,
            cornerRadius = if (isShort) 4.dp else 8.dp,
            showDurationBadge = false
        )
        Text(
            text = video.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (editMode) studio.crimson else studio.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .then(if (editMode) Modifier.clickable(onClick = onEditTitle) else Modifier)
        )
        Text(
            text = Formatters.formatCount(video.views, compact = true),
            style = MaterialTheme.typography.bodyMedium,
            color = if (editMode) studio.crimson else studio.textMuted,
            modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditViews) else Modifier)
        )
    }
}

@Composable
fun InteractiveCurveChart(
    points: List<Float>,
    lineColor: Color,
    yLabels: List<String>,
    startDate: String,
    endDate: String,
    editMode: Boolean,
    onPointDrag: (Int, Float) -> Unit,
    onEditYLabel: (Int, String) -> Unit = { _, _ -> },
    onEditDate: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val safePoints = if (points.size >= 2) points else List(8) { 0.5f }
    var draggingIndex by remember { mutableIntStateOf(-1) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .width(40.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                yLabels.forEachIndexed { yIdx, label ->
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        color = if (editMode) studio.crimson else studio.textMuted,
                        modifier = Modifier.then(
                            if (editMode) Modifier.clickable { onEditYLabel(yIdx, label) } else Modifier
                        )
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (editMode) {
                            Modifier.pointerInput(safePoints) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val stepX = size.width / (safePoints.size - 1).toFloat()
                                        draggingIndex = safePoints.indices.minByOrNull { idx ->
                                            abs(idx * stepX - offset.x)
                                        } ?: -1
                                    },
                                    onDragEnd = { draggingIndex = -1 },
                                    onDragCancel = { draggingIndex = -1 },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        if (draggingIndex in safePoints.indices && size.height > 0) {
                                            val normalized = (1f - (change.position.y / size.height.toFloat())).coerceIn(0.05f, 0.95f)
                                            onPointDrag(draggingIndex, normalized)
                                        }
                                    }
                                )
                            }
                        } else Modifier
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val padY = 10.dp.toPx()
                    val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
                    val gridSteps = (yLabels.size - 1).coerceAtLeast(1)

                    for (i in 0..gridSteps) {
                        val y = padY + (usableH * i / gridSteps.toFloat())
                        drawLine(
                            color = studio.cardBorder,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val stepX = size.width / (safePoints.size - 1).toFloat()
                    val coords = safePoints.mapIndexed { idx, norm ->
                        val x = idx * stepX
                        val y = padY + (1f - norm.coerceIn(0.05f, 0.95f)) * usableH
                        Offset(x, y)
                    }

                    val path = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 0 until coords.size - 1) {
                            val p0 = coords[i]
                            val p1 = coords[i + 1]
                            val midX = (p0.x + p1.x) / 2f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }

                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    if (editMode) {
                        coords.forEach { pt ->
                            drawCircle(
                                color = Color.White,
                                radius = 6.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = lineColor,
                                radius = 6.dp.toPx(),
                                center = pt,
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 40.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = startDate,
                fontSize = 11.sp,
                color = if (editMode) studio.crimson else studio.textMuted,
                modifier = Modifier.then(if (editMode) Modifier.clickable { onEditDate(true) } else Modifier)
            )
            Text(
                text = endDate,
                fontSize = 11.sp,
                color = if (editMode) studio.crimson else studio.textMuted,
                modifier = Modifier.then(if (editMode) Modifier.clickable { onEditDate(false) } else Modifier)
            )
        }
    }
}
