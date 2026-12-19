package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Formatters
import com.example.model.StudioState
import com.example.model.VideoItem
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.StudioCard
import com.example.ui.components.VideoThumbnailBox
import com.example.ui.theme.LocalStudioColors
import com.example.viewmodel.ChannelViewerUiState
import com.example.viewmodel.StudioViewModel

@Composable
fun ChannelViewerScreen(
    studioState: StudioState,
    viewerState: ChannelViewerUiState,
    viewModel: StudioViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val textToolbar = LocalTextToolbar.current

    val cleanupAndBack = {
        runCatching { textToolbar.hide() }
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onBack()
    }

    BackHandler(onBack = cleanupAndBack)

    DisposableEffect(Unit) {
        onDispose {
            runCatching { textToolbar.hide() }
            keyboardController?.hide()
        }
    }

    var query by remember { mutableStateOf("") }
    var selectedSet by remember { mutableIntStateOf(0) }
    val expandedVideos = remember { mutableStateMapOf<String, Boolean>() }

    val displayedChannel = when (viewerState) {
        is ChannelViewerUiState.Success -> viewerState.channel
        else -> studioState.channel
    }

    val rankedByViews = remember(displayedChannel.videos) {
        displayedChannel.videos.sortedByDescending { it.views }
    }
    val rankMap = remember(rankedByViews) {
        rankedByViews.mapIndexed { idx, v -> v.id to (idx + 1) }.toMap()
    }

    val sets = remember(displayedChannel.videos, rankedByViews) {
        listOf(
            "Latest 6" to displayedChannel.videos.take(6),
            "All (${displayedChannel.videos.size})" to displayedChannel.videos,
            "Top 10" to rankedByViews.take(10)
        )
    }
    val activeVideos = sets.getOrNull(selectedSet)?.second ?: emptyList()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(studio.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .testTag("channel_viewer_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = cleanupAndBack,
                        modifier = Modifier.testTag("channel_viewer_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = studio.textPrimary
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.channel_viewer_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = studio.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.channel_viewer_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = studio.textMuted
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(stringResource(R.string.channel_search_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (query.isNotBlank()) {
                                    runCatching { textToolbar.hide() }
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    viewModel.fetchChannel(query)
                                }
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("channel_search_input")
                    )
                    Button(
                        onClick = {
                            runCatching { textToolbar.hide() }
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            viewModel.fetchChannel(query)
                        },
                        enabled = query.isNotBlank() && viewerState !is ChannelViewerUiState.Loading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = studio.textPrimary,
                            contentColor = studio.background
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("channel_load_button")
                    ) {
                        Text(stringResource(R.string.load_button))
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.saveChannelExplicit(displayedChannel) },
                        modifier = Modifier.testTag("channel_save_button")
                    ) {
                        Text("Save to Studio")
                    }
                    OutlinedButton(
                        onClick = { viewModel.resetToSampleData() },
                        modifier = Modifier.testTag("channel_reset_button")
                    ) {
                        Text("Reset to Sample")
                    }
                }
            }

            when (viewerState) {
                is ChannelViewerUiState.Loading -> {
                    item {
                        StudioCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp))
                                Text(
                                    text = viewerState.progressMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = studio.textPrimary
                                )
                            }
                        }
                    }
                }
                is ChannelViewerUiState.Error -> {
                    item {
                        StudioCard {
                            Text(
                                text = "Could not load channel",
                                style = MaterialTheme.typography.titleMedium,
                                color = studio.crimson
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = viewerState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = studio.textMuted
                            )
                        }
                    }
                }
                else -> Unit
            }

            // Loaded / Current Channel Overview Card
            item {
                StudioCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ChannelAvatar(
                            url = displayedChannel.thumbUrl,
                            size = 64.dp,
                            contentDescription = displayedChannel.title
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayedChannel.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = studio.textPrimary
                            )
                            Text(
                                text = "${if (displayedChannel.hiddenSubs) "Hidden" else Formatters.formatCount(displayedChannel.subscribers)} subscribers",
                                style = MaterialTheme.typography.bodyMedium,
                                color = studio.textMuted
                            )
                            Text(
                                text = "${Formatters.formatCount(displayedChannel.totalViews)} total views",
                                style = MaterialTheme.typography.bodySmall,
                                color = studio.textMuted
                            )
                        }
                    }
                }
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sets.forEachIndexed { idx, (label, _) ->
                        val active = selectedSet == idx
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) studio.textPrimary else studio.surfaceMuted,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedSet = idx }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (active) studio.background else studio.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            items(activeVideos, key = { it.id }) { video ->
                val isExpanded = expandedVideos[video.id] == true
                ChannelViewerVideoCard(
                    video = video,
                    rankPosition = rankMap[video.id] ?: 1,
                    totalVideos = displayedChannel.videos.size,
                    expanded = isExpanded,
                    onToggleExpand = { expandedVideos[video.id] = !isExpanded },
                    onOpenVideo = {
                        if (!video.id.startsWith("sample_")) {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=${video.id}"))
                            context.startActivity(intent)
                        }
                    }
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ChannelViewerVideoCard(
    video: VideoItem,
    rankPosition: Int,
    totalVideos: Int,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenVideo: () -> Unit
) {
    val studio = LocalStudioColors.current
    StudioCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenVideo),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VideoThumbnailBox(
                thumbUrl = video.thumbUrl,
                durationSeconds = video.durationSeconds,
                width = 112.dp,
                height = 63.dp,
                cornerRadius = 8.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = studio.textPrimary,
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (video.isShort) "Short (up to 3 min)" else "Long video",
                    style = MaterialTheme.typography.bodySmall,
                    color = studio.textMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = studio.cardBorder)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Views ${Formatters.formatCount(video.views)}   Likes ${Formatters.formatCount(video.likes)}   Comments ${Formatters.formatCount(video.comments)}",
                style = MaterialTheme.typography.bodySmall,
                color = studio.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = studio.textMuted
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Ranking by views", style = MaterialTheme.typography.bodySmall, color = studio.textMuted)
                    Text("$rankPosition of $totalVideos", style = MaterialTheme.typography.bodySmall, color = studio.textPrimary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Published", style = MaterialTheme.typography.bodySmall, color = studio.textMuted)
                    Text(Formatters.formatShortDate(video.publishedAt), style = MaterialTheme.typography.bodySmall, color = studio.textPrimary)
                }
            }
        }
    }
}
