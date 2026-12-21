package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class MediaCacheSizeTest {
    private val mb = 1024L * 1024L
    private val gb = 1024L * mb

    @Test
    fun defaultIsOneGigabyte() {
        assertEquals(gb, MediaCacheSize.Default.bytes)
    }

    @Test
    fun imagesGetAQuarterAndVideosTheRest() {
        val limits = MediaCacheSize.GB1.limits
        assertEquals(256 * mb, limits.imageBytes)
        assertEquals(768 * mb, limits.videoBytes)
        assertEquals(gb, limits.totalBytes)
    }

    @Test
    fun splitKeepsEveryByte() {
        val limits = MediaCacheLimits.of(1_000_003)
        assertEquals(1_000_003, limits.totalBytes)
    }

    @Test
    fun sizesBelowAGigabyteShowWholeMegabytes() {
        assertEquals(ByteSize("0", ByteSize.Unit.MB), ByteSize.of(0))
        assertEquals(ByteSize("1", ByteSize.Unit.MB), ByteSize.of(10))
        assertEquals(ByteSize("312", ByteSize.Unit.MB), ByteSize.of(312 * mb))
        assertEquals(ByteSize("256", ByteSize.Unit.MB), ByteSize.of(MediaCacheSize.MB256.bytes))
    }

    @Test
    fun gigabytesShowOneDecimalUnlessWhole() {
        assertEquals(ByteSize("1", ByteSize.Unit.GB), ByteSize.of(gb))
        assertEquals(ByteSize("1.5", ByteSize.Unit.GB), ByteSize.of(gb + gb / 2))
        assertEquals(ByteSize("8", ByteSize.Unit.GB), ByteSize.of(MediaCacheSize.GB8.bytes))
    }
}
