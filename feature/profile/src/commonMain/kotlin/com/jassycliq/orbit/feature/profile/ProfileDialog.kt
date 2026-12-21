package com.jassycliq.orbit.feature.profile

/** The dialog open over a profile, if any. */
sealed interface ProfileDialog {
    /** New private message to the profile's user. [sending] disables the form while the request runs. */
    data class Message(val sending: Boolean = false) : ProfileDialog

    data object ConfirmBlock : ProfileDialog

    /** Pick (or create) the saved category for [fullname]. */
    data class CategoryPicker(val fullname: String) : ProfileDialog
}
