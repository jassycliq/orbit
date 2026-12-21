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
}
