package com.jassycliq.orbit.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.TraceSectionMetric
import androidx.benchmark.macro.TraceSectionMetric.Mode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiAutomatorTestScope
import androidx.test.uiautomator.uiAutomator
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Frame times of scrolling a feed of videos, pictures and text on the minified release build. [compiled] is
 * how the app was installed: with only its baseline profile, as right after an update, or compiled in full, which
 * is as fast as the code gets. A gap between the two is code the profile misses; slow frames in both are the code's.
 *
 * Run with `./gradlew :baselineprofile:pixel6Api35BenchmarkReleaseAndroidTest` (needs KVM), or the "Scroll
 * benchmark" workflow. An emulator's times compare one build with another; they aren't a phone's.
 */
@OptIn(ExperimentalMetricApi::class)
@RunWith(Parameterized::class)
class FeedScrollBenchmark(@Suppress("unused") private val name: String, private val compiled: CompilationMode) {
    @get:Rule
    val rule = MacrobenchmarkRule()

    private lateinit var lemmy: LocalLemmy

    @Before
    fun startServer() {
        lemmy = LocalLemmy(InstrumentationRegistry.getInstrumentation().context.assets)
    }

    @After
    fun stopServer() = lemmy.close()

    /** Reading pace: each video gets to the middle, starts playing and is scrolled away again. */
    @Test
    fun read() = scroll {
        repeat(8) {
            dragFeed(durationMs = 600)
            Thread.sleep(700)
        }
    }

    /** Skimming: flings that catch up with each other. */
    @Test
    fun fling() = scroll {
        repeat(8) {
            dragFeed(durationMs = 100)
            Thread.sleep(300)
        }
    }

    private fun scroll(gestures: UiAutomatorTestScope.() -> Unit) = rule.measureRepeated(
        packageName = PACKAGE,
        metrics = listOf(FrameTimingMetric()) + VIDEO_SECTIONS.map { TraceSectionMetric(it, Mode.Max, it) } +
            VIDEO_SECTIONS.map { TraceSectionMetric(it, Mode.Count, it) },
        compilationMode = compiled,
        iterations = 5,
        // A new process each time, launched here so the measured part is scrolling alone.
        setupBlock = {
            pressHome()
            killProcess()
            startActivityAndWait()
            uiAutomator { openLocalFeed() }
        },
        measureBlock = { uiAutomator { gestures() } },
    )

    companion object {
        /** Main thread work of inline videos that `:core:media` marks in traces. */
        private val VIDEO_SECTIONS = listOf(
            "createPlayer", "buildPlayer", "retirePlayer", "handBackPlayer", "releasePlayer", "copyFrame", "preload",
        ).map { "orbit:$it" }

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun compilationModes(): List<Array<Any>> = listOf(
            arrayOf("profile", CompilationMode.Partial(BaselineProfileMode.Require)),
            arrayOf("full", CompilationMode.Full()),
        )
    }
}
