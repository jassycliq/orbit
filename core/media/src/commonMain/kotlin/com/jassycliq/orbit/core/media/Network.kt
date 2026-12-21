package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable

/**
 * True while the device is on an unmetered network (Wi-Fi or Ethernet, not a metered hotspot). Drives
 * Apollo's "Autoplay GIFs/Videos: Wi-Fi Only". Updates as the network changes.
 */
@Composable
expect fun rememberOnUnmeteredNetwork(): Boolean
