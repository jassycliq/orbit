package com.jassycliq.orbit.core.media

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.ExperimentalCoroutinesApi

/** How long the video nearest the middle has to stay there before it starts playing. */
const val AUTOPLAY_SETTLE_MS = 250L

/**
 * Turns "the video nearest the middle of the list" into "the video that plays". The playing video stops the moment
 * another one takes the middle, and the new one starts only once it has held the middle for [settleMs]. A fling
 * past dozens of videos therefore creates no players at all (building and releasing a player per row
 * mid-fling janks the list and piles up decoders, threads and buffers), while a slow scroll still autoplays
 * each video after a beat.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun Flow<String?>.settledAutoplay(settleMs: Long = AUTOPLAY_SETTLE_MS): Flow<String?> = distinctUntilChanged()
    .transformLatest { candidate ->
        emit(null)
        if (candidate != null) {
            delay(settleMs)
            emit(candidate)
        }
    }
    .distinctUntilChanged()
