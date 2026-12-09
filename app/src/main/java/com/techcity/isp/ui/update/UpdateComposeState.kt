package com.techcity.isp.ui.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.techcity.isp.ui.main.MainViewModel
import com.techcity.isp.update.AppReleaseInfo
import com.techcity.isp.update.UpdateUiState

@Immutable
data class UpdateActionHandlers(
    val onCheckForUpdate: (Boolean) -> Unit,
    val onStartDownload: (AppReleaseInfo) -> Unit,
    val onInstallNow: () -> Unit,
    val onDismiss: () -> Unit
)

data class UpdateScreenState(
    val uiState: UpdateUiState,
    val handlers: UpdateActionHandlers
)

@Composable
fun rememberUpdateScreenState(
    viewModel: MainViewModel
): UpdateScreenState {
    val uiState by viewModel.updateUiState.collectAsState()

    val handlers = remember(viewModel) {
        UpdateActionHandlers(
            onCheckForUpdate = { silent -> viewModel.checkForUpdate(silentIfUpToDate = silent) },
            onStartDownload = { release -> viewModel.startApkDownload(release) },
            onInstallNow = { viewModel.installDownloadedApk() },
            onDismiss = { viewModel.dismissUpdatePrompt() }
        )
    }

    return remember(uiState, handlers) {
        UpdateScreenState(
            uiState = uiState,
            handlers = handlers
        )
    }
}

@Composable
fun AppUpdateSection(
    updateState: UpdateUiState,
    handlers: UpdateActionHandlers,
    modifier: Modifier = Modifier
) {
    when (updateState) {
        UpdateUiState.Idle -> Unit

        UpdateUiState.Checking -> {
            Card(modifier = modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Checking for updates...",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        is UpdateUiState.UpdateAvailable -> {
            Card(modifier = modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Update Available: v${updateState.release.versionName}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (updateState.release.releaseNotes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = updateState.release.releaseNotes,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { handlers.onStartDownload(updateState.release) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Download & Install")
                        }
                        TextButton(onClick = handlers.onDismiss) {
                            Text("Later")
                        }
                    }
                }
            }
        }

        is UpdateUiState.Downloading -> {
            Card(modifier = modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Downloading v${updateState.release.versionName} (${updateState.progress}%)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { updateState.progress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        is UpdateUiState.ReadyToInstall -> {
            Card(modifier = modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "v${updateState.release.versionName} ready to install",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = handlers.onInstallNow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Install APK")
                    }
                }
            }
        }

        UpdateUiState.UpToDate -> {
            Card(modifier = modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "You are on the latest version",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = { handlers.onCheckForUpdate(false) }) {
                        Text("Check Again")
                    }
                }
            }
        }

        is UpdateUiState.Error -> {
            Card(modifier = modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Update check failed",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = updateState.message,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { handlers.onCheckForUpdate(false) }) {
                            Text("Retry")
                        }
                        TextButton(onClick = handlers.onDismiss) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }
}
