package com.jassycliq.orbit.feature.post.screen

import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.slack.circuit.runtime.screen.Screen

/** A post with its comment thread. */
@CommonParcelize
data class PostScreen(val postId: String, val subreddit: String = "") : Screen, CommonParcelable
