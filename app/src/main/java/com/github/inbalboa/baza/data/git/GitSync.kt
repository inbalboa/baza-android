package com.github.inbalboa.baza.data.git

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.MergeResult
import org.eclipse.jgit.api.ResetCommand
import org.eclipse.jgit.api.errors.JGitInternalException
import org.eclipse.jgit.diff.RawText
import org.eclipse.jgit.diff.RawTextComparator
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.PersonIdent
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.lib.RepositoryState
import org.eclipse.jgit.merge.ContentMergeStrategy
import org.eclipse.jgit.merge.MergeAlgorithm
import org.eclipse.jgit.merge.MergeFormatter
import org.eclipse.jgit.transport.RefSpec
import org.eclipse.jgit.transport.RemoteRefUpdate
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider
import org.eclipse.jgit.treewalk.EmptyTreeIterator
import org.eclipse.jgit.treewalk.TreeWalk
import org.eclipse.jgit.treewalk.filter.TreeFilter
import java.io.ByteArrayOutputStream
import java.io.File

data class GitConfig(
    val remoteUrl: String = "",
    val branch: String = "",
    val username: String = "",
    val token: String = "",
    val authorName: String = "",
    val authorEmail: String = ""
) {
    fun ident() = PersonIdent(authorName.ifBlank { "Baza" }, authorEmail.ifBlank { "baza@localhost" })
}

/** What went wrong, from under JGit's wrapper that names only the command: "Exception caught during execution of add command". */
fun Throwable.gitMessage(): String =
    (generateSequence(this) { it.cause }.firstOrNull { it !is JGitInternalException } ?: this).let { it.message ?: it.toString() }

/** A sync that failed after it had changed [changed] in the working tree, such as a merge whose push then failed. */
class SyncException(val changed: Set<String>, cause: Exception) : Exception(cause.gitMessage(), cause)

/** Merges two edits of [base] line by line, as a sync merges files: where both changed the same lines, [ours] wins. */
fun mergeText(base: String, ours: String, theirs: String): String {
    if (theirs == base || theirs == ours) return ours
    if (ours == base) return theirs
    val merged = MergeAlgorithm().apply { contentMergeStrategy = ContentMergeStrategy.OURS }
        .merge(RawTextComparator.DEFAULT, RawText(base.toByteArray()), RawText(ours.toByteArray()), RawText(theirs.toByteArray()))
    return ByteArrayOutputStream()
        .also { MergeFormatter().formatMerge(it, merged, "base", "ours", "theirs", Charsets.UTF_8) }
        .toString(Charsets.UTF_8)
}

private const val TIMEOUT_SECONDS = 30

/** The git working tree that holds the notes. Not thread-safe: callers serialize access and make one per process. */
class GitSync(val dir: File) {

    // Remote URL and its default branch, so a blank branch setting costs one ls-remote, not one per sync
    private var detectedBranch: Pair<String, String>? = null
    private var locksCleared = false

    private fun open(): Git {
        val gitDir = File(dir, ".git")
        // Locks a killed process left behind would fail every later sync; before this process's first command none is live
        if (!locksCleared) gitDir.walk().onEnter { it.name != "objects" }.filter { it.name.endsWith(".lock") }.forEach { it.delete() }
        locksCleared = true
        return if (gitDir.exists()) Git.open(dir) else Git.init().setDirectory(dir).setInitialBranch("main").call()
    }

    /** Commits additions, edits and deletions of [paths] (the whole tree when null); false if there were none. */
    fun commit(message: String, config: GitConfig, paths: List<String>? = null): Boolean =
        open().use { commit(it, message, config, paths) }

    private fun commit(git: Git, message: String, config: GitConfig, paths: List<String>? = null): Boolean {
        val patterns = paths ?: listOf(".")
        git.add().apply { patterns.forEach { addFilepattern(it) } }.call()
        git.add().setUpdate(true).apply { patterns.forEach { addFilepattern(it) } }.call()
        val merging = git.repository.repositoryState != RepositoryState.SAFE
        if (!merging && !git.status().apply { paths?.forEach { addPath(it) } }.call().hasUncommittedChanges()) return false
        val ident = config.ident()
        git.commit().setMessage(message).setAuthor(ident).setCommitter(ident).call()
        return true
    }

    /**
     * Commits local changes, merges the remote branch and pushes, the way GitJournal syncs.
     * Conflicting hunks keep the local version; the remote one stays in the history.
     * Returns the paths remote changes added, edited or deleted in the working tree.
     */
    fun sync(config: GitConfig): Set<String> = open().use { git ->
        val repo = git.repository
        commit(git, "Sync local changes", config)
        val headBefore = repo.resolve(Constants.HEAD)
        if (config.remoteUrl.isBlank()) return emptySet()

        val ident = config.ident()
        repo.config.apply {
            setString("remote", "origin", "url", config.remoteUrl)
            setString("remote", "origin", "fetch", "+refs/heads/*:refs/remotes/origin/*")
            setString("user", null, "name", ident.name)
            setString("user", null, "email", ident.emailAddress)
            save()
        }
        val credentials = UsernamePasswordCredentialsProvider(config.username.ifBlank { "git" }, config.token)
        val branch = config.branch.ifBlank {
            detectedBranch?.takeIf { it.first == config.remoteUrl }?.second
                ?: remoteDefaultBranch(git, credentials)?.also { detectedBranch = config.remoteUrl to it }
                ?: "main"
        }

        try {
            // A second round covers a push rejected because the remote moved after our fetch.
            for (attempt in 1..2) {
                git.fetch().setRemote("origin").setTimeout(TIMEOUT_SECONDS).setCredentialsProvider(credentials).call()
                val remote = repo.exactRef("refs/remotes/origin/$branch")
                if (remote != null) {
                    if (repo.resolve(Constants.HEAD) == null) {
                        // Nothing local yet: take the remote branch as it is.
                        git.reset().setMode(ResetCommand.ResetType.HARD).setRef(remote.name).call()
                    } else {
                        val result = git.merge().include(remote)
                            .setContentMergeStrategy(ContentMergeStrategy.OURS)
                            .setMessage("Merge remote changes")
                            .call()
                        when {
                            result.mergeStatus == MergeResult.MergeStatus.CONFLICTING ->
                                commit(git, "Merge remote changes (kept local versions)", config)
                            !result.mergeStatus.isSuccessful ->
                                error("Merge failed: ${result.mergeStatus} ${result.failingPaths.orEmpty()}")
                        }
                    }
                }
                val head = repo.resolve(Constants.HEAD) ?: break // empty on both sides
                if (head == remote?.objectId) break // nothing to push
                val rejected = git.push().setRemote("origin").setTimeout(TIMEOUT_SECONDS).setCredentialsProvider(credentials)
                    .setRefSpecs(RefSpec("HEAD:refs/heads/$branch")).call()
                    .flatMap { it.remoteUpdates }
                    .firstOrNull { it.status != RemoteRefUpdate.Status.OK && it.status != RemoteRefUpdate.Status.UP_TO_DATE }
                    ?: break
                if (attempt == 2 || rejected.status != RemoteRefUpdate.Status.REJECTED_NONFASTFORWARD)
                    error("Push rejected: ${rejected.status} ${rejected.message.orEmpty()}")
            }
        } catch (e: Exception) {
            // The merge may have changed the tree before the push failed; those notes must still be reread
            throw SyncException(changedPaths(repo, headBefore, repo.resolve(Constants.HEAD)), e)
        }
        changedPaths(repo, headBefore, repo.resolve(Constants.HEAD))
    }

    private fun changedPaths(repo: Repository, from: ObjectId?, to: ObjectId?): Set<String> {
        if (from == to || to == null) return emptySet()
        return TreeWalk(repo).use { walk ->
            walk.isRecursive = true
            walk.filter = TreeFilter.ANY_DIFF
            if (from == null) walk.addTree(EmptyTreeIterator()) else walk.addTree(repo.parseCommit(from).tree)
            walk.addTree(repo.parseCommit(to).tree)
            buildSet { while (walk.next()) add(walk.pathString) }
        }
    }

    private fun remoteDefaultBranch(git: Git, credentials: UsernamePasswordCredentialsProvider): String? {
        val refs = git.lsRemote().setRemote("origin").setTimeout(TIMEOUT_SECONDS).setCredentialsProvider(credentials).callAsMap()
        val head = refs[Constants.HEAD] ?: return null
        val name = head.target.name.takeIf { it != Constants.HEAD }
            ?: refs.values.firstOrNull { it.name.startsWith(Constants.R_HEADS) && it.objectId == head.objectId }?.name
        return name?.removePrefix(Constants.R_HEADS)
    }
}
