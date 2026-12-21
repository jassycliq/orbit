package com.jassycliq.orbit.core.designsystem.components

import coil3.decode.Decoder

// Coil has no animated decoder for Skia yet; the desktop shell shows the first frame.
internal actual fun animatedImageDecoder(): Decoder.Factory? = null
