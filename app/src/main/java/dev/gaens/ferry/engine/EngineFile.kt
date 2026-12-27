package dev.gaens.ferry.engine

import java.io.File
import java.io.IOException
import java.util.zip.ZipFile

/**
 * yt-dlp's own file, a zip of Python sources. Python compiles them anew on every run unless the
 * compiled code lies beside them in the zip. [python] is the folder of the unpacked Python.
 */
class EngineFile(private val zip: File, private val python: File) {
    /** Read from the file itself, so that nothing can disagree with it after the library replaced it. */
    fun isPrepared(): Boolean {
        val mark = pythonMark() ?: return false
        return runCatching {
            ZipFile(zip).use { file -> file.getInputStream(file.getEntry("yt_dlp/__init__.pyc")).use { mark(it.readBytes()) } }
        }.getOrNull() == mark
    }

    /** The mark at the start of code this Python compiled: its version. Null until it ran once, which it has when [zip] is prepared. */
    private fun pythonMark(): List<Byte>? = runCatching {
        File(python, "usr/lib").listFiles { it -> it.name.startsWith("python3.") }!!.single()
            .resolve("encodings/__pycache__").listFiles { it -> it.name.startsWith("__init__.") }!!.single().readBytes().let(::mark)
    }.getOrNull()

    private fun mark(code: ByteArray) = code.take(4)

    /**
     * False when there was nothing to do. [compile] may take long, so links go on meanwhile; [alone]
     * runs the swap while no yt-dlp does, because Python opens the zip again for each module.
     */
    suspend fun prepare(compile: suspend (from: File, to: File) -> Unit, alone: suspend (swap: () -> Unit) -> Unit): Boolean {
        if (isPrepared()) return false
        val new = File(zip.parentFile, "${zip.name}.new")
        try {
            compile(zip, new)
            alone { if (!new.renameTo(zip)) throw IOException("could not replace the engine") }
        } finally {
            new.delete()
        }
        return true
    }
}
