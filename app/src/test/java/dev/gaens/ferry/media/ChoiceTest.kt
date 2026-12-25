package dev.gaens.ferry.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChoiceTest {
    @Test fun `every kind of choice survives encoding`() {
        for (choice in listOf(
            Choice(MediaType.VIDEO, Quality.Best, Format.MP4),
            Choice(MediaType.VIDEO, Quality.Height(720), Format.ORIGINAL),
            Choice(MediaType.AUDIO, Quality.Bitrate(192), Format.MP3),
        )) assertEquals(choice, Choice.decode(choice.encode()))
    }

    @Test fun `unreadable text gives no choice`() {
        for (text in listOf("", "VIDEO", "VIDEO x MP4", "PICTURE 0 MP4", "VIDEO 0 AVI")) assertNull(text, Choice.decode(text))
    }
}
