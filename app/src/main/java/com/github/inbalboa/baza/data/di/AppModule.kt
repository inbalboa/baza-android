package com.github.inbalboa.baza.data.di

import android.content.Context
import android.widget.Toast
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.data.local.repoDir
import com.github.inbalboa.baza.data.repository.AppDataStoreRepositoryImpl
import com.github.inbalboa.baza.data.repository.NoteRepositoryImpl
import com.github.inbalboa.baza.data.repository.settingsStore
import com.github.inbalboa.baza.domain.repository.AppDataStoreRepository
import com.github.inbalboa.baza.domain.repository.NoteRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.eclipse.jgit.util.FS
import java.io.IOException
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Singleton
    @Provides
    fun provideAppDataStoreRepository(@ApplicationContext context: Context): AppDataStoreRepository =
        AppDataStoreRepositoryImpl(context.settingsStore)

    // A write that fails, as on a full disk, is reported instead of crashing the app; any other error still crashes it
    @Provides
    @Singleton
    fun provideWriteFailureHandler(@ApplicationContext context: Context): CoroutineExceptionHandler =
        CoroutineExceptionHandler { _, e ->
            if (e !is IOException) throw e
            context.mainExecutor.execute {
                Toast.makeText(context, context.getString(R.string.write_failed, e.localizedMessage ?: e.toString()), Toast.LENGTH_LONG).show()
            }
        }

    // Outlives every screen, so a save started as one closes still finishes
    @Provides
    @Singleton
    fun provideAppScope(writeFailure: CoroutineExceptionHandler): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Default + writeFailure)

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
}
