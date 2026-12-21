package com.jassycliq.orbit.core.coil.media3

import android.view.Surface
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import java.lang.reflect.Proxy

/** A [Player] that has only what a [PlayerStage] may touch; any other call fails the test. */
internal class FakePlayer {
    val listeners = ArrayList<Player.Listener>()

    /** Every surface the player was given, in order. */
    val surfaces = ArrayList<Surface>()
    var cleared = 0

    val player = Proxy.newProxyInstance(Player::class.java.classLoader, arrayOf(Player::class.java)) { _, method, args ->
        when (method.name) {
            "addListener" -> listeners += args[0] as Player.Listener
            "removeListener" -> listeners -= args[0] as Player.Listener
            "setVideoSurface" -> surfaces += args[0] as Surface
            "clearVideoSurface" -> cleared++
            "getVideoSize" -> return@newProxyInstance VideoSize.UNKNOWN
            else -> error("The stage called Player.${method.name}")
        }
        null
    } as Player
}
