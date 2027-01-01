package com.github.inbalboa.baza.data

import com.github.inbalboa.baza.data.local.NotableFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class NotableFormatTest {

    private val notable = """
        ---
        tags: [Notebooks/Work, 'with space', "quoted"]
        title: 'It''s: a title'
        created: '2018-12-04T15:44:18.000Z'
        modified: '2019-01-01T00:00:00.000Z'
        pinned: true
        attachments:
          - image.png
        ---

        # It's: a title

        Body text
    """.trimIndent()

    @Test
    fun parsesNotableNote() {
        val note = NotableFormat.parse(notable)
        assertEquals("It's: a title", note.title)
        assertEquals(listOf("Notebooks/Work", "with space", "quoted"), note.tags)
        assertEquals(1543938258000L, note.created)
        assertEquals(1546300800000L, note.modified)
        assertEquals("# It's: a title\n\nBody text", note.body)
    }

    @Test
    fun roundTripKeepsUnknownKeysAndOrder() {
        val note = NotableFormat.parse(notable)
        // Quotes YAML does not need are dropped; everything else is byte for byte the same
        val canonical = notable.replace("""'with space', "quoted"""", "with space, quoted")
        assertEquals(canonical, NotableFormat.serialize(note))

        assertEquals(
            canonical.replace("[Notebooks/Work, with space, quoted]", "[a]"),
            NotableFormat.serialize(note.copy(tags = listOf("a")))
        )
    }

    @Test
    fun favoritedStaysInPlaceAndIsWrittenOnlyWhenSet() {
        val text = "---\ntitle: A\nfavorited: true\npinned: true\n---\n\nbody"
        val note = NotableFormat.parse(text)
        assertTrue(note.favorited)
        assertEquals(text, NotableFormat.serialize(note))
        assertEquals("---\ntitle: A\npinned: true\n---\n\nbody", NotableFormat.serialize(note.copy(favorited = false)))
        assertEquals(
            "---\ntitle: A\nfavorited: true\n---\n\nbody",
            NotableFormat.serialize(NotableFormat.parse("---\ntitle: A\n---\n\nbody").copy(favorited = true))
        )
    }

    @Test
    fun aRepeatedKeyIsWrittenOnceSoTheEditIsWhatIsRead() {
        val note = NotableFormat.parse("---\ntitle: Old\npinned: true\ntitle: Older\n---\n\nbody")
        assertEquals("---\ntitle: New\npinned: true\n---\n\nbody", NotableFormat.serialize(note.copy(title = "New")))
        assertEquals("---\npinned: true\n---\n\nbody", NotableFormat.serialize(note.copy(title = null)))
    }

    @Test
    fun removingEveryTagDoesNotLetKeywordsStandIn() {
        val note = NotableFormat.parse("---\ntags: [a]\nkeywords: [seo]\n---\n\nbody")
        val out = NotableFormat.serialize(note.copy(tags = emptyList()))
        assertEquals("---\ntags: []\nkeywords: [seo]\n---\n\nbody", out)
        assertEquals(emptyList<String>(), NotableFormat.parse(out).tags)
        assertEquals("---\ntitle: A\n---\n\nbody", NotableFormat.serialize(NotableFormat.parse("---\ntitle: A\ntags: [a]\n---\n\nbody").copy(tags = emptyList())))
    }

    @Test
    fun readsOtherTagStylesAndKeepsTheirKey() {
        val gitJournal = "---\ncategories:\n- one\n- '#two'\ndate: 2021-03-04T10:00:00+02:00\n---\nText"
        val note = NotableFormat.parse(gitJournal)
        assertEquals(listOf("one", "two"), note.tags)
        assertEquals(1614844800000L, note.created)
        val out = NotableFormat.serialize(note.copy(tags = listOf("one")))
        assertTrue(out, out.startsWith("---\ncategories: [one]\ndate: '2021-03-04T08:00:00.000Z'\n"))
        assertEquals(listOf("x", "y"), NotableFormat.parse("---\ntags: x y\n---\n").tags)
    }

    @Test
    fun readsTheDateStylesOtherToolsWrite() {
        fun created(value: String) = NotableFormat.parse("---\ncreated: $value\n---\n").created
        val zone = ZoneId.systemDefault()
        assertEquals(1546300800000L, created("1546300800")) // epoch seconds
        assertEquals(1546300800000L, created("1546300800000"))
        assertEquals(LocalDateTime.of(2019, 1, 1, 10, 0).atZone(zone).toInstant().toEpochMilli(), created("2019-01-01 10:00"))
        assertEquals(LocalDate.of(2019, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli(), created("2019-01-01"))
        assertNull(created("someday"))
    }

    @Test
    fun plainMarkdownWithoutFrontMatter() {
        val note = NotableFormat.parse("# Hello\r\n\r\n---\r\ntext")
        assertNull(note.title)
        assertEquals("# Hello\n\n---\ntext", note.body)
        assertEquals("---\ntitle: Hello\n---\n\nbody", NotableFormat.serialize(note.copy(title = "Hello", body = "body")))
    }

    @Test
    fun bodyIsWhatFollowsTheClosingFence() {
        assertEquals("body", NotableFormat.parse("---\ntitle: A\n---\n\nbody").body)
        assertEquals("", NotableFormat.parse("---\ntitle: A\n---").body)
        assertEquals("x\n", NotableFormat.parse("---\ntitle: A\n...\nx\n").body)
        // An unclosed or lone fence is no front matter at all
        assertEquals("---\ntitle: A", NotableFormat.parse("---\ntitle: A").body)
        assertEquals("---\n", NotableFormat.parse("---\n").body)
        assertEquals("---", NotableFormat.parse("---").body)
    }

    @Test
    fun quotesValuesYamlWouldMisread() {
        val out = NotableFormat.serialize(NotableFormat.parse("").copy(title = "true", tags = listOf("a, b", "c")))
        assertTrue(out, out.contains("title: 'true'\ntags: ['a, b', c]"))
        assertEquals(listOf("a, b", "c"), NotableFormat.parse(out).tags)

        // After a space, # starts a YAML comment, so other apps would read the title as "Bug"; C# is plain text
        val hash = NotableFormat.serialize(NotableFormat.parse("").copy(title = "Bug #12", tags = listOf("C#")))
        assertTrue(hash, hash.contains("title: 'Bug #12'\ntags: [C#]"))
        assertEquals("Bug #12", NotableFormat.parse(hash).title)
    }
}
