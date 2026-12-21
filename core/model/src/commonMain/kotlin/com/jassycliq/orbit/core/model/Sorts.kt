package com.jassycliq.orbit.core.model

enum class FeedSort(val path: String, val supportsTimeRange: Boolean) {
    Best("best", false),
    Hot("hot", false),
    New("new", false),
    Top("top", true),
    Rising("rising", false),
    Controversial("controversial", true),
}

enum class TimeRange(val apiValue: String) {
    Hour("hour"),
    Day("day"),
    Week("week"),
    Month("month"),
    Year("year"),
    All("all"),
}

enum class CommentSort(val apiValue: String) {
    Confidence("confidence"),
    Top("top"),
    New("new"),
    Controversial("controversial"),
    Old("old"),
    QA("qa"),
}
