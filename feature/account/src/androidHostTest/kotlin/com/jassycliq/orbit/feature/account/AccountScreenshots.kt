package com.jassycliq.orbit.feature.account

import com.jassycliq.orbit.core.model.AccountList
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.SignInMethod
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import org.junit.Test
import org.robolectric.annotation.Config

class AccountScreenshots : ScreenshotTest() {
    private fun account(source: SourceKind, signIn: SignInMethod) = AccountState(
        auth = AuthState.SignedOut,
        allAccounts = AccountList(),
        isWorking = false,
        awaitingPastedUrl = false,
        showSwitcher = false,
        error = null,
        source = source,
        signInMethod = signIn,
        showPasswordForm = signIn == SignInMethod.Password,
        eventSink = {},
    )

    @Test
    fun signedOutReddit() = snapshot("account_signed_out_reddit", content = { AccountUi(account(SourceKind.Reddit, SignInMethod.OAuth)) })

    /** Lemmy signs in with a username and password, so the form shows right away. */
    @Test
    fun signInLemmy() = snapshot("account_sign_in_lemmy", content = { AccountUi(account(SourceKind.Lemmy, SignInMethod.Password)) })

    private fun adding(source: SourceKind, instance: String = "") = AddAccountState(
        source = source,
        instance = instance,
        hasRedditClient = false,
        isWorking = false,
        awaitingPastedUrl = false,
        error = null,
        eventSink = {},
    )

    @Test
    fun addAccountLemmy() = snapshot("add_account_lemmy", content = { AddAccountUi(adding(SourceKind.Lemmy, "lemmy.world")) })

    /** Without a client id Reddit's sign-in is off, and the card points to API keys. */
    @Test
    fun addAccountReddit() = snapshot("add_account_reddit", content = { AddAccountUi(adding(SourceKind.Reddit)) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun addAccountTablet() = snapshot("add_account_tablet", content = { AddAccountUi(adding(SourceKind.PieFed, "piefed.social")) })

    /** With accounts there already, the page says a new one joins them. */
    @Test
    fun addAnotherAccount() = snapshot("add_account_beside_others", content = { AddAccountUi(anotherOnLemmy) })

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun addAnotherAccountFoldable() = snapshot("add_account_beside_others_foldable", content = { AddAccountUi(anotherOnLemmy) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun addAnotherAccountTablet() = snapshot("add_account_beside_others_tablet", content = { AddAccountUi(anotherOnLemmy) })

    private val anotherOnLemmy get() = adding(SourceKind.Lemmy, "lemmy.world").copy(accountsThere = listOf("jose", "jose_alt"))
}
