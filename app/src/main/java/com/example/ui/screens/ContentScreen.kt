package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ContentSort
import com.example.model.ContentVisibilityFilter
import com.example.model.Formatters
import com.example.model.StudioState
import com.example.model.VideoItem
import com.example.ui.components.ContentRefreshSkeleton
import com.example.ui.components.EditValueDialog
import com.example.ui.components.MonetizationDollarIcon
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioPullToRefreshBox
import com.example.ui.components.VideoThumbnailBox
import com.example.ui.theme.LocalStudioColors
import com.example.viewmodel.StudioViewModel
import com.example.viewmodel.VideoRowField

private sealed interface ContentEditPrompt {
    data class Title(val video: VideoItem) : ContentEditPrompt
    data class Metric(val video: VideoItem, val field: VideoRowField, val label: String, val initial: String) : ContentEditPrompt
    data class TimeLabel(val video: VideoItem, val initial: String) : ContentEditPrompt
    data class CustomText(val key: String, val label: String, val initial: String) : ContentEditPrompt
}

@Composable
fun ContentScreen(
    state: StudioState,
    viewModel: StudioViewModel,
    showSearch: Boolean,
    onOpenChannelViewer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val textToolbar = LocalTextToolbar.current

    LaunchedEffect(showSearch) {
        if (!showSearch) {
            runCatching { textToolbar.hide() }
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf(ContentSort.NEWEST) }
    var typeFilter by remember { mutableStateOf(ContentVisibilityFilter.ALL) }
    var minViewsFilter by remember { mutableLongStateOf(0L) }

    var showSortMenu by remember { mutableStateOf(false) }
    var showTypeMenu by remember { mutableStateOf(false) }
    var showViewsMenu by remember { mutableStateOf(false) }

    var activeEdit by remember { mutableStateOf<ContentEditPrompt?>(null) }
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    val filteredVideos = remember(state.channel.videos, searchQuery, sortOption, typeFilter, minViewsFilter) {
        state.channel.videos
            .filter { video ->
                val matchesQuery = searchQuery.isBlank() || video.title.contains(searchQuery, ignoreCase = true)
                val matchesType = when (typeFilter) {
                    ContentVisibilityFilter.ALL -> true
                    ContentVisibilityFilter.LONG -> !video.isShort
                    ContentVisibilityFilter.SHORTS -> video.isShort
                }
                val matchesViews = video.views >= minViewsFilter
                matchesQuery && matchesType && matchesViews
            }
            .let { list ->
                when (sortOption) {
                    ContentSort.NEWEST -> list
                    ContentSort.MOST_VIEWED -> list.sortedByDescending { it.views }
                    ContentSort.MOST_LIKED -> list.sortedByDescending { it.likes }
                }
            }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
        ) {
            // Filter Chips Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = studio.surfaceMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            sortOption = ContentSort.NEWEST
                            typeFilter = ContentVisibilityFilter.ALL
                            minViewsFilter = 0L
                            searchQuery = ""
                        }
                ) {
                    Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Reset filters",
                            tint = studio.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Box {
                    val sortLabel = if (sortOption == ContentSort.NEWEST) state.text("content_chip_sort", "Sort by") else sortOption.label
                    FilterDropdownChip(
                        label = sortLabel,
                        active = sortOption != ContentSort.NEWEST,
                        editMode = state.editMode && sortOption == ContentSort.NEWEST,
                        onClick = {
                            if (state.editMode && sortOption == ContentSort.NEWEST) {
                                activeEdit = ContentEditPrompt.CustomText("content_chip_sort", "Chip Label", sortLabel)
                            } else {
                                showSortMenu = true
                            }
                        }
                    )
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        ContentSort.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    sortOption = option
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }

                Box {
                    val visLabel = if (typeFilter == ContentVisibilityFilter.ALL) state.text("content_chip_vis", "Visibility") else typeFilter.label
                    FilterDropdownChip(
                        label = visLabel,
                        active = typeFilter != ContentVisibilityFilter.ALL,
                        editMode = state.editMode && typeFilter == ContentVisibilityFilter.ALL,
                        onClick = {
                            if (state.editMode && typeFilter == ContentVisibilityFilter.ALL) {
                                activeEdit = ContentEditPrompt.CustomText("content_chip_vis", "Chip Label", visLabel)
                            } else {
                                showTypeMenu = true
                            }
                        }
                    )
                    DropdownMenu(expanded = showTypeMenu, onDismissRequest = { showTypeMenu = false }) {
                        ContentVisibilityFilter.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    typeFilter = option
                                    showTypeMenu = false
                                }
                            )
                        }
                    }
                }

                Box {
                    val viewsLabel = when (minViewsFilter) {
                        1_000L -> "1K+ views"
                        10_000L -> "10K+ views"
                        50_000L -> "50K+ views"
                        else -> state.text("content_chip_views", "Views")
                    }
                    FilterDropdownChip(
                        label = viewsLabel,
                        active = minViewsFilter > 0L,
                        editMode = state.editMode && minViewsFilter == 0L,
                        onClick = {
                            if (state.editMode && minViewsFilter == 0L) {
                                activeEdit = ContentEditPrompt.CustomText("content_chip_views", "Chip Label", viewsLabel)
                            } else {
                                showViewsMenu = true
                            }
                        }
                    )
                    DropdownMenu(expanded = showViewsMenu, onDismissRequest = { showViewsMenu = false }) {
                        listOf(0L to "All views", 1_000L to "1K+ views", 10_000L to "10K+ views", 50_000L to "50K+ views").forEach { (minVal, title) ->
                            DropdownMenuItem(
                                text = { Text(title) },
                                onClick = {
                                    minViewsFilter = minVal
                                    showViewsMenu = false
                                }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter videos by title...") },
                    singleLine = true,
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("content_search_input")
                )
            }

            StudioPullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.refreshStudioData() },
                modifier = Modifier.fillMaxSize()
            ) {
                if (isRefreshing) {
                    ContentRefreshSkeleton()
                } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("content_video_list"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (filteredVideos.isEmpty()) {
                        item {
                            StudioCard(onClick = onOpenChannelViewer) {
                                Text(
                                    text = "No matching videos found.",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = studio.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Adjust your filters or tap here to load a public channel from Channel Viewer.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = studio.textMuted
                                )
                            }
                        }
                    } else {
                        items(filteredVideos, key = { it.id }) { video ->
                            val defaultTime = Formatters.formatRelativeAgo(video.publishedAt)
                            ContentVideoRow(
                                video = video,
                                timeLabel = video.customTimeLabel ?: defaultTime,
                                editMode = state.editMode,
                                onOpenVideo = {
                                    if (!video.id.startsWith("sample_")) {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=${video.id}"))
                                        context.startActivity(intent)
                                    }
                                },
                                onEditTitle = { activeEdit = ContentEditPrompt.Title(video) },
                                onEditViews = {
                                    activeEdit = ContentEditPrompt.Metric(video, VideoRowField.VIEWS, "Video Views", video.views.toString())
                                },
                                onEditLikes = {
                                    activeEdit = ContentEditPrompt.Metric(video, VideoRowField.LIKES, "Video Likes", video.likes.toString())
                                },
                                onEditComments = {
                                    activeEdit = ContentEditPrompt.Metric(video, VideoRowField.COMMENTS, "Video Comments", video.comments.toString())
                                },
                                onEditTimeLabel = {
                                    activeEdit = ContentEditPrompt.TimeLabel(video, video.customTimeLabel ?: defaultTime)
                                }
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
                }
            }
        }
    }

    activeEdit?.let { prompt ->
        when (prompt) {
            is ContentEditPrompt.Title -> EditValueDialog(
                title = "Video Title",
                initialValue = prompt.video.title,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { newVal -> viewModel.updateVideoTitle(prompt.video.id, newVal) }
            )
            is ContentEditPrompt.Metric -> EditValueDialog(
                title = prompt.label,
                initialValue = prompt.initial,
                isNumeric = true,
                onDismiss = { activeEdit = null },
                onConfirm = { newVal -> viewModel.updateVideoMetric(prompt.video.id, prompt.field, newVal) }
            )
            is ContentEditPrompt.TimeLabel -> EditValueDialog(
                title = "Time Label",
                initialValue = prompt.initial,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { newVal -> viewModel.updateVideoTimeLabel(prompt.video.id, newVal) }
            )
            is ContentEditPrompt.CustomText -> EditValueDialog(
                title = prompt.label,
                initialValue = prompt.initial,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { newVal -> viewModel.updateCustomText(prompt.key, newVal) }
            )
        }
    }
}

@Composable
private fun FilterDropdownChip(
    label: String,
    active: Boolean,
    editMode: Boolean = false,
    onClick: () -> Unit
) {
    val studio = LocalStudioColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) studio.textPrimary else studio.surfaceMuted,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = when {
                    editMode -> studio.crimson
                    active -> studio.background
                    else -> studio.textPrimary
                }
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = if (active) studio.background else studio.textPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun ContentVideoRow(
    video: VideoItem,
    timeLabel: String,
    editMode: Boolean,
    onOpenVideo: () -> Unit,
    onEditTitle: () -> Unit,
    onEditViews: () -> Unit,
    onEditLikes: () -> Unit,
    onEditComments: () -> Unit,
    onEditTimeLabel: () -> Unit
) {
    val studio = LocalStudioColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = if (editMode) onEditTitle else onOpenVideo),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        VideoThumbnailBox(
            thumbUrl = video.thumbUrl,
            durationSeconds = video.durationSeconds,
            width = 140.dp,
            height = 79.dp,
            cornerRadius = 8.dp,
            showDurationBadge = true
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (editMode) studio.crimson else studio.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Video options",
                            tint = studio.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        if (!video.id.startsWith("sample_")) {
                            DropdownMenuItem(
                                text = { Text("Watch on YouTube") },
                                onClick = {
                                    menuExpanded = false
                                    onOpenVideo()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Edit title") },
                            onClick = {
                                menuExpanded = false
                                onEditTitle()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit views") },
                            onClick = {
                                menuExpanded = false
                                onEditViews()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit likes") },
                            onClick = {
                                menuExpanded = false
                                onEditLikes()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit comments") },
                            onClick = {
                                menuExpanded = false
                                onEditComments()
                            }
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.BarChart,
                    contentDescription = null,
                    tint = studio.textMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = Formatters.formatCount(video.views, compact = true),
                    fontSize = 12.sp,
                    color = if (editMode) studio.crimson else studio.textMuted,
                    modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditViews) else Modifier)
                )
                Text(text = "•", fontSize = 12.sp, color = studio.textMuted)
                Text(
                    text = timeLabel,
                    fontSize = 12.sp,
                    color = if (editMode) studio.crimson else studio.textMuted,
                    modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditTimeLabel) else Modifier)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MonetizationDollarIcon(
                    tint = studio.positiveGreen,
                    contentDescription = "Monetized",
                    modifier = Modifier.size(17.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditLikes) else Modifier)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ThumbUp,
                        contentDescription = null,
                        tint = studio.textMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = Formatters.formatCount(video.likes),
                        fontSize = 12.sp,
                        color = if (editMode) studio.crimson else studio.textMuted
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditComments) else Modifier)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = studio.textMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = Formatters.formatCount(video.comments),
                        fontSize = 12.sp,
                        color = if (editMode) studio.crimson else studio.textMuted
                    )
                }
            }
        }
    }
}
