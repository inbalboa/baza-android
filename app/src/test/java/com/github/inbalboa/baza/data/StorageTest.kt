package com.github.inbalboa.baza.data

import com.github.inbalboa.baza.data.local.ATTACHMENT_PREFIX
import com.github.inbalboa.baza.data.local.attachmentFileName
import com.github.inbalboa.baza.data.local.decodeLink
import org.commonmark.node.Image
import org.commonmark.parser.Parser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URLEncoder

class StorageTest {

    @Test
    fun attachmentLinksStayImagesWhateverTheFileIsCalled() {
        val parser = Parser.builder().build()
        listOf("image (1).png", "My photo.jpg", "a/b:c?.png", "100%#1.gif", "фото.jpg", "video").forEach { name ->
            val link = ATTACHMENT_PREFIX + attachmentFileName(name, 1)
            val image = parser.parse("![]($link)").firstChild?.firstChild
            assertTrue(name, image is Image && image.destination == link)
        }
        assertEquals("image_1_1.png", attachmentFileName("image (1).png", 1))
        assertEquals("video_1", attachmentFileName("video", 1))
    }

    @Test
    fun escapedLinksDecodeToTheFileName() {
        val name = "Знімок екрана (2).png"
        assertEquals(name, decodeLink(URLEncoder.encode(name, Charsets.UTF_8).replace("+", "%20")))
        assertEquals("50% off, %zz and a+b", decodeLink("50% off, %zz and a+b"))
    }
}
