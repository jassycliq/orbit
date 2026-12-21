package com.jassycliq.orbit.data.imgur

import com.jassycliq.orbit.core.model.PickedImage

/**
 * Uploads images for posts and comments the way Apollo did: anonymously to Imgur, with the Imgur client id
 * the user entered in Settings › API keys.
 */
interface ImageUploader {
    /** Uploads [image] and returns its direct link (e.g. `https://i.imgur.com/abc.jpg`). */
    suspend fun upload(image: PickedImage): String
}

/** No Imgur client id in settings; the message tells the user where to add one. */
class ImgurKeyMissingException : IllegalStateException("Add an Imgur client ID in Settings › API keys to upload images.")

class ImgurUploadException(message: String) : IllegalStateException(message)
