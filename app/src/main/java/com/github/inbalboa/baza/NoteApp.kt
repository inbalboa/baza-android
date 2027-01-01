package com.github.inbalboa.baza

import android.app.Application
import android.content.Intent
import android.net.http.HttpResponseCache
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.net.toUri
import com.github.inbalboa.baza.presentation.util.Constants
import dagger.hilt.android.HiltAndroidApp
import java.io.File

@HiltAndroidApp
class NoteApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // For the web images in notes; JGit opts out per connection (useCaches = false)
        HttpResponseCache.install(File(cacheDir, "http"), 64L shl 20)
        val shortcut = ShortcutInfoCompat.Builder(applicationContext, "id1")
            .setShortLabel(getString(R.string.compose))
            .setLongLabel(getString(R.string.compose))
            .setIcon(IconCompat.createWithResource(applicationContext, R.drawable.compose))
            .setIntent(
                Intent(applicationContext, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = ("${Constants.LINK}/note/${Constants.NEW_NOTE_ID}").toUri()
                }
            )
            .build()
        ShortcutManagerCompat.pushDynamicShortcut(applicationContext, shortcut)
    }
}
