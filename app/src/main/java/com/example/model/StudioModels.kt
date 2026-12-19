package com.example.model

import com.squareup.moshi.JsonClass
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

enum class StatusIndicator {
    UP,
    CHECK,
    DOWN;

    fun next(): StatusIndicator = when (this) {
        UP -> CHECK
        CHECK -> DOWN
        DOWN -> UP
    }
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AnalyticsSubTab(val label: String) {
    OVERVIEW("Overview"),
    CONTENT("Content"),
    AUDIENCE("Audience"),
    REVENUE("Revenue"),
    TRENDS("Trends")
}

enum class ContentSort(val label: String) {
    NEWEST("Newest"),
    MOST_VIEWED("Most viewed"),
    MOST_LIKED("Most liked")
}

enum class ContentVisibilityFilter(val label: String) {
    ALL("All"),
    LONG("Videos"),
    SHORTS("Shorts")
}

@JsonClass(generateAdapter = true)
data class ChartDateRange(
    val start: String,
    val end: String
)

@JsonClass(generateAdapter = true)
data class VideoItem(
    val id: String,
    val title: String,
    val thumbUrl: String,
    val publishedAt: String,
    val durationSeconds: Int,
    val views: Long,
    val likes: Long,
    val comments: Long,
    val ctrPercent: Double = 5.0,
    val avgPercentageViewed: Double = 142.5,
    val avgDurationSeconds: Int = 195,
    val customTimeLabel: String? = null,
    val customRankLabel: String? = null,
    val viewsStatus: StatusIndicator = StatusIndicator.UP,
    val ctrStatus: StatusIndicator = StatusIndicator.DOWN,
    val avgViewStatus: StatusIndicator = StatusIndicator.UP,
    val likesStatus: StatusIndicator = StatusIndicator.UP
) {
    val isShort: Boolean
        get() = durationSeconds in 1..180
}

@JsonClass(generateAdapter = true)
data class ChannelData(
    val title: String,
    val thumbUrl: String = "",
    val hiddenSubs: Boolean = false,
    val subscribers: Long,
    val totalViews: Long,
    val watchTimeHours: Long,
    val estimatedRevenue: Double,
    val viewsStatus: StatusIndicator = StatusIndicator.UP,
    val watchTimeStatus: StatusIndicator = StatusIndicator.CHECK,
    val subsStatus: StatusIndicator = StatusIndicator.DOWN,
    val revenueStatus: StatusIndicator = StatusIndicator.CHECK,
    val isSampleData: Boolean = true,
    val videos: List<VideoItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CommentItem(
    val id: String,
    val authorName: String,
    val authorHandle: String,
    val authorInitial: String,
    val avatarColorHex: Long,
    val timeAgo: String,
    val text: String,
    val likes: Int,
    val repliesCount: Int,
    val isLiked: Boolean = false,
    val isHearted: Boolean = false,
    val videoTitle: String = "I tried this for 30 days"
)

@JsonClass(generateAdapter = true)
data class SpotlightCreator(
    val name: String,
    val handle: String,
    val initial: String,
    val colorHex: Long,
    val commentCountLabel: String
)

@JsonClass(generateAdapter = true)
data class MonthlyEarning(
    val month: String,
    val amount: Double,
    val progress: Float
)

@JsonClass(generateAdapter = true)
data class StudioState(
    val channel: ChannelData = SampleStudioData.defaultChannel(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val editMode: Boolean = false,
    val customTexts: Map<String, String> = emptyMap(),
    val chartCurves: Map<String, List<Float>> = SampleStudioData.defaultChartCurves(),
    val overviewNotes: Map<String, String> = SampleStudioData.defaultOverviewNotes(),
    val chartDateRanges: Map<String, ChartDateRange> = SampleStudioData.defaultChartDateRanges(),
    val newViewersPct: Float = 71.0f,
    val casualViewersPct: Float = 28.8f,
    val regularViewersPct: Float = 0.2f,
    val monthlyEarnings: List<MonthlyEarning> = SampleStudioData.defaultMonthlyEarnings(),
    val revenueHeaderOverride: Double? = null,
    val revenueNoteOverride: String? = null,
    val earnAmountOverride: Double? = null,
    val earnProgressOverride: Float? = null,
    val earnThresholdText: String = "Reach $100.00 to unlock next payment",
    val comments28dOverride: Long? = null,
    val monthlyAudienceOverride: Long? = null,
    val comments: List<CommentItem> = SampleStudioData.defaultComments(),
    val spotlightCreators: List<SpotlightCreator> = SampleStudioData.defaultSpotlight()
) {
    fun text(key: String, default: String): String = customTexts[key] ?: default
}

object Formatters {
    private val indianFormat: NumberFormat =
        NumberFormat.getNumberInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())

    fun formatCount(value: Long?, compact: Boolean = false): String {
        if (value == null) return "Hidden"
        if (!compact) return indianFormat.format(value)
        return when {
            value >= 1_000_000 -> {
                val m = value / 1_000_000.0
                val formatted = String.format(Locale.US, "%.1f", m).removeSuffix(".0")
                "${formatted}M"
            }
            value >= 1_000 -> {
                val k = value / 1_000.0
                val formatted = String.format(Locale.US, "%.1f", k).removeSuffix(".0")
                "${formatted}K"
            }
            else -> value.toString()
        }
    }

    fun formatCurrency(amount: Double): String {
        return String.format(Locale.US, "$%,.2f", amount)
    }

    fun formatCompactCurrency(amount: Double): String {
        return when {
            amount >= 1_000.0 -> {
                val k = amount / 1_000.0
                "$" + String.format(Locale.US, "%.1f", k).removeSuffix(".0") + "K"
            }
            else -> formatCurrency(amount)
        }
    }

    fun formatDuration(seconds: Int): String {
        if (seconds <= 0) return ""
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%d:%02d", m, s)
        }
    }

    fun parseIsoDurationSeconds(iso: String?): Int {
        if (iso.isNullOrBlank()) return 0
        val regex = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""")
        val match = regex.find(iso) ?: return 0
        val h = match.groupValues[1].toIntOrNull() ?: 0
        val m = match.groupValues[2].toIntOrNull() ?: 0
        val s = match.groupValues[3].toIntOrNull() ?: 0
        return h * 3600 + m * 60 + s
    }

    fun formatFirstWindow(publishedAt: String): String {
        val millis = parseIsoDateMillis(publishedAt) ?: return "Recently published"
        val diffMs = abs(System.currentTimeMillis() - millis)
        val totalHours = diffMs / (1000L * 60L * 60L)
        val days = totalHours / 24L
        val hours = totalHours % 24L
        return when {
            days > 0 -> "First $days days $hours hours"
            hours > 0 -> "First $hours hours"
            else -> "Just now"
        }
    }

    fun formatRelativeAgo(publishedAt: String): String {
        val millis = parseIsoDateMillis(publishedAt) ?: return "Recently"
        val diffMs = abs(System.currentTimeMillis() - millis)
        val days = (diffMs / (1000L * 60L * 60L * 24L)).toInt()
        return when {
            days >= 30 -> "${days / 30} months ago"
            days > 7 -> "${days / 7} weeks ago"
            days > 0 -> "$days days ago"
            else -> "Today"
        }
    }

    fun formatShortDate(publishedAt: String): String {
        val millis = parseIsoDateMillis(publishedAt) ?: return publishedAt.take(10)
        val out = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return out.format(java.util.Date(millis))
    }

    private fun parseIsoDateMillis(iso: String): Long? {
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX"
        )
        for (p in patterns) {
            try {
                val sdf = SimpleDateFormat(p, Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                val parsed = sdf.parse(iso)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return null
    }
}

object SampleStudioData {
    fun defaultChannel(): ChannelData {
        val now = System.currentTimeMillis()
        fun daysAgoIso(days: Int): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            return sdf.format(java.util.Date(now - days * 86_400_000L))
        }
        return ChannelData(
            title = "Your Channel Name",
            thumbUrl = "",
            hiddenSubs = false,
            subscribers = 12345L,
            totalViews = 185000L,
            watchTimeHours = 18500L,
            estimatedRevenue = 462.50,
            viewsStatus = StatusIndicator.UP,
            watchTimeStatus = StatusIndicator.CHECK,
            subsStatus = StatusIndicator.DOWN,
            revenueStatus = StatusIndicator.CHECK,
            isSampleData = true,
            videos = listOf(
                VideoItem(
                    id = "sample_1",
                    title = "I tried a 30-day creator workflow challenge",
                    thumbUrl = "",
                    publishedAt = daysAgoIso(1),
                    durationSeconds = 542,
                    views = 15200L,
                    likes = 850L,
                    comments = 42L,
                    ctrPercent = 6.4,
                    avgPercentageViewed = 182.5,
                    avgDurationSeconds = 200,
                    viewsStatus = StatusIndicator.UP,
                    ctrStatus = StatusIndicator.DOWN,
                    avgViewStatus = StatusIndicator.UP,
                    likesStatus = StatusIndicator.UP
                ),
                VideoItem(
                    id = "sample_2",
                    title = "How to design thumbnails that double CTR",
                    thumbUrl = "",
                    publishedAt = daysAgoIso(3),
                    durationSeconds = 485,
                    views = 14100L,
                    likes = 720L,
                    comments = 31L,
                    ctrPercent = 5.8,
                    avgPercentageViewed = 144.2,
                    avgDurationSeconds = 185
                ),
                VideoItem(
                    id = "sample_3",
                    title = "60-second lighting setup for crisp mobile video",
                    thumbUrl = "",
                    publishedAt = daysAgoIso(6),
                    durationSeconds = 58,
                    views = 48900L,
                    likes = 2340L,
                    comments = 68L,
                    ctrPercent = 7.2,
                    avgPercentageViewed = 198.0,
                    avgDurationSeconds = 54
                ),
                VideoItem(
                    id = "sample_4",
                    title = "Behind the scenes of my studio desk rebuild",
                    thumbUrl = "",
                    publishedAt = daysAgoIso(9),
                    durationSeconds = 612,
                    views = 12400L,
                    likes = 640L,
                    comments = 24L,
                    ctrPercent = 4.9,
                    avgPercentageViewed = 112.4,
                    avgDurationSeconds = 164
                ),
                VideoItem(
                    id = "sample_5",
                    title = "3 audio editing tricks every creator should know",
                    thumbUrl = "",
                    publishedAt = daysAgoIso(12),
                    durationSeconds = 145,
                    views = 31800L,
                    likes = 1550L,
                    comments = 49L,
                    ctrPercent = 6.1,
                    avgPercentageViewed = 165.0,
                    avgDurationSeconds = 110
                ),
                VideoItem(
                    id = "sample_6",
                    title = "Monthly analytics breakdown & revenue lessons",
                    thumbUrl = "",
                    publishedAt = daysAgoIso(15),
                    durationSeconds = 730,
                    views = 9800L,
                    likes = 410L,
                    comments = 19L,
                    ctrPercent = 4.3,
                    avgPercentageViewed = 104.5,
                    avgDurationSeconds = 140
                )
            )
        )
    }

    fun defaultChartCurves(): Map<String, List<Float>> = mapOf(
        "views" to listOf(0.45f, 0.72f, 0.56f, 0.34f, 0.68f, 0.75f, 0.58f, 0.78f),
        "watch_time" to listOf(0.40f, 0.62f, 0.50f, 0.44f, 0.66f, 0.72f, 0.61f, 0.74f),
        "subs" to listOf(0.35f, 0.52f, 0.60f, 0.48f, 0.55f, 0.69f, 0.64f, 0.79f),
        "revenue" to listOf(0.42f, 0.58f, 0.49f, 0.61f, 0.73f, 0.66f, 0.80f, 0.76f),
        "audience_monthly" to listOf(0.72f, 0.79f, 0.66f, 0.68f, 0.52f, 0.38f, 0.25f, 0.16f),
        "rev_detail" to listOf(0.45f, 0.76f, 0.54f, 0.62f, 0.78f, 0.65f, 0.71f, 0.82f)
    )

    fun defaultOverviewNotes(): Map<String, String> = mapOf(
        "views" to "18.5m more than usual",
        "watch_time" to "8 more than usual",
        "subs" to "5 more than usual",
        "revenue" to "Sample value"
    )

    fun defaultChartDateRanges(): Map<String, ChartDateRange> = mapOf(
        "views" to ChartDateRange("28 Apr", "25 May"),
        "watch_time" to ChartDateRange("28 Apr", "25 May"),
        "subs" to ChartDateRange("28 Apr", "25 May"),
        "revenue" to ChartDateRange("28 Apr", "25 May"),
        "audience_monthly" to ChartDateRange("3 Nov", "30 Nov"),
        "rev_detail" to ChartDateRange("13 May", "9 Jun")
    )

    fun defaultMonthlyEarnings(): List<MonthlyEarning> = listOf(
        MonthlyEarning("June (ongoing)", 6779.78, 0.26f),
        MonthlyEarning("May", 26167.38, 1.00f),
        MonthlyEarning("April", 19866.74, 0.76f),
        MonthlyEarning("March", 20317.74, 0.78f),
        MonthlyEarning("February", 17274.84, 0.66f),
        MonthlyEarning("January", 18491.96, 0.70f)
    )

    fun defaultComments(): List<CommentItem> = listOf(
        CommentItem(
            id = "c1",
            authorName = "Aarav Studio",
            authorHandle = "@sample_user_a",
            authorInitial = "A",
            avatarColorHex = 0xFF3F4A99,
            timeAgo = "14 minutes ago",
            text = "Watched this twice. The middle part finally made it click.",
            likes = 38,
            repliesCount = 3,
            videoTitle = "I tried a 30-day creator workflow challenge"
        ),
        CommentItem(
            id = "c2",
            authorName = "Bhavna Creates",
            authorHandle = "@sample_user_b",
            authorInitial = "B",
            avatarColorHex = 0xFFE67E22,
            timeAgo = "41 minutes ago",
            text = "Been here since the first upload. Great progress on pacing and audio!",
            likes = 12,
            repliesCount = 1,
            videoTitle = "I tried a 30-day creator workflow challenge"
        )
    )

    fun defaultSpotlight(): List<SpotlightCreator> = listOf(
        SpotlightCreator("Theo_sample", "@theo_sample", "T", 0xFF3F4A99, "100+"),
        SpotlightCreator("Mari_sample", "@mari_sample", "M", 0xFF27AE60, "85"),
        SpotlightCreator("Kiran_sample", "@kiran_sample", "K", 0xFFC0392B, "61")
    )
}
