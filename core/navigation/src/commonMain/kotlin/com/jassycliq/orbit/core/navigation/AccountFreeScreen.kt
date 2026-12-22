package com.jassycliq.orbit.core.navigation

/**
 * Marks a screen that shows nothing of the account in use (settings, adding an account), so it carries on when the
 * user switches accounts. Every other screen belongs to the account it was opened on: switching closes the ones
 * opened over a tab's first screen, whose posts and messages may not even exist for the new account, and starts the
 * presenters of the rest afresh.
 */
interface AccountFreeScreen
