package com.github.inbalboa.baza.data

import com.github.inbalboa.baza.data.local.ATTACHMENT_PREFIX
import com.github.inbalboa.baza.data.local.attachmentFileName
import org.commonmark.node.Image
import org.commonmark.parser.Parser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
