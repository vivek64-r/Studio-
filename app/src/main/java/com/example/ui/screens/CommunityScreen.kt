package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.CommentItem
import com.example.model.Formatters
import com.example.model.SpotlightCreator
import com.example.model.StudioState
import com.example.ui.components.CommunityRefreshSkeleton
import com.example.ui.components.EditValueDialog
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioPullToRefreshBox
import com.example.ui.components.VideoThumbnailBox
import com.example.ui.theme.LocalStudioColors
import com.example.viewmodel.StudioViewModel

private sealed interface CommunityEditPrompt {
    data class CommentsCount(val current: String) : CommunityEditPrompt
    data class AudienceCount(val current: String) : CommunityEditPrompt
    data class CommentHandle(val commentId: String, val current: String) : CommunityEditPrompt
    data class CommentTimeAgo(val commentId: String, val current: String) : CommunityEditPrompt
    data class CommentText(val commentId: String, val current: String) : CommunityEditPrompt
    data class CommentLikes(val commentId: String, val current: String) : CommunityEditPrompt
    data class SpotlightName(val index: Int, val current: String) : CommunityEditPrompt
    data class SpotlightHandle(val index: Int, val current: String) : CommunityEditPrompt
    data class SpotlightCount(val index: Int, val current: String) : CommunityEditPrompt
    data class CustomText(val key: String, val label: String, val current: String) : CommunityEditPrompt
}

@Composable
fun CommunityScreen(
    state: StudioState,
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val totalComments = state.comments28dOverride ?: state.channel.videos.sumOf { it.comments }
    val monthlyAudience = state.monthlyAudienceOverride ?: state.channel.subscribers
    val expandedReplies = remember { mutableStateMapOf<String, Boolean>() }
    var activeEdit by remember { mutableStateOf<CommunityEditPrompt?>(null) }
    var showAllComments by remember { mutableStateOf(false) }
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    val latestVideo = state.channel.videos.firstOrNull()

    StudioPullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.refreshStudioData() },
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            if (isRefreshing) {
                CommunityRefreshSkeleton(modifier = Modifier.widthIn(max = 600.dp))
            } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .testTag("community_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            // Top 2-column stats grid
            item {
                val comments28dLabel = state.text("com_lbl_comments", "Comments 28D")
                val audience28dLabel = state.text("com_lbl_audience", "Monthly audience 28D")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudioCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = comments28dLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.editMode) studio.crimson else studio.textMuted,
                            modifier = Modifier.then(
                                if (state.editMode) Modifier.clickable {
                                    activeEdit = CommunityEditPrompt.CustomText("com_lbl_comments", "Stat Label", comments28dLabel)
                                } else Modifier
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatCount(totalComments, compact = true),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.editMode) studio.crimson else studio.textPrimary,
                            modifier = Modifier.then(
                                if (state.editMode) Modifier.clickable {
                                    activeEdit = CommunityEditPrompt.CommentsCount(totalComments.toString())
                                } else Modifier
                            )
                        )
                    }
                    StudioCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = audience28dLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.editMode) studio.crimson else studio.textMuted,
                            modifier = Modifier.then(
                                if (state.editMode) Modifier.clickable {
                                    activeEdit = CommunityEditPrompt.CustomText("com_lbl_audience", "Stat Label", audience28dLabel)
                                } else Modifier
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatCount(monthlyAudience, compact = true),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.editMode) studio.crimson else studio.textPrimary,
                            modifier = Modifier.then(
                                if (state.editMode) Modifier.clickable {
                                    activeEdit = CommunityEditPrompt.AudienceCount(monthlyAudience.toString())
                                } else Modifier
                            )
                        )
                    }
                }
            }

            item {
                val defaultBanner = if (state.channel.isSampleData) "SIMULATED · SAMPLE DATA" else "CHANNEL ENGAGEMENT"
                val bannerText = state.text("com_sim_banner", defaultBanner)
                Text(
                    text = bannerText,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                    color = if (state.editMode) studio.crimson else studio.textMuted,
                    modifier = Modifier.then(
                        if (state.editMode) Modifier.clickable {
                            activeEdit = CommunityEditPrompt.CustomText("com_sim_banner", "Banner Label", bannerText)
                        } else Modifier
                    )
                )
            }

            // Comments Header
            item {
                val comHeading = state.text("com_heading", "Comments")
                val viewAllDefault = if (showAllComments) "Show top" else "View all"
                val viewAllText = state.text("com_view_all_${showAllComments}", viewAllDefault)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = comHeading,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (state.editMode) studio.crimson else studio.textPrimary,
                        modifier = Modifier.then(
                            if (state.editMode) Modifier.clickable {
                                activeEdit = CommunityEditPrompt.CustomText("com_heading", "Section Title", comHeading)
                            } else Modifier
                        )
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .border(1.dp, studio.cardBorder, RoundedCornerShape(20.dp))
                            .clickable {
                                if (state.editMode) {
                                    activeEdit = CommunityEditPrompt.CustomText("com_view_all_${showAllComments}", "Button Text", viewAllText)
                                } else {
                                    showAllComments = !showAllComments
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = viewAllText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (state.editMode) studio.crimson else studio.textPrimary
                        )
                    }
                }
            }

            // Comments Card
            item {
                val cardVideoTitle = state.text("com_video_title", latestVideo?.title ?: "I tried this for 30 days")
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cardVideoTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (state.editMode) studio.crimson else studio.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (state.editMode) Modifier.clickable {
                                        activeEdit = CommunityEditPrompt.CustomText("com_video_title", "Video Title", cardVideoTitle)
                                    } else Modifier
                                )
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        VideoThumbnailBox(
                            thumbUrl = latestVideo?.thumbUrl ?: "",
                            durationSeconds = latestVideo?.durationSeconds ?: 0,
                            width = 64.dp,
                            height = 36.dp,
                            cornerRadius = 4.dp,
                            showDurationBadge = false
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    val displayedComments = if (showAllComments) state.comments else state.comments.take(2)
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        displayedComments.forEach { comment ->
                            val replyText = state.text(
                                "com_creator_reply_${comment.id}",
                                "Creator reply: Thank you so much for watching and sharing feedback!"
                            )
                            CommentItemRow(
                                comment = comment,
                                creatorReplyText = replyText,
                                editMode = state.editMode,
                                repliesExpanded = expandedReplies[comment.id] == true,
                                onToggleLike = { viewModel.toggleCommentLike(comment.id) },
                                onToggleHeart = { viewModel.toggleCommentHeart(comment.id) },
                                onToggleReplies = {
                                    expandedReplies[comment.id] = !(expandedReplies[comment.id] ?: false)
                                },
                                onEditHandle = {
                                    activeEdit = CommunityEditPrompt.CommentHandle(comment.id, comment.authorHandle)
                                },
                                onEditTimeAgo = {
                                    activeEdit = CommunityEditPrompt.CommentTimeAgo(comment.id, comment.timeAgo)
                                },
                                onEditText = {
                                    activeEdit = CommunityEditPrompt.CommentText(comment.id, comment.text)
                                },
                                onEditLikes = {
                                    activeEdit = CommunityEditPrompt.CommentLikes(comment.id, comment.likes.toString())
                                },
                                onEditReply = {
                                    activeEdit = CommunityEditPrompt.CustomText("com_creator_reply_${comment.id}", "Creator Reply", replyText)
                                }
                            )
                        }
                    }
                }
            }

            // Community Spotlight
            item {
                val spotlightTitle = state.text("com_spotlight_title", stringResource(R.string.community_spotlight))
                val spotlightSub = state.text(
                    "com_spotlight_sub",
                    "Weekly highlight of your most engaged audience members, including your top commenters"
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = spotlightTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (state.editMode) studio.crimson else studio.textPrimary,
                        modifier = Modifier.then(
                            if (state.editMode) Modifier.clickable {
                                activeEdit = CommunityEditPrompt.CustomText("com_spotlight_title", "Spotlight Title", spotlightTitle)
                            } else Modifier
                        )
                    )
                    Text(
                        text = spotlightSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.editMode) studio.crimson else studio.textMuted,
                        modifier = Modifier.then(
                            if (state.editMode) Modifier.clickable {
                                activeEdit = CommunityEditPrompt.CustomText("com_spotlight_sub", "Spotlight Subtitle", spotlightSub)
                            } else Modifier
                        )
                    )
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(state.spotlightCreators) { index, person ->
                        SpotlightCard(
                            person = person,
                            editMode = state.editMode,
                            onEditName = { activeEdit = CommunityEditPrompt.SpotlightName(index, person.name) },
                            onEditHandle = { activeEdit = CommunityEditPrompt.SpotlightHandle(index, person.handle) },
                            onEditCount = { activeEdit = CommunityEditPrompt.SpotlightCount(index, person.commentCountLabel) }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
            }
        }
    }

    activeEdit?.let { prompt ->
        when (prompt) {
            is CommunityEditPrompt.CommentsCount -> EditValueDialog(
                title = "Comments 28D",
                initialValue = prompt.current,
                isNumeric = true,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateCommunityStats(isComments = true, rawValue = it) }
            )
            is CommunityEditPrompt.AudienceCount -> EditValueDialog(
                title = "Monthly Audience 28D",
                initialValue = prompt.current,
                isNumeric = true,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateCommunityStats(isComments = false, rawValue = it) }
            )
            is CommunityEditPrompt.CommentHandle -> EditValueDialog(
                title = "Commenter Handle",
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateCommentHandle(prompt.commentId, it) }
            )
            is CommunityEditPrompt.CommentTimeAgo -> EditValueDialog(
                title = "Time Ago",
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateCommentTimeAgo(prompt.commentId, it) }
            )
            is CommunityEditPrompt.CommentText -> EditValueDialog(
                title = "Comment Text",
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateCommentText(prompt.commentId, it) }
            )
            is CommunityEditPrompt.CommentLikes -> EditValueDialog(
                title = "Comment Likes",
                initialValue = prompt.current,
                isNumeric = true,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateCommentLikes(prompt.commentId, it) }
            )
            is CommunityEditPrompt.SpotlightName -> EditValueDialog(
                title = "Creator Name",
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateSpotlightCreator(prompt.index, name = it) }
            )
            is CommunityEditPrompt.SpotlightHandle -> EditValueDialog(
                title = "Creator Handle",
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateSpotlightCreator(prompt.index, handle = it) }
            )
            is CommunityEditPrompt.SpotlightCount -> EditValueDialog(
                title = "Comment Count",
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateSpotlightCreator(prompt.index, countLabel = it) }
            )
            is CommunityEditPrompt.CustomText -> EditValueDialog(
                title = prompt.label,
                initialValue = prompt.current,
                isNumeric = false,
                onDismiss = { activeEdit = null },
                onConfirm = { viewModel.updateCustomText(prompt.key, it) }
            )
        }
    }
}

@Composable
private fun CommentItemRow(
    comment: CommentItem,
    creatorReplyText: String,
    editMode: Boolean,
    repliesExpanded: Boolean,
    onToggleLike: () -> Unit,
    onToggleHeart: () -> Unit,
    onToggleReplies: () -> Unit,
    onEditHandle: () -> Unit,
    onEditTimeAgo: () -> Unit,
    onEditText: () -> Unit,
    onEditLikes: () -> Unit,
    onEditReply: () -> Unit
) {
    val studio = LocalStudioColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(comment.avatarColorHex)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = comment.authorInitial,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = comment.authorHandle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (editMode) studio.crimson else studio.textMuted,
                    modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditHandle) else Modifier)
                )
                Text(
                    text = "•",
                    style = MaterialTheme.typography.bodySmall,
                    color = studio.textMuted
                )
                Text(
                    text = comment.timeAgo,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (editMode) studio.crimson else studio.textMuted,
                    modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditTimeAgo) else Modifier)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = comment.text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (editMode) studio.crimson else studio.textPrimary,
                modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditText) else Modifier)
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = onToggleLike, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (comment.isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                        contentDescription = "Like comment",
                        tint = if (comment.isLiked) studio.linkBlue else studio.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = comment.likes.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (editMode) studio.crimson else studio.textMuted,
                    modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditLikes) else Modifier)
                )
                IconButton(onClick = {}, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.ThumbDown,
                        contentDescription = "Dislike comment",
                        tint = studio.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onToggleReplies, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "View replies",
                        tint = studio.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onToggleHeart, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (comment.isHearted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Heart comment",
                        tint = if (comment.isHearted) studio.crimson else studio.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (comment.repliesCount > 0) {
                val replyLabel = if (comment.repliesCount == 1) "View 1 reply" else "View all ${comment.repliesCount} replies"
                Text(
                    text = if (repliesExpanded) "Hide replies" else replyLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = studio.linkBlue,
                    modifier = Modifier
                        .clickable(onClick = onToggleReplies)
                        .padding(vertical = 4.dp)
                )
                AnimatedVisibility(visible = repliesExpanded) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = studio.surfaceMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .then(if (editMode) Modifier.clickable(onClick = onEditReply) else Modifier)
                    ) {
                        Text(
                            text = creatorReplyText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (editMode) studio.crimson else studio.textPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotlightCard(
    person: SpotlightCreator,
    editMode: Boolean,
    onEditName: () -> Unit,
    onEditHandle: () -> Unit,
    onEditCount: () -> Unit
) {
    val studio = LocalStudioColors.current
    val cardShape = RoundedCornerShape(14.dp)
    Surface(
        shape = cardShape,
        color = studio.cardBackground,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = androidx.compose.foundation.BorderStroke(0.75.dp, studio.cardBorder),
        modifier = Modifier
            .width(156.dp)
            .shadow(
                elevation = if (studio.isDark) 4.dp else 6.dp,
                shape = cardShape,
                clip = false,
                ambientColor = if (studio.isDark) Color.Black else Color(0x38000000),
                spotColor = if (studio.isDark) Color.Black else Color(0x2E000000)
            )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(person.colorHex)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = person.initial,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = person.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (editMode) studio.crimson else studio.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditName) else Modifier)
            )
            Text(
                text = person.handle,
                style = MaterialTheme.typography.bodySmall,
                color = if (editMode) studio.crimson else studio.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditHandle) else Modifier)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.then(if (editMode) Modifier.clickable(onClick = onEditCount) else Modifier)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = null,
                    tint = studio.textMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = person.commentCountLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (editMode) studio.crimson else studio.textMuted
                )
            }
        }
    }
}
