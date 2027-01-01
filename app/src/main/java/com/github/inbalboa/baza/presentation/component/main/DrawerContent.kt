package com.github.inbalboa.baza.presentation.component.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.domain.usecase.NoteFilter
import com.github.inbalboa.baza.presentation.navigation.Screen
import com.github.inbalboa.baza.presentation.navigation.Screen.Settings
import com.github.inbalboa.baza.presentation.theme.Book
import com.github.inbalboa.baza.presentation.theme.Tag

@Composable
fun DrawerContent(
    tagNoteCounts: List<Pair<String, Int>>,
    favoriteCount: Int,
    showLock: Boolean,
    selected: NoteFilter,
    onLockClick: () -> Unit,
    onSyncClick: () -> Unit,
    navigateTo: (Screen) -> Unit,
    onDrawerItemClicked: (NoteFilter) -> Unit
) = Column(
    modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp, horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )

        if (showLock)
            IconButton(onClick = onLockClick) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "lock",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

        IconButton(onClick = onSyncClick) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = stringResource(R.string.git_sync),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        IconButton(onClick = { navigateTo(Settings) }) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = "Open Settings",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    DrawerItem(
        icon = Icons.Outlined.Book,
        label = stringResource(R.string.all_notes),
        isSelected = selected == NoteFilter.All,
        onClick = { onDrawerItemClicked(NoteFilter.All) }
    )

    DrawerItem(
        icon = Icons.Outlined.Star,
        label = stringResource(R.string.favorites),
        badge = favoriteCount.toString(),
        isSelected = selected == NoteFilter.Favorites,
        onClick = { onDrawerItemClicked(NoteFilter.Favorites) }
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

    var isTagsExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(tagNoteCounts.isEmpty()) {
        isTagsExpanded = tagNoteCounts.isNotEmpty()
    }

    DrawerItem(
        icon = if (!isTagsExpanded) Icons.AutoMirrored.Outlined.KeyboardArrowRight else Icons.Outlined.KeyboardArrowDown,
        label = stringResource(R.string.tags),
        badge = tagNoteCounts.size.toString(),
        isSelected = false,
        onClick = { isTagsExpanded = !isTagsExpanded }
    )

    AnimatedVisibility(visible = isTagsExpanded) {
        Column {
            tagNoteCounts.forEach { pair ->
                key(pair.first) {
                    DrawerItem(
                        icon = Icons.Outlined.Tag,
                        iconTint = MaterialTheme.colorScheme.primary,
                        label = pair.first,
                        badge = pair.second.toString(),
                        isSelected = selected == NoteFilter.Tag(pair.first),
                        onClick = { onDrawerItemClicked(NoteFilter.Tag(pair.first)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerItem(
    icon: ImageVector,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    label: String,
    badge: String = "",
    isSelected: Boolean,
    onClick: () -> Unit
) = NavigationDrawerItem(
    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
    icon = {
        Icon(
            modifier = Modifier.padding(horizontal = 4.dp),
            imageVector = icon,
            tint = iconTint,
            contentDescription = "Leading Icon"
        )
    },
    label = {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    },
    badge = {
        Text(
            text = badge,
            style = MaterialTheme.typography.labelMedium
        )
    },
    shape = MaterialTheme.shapes.medium,
    selected = isSelected,
    onClick = onClick
)
