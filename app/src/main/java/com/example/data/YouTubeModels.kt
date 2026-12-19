package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class YouTubeErrorEnvelope(
    val error: YouTubeApiError? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeApiError(
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeSearchResponse(
    val items: List<YouTubeSearchItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class YouTubeSearchItem(
    val id: YouTubeSearchId? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeSearchId(
    val channelId: String? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeChannelsResponse(
    val items: List<YouTubeChannelItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class YouTubeChannelItem(
    val id: String? = null,
    val snippet: YouTubeChannelSnippet? = null,
    val statistics: YouTubeChannelStatistics? = null,
    val contentDetails: YouTubeChannelContentDetails? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeChannelSnippet(
    val title: String? = null,
    val thumbnails: YouTubeThumbnails? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeThumbnails(
    val medium: YouTubeThumbnail? = null,
    val high: YouTubeThumbnail? = null,
    val default: YouTubeThumbnail? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeThumbnail(
    val url: String? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeChannelStatistics(
    val hiddenSubscriberCount: Boolean? = false,
    val subscriberCount: String? = null,
    val viewCount: String? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeChannelContentDetails(
    val relatedPlaylists: YouTubeRelatedPlaylists? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeRelatedPlaylists(
    val uploads: String? = null
)

@JsonClass(generateAdapter = true)
data class YouTubePlaylistItemsResponse(
    val nextPageToken: String? = null,
    val items: List<YouTubePlaylistItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class YouTubePlaylistItem(
    val contentDetails: YouTubePlaylistContentDetails? = null
)

@JsonClass(generateAdapter = true)
data class YouTubePlaylistContentDetails(
    val videoId: String? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeVideosResponse(
    val items: List<YouTubeVideoItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class YouTubeVideoItem(
    val id: String? = null,
    val snippet: YouTubeVideoSnippet? = null,
    val statistics: YouTubeVideoStatistics? = null,
    val contentDetails: YouTubeVideoContentDetails? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeVideoSnippet(
    val title: String? = null,
    val publishedAt: String? = null,
    val thumbnails: YouTubeThumbnails? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeVideoStatistics(
    val viewCount: String? = null,
    val likeCount: String? = null,
    val commentCount: String? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeVideoContentDetails(
    val duration: String? = null
)
