package com.jassycliq.orbit.core.model

enum class FeedSort(val path: String, val label: String, val supportsTimeRange: Boolean) {
    Best("best", "Best", false),
    Hot("hot", "Hot", false),
    New("new", "New", false),
    Top("top", "Top", true),
    Rising("rising", "Rising", false),
    Controversial("controversial", "Controversial", true),
}

enum class TimeRange(val apiValue: String, val label: String) {
    Hour("hour", "Past hour"),
    Day("day", "Past 24 hours"),
    Week("week", "Past week"),
    Month("month", "Past month"),
    Year("year", "Past year"),
    All("all", "All time"),
}

enum class CommentSort(val apiValue: String, val label: String) {
    Confidence("confidence", "Best"),
    Top("top", "Top"),
    New("new", "New"),
    Controversial("controversial", "Controversial"),
    Old("old", "Old"),
    QA("qa", "Q&A"),
}
