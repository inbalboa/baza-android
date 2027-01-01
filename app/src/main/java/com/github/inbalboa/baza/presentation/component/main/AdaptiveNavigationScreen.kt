package com.github.inbalboa.baza.presentation.component.main

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs

/** A permanent navigation drawer on large screens, a modal one otherwise. */
@Composable
fun AdaptiveNavigationScreen(
    isLargeScreen: Boolean,
    drawerState: DrawerState,
    gesturesEnabled: Boolean,
    drawerContent: @Composable ColumnScope.() -> Unit,
    content: @Composable () -> Unit
) = if (isLargeScreen) {
    PermanentNavigationScreen(
        drawerContent = drawerContent,
        content = content
    )
} else {
    ModalNavigationScreen(
        drawerState = drawerState,
        gesturesEnabled = gesturesEnabled,
        drawerContent = drawerContent,
        content = content
    )
}

@Composable
private fun ModalNavigationScreen(
    drawerState: DrawerState,
    gesturesEnabled: Boolean,
    drawerContent: @Composable ColumnScope.() -> Unit,
    content: @Composable () -> Unit
) {
    // The drawer takes taps as grabs while it animates, and open()'s spring creeps on ~300 ms after it looks settled
    LaunchedEffect(drawerState) {
        snapshotFlow {
            drawerState.isAnimationRunning && drawerState.targetValue == DrawerValue.Open && abs(drawerState.currentOffset) < 0.5f
        }.collectLatest {
            // On the way to the overshoot it leaves the last pixel within a frame; launched, as the snap cancels this block
            if (it) {
                delay(50)
                launch { drawerState.snapTo(DrawerValue.Open) }
            }
        }
    }

    ModalNavigationDrawer(
        drawerContent = {
            ModalDrawerSheet(
                drawerState = drawerState,
                modifier = Modifier.width(320.dp)
            ) {
                drawerContent()
            }
        },
        drawerState = drawerState,
        gesturesEnabled = gesturesEnabled,
        content = content
    )
}

@Composable
private fun PermanentNavigationScreen(
    drawerContent: @Composable ColumnScope.() -> Unit,
    content: @Composable () -> Unit
) = PermanentNavigationDrawer(
    drawerContent = {
        PermanentDrawerSheet(Modifier.width(320.dp)) {
            drawerContent()
        }
    },
    content = content
)
