package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StudioRepository
import com.example.model.ChannelData
import com.example.model.ChartDateRange
import com.example.model.SampleStudioData
import com.example.model.StudioState
import com.example.model.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ChannelViewerUiState {
    data object Idle : ChannelViewerUiState
    data class Loading(val progressMessage: String) : ChannelViewerUiState
    data class Success(val channel: ChannelData) : ChannelViewerUiState
    data class Error(val message: String) : ChannelViewerUiState
}

enum class DashboardMetricField {
    CHANNEL_TITLE,
    SUBSCRIBERS,
    VIEWS,
    WATCH_TIME,
    ESTIMATED_REVENUE
}

enum class VideoRowField {
    VIEWS,
    AVG_PERCENT,
    CTR,
    LIKES,
    COMMENTS
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StudioRepository(application.applicationContext)

    val studioState: StateFlow<StudioState> = repository.studioState.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudioState()
    )

    private val _channelViewerState = MutableStateFlow<ChannelViewerUiState>(ChannelViewerUiState.Idle)
    val channelViewerState: StateFlow<ChannelViewerUiState> = _channelViewerState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    fun refreshStudioData() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                repository.studioState.first()
                delay(1500)
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun toggleEditMode() {
        viewModelScope.launch {
            repository.updateState { it.copy(editMode = !it.editMode) }
        }
    }

    fun updateCustomText(key: String, value: String) {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateState { state ->
                state.copy(customTexts = state.customTexts + (key to trimmed))
            }
        }
    }

    fun updateMonthlyEarningLabel(index: Int, newMonth: String) {
        val trimmed = newMonth.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateState { state ->
                val list = state.monthlyEarnings.mapIndexed { idx, item ->
                    if (idx == index) item.copy(month = trimmed) else item
                }
                state.copy(monthlyEarnings = list)
            }
        }
    }

    fun updateCommentTimeAgo(commentId: String, newTimeAgo: String) {
        val trimmed = newTimeAgo.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateState { state ->
                val updated = state.comments.map { c ->
                    if (c.id == commentId) c.copy(timeAgo = trimmed) else c
                }
                state.copy(comments = updated)
            }
        }
    }

    fun cycleThemeMode(currentlyDark: Boolean) {
        viewModelScope.launch {
            val next = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
            repository.updateState { it.copy(themeMode = next) }
        }
    }

    fun cycleDashboardStatus(field: DashboardMetricField) {
        viewModelScope.launch {
            repository.updateState { state ->
                val ch = state.channel
                val updated = when (field) {
                    DashboardMetricField.VIEWS -> ch.copy(viewsStatus = ch.viewsStatus.next())
                    DashboardMetricField.WATCH_TIME -> ch.copy(watchTimeStatus = ch.watchTimeStatus.next())
                    DashboardMetricField.SUBSCRIBERS -> ch.copy(subsStatus = ch.subsStatus.next())
                    DashboardMetricField.ESTIMATED_REVENUE -> ch.copy(revenueStatus = ch.revenueStatus.next())
                    DashboardMetricField.CHANNEL_TITLE -> ch
                }
                state.copy(channel = updated)
            }
        }
    }

    fun updateDashboardMetric(field: DashboardMetricField, rawValue: String) {
        val trimmed = rawValue.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateState { state ->
                val ch = state.channel
                val updated = when (field) {
                    DashboardMetricField.CHANNEL_TITLE -> ch.copy(title = trimmed)
                    DashboardMetricField.SUBSCRIBERS -> {
                        val parsed = trimmed.replace(",", "").toLongOrNull() ?: return@updateState state
                        ch.copy(subscribers = parsed.coerceAtLeast(0L), hiddenSubs = false)
                    }
                    DashboardMetricField.VIEWS -> {
                        val parsed = trimmed.replace(",", "").toLongOrNull() ?: return@updateState state
                        ch.copy(totalViews = parsed.coerceAtLeast(0L))
                    }
                    DashboardMetricField.WATCH_TIME -> {
                        val parsed = trimmed.replace(",", "").toLongOrNull() ?: return@updateState state
                        ch.copy(watchTimeHours = parsed.coerceAtLeast(0L))
                    }
                    DashboardMetricField.ESTIMATED_REVENUE -> {
                        val parsed = trimmed.replace("$", "").replace(",", "").toDoubleOrNull()
                            ?: return@updateState state
                        ch.copy(estimatedRevenue = parsed.coerceAtLeast(0.0))
                    }
                }
                state.copy(channel = updated)
            }
        }
    }

    fun cycleVideoRowStatus(videoId: String, field: VideoRowField) {
        viewModelScope.launch {
            repository.updateState { state ->
                val updatedVideos = state.channel.videos.map { v ->
                    if (v.id != videoId) v
                    else when (field) {
                        VideoRowField.VIEWS -> v.copy(viewsStatus = v.viewsStatus.next())
                        VideoRowField.CTR -> v.copy(ctrStatus = v.ctrStatus.next())
                        VideoRowField.AVG_PERCENT -> v.copy(avgViewStatus = v.avgViewStatus.next())
                        VideoRowField.LIKES -> v.copy(likesStatus = v.likesStatus.next())
                        VideoRowField.COMMENTS -> v
                    }
                }
                state.copy(channel = state.channel.copy(videos = updatedVideos))
            }
        }
    }

    fun updateVideoMetric(videoId: String, field: VideoRowField, rawValue: String) {
        val cleaned = rawValue.trim().replace(",", "").replace("%", "")
        viewModelScope.launch {
            repository.updateState { state ->
                val updatedVideos = state.channel.videos.map { v ->
                    if (v.id != videoId) v
                    else when (field) {
                        VideoRowField.VIEWS -> v.copy(views = cleaned.toLongOrNull()?.coerceAtLeast(0L) ?: v.views)
                        VideoRowField.LIKES -> v.copy(likes = cleaned.toLongOrNull()?.coerceAtLeast(0L) ?: v.likes)
                        VideoRowField.COMMENTS -> v.copy(comments = cleaned.toLongOrNull()?.coerceAtLeast(0L) ?: v.comments)
                        VideoRowField.CTR -> v.copy(ctrPercent = cleaned.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: v.ctrPercent)
                        VideoRowField.AVG_PERCENT -> v.copy(avgPercentageViewed = cleaned.toDoubleOrNull()?.coerceIn(0.0, 500.0) ?: v.avgPercentageViewed)
                    }
                }
                state.copy(channel = state.channel.copy(videos = updatedVideos))
            }
        }
    }

    fun updateVideoTitle(videoId: String, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateState { state ->
                val updatedVideos = state.channel.videos.map { v ->
                    if (v.id == videoId) v.copy(title = trimmed) else v
                }
                state.copy(channel = state.channel.copy(videos = updatedVideos))
            }
        }
    }

    fun updateVideoTimeLabel(videoId: String, newLabel: String) {
        val trimmed = newLabel.trim()
        viewModelScope.launch {
            repository.updateState { state ->
                val updatedVideos = state.channel.videos.map { v ->
                    if (v.id == videoId) v.copy(customTimeLabel = trimmed.ifEmpty { null }) else v
                }
                state.copy(channel = state.channel.copy(videos = updatedVideos))
            }
        }
    }

    fun updateVideoRankLabel(videoId: String, newLabel: String) {
        val trimmed = newLabel.trim()
        viewModelScope.launch {
            repository.updateState { state ->
                val updatedVideos = state.channel.videos.map { v ->
                    if (v.id == videoId) v.copy(customRankLabel = trimmed.ifEmpty { null }) else v
                }
                state.copy(channel = state.channel.copy(videos = updatedVideos))
            }
        }
    }

    fun updateChartPoint(chartKey: String, index: Int, normalizedValue: Float) {
        viewModelScope.launch {
            repository.updateState { state ->
                val current = state.chartCurves[chartKey]
                    ?: SampleStudioData.defaultChartCurves()[chartKey]
                    ?: List(8) { 0.5f }
                val mutable = current.toMutableList()
                if (index in mutable.indices) {
                    mutable[index] = normalizedValue.coerceIn(0.05f, 0.95f)
                }
                state.copy(chartCurves = state.chartCurves + (chartKey to mutable))
            }
        }
    }

    fun updateOverviewNote(chartKey: String, newNote: String) {
        val trimmed = newNote.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateState { state ->
                state.copy(overviewNotes = state.overviewNotes + (chartKey to trimmed))
            }
        }
    }

    fun updateChartDateRange(chartKey: String, isStart: Boolean, newDate: String) {
        val trimmed = newDate.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateState { state ->
                val current = state.chartDateRanges[chartKey]
                    ?: SampleStudioData.defaultChartDateRanges()[chartKey]
                    ?: ChartDateRange("28 Apr", "25 May")
                val updated = if (isStart) current.copy(start = trimmed) else current.copy(end = trimmed)
                state.copy(chartDateRanges = state.chartDateRanges + (chartKey to updated))
            }
        }
    }

    fun updateAudienceSegment(segmentIndex: Int, rawPct: String) {
        val parsed = rawPct.trim().replace("%", "").toFloatOrNull()?.coerceIn(0f, 100f) ?: return
        viewModelScope.launch {
            repository.updateState { state ->
                when (segmentIndex) {
                    0 -> state.copy(newViewersPct = parsed)
                    1 -> state.copy(casualViewersPct = parsed)
                    else -> state.copy(regularViewersPct = parsed)
                }
            }
        }
    }

    fun updateRevenueHeader(rawAmount: String) {
        val parsed = rawAmount.trim().replace("$", "").replace(",", "").toDoubleOrNull()?.coerceAtLeast(0.0) ?: return
        viewModelScope.launch {
            repository.updateState { it.copy(revenueHeaderOverride = parsed) }
        }
    }

    fun updateRevenueNote(newNote: String) {
        val trimmed = newNote.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateState { it.copy(revenueNoteOverride = trimmed) }
        }
    }

    fun updateMonthlyEarningProgress(index: Int, progress: Float) {
        val clamped = progress.coerceIn(0f, 1f)
        viewModelScope.launch {
            repository.updateState { state ->
                val list = state.monthlyEarnings.mapIndexed { idx, item ->
                    if (idx == index) {
                        val maxAmount = 26_167.38
                        item.copy(
                            progress = clamped,
                            amount = (clamped * maxAmount * 100).toLong() / 100.0
                        )
                    } else item
                }
                state.copy(monthlyEarnings = list)
            }
        }
    }

    fun updateMonthlyEarningAmount(index: Int, rawAmount: String) {
        val parsed = rawAmount.trim().replace("$", "").replace(",", "").toDoubleOrNull()?.coerceAtLeast(0.0) ?: return
        viewModelScope.launch {
            repository.updateState { state ->
                val maxAmount = 26_167.38
                val list = state.monthlyEarnings.mapIndexed { idx, item ->
                    if (idx == index) {
                        item.copy(
                            amount = parsed,
                            progress = (parsed / maxAmount).toFloat().coerceIn(0.02f, 1f)
                        )
                    } else item
                }
                state.copy(monthlyEarnings = list)
            }
        }
    }

    fun updateEarnProgress(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        viewModelScope.launch {
            repository.updateState { state ->
                state.copy(
                    earnProgressOverride = clamped,
                    earnAmountOverride = ((clamped * 100.0) * 100).toLong() / 100.0
                )
            }
        }
    }

    fun updateEarnAmountExact(rawAmount: String) {
        val parsed = rawAmount.trim().replace("$", "").replace(",", "").toDoubleOrNull()?.coerceAtLeast(0.0) ?: return
        viewModelScope.launch {
            repository.updateState { state ->
                state.copy(
                    earnAmountOverride = parsed,
                    earnProgressOverride = (parsed / 100.0).toFloat().coerceIn(0f, 1f)
                )
            }
        }
    }

    fun updateEarnThresholdText(newText: String) {
        val trimmed = newText.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateState { it.copy(earnThresholdText = trimmed) }
        }
    }

    fun updateCommunityStats(isComments: Boolean, rawValue: String) {
        val parsed = rawValue.trim().replace(",", "").toLongOrNull()?.coerceAtLeast(0L) ?: return
        viewModelScope.launch {
            repository.updateState { state ->
                if (isComments) state.copy(comments28dOverride = parsed)
                else state.copy(monthlyAudienceOverride = parsed)
            }
        }
    }

    fun updateCommentText(commentId: String, newText: String) {
        val trimmed = newText.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateState { state ->
                val updated = state.comments.map { c ->
                    if (c.id == commentId) c.copy(text = trimmed) else c
                }
                state.copy(comments = updated)
            }
        }
    }

    fun updateCommentHandle(commentId: String, newHandle: String) {
        val trimmed = newHandle.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateState { state ->
                val updated = state.comments.map { c ->
                    if (c.id == commentId) c.copy(authorHandle = trimmed) else c
                }
                state.copy(comments = updated)
            }
        }
    }

    fun updateCommentLikes(commentId: String, rawLikes: String) {
        val parsed = rawLikes.trim().replace(",", "").toIntOrNull()?.coerceAtLeast(0) ?: return
        viewModelScope.launch {
            repository.updateState { state ->
                val updated = state.comments.map { c ->
                    if (c.id == commentId) c.copy(likes = parsed) else c
                }
                state.copy(comments = updated)
            }
        }
    }

    fun updateSpotlightCreator(index: Int, name: String? = null, handle: String? = null, countLabel: String? = null) {
        viewModelScope.launch {
            repository.updateState { state ->
                val updated = state.spotlightCreators.mapIndexed { idx, person ->
                    if (idx == index) {
                        person.copy(
                            name = name?.trim()?.ifEmpty { person.name } ?: person.name,
                            handle = handle?.trim()?.ifEmpty { person.handle } ?: person.handle,
                            commentCountLabel = countLabel?.trim()?.ifEmpty { person.commentCountLabel } ?: person.commentCountLabel
                        )
                    } else person
                }
                state.copy(spotlightCreators = updated)
            }
        }
    }

    fun toggleCommentLike(commentId: String) {
        viewModelScope.launch {
            repository.updateState { state ->
                val updated = state.comments.map { c ->
                    if (c.id == commentId) {
                        val nextLiked = !c.isLiked
                        c.copy(
                            isLiked = nextLiked,
                            likes = if (nextLiked) c.likes + 1 else (c.likes - 1).coerceAtLeast(0)
                        )
                    } else c
                }
                state.copy(comments = updated)
            }
        }
    }

    fun toggleCommentHeart(commentId: String) {
        viewModelScope.launch {
            repository.updateState { state ->
                val updated = state.comments.map { c ->
                    if (c.id == commentId) c.copy(isHearted = !c.isHearted) else c
                }
                state.copy(comments = updated)
            }
        }
    }

    fun fetchChannel(query: String) {
        viewModelScope.launch {
            _channelViewerState.value = ChannelViewerUiState.Loading("Connecting...")
            val result = repository.fetchYouTubeChannel(query) { msg ->
                _channelViewerState.value = ChannelViewerUiState.Loading(msg)
            }
            result.onSuccess { channel ->
                _channelViewerState.value = ChannelViewerUiState.Success(channel)
                repository.updateState { state ->
                    state.copy(
                        channel = channel,
                        earnAmountOverride = null,
                        earnProgressOverride = null,
                        comments28dOverride = null,
                        monthlyAudienceOverride = null,
                        revenueHeaderOverride = null,
                        revenueNoteOverride = null
                    )
                }
            }.onFailure { err ->
                _channelViewerState.value = ChannelViewerUiState.Error(
                    err.message ?: "Unable to load channel"
                )
            }
        }
    }

    fun saveChannelExplicit(channel: ChannelData) {
        viewModelScope.launch {
            repository.updateState { it.copy(channel = channel) }
        }
    }

    fun resetToSampleData() {
        viewModelScope.launch {
            _channelViewerState.value = ChannelViewerUiState.Idle
            repository.updateState {
                StudioState(themeMode = it.themeMode)
            }
        }
    }
}
