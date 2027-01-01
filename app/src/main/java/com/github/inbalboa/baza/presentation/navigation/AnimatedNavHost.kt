package com.github.inbalboa.baza.presentation.navigation

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import com.github.inbalboa.baza.presentation.navigation.Screen.Home
import com.github.inbalboa.baza.presentation.navigation.Screen.Note
import com.github.inbalboa.baza.presentation.navigation.Screen.Settings
import com.github.inbalboa.baza.presentation.screen.MainScreen
import com.github.inbalboa.baza.presentation.screen.NoteScreen
import com.github.inbalboa.baza.presentation.screen.SettingsScreen
import com.github.inbalboa.baza.presentation.util.Constants
import com.github.inbalboa.baza.presentation.util.Constants.LINK
import com.github.inbalboa.baza.presentation.util.SharedContent
import com.github.inbalboa.baza.presentation.util.isTextMimeType
import com.github.inbalboa.baza.presentation.util.parseSharedContent
import kotlinx.serialization.json.Json

private fun NavHostController.navigateBackWithHapticFeedback(hapticFeedback: HapticFeedback) {
    hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
    navigateUp()
}

@Composable
fun AnimatedNavHost(
    modifier: Modifier,
    isLargeScreen: Boolean,
    hapticFeedback: HapticFeedback = LocalHapticFeedback.current,
    navController: NavHostController = rememberNavController()
) = NavHost(
    modifier = modifier,
    navController = navController,
    startDestination = Home,
    enterTransition = {
        sharedAxisXIn(initialOffsetX = { (it * INITIAL_OFFSET_FACTOR).toInt() })
    },
    exitTransition = {
        sharedAxisXOut(targetOffsetX = { -(it * INITIAL_OFFSET_FACTOR).toInt() })
    },
    popEnterTransition = { popEnter },
    popExitTransition = { popExit },
    // Otherwise a back gesture gets the library default: the note shrinks to 70% without fading, then vanishes
    predictivePopEnterTransition = { popEnter },
    predictivePopExitTransition = { popExit }
) {

    composable<Home> {
        MainScreen(
            isLargeScreen = isLargeScreen,
            navigateToScreen = { navController.navigate(it) }
        ) {
            it.apply {
                when (action) {
                    Intent.ACTION_SEND -> {
                        val sharedContent = parseSharedContent()
                        if (sharedContent.fileName.isNotEmpty() || sharedContent.content.isNotEmpty()) {
                            navController.navigate(
                                Note(
                                    id = Constants.NEW_NOTE_ID,
                                    sharedContent = Json.encodeToString<SharedContent>(sharedContent)
                                )
                            )
                        }
                    }

                    Intent.ACTION_VIEW, Intent.ACTION_EDIT -> data?.takeIf { isTextMimeType() }?.let {
                        navController.navigate(Note(id = Constants.NEW_NOTE_ID, file = it.toString()))
                    }

                    Intent.ACTION_CREATE_NOTE, "com.google.android.gms.actions.CREATE_NOTE" -> {
                        navController.navigate(Note(Constants.NEW_NOTE_ID))
                    }

                    else -> {}
                }
            }
        }
    }

    composable<Note>(deepLinks = listOf(navDeepLink<Note>(basePath = "$LINK/note"))) {
        NoteScreen(
            isLargeScreen = isLargeScreen,
            navigateUp = { navController.navigateBackWithHapticFeedback(hapticFeedback) }
        )
    }

    composable<Settings>(deepLinks = listOf(navDeepLink<Settings>(basePath = "$LINK/settings"))) {
        SettingsScreen {
            navController.navigateBackWithHapticFeedback(hapticFeedback)
        }
    }
}
