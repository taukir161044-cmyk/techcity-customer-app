package bd.net.techcity.customer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import bd.net.techcity.customer.core.InAppUpdateManager
import bd.net.techcity.customer.core.ReleaseInfo
import bd.net.techcity.customer.core.fetchLatestGitHubRelease
import bd.net.techcity.customer.ui.theme.TechCityTheme
import com.techcity.isp.update.UpdateNotificationHelper
import kotlinx.coroutines.launch

/** FragmentActivity lagbe, karon BiometricPrompt FragmentActivity chay. */
class MainActivity : FragmentActivity() {

    private val container get() = (application as TechCityApp).container

    private val vm: MainViewModel by viewModels { container.factory { MainViewModel(container) } }

    private val updateManager by lazy { InAppUpdateManager(applicationContext) }

    private val postNotifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.checkGitHubUpdateAndNotify(applicationContext)
        }
    }

    private var stoppedAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UpdateNotificationHelper.ensureChannel(applicationContext)
        requestNotificationPermissionAndCheckUpdate()
        enableEdgeToEdge()
        setContent {
            TechCityTheme {
                AppRoot(main = vm, container = container)
            }
        }
        handleAutoUpdateIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAutoUpdateIntent(intent)
    }

    override fun onStop() {
        stoppedAt = SystemClock.elapsedRealtime()
        super.onStop()
    }

    override fun onStart() {
        super.onStart()
        // 30 second er beshi background e thakle app lock (jodi fingerprint lock chalu thake)
        if (stoppedAt > 0 && SystemClock.elapsedRealtime() - stoppedAt > 30_000) vm.lockNow()
    }

    private fun requestNotificationPermissionAndCheckUpdate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                postNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        vm.checkGitHubUpdateAndNotify(applicationContext)
    }

    private fun handleAutoUpdateIntent(intent: Intent?) {
        if (intent?.action != UpdateNotificationHelper.ACTION_START_AUTO_UPDATE) return
        intent.action = null

        val apkUrl = intent.getStringExtra(UpdateNotificationHelper.EXTRA_APK_URL)
        val versionName = intent.getStringExtra(UpdateNotificationHelper.EXTRA_VERSION_NAME).orEmpty()
        val versionCode = intent.getIntExtra(UpdateNotificationHelper.EXTRA_VERSION_CODE, 0)
        val releaseNotes = intent.getStringExtra(UpdateNotificationHelper.EXTRA_RELEASE_NOTES)

        lifecycleScope.launch {
            val targetInfo = if (!apkUrl.isNullOrBlank()) {
                ReleaseInfo(
                    versionCode = versionCode,
                    versionName = versionName.ifBlank { "latest" },
                    apkUrl = apkUrl,
                    sha256Hex = null,
                    notes = releaseNotes,
                    forceUpdate = true,
                )
            } else {
                fetchLatestGitHubRelease().getOrNull()?.takeIf { it.versionCode > BuildConfig.VERSION_CODE }
            } ?: return@launch

            vm.runAutoUpdateFromRelease(applicationContext, updateManager, targetInfo)
        }
    }
}
