package com.jassycliq.orbit.screenshots

import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.SignInMethod
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.feature.account.AccountState
import com.jassycliq.orbit.feature.account.AccountUi
import org.junit.Test

class AccountScreenshots : ScreenshotTest() {
    private fun account(source: SourceKind, signIn: SignInMethod) = AccountState(
        auth = AuthState.SignedOut,
        accounts = Accounts(),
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
    fun signedOutReddit() = snapshot("account_signed_out_reddit") { AccountUi(account(SourceKind.Reddit, SignInMethod.OAuth)) }

    /** Lemmy signs in with a username and password, so the form shows right away. */
    @Test
    fun signInLemmy() = snapshot("account_sign_in_lemmy") { AccountUi(account(SourceKind.Lemmy, SignInMethod.Password)) }
}
