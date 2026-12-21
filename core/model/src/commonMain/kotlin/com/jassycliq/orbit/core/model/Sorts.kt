package com.jassycliq.orbit.core.model

/**
 * Feed sorts, independent of the data source. Each source maps them to its own API values and lists the
 * ones it offers in [SourceCapabilities.feedSorts]. [supportsTimeRange] sorts also take a [TimeRange].
 */
enum class FeedSort(val supportsTimeRange: Boolean) {
    Best(false),
    Hot(false),
    New(false),
    Top(true),
    Rising(false),
    Controversial(true),
}

/**
 * How post search results are ordered. Each source maps them to its own API values and lists the ones it offers
 * in [SourceCapabilities.searchSorts] (Lemmy has no relevance ranking; PieFed no "most comments").
 */
enum class SearchSort(val supportsTimeRange: Boolean) {
    Relevance(true),
    Hot(false),
    Top(true),
    New(false),
    Comments(false),
}

enum class TimeRange {
    Hour,
    Day,
    Week,
    Month,
    Year,
    All,
}

/** Comment sorts; a source lists the ones it offers in [SourceCapabilities.commentSorts]. */
enum class CommentSort {
    Confidence,
    Top,
    New,
    Controversial,
    Old,
    QA,

    /**
     * Apollo's Live Update: loads as [New], then Orbit polls the newest comments every few seconds and adds
     * them at the top. Sources read it as [New]; any source that offers New can offer Live.
     */
    Live,
}

/** A feed sort and, for [FeedSort.supportsTimeRange] sorts, its time range (null = the source's default). */
data class FeedSortChoice(val sort: FeedSort, val timeRange: TimeRange? = null) {
    /** `Top:Week`, or just `Hot`: how a choice is stored on the device. */
    fun encode(): String = if (timeRange == null) sort.name else "${sort.name}:${timeRange.name}"

    companion object {
        /** Apollo's default posts sort. */
        val Default = FeedSortChoice(FeedSort.Best)

        fun decode(raw: String?): FeedSortChoice? {
            if (raw.isNullOrBlank()) return null
            val sort = FeedSort.entries.firstOrNull { it.name == raw.substringBefore(':') } ?: return null
            val range = raw.substringAfter(':', "").let { r -> TimeRange.entries.firstOrNull { it.name == r } }
            return FeedSortChoice(sort, range?.takeIf { sort.supportsTimeRange })
        }

        /**
         * The sort a feed opens on: the one remembered for it ("Remember Subreddit Sort"), else the default posts
         * sort, as long as the source [offered] it; otherwise the source's first sort.
         */
        fun initial(remembered: FeedSortChoice?, default: FeedSortChoice, offered: List<FeedSort>): FeedSortChoice = when {
            remembered != null && remembered.sort in offered -> remembered
            default.sort in offered -> default
            else -> FeedSortChoice(offered.firstOrNull() ?: FeedSort.Hot)
        }
    }
}
