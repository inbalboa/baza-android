package com.github.inbalboa.baza.data.di

import android.content.Context
import com.github.inbalboa.baza.data.local.repoDir
import com.github.inbalboa.baza.data.repository.AppDataStoreRepositoryImpl
import com.github.inbalboa.baza.data.repository.NoteRepositoryImpl
import com.github.inbalboa.baza.data.repository.settingsStore
import com.github.inbalboa.baza.domain.repository.AppDataStoreRepository
import com.github.inbalboa.baza.domain.repository.NoteRepository
import com.github.inbalboa.baza.domain.usecase.AddNote
import com.github.inbalboa.baza.domain.usecase.DeleteNote
import com.github.inbalboa.baza.domain.usecase.GetNoteById
import com.github.inbalboa.baza.domain.usecase.GetNotes
import com.github.inbalboa.baza.domain.usecase.SearchNotes
import com.github.inbalboa.baza.domain.usecase.UpdateNote
import com.github.inbalboa.baza.domain.usecase.UseCases
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.eclipse.jgit.util.FS
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Singleton
    @Provides
    fun provideAppDataStoreRepository(@ApplicationContext context: Context): AppDataStoreRepository =
        AppDataStoreRepositoryImpl(context.settingsStore)

    // Outlives every screen, so a save started as one closes still finishes
    @Provides
    @Singleton
    fun provideAppScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @Singleton
    fun provideNoteRepository(
        @ApplicationContext context: Context,
        dataStore: AppDataStoreRepository,
        scope: CoroutineScope
    ): NoteRepository {
        // Android has no user.home; JGit looks for its config there.
        FS.DETECTED.setUserHome(context.filesDir)
        return NoteRepositoryImpl(
            root = repoDir(context),
            dataStore = dataStore,
            scope = scope
        )
    }

    @Provides
    @Singleton
    fun provideNoteUseCases(noteRepository: NoteRepository): UseCases = UseCases(
        getNotes = GetNotes(noteRepository),
        getNoteById = GetNoteById(noteRepository),
        deleteNote = DeleteNote(noteRepository),
        addNote = AddNote(noteRepository),
        searchNotes = SearchNotes(noteRepository),
        updateNote = UpdateNote(noteRepository)
    )
}
