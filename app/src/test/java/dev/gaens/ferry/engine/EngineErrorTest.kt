package dev.gaens.ferry.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class EngineErrorTest {
    private fun captured(name: String) = javaClass.getResource("/errors/$name.txt")!!.readText()

    @Test fun `unsupported url maps to unsupported link`() =
        assertEquals(EngineError.Unsupported, EngineError.from(captured("unsupported")))

    @Test fun `other errors are not unsupported`() =
        assertNotEquals(EngineError.Unsupported, EngineError.from(captured("login-required")))
}
