package com.github.inbalboa.baza.data

import com.github.inbalboa.baza.data.git.GitConfig
import com.github.inbalboa.baza.data.git.GitSync
import com.github.inbalboa.baza.data.local.entity.NoteEntity
import com.github.inbalboa.baza.data.local.entity.retagged
import com.github.inbalboa.baza.data.repository.NoteRepositoryImpl
import com.github.inbalboa.baza.domain.repository.AppDataStoreRepository
import com.github.inbalboa.baza.domain.usecase.NoteOrder
import com.github.inbalboa.baza.domain.usecase.OrderType
import com.github.inbalboa.baza.domain.usecase.getNotes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors

class NoteRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    // Not runBlocking's scope: the repository's debounced sync collector never completes
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @After
    fun cancelScope() = scope.cancel()

    private class FakeDataStore(private val values: Map<String, String>) : AppDataStoreRepository {
        override suspend fun putString(key: String, value: String) = Unit
        override suspend fun putInt(key: String, value: Int) = Unit
        override suspend fun putFloat(key: String, value: Float) = Unit
        override suspend fun putBoolean(key: String, value: Boolean) = Unit
        override suspend fun putStringSet(key: String, value: Set<String>) = Unit
        override fun stringSetFlow(key: String): Flow<Set<String>> = emptyFlow()
        override fun <T> valuesFlow(read: AppDataStoreRepository.Values.() -> T): Flow<T> = emptyFlow()
        override fun getStringValue(key: String, defaultValue: String) = values[key] ?: defaultValue
    }

    /** Waits for the first read, which would otherwise race the test for the lock. */
    private suspend fun repository(dir: File, values: Map<String, String> = emptyMap()) =
        NoteRepositoryImpl(dir, FakeDataStore(values), scope).also { it.isLoaded.first { loaded -> loaded } }

    private fun File.write(path: String, text: String) =
        File(this, path).apply { parentFile!!.mkdirs(); writeText(text) }

    /** A bare remote, and a desktop that syncs with it the way the phone's repository does. */
    private fun remoteAndDesktop(): Pair<GitConfig, GitSync> {
        val remote = tmp.newFolder("remote.git")
        Git.init().setBare(true).setInitialBranch("main").setDirectory(remote).call().close()
        return GitConfig(remoteUrl = remote.toURI().toString()) to GitSync(tmp.newFolder("desktop"))
    }

    @Test
    fun newNotesGetSafeFileNamesInOneCommit() = runBlocking {
        val dir = tmp.newFolder("repo")
        val ids = repository(dir).insertNotes(
            listOf(
                NoteEntity(title = "Same", timestamp = 1), NoteEntity(title = "Same", timestamp = 2),
                // A leading dot would hide the file from the app, a slash would make a folder
                NoteEntity(title = ".NET tips", timestamp = 3), NoteEntity(title = "Pros/Cons", timestamp = 4),
                NoteEntity(content = "\n# Heading\nbody", timestamp = 5)
            )
        )
        assertEquals(
            listOf("notes/Same.md", "notes/Same (2).md", "notes/NET tips.md", "notes/Pros Cons.md", "notes/Heading.md"),
            ids
        )
        Git.open(dir).use { git ->
            assertEquals(listOf("Add 5 notes"), git.log().call().map { it.shortMessage })
        }
    }

    @Test
    fun savingKeepsWhatOtherAppsWrote() = runBlocking {
        val dir = tmp.newFolder("repo")
        // Notable's trash flag is one of those keys: there is no trash here, so the note is listed
        val file = dir.write("notes/x.md", "---\ntitle: X\npinned: true\ndeleted: true\ndate: '2020-01-01T00:00:00.000Z'\n---\n\nold")
        val repository = repository(dir)

        val note = repository.getAllNotes().first().single()
        repository.updateNote(note.copy(content = "new", timestamp = 1609459200000), base = note)
        assertEquals(
            "---\ntitle: X\npinned: true\ndeleted: true\ndate: '2020-01-01T00:00:00.000Z'\n" +
                    "modified: '2021-01-01T00:00:00.000Z'\n---\n\nnew",
            file.readText()
        )
        assertFalse(File(dir.parentFile, "repo.tmp").exists()) // renamed over the note, not left behind
        repository.deleteNotes(listOf(note))
        assertFalse(file.exists())
        Git.open(dir).use { assertTrue(it.status().call().isClean) } // every step was committed
    }

    @Test
    fun deepLinkIdsCannotReachFilesOutsideNotes() = runBlocking {
        val dir = tmp.newFolder("repo")
        dir.write("notes/x.md", "---\ntitle: X\n---\n")
        tmp.root.write("outside.md", "---\ntitle: Outside\n---\n")
        val repository = repository(dir)
        assertEquals("X", repository.getNoteById("notes/x.md")?.title)
        assertNull(repository.getNoteById("../outside.md"))
        assertNull(repository.getNoteById("notes/../../outside.md"))
    }

    @Test
    fun aDeepLinkBeforeTheFirstLoadWaitsForIt() = runBlocking {
        val dir = tmp.newFolder("repo")
        dir.write("notes/x.md", "---\ntitle: X\n---\n")
        val io = Executors.newSingleThreadExecutor()
        val gate = CountDownLatch(1)
        io.execute { gate.await() } // the first load queues behind this
        val repository = NoteRepositoryImpl(dir, FakeDataStore(emptyMap()), scope, io.asCoroutineDispatcher())
        val note = async(start = CoroutineStart.UNDISPATCHED) { repository.getNoteById("notes/x.md") }
        gate.countDown()
        assertEquals("X", note.await()?.title)
        io.shutdown()
    }

    @Test
    fun removingUnusedAttachmentsSparesNotesAndTemplates() = runBlocking {
        val dir = tmp.newFolder("repo")
        dir.write("notes/live.md", "![](@attachment/live.png)")
        dir.write("templates/meeting.md", "![](@attachment/template.png)")
        dir.write("notes/escaped.md", "![](@attachment/%D0%A4%D0%BE%D1%82%D0%BE%20%D1%87%D0%B5%D0%BA%D0%B0.png)")
        listOf("live.png", "template.png", "Фото чека.png", "orphan.png").forEach { dir.write("attachments/$it", "png") }
        assertEquals(emptyList<String>(), repository(dir).removeUnusedAttachments())
        assertEquals(setOf("live.png", "template.png", "Фото чека.png"), File(dir, "attachments").list()!!.toSet())
    }

    @Test
    fun aTagFindsItsChildrenButNotLookalikes() = runBlocking {
        val dir = tmp.newFolder("repo")
        dir.write("notes/tag.md", "---\ntags: [a]\n---\n")
        dir.write("notes/child.md", "---\ntags: [a/b]\n---\n")
        dir.write("notes/lookalike.md", "---\ntags: [ab]\n---\n")
        val found = repository(dir).getNotesByTag("a").first().map { it.id }
        assertEquals(setOf("notes/tag.md", "notes/child.md"), found.toSet())
    }

    @Test
    fun searchResultsFollowTheChosenOrder() = runBlocking {
        val dir = tmp.newFolder("repo")
        dir.write("notes/b.md", "---\ntitle: B match\nmodified: '2021-01-03T00:00:00.000Z'\n---\n")
        dir.write("notes/a.md", "---\ntitle: A match\nmodified: '2021-01-01T00:00:00.000Z'\n---\n")
        dir.write("notes/c.md", "---\ntitle: C\nmodified: '2021-01-02T00:00:00.000Z'\n---\n")
        val repository = repository(dir)
        suspend fun titles(order: NoteOrder) = repository.getNotes(order, query = "match").first().map { it.title }

        assertEquals(listOf("A match", "B match"), titles(NoteOrder.Title(OrderType.Ascending)))
        assertEquals(listOf("B match", "A match"), titles(NoteOrder.Date(OrderType.Descending)))
    }

    @Test
    fun renamingATagCarriesItsChildrenInEveryNoteAndSparesLookalikes() = runBlocking {
        val dir = tmp.newFolder("repo")
        dir.write("notes/one.md", "---\ntags: [a, a/x, ab]\n---\n")
        dir.write("notes/two.md", "---\ntags: [a/y]\n---\n")
        val repository = repository(dir)
        suspend fun tags() = repository.getAllNotes().first().associate { it.id to it.tags }

        repository.retag { it.retagged(from = "a", to = "#b/") }
        assertEquals(mapOf("notes/one.md" to listOf("b", "b/x", "ab"), "notes/two.md" to listOf("b/y")), tags())
        Git.open(dir).use { assertTrue(it.status().call().isClean) } // every note's new tags were committed

        repository.retag { it.retagged(from = "b", to = null) }
        assertEquals(mapOf("notes/one.md" to listOf("ab"), "notes/two.md" to emptyList<String>()), tags())
    }

    @Test
    fun syncRereadsOnlyWhatTheRemoteChanged() = runBlocking {
        val [config, desktop] = remoteAndDesktop()
        desktop.dir.write("notes/keep.md", "---\ntitle: Keep\n---\n\nv1")
        desktop.dir.write("notes/gone.md", "---\ntitle: Gone\n---\n\nbye")
        desktop.dir.write("notes/stay.md", "---\ntitle: Stay\n---\n")
        desktop.sync(config)

        val phone = repository(tmp.newFolder("phone"), mapOf("GIT_REMOTE_URL" to config.remoteUrl))
        phone.sync()
        val before = phone.getAllNotes().first().associateBy { it.title }
        assertEquals(setOf("Keep", "Gone", "Stay"), before.keys)

        desktop.dir.write("notes/keep.md", "---\ntitle: Keep\ntags: [x]\n---\n\nv2")
        File(desktop.dir, "notes/gone.md").delete()
        desktop.dir.write("notes/new.md", "---\ntitle: New\n---\n")
        desktop.dir.write("attachments/image.png", "png") // not a note
        desktop.dir.write("README.md", "# not a note either")
        desktop.sync(config)

        phone.sync()
        val notes = phone.getAllNotes().first().associateBy { it.title }
        assertEquals(setOf("Keep", "New", "Stay"), notes.keys)
        assertEquals("v2" to listOf("x"), notes.getValue("Keep").let { it.content to it.tags })
        assertSame(before.getValue("Stay"), notes.getValue("Stay")) // untouched file was not read again
    }

    @Test
    fun aPushThatFailsAfterTheMergeStillRereadsWhatItMerged() = runBlocking {
        val [config, desktop] = remoteAndDesktop()
        desktop.dir.write("notes/plan.md", "---\ntitle: Plan\n---\n\nv1")
        desktop.sync(config)
        val phoneDir = tmp.newFolder("phone")
        val phone = repository(phoneDir, mapOf("GIT_REMOTE_URL" to config.remoteUrl))
        phone.sync()

        desktop.dir.write("notes/plan.md", "---\ntitle: Plan\n---\n\nv2")
        desktop.sync(config)
        phone.insertNote(NoteEntity(title = "Local", timestamp = 1)) // something to push after the merge
        // Fetches from the remote, then fails to push, as a read-only token would
        Git.open(phoneDir).use {
            it.repository.config.apply { setString("remote", "origin", "pushurl", File(tmp.root, "missing.git").toURI().toString()) }.save()
        }
        phone.sync()
        assertNotNull(phone.syncStatus.value.error)
        assertEquals("v2", phone.getAllNotes().first().single { it.title == "Plan" }.content)
    }

    @Test
    fun savingAnEditKeepsWhatASyncBroughtInMeanwhile() = runBlocking {
        val [config, desktop] = remoteAndDesktop()
        desktop.dir.write("notes/plan.md", "---\ntitle: Plan\ntags: [a]\n---\n\none\ntwo\nthree\n")
        desktop.sync(config)
        val phone = repository(tmp.newFolder("phone"), mapOf("GIT_REMOTE_URL" to config.remoteUrl))
        phone.sync()
        val opened = phone.getAllNotes().first().single()

        // The desktop edits the first line, adds a tag and favorites the note while it is open on the phone
        desktop.dir.write("notes/plan.md", "---\ntitle: Plan\ntags: [a, desktop]\nfavorited: true\n---\n\none, desktop\ntwo\nthree\n")
        desktop.sync(config)
        phone.sync()
        phone.updateNote(opened.copy(content = "one\ntwo\nthree, phone\n", tags = listOf("phone"), timestamp = 2), base = opened)

        val saved = phone.getAllNotes().first().single()
        assertEquals("one, desktop\ntwo\nthree, phone\n", saved.content)
        assertEquals(listOf("desktop", "phone"), saved.tags) // the phone removed a, the desktop added its own
        assertEquals(listOf(saved), phone.getFavoriteNotes().first())
    }

    @Test
    fun aFailedSyncIsReportedInsteadOfThrown() = runBlocking {
        val missing = File(tmp.root, "missing.git").toURI().toString()
        val repository = repository(tmp.newFolder("repo"), mapOf("GIT_REMOTE_URL" to missing))
        repository.sync()
        val status = repository.syncStatus.value
        assertFalse(status.running)
        assertNotNull(status.error)
    }

    @Test
    fun aFailedSyncNamesTheErrorJGitWrapped() = runBlocking {
        val dir = tmp.newFolder("repo")
        val repository = repository(dir)
        repository.sync() // creates the git repository
        File(dir, ".git/index.lock").createNewFile()
        repository.sync()
        assertTrue(repository.syncStatus.value.error!!.startsWith("Cannot lock"))
    }
}
