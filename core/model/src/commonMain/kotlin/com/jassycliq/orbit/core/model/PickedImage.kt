package com.jassycliq.orbit.core.model

/** An image the user picked from their device, ready to upload. */
class PickedImage(val bytes: ByteArray, val fileName: String, val mimeType: String) {
    val sizeLabel: String
        get() = when {
            bytes.size >= 1_000_000 -> "${(bytes.size / 100_000) / 10.0} MB"
            else -> "${bytes.size / 1_000} KB"
        }
}
