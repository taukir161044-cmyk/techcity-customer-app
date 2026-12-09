package bd.net.techcity.customer.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import bd.net.techcity.customer.R
import bd.net.techcity.customer.core.Biometrics
import bd.net.techcity.customer.core.findActivity
import bd.net.techcity.customer.ui.common.SecureWindow

@Composable
fun LockScreen(onUnlocked: () -> Unit, onLogout: () -> Unit) {
    SecureWindow()
    val activity = LocalContext.current.findActivity() as? FragmentActivity
    val title = stringResource(R.string.lock_prompt)
    val sub = stringResource(R.string.lock_prompt_sub)
    val cancel = stringResource(R.string.action_cancel)

    fun prompt() {
        activity?.let { Biometrics.prompt(it, title, sub, cancel, onUnlocked) {} }
    }

    LaunchedEffect(Unit) { prompt() }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.lock_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        Button(onClick = { prompt() }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.action_unlock))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text(stringResource(R.string.action_logout))
        }
    }
}
