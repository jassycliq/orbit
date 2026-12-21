package com.jassycliq.orbit.screenshots

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Shared runner setup: native graphics (real Skia rendering) on a phone-sized window. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Devices.PHONE)
abstract class ScreenshotTest
