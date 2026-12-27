package dev.gaens.ferry.resolve

import android.util.Log
import com.fasterxml.jackson.core.JsonProcessingException
import dev.gaens.ferry.R
import java.io.IOException
import java.net.UnknownHostException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** A server answered, but not with what Ferry asked for. */
class BadAnswer(message: String) : IOException(message)

/** Puts a question to a server once more when no answer came. An answer that cannot be used is thrown on: a second one would be no better. */
suspend fun <T> askTwice(again: Boolean = true, ask: () -> T): T = try {
    ask()
} catch (e: UnknownHostException) {
    throw ShareFailure(R.string.no_network, e)
} catch (e: IOException) {
    if (e is BadAnswer || e is JsonProcessingException) throw e
    if (!again) throw ShareFailure(R.string.no_answer, e)
    Log.w("FerryShare", "no answer, asking again", e)
    currentCoroutineContext().ensureActive()
    askTwice(again = false, ask)
}
