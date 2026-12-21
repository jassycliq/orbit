package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toAwtImage
import java.awt.Image
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException

@Composable
actual fun rememberShareImage(): suspend (ImageBitmap) -> ShareImageResult = remember {
    { image ->
        val copied = runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(ImageSelection(image.toAwtImage()), null) }
        if (copied.isSuccess) ShareImageResult.Copied else ShareImageResult.Failed
    }
}

@Composable
actual fun rememberCopyText(): (String) -> Unit = remember {
    { text -> runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null) } }
}

private class ImageSelection(private val image: Image) : Transferable {
    override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.imageFlavor)

    override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = flavor == DataFlavor.imageFlavor

    override fun getTransferData(flavor: DataFlavor): Any = if (flavor == DataFlavor.imageFlavor) image else throw UnsupportedFlavorException(flavor)
}
