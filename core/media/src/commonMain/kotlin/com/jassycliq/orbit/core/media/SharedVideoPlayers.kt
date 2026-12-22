package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.RememberObserver
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.MediaHost
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay

/**
 * The app's live players, one per stream, shared by every view that shows it (Apollo hands the feed's
 * player to the fullscreen viewer the same way). Views borrow a player through a [SharedVideo] lease;
 * the view that joined last owns it. A player lives as long as its leases (and any [warm] hold): when the last
 * one goes, it is released and its position saved in [memory], so a later view of the stream starts where this
 * one stopped, and its [still] stays behind so thumbnails show that same frame. While the picture moves from one
 * view to another, [still] is the frame it was on. Players come from
 * the platform's [engine], which also preloads streams no view plays yet ([preload], [PreloadVideo]). Touched from the main thread only (composition and its effects). The app graph
 * holds the one instance and OrbitApp provides it as [LocalSharedVideoPlayers].
 */
@Inject
@SingleIn(AppScope::class)
class SharedVideoPlayers(private val memory: PlaybackMemory, private val engine: VideoEngine, private val hosted: HostedVideoLookup) {
    private val streams = HashMap<String, Stream>()
    private val stills = mutableStateMapOf<String, ImageBitmap>()
    private val flights = mutableStateMapOf<String, VideoFlight>()
    private val hostedKeys = mutableStateMapOf<HostedMedia, String>()

    /** Streams with no player left whose [still] is kept for their thumbnails, the longest gone first. */
    private val kept = LinkedHashSet<String>()

    /** How many streams have a live player right now. */
    internal val liveCount: Int get() = streams.size

    /**
     * Borrows [key]'s player, building it with [create] (given the remembered start position) if no view
     * has it. The lease takes ownership once it is remembered, and gives the player back when forgotten.
     */
    internal fun lease(key: String, create: (startPositionMs: Long) -> VideoPlayer): SharedVideo {
        val stream = streamOf(key, create)
        return SharedVideo(key, stream.player, this).also { stream.leases += it }
    }

    private fun streamOf(key: String, create: (startPositionMs: Long) -> VideoPlayer): Stream = streams.getOrPut(key) {
        // Its still bridges to the new player's first frame, so it isn't up for eviction any more.
        kept.remove(key)
        Stream(create(memory.position(key))).also { it.player.onViewLeaving = { viewLeaving(key) } }
    }

    /** Borrows [source]'s player, building it with the [engine] if no view has it. */
    internal fun lease(source: VideoSource, loop: Boolean, muted: Boolean): SharedVideo =
        lease(source.key) { start -> engine.createPlayer(source, loop, muted, start) }

    /**
     * Fetches the start of [source] ahead of any player, from where a player would start (its remembered
     * position), so building one later plays at once. A stream with a live player is already loading itself.
     */
    fun preload(source: VideoSource): VideoPreload =
        if (source.key in streams) VideoPreload.None else engine.preload(source, memory.position(source.key))

    /**
     * Builds [source]'s player before any view shows it (the user has pressed its thumbnail), so the decoder and
     * the first frames are ready when the viewer borrows it. Paused and muted until then. The caller cancels the
     * hold once a view had time to take over; if none did, that releases the player.
     */
    internal fun warm(source: VideoSource): VideoPreload {
        val key = source.key
        val stream = streamOf(key) { start -> engine.createPlayer(source, loop = true, muted = true, start) }
        stream.holds++
        var held = true
        return VideoPreload {
            if (held) {
                held = false
                stream.holds--
                releaseIfUnused(key, stream)
            }
        }
    }

    /** What plays when [media] opens, looking it up on its host if need be; null if it isn't one video. */
    internal suspend fun sourceOf(media: Media): VideoSource? = when (media) {
        is Media.Video -> media.toVideoSource()
        is Media.Hosted -> HostedMedia(media.host, media.id).let { page -> hosted.videoOf(page)?.also { hostedKeys[page] = it.key } }
        else -> null
    }

    /** The stream [media] plays, as far as it's known; null if it isn't a video (or hasn't been looked up). */
    internal fun keyOf(media: Media): String? = when (media) {
        is Media.Video -> media.toVideoSource().key
        is Media.Hosted -> hostedKeys[HostedMedia(media.host, media.id)]
        else -> null
    }

    /** The live picture of [key]'s video while its view is flying; null at rest and before it has a frame. */
    internal fun flight(key: String): VideoFlight? = flights[key]?.takeIf { it.isLive }

    internal fun startFlight(key: String, flight: VideoFlight) {
        flights[key] = flight
    }

    internal fun endFlight(key: String, flight: VideoFlight) {
        if (flights[key] === flight) redrawingPosters { flights.remove(key) }
    }

    /**
     * Makes a [change] to what posters draw, in time for the frame being built. These changes come as views come and
     * go (effects, a view's detach), and Compose only announces such writes once that frame has drawn. Until then a
     * poster repeats its last drawing, which has neither the still nor (once a flight's layer is released) the video:
     * the original picture, for one frame.
     */
    internal inline fun redrawingPosters(change: () -> Unit) {
        change()
        Snapshot.sendApplyNotifications()
    }

    /**
     * The frame [key]'s video was last on, while no view plays it: as it moves to another view (a flight into the
     * viewer or back, a row handing over to the post page) and after the last view is gone, where a player picks up
     * again. Null for a video that's playing or never did. Posters draw it on top ([videoInFlight]) wherever there's
     * no live [flight] to draw.
     */
    internal fun still(key: String): ImageBitmap? = stills[key]

    /** Takes [still] from whichever view shows [key] now, unless this move already has one. */
    internal fun captureStill(key: String) {
        if (key in stills) return
        refreshStill(key)
    }

    /** A view of [key] has landed or is going away: the next view, or its thumbnail, shows the frame it ends on, not an older one. */
    internal fun refreshStill(key: String) {
        val frame = streams[key]?.player?.captureFrame() ?: return
        redrawingPosters { stills[key] = frame }
    }

    /** Copied right away only for a view that takes over; the last one's frame comes as the player retires. */
    private fun viewLeaving(key: String) {
        val stream = streams[key] ?: return
        if (stream.leases.size > 1 && stream.landing == null) refreshStill(key)
    }

    /**
     * [video]'s view has flown home, onto a thumbnail that shows its [still] from now on. That frame is where the
     * video stops: its view is around for a few more frames, and its player for longer (a [warm] hold), and anything
     * played in that time would change the picture under the user's eyes, or start the next view further on. A view
     * waiting there (a row that plays its videos) takes over right away, so the picture isn't held up either.
     */
    internal fun land(video: SharedVideo) {
        val stream = streams[video.key] ?: return
        if (!video.isOwner) return refreshStill(video.key)
        val wasPlaying = video.player.isPlaying
        video.player.pause()
        val frame = video.player.captureFrame()
        if (frame != null) redrawingPosters { stills[video.key] = frame }
        stream.landing = Landing(video, wasPlaying, hasFrame = frame != null)
        if (stream.leases.size > 1) {
            stream.leases.remove(video)
            stream.leases.add(0, video)
            stream.updateOwner()
        }
    }

    /** [video]'s view flies again after it had landed (a back swipe that's let go): it plays on. */
    internal fun takeOff(video: SharedVideo) {
        val stream = streams[video.key] ?: return
        val landing = stream.landing?.takeIf { it.video === video } ?: return
        stream.landing = null
        if (!video.isOwner) claim(video)
        if (landing.wasPlaying) video.player.play()
    }

    /** The video is playing in its new place, so the still has done its job. */
    internal fun clearStill(key: String) {
        stills.remove(key)
        kept.remove(key)
    }

    /** [video] becomes the owner: the view on top (composed last) is the one the user is looking at. */
    internal fun claim(video: SharedVideo) {
        val stream = streams[video.key]?.takeIf { video in it.leases } ?: return
        if (stream.leases.any { it.isOwner && it !== video }) captureStill(video.key)
        stream.leases.remove(video)
        stream.leases += video
        stream.updateOwner()
        // It decides from here whether the video plays.
        stream.landing = null
    }

    internal fun giveBack(video: SharedVideo) {
        val stream = streams[video.key] ?: return
        if (!stream.leases.remove(video)) return
        video.isOwner = false
        stream.updateOwner()
        // With no view left, a hold may keep the player for a while; it must not play on unseen.
        if (stream.leases.isNotEmpty()) stream.landing = null else video.player.pause()
        releaseIfUnused(video.key, stream)
    }

    private fun releaseIfUnused(key: String, stream: Stream) {
        if (stream.leases.isNotEmpty() || stream.holds > 0) return
        streams.remove(key)
        keepStill(key)
        stream.player.refresh()
        memory.save(key, stream.player.positionMs)
        val hasLanded = stream.landing?.hasFrame == true
        stream.player.retire { frame ->
            // Unless its thumbnail already rests on the frame it landed with, or the video is back on show, with a
            // player that has newer frames.
            if (frame != null && !hasLanded && key !in streams) {
                redrawingPosters { stills[key] = frame }
                keepStill(key)
            }
        }
    }

    /** [key] has no player: its still, if it has one, stays until enough others have come after it. */
    private fun keepStill(key: String) {
        if (key !in stills) return
        kept.remove(key)
        kept += key
        if (kept.size > MAX_KEPT_STILLS) clearStill(kept.first())
    }

    private companion object {
        /** A few screens of rows; each is a bitmap of up to about 3.5 MB, and an older one goes back to its poster. */
        const val MAX_KEPT_STILLS = 10
    }

    /** What [land] stopped: the view that landed, whether its [video] [wasPlaying], and whether the thumbnail got the frame it was on. */
    private class Landing(val video: SharedVideo, val wasPlaying: Boolean, val hasFrame: Boolean)

    private class Stream(val player: VideoPlayer) {
        val leases = ArrayList<SharedVideo>()

        /** Set from a view's landing on a thumbnail until it's gone, or takes off again. */
        var landing: Landing? = null

        /** [warm] holds: they keep the player alive but never own it. */
        var holds = 0

        fun updateOwner() {
            val owner = leases.lastOrNull()
            leases.forEach { it.isOwner = it === owner }
        }
    }
}

/**
 * One view's borrowed [player]. Only the [isOwner] view draws the picture and drives playback; the rest
 * show their poster. Remembering it claims ownership; forgetting (or abandoning) it gives the player back.
 */
@Stable
class SharedVideo internal constructor(
    internal val key: String,
    val player: VideoPlayer,
    private val players: SharedVideoPlayers,
) : RememberObserver {
    var isOwner by mutableStateOf(false)
        internal set

    /** True once this view's own surface shows the video (a player handed over still has to draw there). */
    var isDrawing by mutableStateOf(false)
        internal set

    override fun onRemembered() = players.claim(this)
    override fun onForgotten() = players.giveBack(this)
    override fun onAbandoned() = players.giveBack(this)
}

/**
 * The app's [SharedVideoPlayers]. Without OrbitApp around it (tests, previews) each read gets its own, with no
 * player (views show their poster).
 */
val LocalSharedVideoPlayers = staticCompositionLocalOf { SharedVideoPlayers(PlaybackMemory(), UnsupportedVideoEngine, HostedVideoLookup.None) }

/**
 * Preloads [media]'s video while this call site is in composition, the way a row's poster image loads as soon as
 * the list composes the row (lazy lists compose rows just before they scroll into view). A video behind a host's
 * page (RedGIFs, Streamable) is looked up first, once the row has stayed a moment, so a fling asks the host
 * nothing. Leaving composition stops a preload that hasn't finished. Call it wherever a video will probably play
 * soon, and only when it may: not while autoplay is off (or Wi-Fi only on a metered network), and not for media
 * hidden behind a blur. Anything that isn't a video does nothing.
 */
@Composable
fun PreloadVideo(media: Media) {
    if (media !is Media.Video && (media !is Media.Hosted || media.host == MediaHost.ImgurAlbum)) return
    val players = LocalSharedVideoPlayers.current
    LaunchedEffect(media, players) {
        if (media is Media.Hosted) delay(AUTOPLAY_SETTLE_MS)
        val preload = players.sourceOf(media)?.let(players::preload) ?: return@LaunchedEffect
        try {
            awaitCancellation()
        } finally {
            preload.cancel()
        }
    }
}
