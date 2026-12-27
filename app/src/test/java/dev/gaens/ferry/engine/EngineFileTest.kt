package dev.gaens.ferry.engine

import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EngineFileTest {
    @get:Rule val folder = TemporaryFolder()
    private val zip by lazy { File(folder.root, "yt-dlp") }
    private val python by lazy { File(folder.root, "python") }
    private val engine by lazy { EngineFile(zip, python) }

    private val here = byteArrayOf(0xcb.toByte(), 0x0d, 0x0d, 0x0a)
    private val other = byteArrayOf(0x2b, 0x0e, 0x0d, 0x0a)

    private fun write(file: File, mark: ByteArray?) = ZipOutputStream(file.outputStream()).use {
        it.putNextEntry(ZipEntry("yt_dlp/__init__.py")); it.write("source".toByteArray())
        if (mark != null) { it.putNextEntry(ZipEntry("yt_dlp/__init__.pyc")); it.write(mark + "code".toByteArray()) }
    }

    /** What Python itself leaves behind once it ran. */
    @Before fun pythonRan() {
        File(python, "usr/lib/python3.12/encodings/__pycache__").apply { mkdirs() }.resolve("__init__.cpython-312.pyc").writeBytes(here + "rest".toByteArray())
    }

    @Test fun `prepared only with code for the installed python`() {
        assertFalse(engine.isPrepared()) // no file
        write(zip, null)
        assertFalse(engine.isPrepared())
        write(zip, other)
        assertFalse(engine.isPrepared())
        write(zip, here)
        assertTrue(engine.isPrepared())
        zip.writeText("no zip at all")
        assertFalse(engine.isPrepared())
    }

    @Test fun `not prepared while python never ran, as after a ferry update that brought another one`() {
        write(zip, here)
        python.deleteRecursively()
        assertFalse(engine.isPrepared())
    }

    @Test fun `compiles beside the running engine, and swaps only when alone`() = runBlocking {
        write(zip, null)
        val steps = mutableListOf<String>()
        val done = engine.prepare(
            compile = { from, to -> steps += "compile"; assertEquals(zip, from); assertEquals(zip.parentFile, to.parentFile); write(to, here) },
            alone = { swap -> steps += "alone"; assertFalse(engine.isPrepared()); swap(); steps += "swapped" },
        )
        assertTrue(done)
        assertEquals(listOf("compile", "alone", "swapped"), steps)
        assertTrue(engine.isPrepared())
        assertEquals(setOf("yt-dlp", "python"), folder.root.list()!!.toSet())
    }

    @Test fun `a failure leaves the old file`() {
        write(zip, null)
        val old = zip.readBytes()
        assertThrows(IOException::class.java) {
            runBlocking { engine.prepare(compile = { _, to -> to.writeText("half"); throw IOException("no space") }, alone = { it() }) }
        }
        assertTrue(old.contentEquals(zip.readBytes()))
        assertEquals(setOf("yt-dlp", "python"), folder.root.list()!!.toSet())
    }

    @Test fun `nothing to do when it is prepared`() = runBlocking {
        write(zip, here)
        assertFalse(engine.prepare(compile = { _, _ -> error("compiled again") }, alone = { error("held the links up") }))
    }
}
