package com.jassycliq.orbit.core.designsystem.components

import coil3.decode.Decoder
import coil3.gif.AnimatedImageDecoder

// minSdk 28: the platform ImageDecoder plays GIF, animated WebP and animated HEIF.
internal actual fun animatedImageDecoder(): Decoder.Factory? = AnimatedImageDecoder.Factory()
