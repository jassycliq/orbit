package com.jassycliq.orbit.core.screenshots

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.request.SuccessResult
import org.junit.rules.ExternalResource

/**
 * Every network image loads at once as a plain [colorOf] its address, [width] to [height]. Without this rule images
 * never load in tests and only their placeholders show.
 */
@OptIn(DelicateCoilApi::class)
class PlainPictures(private val width: Int, private val height: Int, private val colorOf: (url: String) -> Color) : ExternalResource() {
    override fun before() {
        val loader = ImageLoader.Builder(ApplicationProvider.getApplicationContext<Context>()).components {
            add({ chain ->
                val color = colorOf(chain.request.data.toString()).toArgb()
                // A bitmap, as Coil's own ColorImage has no proportions.
                val picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
                SuccessResult(picture.asImage(), chain.request, DataSource.MEMORY)
            })
        }.build()
        SingletonImageLoader.setUnsafe(loader)
    }

    override fun after() = SingletonImageLoader.reset()
}
