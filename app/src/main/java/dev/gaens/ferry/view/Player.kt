package dev.gaens.ferry.view

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat

/**
 * Plays one song or video at a time, on the main thread. It pauses when another app takes over the sound or headphones are unplugged, and never
 * goes on by itself after that. Who shows it pauses it when Ferry leaves the screen, and closes it at the end.
 */
class Player(context: Context, private val create: () -> MediaPlayer = ::MediaPlayer) {
    private val context = context.applicationContext
    private val audio = context.getSystemService(AudioManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var media: MediaPlayer? = null
    private var ready = false
    private var video = false

    /** Whether it plays, or will as soon as it can. */
    var playing by mutableStateOf(false)
        private set
    /** Whether it has come to its end. */
    var over by mutableStateOf(false)
        private set
    /** Whether this phone cannot play it. */
    var failed by mutableStateOf(false)
        private set
    /** In milliseconds; 0 until it is known. */
    var length by mutableIntStateOf(0)
        private set
    /** The width of the video by its height; 0 until it is known. */
    var ratio by mutableFloatStateOf(0f)
        private set
    /** Whether a finger drags the bar of a video. */
    var dragging by mutableStateOf(false)
        private set
    /** Whether the video has shown a picture. */
    var pictured by mutableStateOf(false)
        private set

    /** Where the video shows. It does not start without. */
    var surface: Surface? = null
        set(value) {
            field = value
            media?.setSurface(value)
            if (value != null && ready && !playing) seek(position, true) // a new one is black
            start()
        }

    /** The jump that is on its way, and the one after it: to where, and whether exactly. */
    private var jump: Pair<Int, Boolean>? = null
    private var next: Pair<Int, Boolean>? = null

    /** In milliseconds. */
    val position get() = (next ?: jump)?.first ?: if (over) length else if (ready) media!!.currentPosition else 0

    fun open(uri: Uri, video: Boolean) {
        close()
        this.video = video
        val media = create()
        this.media = media
        media.setAudioAttributes(ATTRIBUTES)
        media.setOnPreparedListener { prepared() }
        media.setOnVideoSizeChangedListener { _, width, height -> if (width > 0 && height > 0) ratio = width.toFloat() / height }
        media.setOnInfoListener { _, what, _ -> if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) pictured = true; false }
        media.setOnSeekCompleteListener { arrived() }
        media.setOnCompletionListener { over = true; rest() }
        media.setOnErrorListener { _, what, extra -> fail("error $what $extra"); true }
        try {
            media.setDataSource(context, uri)
            if (video) media.setSurface(surface)
            media.prepareAsync()
        } catch (e: Exception) { // it is gone, or not readable
            return fail("$e")
        }
        play()
    }

    fun play() {
        if (media == null) return
        // Refused during a call, for example.
        @Suppress("DEPRECATION") // its successor needs Android 8
        if (audio.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
        if (!playing) ContextCompat.registerReceiver(context, unplugged, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED)
        playing = true
        over = false
        start()
    }

    fun pause() {
        if (ready && playing) media!!.pause()
        rest()
    }

    fun toggle() = if (playing) pause() else play()

    /** The finger on the bar is at [ms]. The video follows roughly, as each exact picture would take too long; a song goes on until [jumpTo]. */
    fun drag(ms: Int) {
        if (!video) return
        if (!dragging && ready && playing) media!!.pause()
        dragging = true
        seek(ms, false)
    }

    fun jumpTo(ms: Int) {
        dragging = false
        over = false
        seek(ms, true)
    }

    fun close() {
        rest()
        handler.removeCallbacksAndMessages(null)
        media?.release()
        media = null
        ready = false
        over = false
        failed = false
        dragging = false
        pictured = false
        length = 0
        ratio = 0f
        jump = null
        next = null
    }

    private fun prepared() {
        val media = media!!
        if (video && media.videoWidth == 0) return fail("no video track that this phone knows")
        ready = true
        length = maxOf(0, media.duration)
        // Without playing only a jump brings a picture.
        (next ?: (0 to true).takeIf { video && !playing })?.let { (ms, exact) -> next = null; seek(ms, exact) }
        start()
    }

    private fun start() {
        if (!ready || !playing || dragging || video && surface == null) return
        media!!.start()
        // Some formats only lack the picture, without an error.
        if (video && !pictured) handler.postDelayed({ if (playing && !pictured && media!!.currentPosition > 1000) fail("no picture") }, 2500)
    }

    /** Only one jump at a time, or a video would work off all places that the finger has passed. */
    private fun seek(ms: Int, exact: Boolean) {
        if (!ready || jump != null) { next = ms to exact; return }
        jump = ms to exact
        // Before Android 8 only to the nearest full picture before it.
        if (exact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) media!!.seekTo(ms.toLong(), MediaPlayer.SEEK_CLOSEST) else media!!.seekTo(ms)
    }

    private fun arrived() {
        jump = null
        val (ms, exact) = next ?: return start()
        next = null
        seek(ms, exact)
    }

    private fun fail(why: String) {
        Log.w("FerryPlayer", "cannot play: $why")
        close()
        failed = true
    }

    /** It no longer plays, so others may, and headphones do not matter. */
    @Suppress("DEPRECATION")
    private fun rest() {
        if (!playing) return
        playing = false
        audio.abandonAudioFocus(focus)
        context.unregisterReceiver(unplugged)
    }

    private val focus = AudioManager.OnAudioFocusChangeListener { if (it < 0) pause() }

    private val unplugged = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = pause()
    }

    private companion object {
        val ATTRIBUTES: AudioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    }
}
