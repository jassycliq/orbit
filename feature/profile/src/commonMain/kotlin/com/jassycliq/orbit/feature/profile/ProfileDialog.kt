package com.jassycliq.orbit.feature.profile

import com.jassycliq.orbit.core.model.ProfileItem

/** The dialog open over a profile, if any. */
sealed interface ProfileDialog {
    /** New private message to the profile's user. [sending] disables the form while the request runs. */
    data class Message(val sending: Boolean = false) : ProfileDialog

    data object ConfirmBlock : ProfileDialog

    /** Pick (or create) the saved category for [key] (a `ContentRef.key`). */
    data class CategoryPicker(val key: String) : ProfileDialog

    /** "Delete this post/comment?" for one of your own items. */
    data class ConfirmDelete(val item: ProfileItem) : ProfileDialog
}
