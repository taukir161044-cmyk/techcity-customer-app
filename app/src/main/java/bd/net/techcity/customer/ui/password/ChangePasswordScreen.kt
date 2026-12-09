package bd.net.techcity.customer.ui.password

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bd.net.techcity.customer.R
import bd.net.techcity.customer.ui.common.PasswordField
import bd.net.techcity.customer.ui.common.SecureWindow
import bd.net.techcity.customer.ui.common.failText

@Composable
fun ChangePasswordScreen(vm: ChangePasswordViewModel, onDone: () -> Unit, onLogout: () -> Unit) {
    SecureWindow()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val mismatch = ui.confirm.isNotEmpty() && ui.new != ui.confirm
    val ruleBad = ui.new.isNotEmpty() && !vm.rulesOk(ui.new)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.cp_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.cp_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))

        PasswordField(
            value = ui.current,
            onValueChange = vm::onCurrent,
            label = stringResource(R.string.cp_current),
            isError = ui.currentWrong,
            supportingText = if (ui.currentWrong) stringResource(R.string.err_wrong_current) else null,
            onImeAction = { focus.moveFocus(FocusDirection.Down) },
        )
        Spacer(Modifier.height(12.dp))
        PasswordField(
            value = ui.new,
            onValueChange = vm::onNew,
            label = stringResource(R.string.cp_new),
            isError = ruleBad || ui.weak,
            supportingText = if (ui.weak) stringResource(R.string.err_weak) else stringResource(R.string.cp_rule),
            onImeAction = { focus.moveFocus(FocusDirection.Down) },
        )
        Spacer(Modifier.height(12.dp))
        PasswordField(
            value = ui.confirm,
            onValueChange = vm::onConfirm,
            label = stringResource(R.string.cp_confirm),
            isError = mismatch,
            supportingText = if (mismatch) stringResource(R.string.cp_mismatch) else null,
            imeAction = ImeAction.Done,
            onImeAction = {
                focus.clearFocus()
                vm.submit(onDone)
            },
        )

        ui.error?.let {
            Spacer(Modifier.height(12.dp))
            Text(failText(it), color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = { vm.submit(onDone) },
            enabled = vm.canSubmit(ui),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            if (ui.loading) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            } else {
                Text(stringResource(R.string.action_save))
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text(stringResource(R.string.action_logout))
        }
    }
}
