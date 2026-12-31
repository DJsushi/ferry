package dev.gaens.ferry.view

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import java.io.FileNotFoundException

/** A player of 200 seconds that answers only when the test says so. A [width] of 0 is a video whose picture this phone does not know. */
class FakeMedia(private val width: Int = 640) : MediaPlayer() {
    var runs = false
    var released = false
    var at = 0
    var source: Uri? = null
    var shows: Surface? = null
    /** The jumps so far, the rough ones with a "~". */
    val jumps = mutableListOf<String>()
    private lateinit var prepared: OnPreparedListener
    private lateinit var arrived: OnSeekCompleteListener
    private lateinit var ended: OnCompletionListener
    private lateinit var broken: OnErrorListener
    private lateinit var told: OnInfoListener
    private lateinit var sized: OnVideoSizeChangedListener

    fun ready(width: Int = this.width) { if (width > 0) sized.onVideoSizeChanged(this, width, 360); prepared.onPrepared(this) }
    fun arrive() = arrived.onSeekComplete(this)
    fun end() { runs = false; at = 200_000; ended.onCompletion(this) }
    fun fail() { broken.onError(this, 1, -1007) }
    fun picture() { told.onInfo(this, MEDIA_INFO_VIDEO_RENDERING_START, 0) }

    override fun setOnPreparedListener(it: OnPreparedListener) { prepared = it }
    override fun setOnSeekCompleteListener(it: OnSeekCompleteListener) { arrived = it }
    override fun setOnCompletionListener(it: OnCompletionListener) { ended = it }
    override fun setOnErrorListener(it: OnErrorListener) { broken = it }
    override fun setOnInfoListener(it: OnInfoListener) { told = it }
    override fun setOnVideoSizeChangedListener(it: OnVideoSizeChangedListener) { sized = it }
    override fun setAudioAttributes(it: AudioAttributes) {}
    override fun setDataSource(context: Context, uri: Uri) { if ("gone" in "$uri") throw FileNotFoundException("$uri"); source = uri }
    override fun setSurface(it: Surface?) { shows = it }
    override fun prepareAsync() {}
    override fun getVideoWidth() = width
    override fun getDuration() = 200_000
    override fun getCurrentPosition() = at
    override fun start() { runs = true }
    override fun pause() { runs = false }
    override fun seekTo(ms: Long, mode: Int) { check(mode == SEEK_CLOSEST); at = ms.toInt(); jumps += "$ms" }
    override fun seekTo(ms: Int) { at = ms; jumps += "~$ms" }
    override fun release() { released = true; runs = false }
}
