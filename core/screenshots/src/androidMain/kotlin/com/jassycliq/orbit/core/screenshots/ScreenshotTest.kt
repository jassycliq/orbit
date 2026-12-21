package com.jassycliq.orbit.core.screenshots

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Shared runner setup: native graphics (real Skia rendering) on a phone-sized window. The Android version is
 * pinned so goldens don't shift when Robolectric gains a newer SDK.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = Devices.PHONE)
abstract class ScreenshotTest
