package com.github.inbalboa.baza.presentation.component.setting

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import com.github.inbalboa.baza.presentation.theme.AlternateEmail
import com.github.inbalboa.baza.presentation.theme.Badge
import com.github.inbalboa.baza.presentation.theme.Http
import androidx.compose.material.icons.outlined.Info
import com.github.inbalboa.baza.presentation.theme.Key
import com.github.inbalboa.baza.presentation.theme.Visibility
import com.github.inbalboa.baza.presentation.theme.VisibilityOff
import com.github.inbalboa.baza.presentation.theme.AccountTree
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.inbalboa.baza.R
import androidx.core.content.ContextCompat
import com.github.inbalboa.baza.data.git.GitConfig
import com.github.inbalboa.baza.data.git.isOnLocalNetwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.github.inbalboa.baza.presentation.util.rememberDateTimeFormatter
import com.github.inbalboa.baza.presentation.viewmodel.SharedViewModel

@Composable
fun GitPane(sharedViewModel: SharedViewModel) {

    val status by sharedViewModel.syncStatus.collectAsStateWithLifecycle()
    val saved = remember { sharedViewModel.getGitConfig() }
    val remoteUrl = rememberTextFieldState(saved.remoteUrl)
    val branch = rememberTextFieldState(saved.branch)
    val username = rememberTextFieldState(saved.username)
    val token = rememberTextFieldState(saved.token)
    val authorName = rememberTextFieldState(saved.authorName)
    val authorEmail = rememberTextFieldState(saved.authorEmail)
    fun currentConfig() = GitConfig(
        remoteUrl = remoteUrl.text.toString(),
        branch = branch.text.toString(),
        username = username.text.toString(),
        token = token.text.toString(),
        authorName = authorName.text.toString(),
        authorEmail = authorEmail.text.toString()
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Android 17 blocks LAN connections without it; a denied request still syncs and shows the error
    val localNetworkPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Toast.makeText(context, R.string.git_local_network_denied, Toast.LENGTH_LONG).show()
        sharedViewModel.saveGitConfigAndSync(currentConfig())
    }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ListItem(
            leadingContent = { Icon(imageVector = Icons.Outlined.Info, contentDescription = null) },
            content = { Text(text = stringResource(R.string.git_sync_hint)) }
        )

        SettingsHeader(text = stringResource(R.string.git_remote))
        GitField(Icons.Outlined.Http, R.string.git_remote_url, remoteUrl, KeyboardType.Uri)
        GitField(Icons.Outlined.AccountTree, R.string.git_branch, branch)
        GitField(Icons.Outlined.AccountCircle, R.string.username, username)
        GitField(Icons.Outlined.Key, R.string.git_token, token, KeyboardType.Password, secret = true)

        SettingsHeader(text = stringResource(R.string.git_author))
        GitField(Icons.Outlined.Badge, R.string.git_name, authorName)
        GitField(Icons.Outlined.AlternateEmail, R.string.git_email, authorEmail, KeyboardType.Email)

        TextButton(
            modifier = Modifier.padding(top = 8.dp),
            enabled = !status.running,
            colors = ButtonDefaults.textButtonColors()
                .copy(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            onClick = {
                keyboardController?.hide()
                focusManager.clearFocus()
                scope.launch {
                    val config = currentConfig()
                    val needsPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_LOCAL_NETWORK) !=
                            PackageManager.PERMISSION_GRANTED &&
                            withContext(Dispatchers.IO) { isOnLocalNetwork(config.remoteUrl) }
                    if (needsPermission) localNetworkPermission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                    else sharedViewModel.saveGitConfigAndSync(config)
                }
            }
        ) {
            if (status.running) {
                CircularProgressIndicator(modifier = Modifier.padding(end = 8.dp), strokeWidth = 2.dp)
            }
            Text(text = stringResource(R.string.git_save_and_sync))
        }

        val error = status.error
        val lastSync = status.lastSync
        val dateTimeFormatter = rememberDateTimeFormatter()
        if (error != null || lastSync != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (error != null) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Text(
                    modifier = Modifier.padding(16.dp),
                    text = error?.let { stringResource(R.string.sync_failed, it) }
                        ?: stringResource(R.string.git_last_sync, dateTimeFormatter.format(lastSync!!)),
                    color = if (error != null) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun GitField(
    icon: ImageVector,
    hintRes: Int,
    state: TextFieldState,
    keyboardType: KeyboardType = KeyboardType.Text,
    secret: Boolean = false
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var reveal by remember { mutableStateOf(false) }
    val hint = stringResource(hintRes)
    val textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface)
    val decorator = @Composable { innerTextField: @Composable () -> Unit ->
        Box {
            if (state.text.isEmpty()) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
            innerTextField()
        }
    }
    val keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = keyboardType, imeAction = ImeAction.Done)
    ListItem(
        leadingContent = { Icon(imageVector = icon, contentDescription = hint) },
        content = {
            if (secret) BasicSecureTextField(
                modifier = Modifier.fillMaxWidth(),
                state = state,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = { keyboardController?.hide(); focusManager.clearFocus() },
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                textStyle = textStyle,
                decorator = { decorator(it) },
                textObfuscationMode = if (reveal) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped
            ) else BasicTextField(
                modifier = Modifier.fillMaxWidth(),
                state = state,
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = { keyboardController?.hide(); focusManager.clearFocus() },
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                textStyle = textStyle,
                decorator = { decorator(it) }
            )
        },
        trailingContent = if (secret) {
            {
                IconButton(onClick = { reveal = !reveal }) {
                    Icon(
                        imageVector = if (reveal) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = "Visibility toggle"
                    )
                }
            }
        } else null
    )
}
