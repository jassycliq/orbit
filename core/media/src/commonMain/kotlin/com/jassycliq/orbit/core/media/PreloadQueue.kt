package com.jassycliq.orbit.core.media

/**
 * Runs at most [maxRunning] preloads at once, oldest request first, so a list that composes a dozen video rows
 * doesn't open a dozen downloads (the rows on screen asked first, so they finish first). Requests for the same
 * key share one job, which stops only when every asker has cancelled; a job that's cancelled before its turn never
 * starts, so a fling past many rows costs nothing. Main thread only, like the views that ask.
 */
internal class PreloadQueue(private val maxRunning: Int = 2) {
    /** Starts the work for one job and returns how to stop it. */
    fun interface Starter {
        fun start(done: () -> Unit): () -> Unit
    }

    private val waiting = ArrayDeque<Job>()
    private val running = ArrayList<Job>()

    internal val runningKeys: List<String> get() = running.map { it.key }
    internal val waitingKeys: List<String> get() = waiting.map { it.key }

    fun enqueue(key: String, starter: Starter): VideoPreload {
        val job = (running.firstOrNull { it.key == key } ?: waiting.firstOrNull { it.key == key })
            ?: Job(key, starter).also {
                waiting.addLast(it)
            }
        job.holders++
        startNext()
        var released = false
        return VideoPreload {
            if (!released) {
                released = true
                job.release()
            }
        }
    }

    private fun startNext() {
        while (running.size < maxRunning) {
            val job = waiting.removeFirstOrNull() ?: return
            running += job
            job.stop = job.starter.start(done = { job.finish() })
        }
    }

    private inner class Job(val key: String, val starter: Starter) {
        var holders = 0
        var stop: (() -> Unit)? = null
        private var ended = false

        fun release() {
            if (--holders > 0 || ended) return
            ended = true
            if (waiting.remove(this)) return
            running.remove(this)
            stop?.invoke()
            startNext()
        }

        fun finish() {
            if (ended) return
            ended = true
            running.remove(this)
            startNext()
        }
    }
}
