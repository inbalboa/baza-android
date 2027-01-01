package com.github.inbalboa.baza.data

import com.github.inbalboa.baza.data.git.GitConfig
import com.github.inbalboa.baza.data.git.GitSync
import com.github.inbalboa.baza.data.git.mergeText
import org.eclipse.jgit.api.Git
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class GitSyncTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun setup(initialBranch: String = "main"): Triple<GitConfig, GitSync, GitSync> {
        val remote = tmp.newFolder("remote.git")
        Git.init().setBare(true).setInitialBranch(initialBranch).setDirectory(remote).call().close()
        val config = GitConfig(remoteUrl = remote.toURI().toString())
        return Triple(config, GitSync(tmp.newFolder("a")), GitSync(tmp.newFolder("b")))
    }

    private fun GitSync.write(name: String, text: String) =
        File(dir, "notes/$name").apply { parentFile!!.mkdirs() }.writeText(text)

    private fun GitSync.read(name: String) = File(dir, "notes/$name").takeIf { it.exists() }?.readText()

    @Test
    fun notesTravelBetweenDevices() {
        val [config, a, b] = setup()
        assertEquals(emptySet<String>(), a.sync(config)) // empty on both sides
        a.write("one.md", "1")
        a.commit("Add one", config)
        assertEquals(emptySet<String>(), a.sync(config)) // a push brings nothing in
        assertEquals(setOf("notes/one.md"), b.sync(config)) // fresh device adopts the remote branch
        assertEquals("1", b.read("one.md"))

        a.write("two.md", "2")
        b.write("three.md", "3")
        a.sync(config)
        assertEquals(setOf("notes/two.md"), b.sync(config)) // unrelated edits merge; only remote ones count
        assertEquals(setOf("notes/three.md"), a.sync(config))
        listOf(a, b).forEach { assertEquals(listOf("1", "2", "3"), listOf("one.md", "two.md", "three.md").map { name -> it.read(name) }) }
    }

    @Test
    fun localDeviceWithItsOwnHistoryJoinsExistingRemote() {
        val [config, a, b] = setup()
        a.write("one.md", "1")
        a.sync(config)
        b.write("local.md", "offline note")
        b.commit("Add local", config)
        assertEquals(setOf("notes/one.md"), b.sync(config))
        assertEquals(setOf("notes/local.md"), a.sync(config))
        assertEquals("offline note", a.read("local.md"))
    }

    @Test
    fun aBlankBranchFollowsTheRemoteDefaultBranch() {
        val [config, seed, device] = setup(initialBranch = "master")
        val master = config.copy(branch = "master")
        seed.write("one.md", "1")
        seed.sync(master)

        assertEquals(setOf("notes/one.md"), device.sync(config))
        device.write("two.md", "2")
        device.sync(config)
        assertEquals(setOf("notes/two.md"), seed.sync(master)) // pushed to master, not to a new main
    }

    @Test
    fun commitWithPathsStagesOnlyThosePaths() {
        val [config, a, _] = setup()
        a.write("one.md", "1")
        a.write("two.md", "2")
        assertTrue(a.commit("Add one", config, listOf("notes/one.md")))
        Git.open(a.dir).use { assertEquals(setOf("notes/two.md"), it.status().call().untracked) }
        File(a.dir, "notes/one.md").delete()
        assertTrue(a.commit("Delete one", config, listOf("notes/one.md")))
        assertFalse(a.commit("Nothing left", config, listOf("notes/one.md")))
    }

    @Test
    fun conflictsKeepLocalVersionAndNeverLoseFiles() {
        val [config, a, b] = setup()
        a.write("same.md", "base\n")
        a.write("gone.md", "base\n")
        a.sync(config)
        b.sync(config)

        a.write("same.md", "from a\n")
        File(a.dir, "notes/gone.md").delete()
        a.sync(config)
        b.write("same.md", "from b\n")
        b.write("gone.md", "edited on b\n")
        assertEquals(emptySet<String>(), b.sync(config)) // local versions won, nothing changed on b
        assertEquals(setOf("notes/same.md", "notes/gone.md"), a.sync(config))

        assertEquals("from b\n", b.read("same.md")) // b merged last, its hunk wins
        assertEquals("edited on b\n", b.read("gone.md")) // modify beats delete
        listOf("same.md", "gone.md").forEach { assertEquals(b.read(it), a.read(it)) }
        Git.open(a.dir).use { assertTrue(it.status().call().isClean) }
    }

    @Test
    fun locksLeftByAKilledProcessDoNotBlockTheNextOne() {
        val [config, a, b] = setup()
        a.write("one.md", "1")
        a.sync(config)
        listOf("index.lock", "refs/heads/main.lock").forEach { File(a.dir, ".git/$it").createNewFile() }
        a.write("two.md", "2")

        assertEquals(emptySet<String>(), GitSync(a.dir).sync(config))
        assertEquals(setOf("notes/one.md", "notes/two.md"), b.sync(config))
    }

    @Test
    fun textMergesLikeASyncWithOursWinningConflicts() {
        assertEquals("A\nb\nC\n", mergeText(base = "a\nb\nc\n", ours = "A\nb\nc\n", theirs = "a\nb\nC\n"))
        assertEquals("ours\nend\n", mergeText(base = "x\nend\n", ours = "ours\nend\n", theirs = "theirs\nend\n"))
        assertEquals("A\nb\nc\nd", mergeText(base = "a\nb\nc", ours = "A\nb\nc", theirs = "a\nb\nc\nd")) // no newline at the end stays so
    }
}
