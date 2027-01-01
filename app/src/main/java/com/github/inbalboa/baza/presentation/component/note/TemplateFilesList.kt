package com.github.inbalboa.baza.presentation.component.note

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.data.local.templatesDir
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun TemplateFilesList(
    saveCurrentNoteAsTemplate: () -> Unit,
    onFileSelected: (String) -> Unit
) {
    var templateFiles by remember {
        mutableStateOf<List<File>>(emptyList())
    }

    val context = LocalContext.current.applicationContext

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            templateFiles = templatesDir(context).listFiles().orEmpty()
                .filter { it.isFile && it.extension.lowercase() in setOf("md", "markdown") }
                .sortedBy { it.name.lowercase() }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items(templateFiles) { file ->
            ListItem(
                content = {
                    Text(
                        text = file.nameWithoutExtension,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee()
                    )
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        onFileSelected(file.readText())
                    }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        item {
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(
                onClick = {
                    saveCurrentNoteAsTemplate()
                }
            ) {
                Text(stringResource(R.string.saveAsTemplate))
            }
        }
    }
}
