package bd.net.techcity.customer

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import bd.net.techcity.customer.data.api.ApiResult
import bd.net.techcity.customer.ui.common.InfoScreen
import bd.net.techcity.customer.ui.common.LoadingScreen
import bd.net.techcity.customer.ui.common.failText
import bd.net.techcity.customer.ui.shell.MainShell
import bd.net.techcity.customer.ui.lock.LockScreen
import bd.net.techcity.customer.ui.login.LoginScreen
import bd.net.techcity.customer.ui.login.LoginViewModel
import bd.net.techcity.customer.ui.password.ChangePasswordScreen
import bd.net.techcity.customer.ui.password.ChangePasswordViewModel

@Composable
fun AppRoot(main: MainViewModel, container: AppContainer) {
    val gate by main.gate.collectAsStateWithLifecycle()
    val config by main.config.collectAsStateWithLifecycle()
    val refreshing by main.refreshing.collectAsStateWithLifecycle()
    val ctx = LocalContext.current

    when (val g = gate) {
        is Gate.Loading -> LoadingScreen()

        is Gate.Maintenance -> InfoScreen(
            title = stringResource(R.string.maint_title),
            message = g.message ?: "",
            actionLabel = stringResource(R.string.action_retry),
            onAction = main::boot,
        )

        is Gate.ForceUpdate -> InfoScreen(
            title = stringResource(R.string.update_title),
            message = stringResource(R.string.update_desc),
            actionLabel = stringResource(R.string.action_update),
            onAction = {
                g.url?.takeIf { it.isNotBlank() }?.let { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it))) }
            },
        )

        is Gate.Failed -> InfoScreen(
            title = stringResource(R.string.app_name),
            message = failText(ApiResult.Fail(message = g.message ?: "", code = g.code)),
            actionLabel = stringResource(R.string.action_retry),
            onAction = main::boot,
        )

        is Gate.Locked -> LockScreen(onUnlocked = main::onUnlocked, onLogout = main::logout)

        is Gate.LoggedOut -> {
            val vm: LoginViewModel = viewModel(
                factory = container.factory { LoginViewModel(container.authRepo, container.store.lastCode ?: "") }
            )
            LoginScreen(vm = vm, onSuccess = main::onLoginSuccess)
        }

        is Gate.ChangePassword -> {
            val vm: ChangePasswordViewModel = viewModel(
                factory = container.factory { ChangePasswordViewModel(container.authRepo) }
            )
            ChangePasswordScreen(vm = vm, onDone = main::reload, onLogout = main::logout)
        }

        is Gate.Ready -> {
            var lock by remember { mutableStateOf(container.store.lockEnabled) }
            MainShell(
                customer = g.customer,
                config = config,
                refreshing = refreshing,
                lockEnabled = lock,
                container = container,
                onRefresh = main::refresh,
                onLockChange = {
                    lock = it
                    container.store.lockEnabled = it
                },
                onLogout = main::logout,
            )
        }
    }
}
