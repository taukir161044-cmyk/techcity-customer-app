package com.techcity.isp.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import bd.net.techcity.customer.BuildConfig
import com.techcity.isp.ui.main.MainViewModel
import com.techcity.isp.ui.update.AppUpdateSection
import com.techcity.isp.ui.update.rememberUpdateScreenState

@Composable
fun SettingsAboutScreen(
    mainViewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val updateScreenState = rememberUpdateScreenState(viewModel = mainViewModel)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "TechCity ISP Customer App",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Current Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Repository: taukir161044-cmyk/techcity-customer-app",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Button(
            onClick = { updateScreenState.handlers.onCheckForUpdate(false) },
            enabled = updateScreenState.uiState !is com.techcity.isp.update.UpdateUiState.Checking &&
                updateScreenState.uiState !is com.techcity.isp.update.UpdateUiState.Downloading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Check for Updates")
        }

        AppUpdateSection(
            updateState = updateScreenState.uiState,
            handlers = updateScreenState.handlers
        )
    }
}
