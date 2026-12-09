package bd.net.techcity.customer

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import bd.net.techcity.customer.ui.theme.TechCityTheme

/** FragmentActivity lagbe, karon BiometricPrompt FragmentActivity chay. */
class MainActivity : FragmentActivity() {

    private val container get() = (application as TechCityApp).container

    private val vm: MainViewModel by viewModels { container.factory { MainViewModel(container) } }

    private var stoppedAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        enableEdgeToEdge()
        setContent {
            TechCityTheme {
                AppRoot(main = vm, container = container)
            }
        }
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
}
