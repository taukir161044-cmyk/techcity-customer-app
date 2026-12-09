package bd.net.techcity.customer.ui.more

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bd.net.techcity.customer.R
import bd.net.techcity.customer.core.Fmt
import bd.net.techcity.customer.core.NetDiagnostics
import bd.net.techcity.customer.core.PingTargetResult
import bd.net.techcity.customer.core.SpeedTestResult
import bd.net.techcity.customer.data.api.ApiResult
import bd.net.techcity.customer.data.api.CustomerDto
import bd.net.techcity.customer.data.api.InvoiceDto
import bd.net.techcity.customer.data.api.PackageChangeRequestDto
import bd.net.techcity.customer.data.api.PackageDto
import bd.net.techcity.customer.data.api.ReferralLeaderboardRowDto
import bd.net.techcity.customer.data.api.ReferralSummaryDto
import bd.net.techcity.customer.data.api.RouterStatusDto
import bd.net.techcity.customer.data.repo.ServiceRepository
import bd.net.techcity.customer.ui.common.ScreenScaffold
import bd.net.techcity.customer.ui.theme.Brand
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private fun formatFail(r: ApiResult.Fail): String {
    return r.message?.takeIf { it.isNotBlank() } ?: when (r.code) {
        "network" -> "Could not reach the server. Check your internet and try again."
        "too_many_attempts" -> "Too many attempts. Please try again in a few minutes."
        "not_allowed" -> "This is not available for your connection."
        else -> "Something went wrong. Please try again."
    }
}

class MoreHubViewModel(private val repo: ServiceRepository) : ViewModel() {
    private val _referral = MutableStateFlow<ReferralSummaryDto?>(null)
    val referral: StateFlow<ReferralSummaryDto?> = _referral

    private val _leaderboard = MutableStateFlow<List<ReferralLeaderboardRowDto>>(emptyList())
    val leaderboard: StateFlow<List<ReferralLeaderboardRowDto>> = _leaderboard

    private val _packages = MutableStateFlow<List<PackageDto>>(emptyList())
    val packages: StateFlow<List<PackageDto>> = _packages

    private val _pkgRequests = MutableStateFlow<List<PackageChangeRequestDto>>(emptyList())
    val pkgRequests: StateFlow<List<PackageChangeRequestDto>> = _pkgRequests

    private val _router = MutableStateFlow<RouterStatusDto?>(null)
    val router: StateFlow<RouterStatusDto?> = _router

    private val _recentInvoices = MutableStateFlow<List<InvoiceDto>>(emptyList())
    val recentInvoices: StateFlow<List<InvoiceDto>> = _recentInvoices

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage

    private var loadingAll = false
    private var lastLoadAtMs = 0L
    private var rateLimitedUntilMs = 0L

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun loadAll(force: Boolean = false) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (loadingAll) return
        if (now < rateLimitedUntilMs) return
        if (!force && lastLoadAtMs > 0L && (now - lastLoadAtMs) < 5000L) return

        viewModelScope.launch {
            loadingAll = true
            try {
                lastLoadAtMs = android.os.SystemClock.elapsedRealtime()
                when (val r = repo.referralSummary()) {
                    is ApiResult.Ok -> _referral.value = r.value
                    is ApiResult.Fail -> if (r.status == 429 || r.code == "too_many_attempts") {
                        rateLimitedUntilMs = android.os.SystemClock.elapsedRealtime() + 25_000L
                        return@launch
                    }
                }
                when (val r = repo.referralLeaderboard()) {
                    is ApiResult.Ok -> _leaderboard.value = r.value
                    is ApiResult.Fail -> if (r.status == 429 || r.code == "too_many_attempts") {
                        rateLimitedUntilMs = android.os.SystemClock.elapsedRealtime() + 25_000L
                        return@launch
                    }
                }
                when (val r = repo.packages()) {
                    is ApiResult.Ok -> _packages.value = r.value
                    is ApiResult.Fail -> if (r.status == 429 || r.code == "too_many_attempts") {
                        rateLimitedUntilMs = android.os.SystemClock.elapsedRealtime() + 25_000L
                        return@launch
                    }
                }
                when (val r = repo.packageChangeRequests()) {
                    is ApiResult.Ok -> _pkgRequests.value = r.value
                    is ApiResult.Fail -> if (r.status == 429 || r.code == "too_many_attempts") {
                        rateLimitedUntilMs = android.os.SystemClock.elapsedRealtime() + 25_000L
                        return@launch
                    }
                }
                when (val r = repo.routerStatus()) {
                    is ApiResult.Ok -> _router.value = r.value
                    is ApiResult.Fail -> if (r.status == 429 || r.code == "too_many_attempts") {
                        rateLimitedUntilMs = android.os.SystemClock.elapsedRealtime() + 25_000L
                        return@launch
                    }
                }
                when (val r = repo.invoices(1)) {
                    is ApiResult.Ok -> _recentInvoices.value = r.value.data
                    is ApiResult.Fail -> if (r.status == 429 || r.code == "too_many_attempts") {
                        rateLimitedUntilMs = android.os.SystemClock.elapsedRealtime() + 25_000L
                    }
                }
            } finally {
                loadingAll = false
            }
        }
    }

    fun applyReferral(code: String) {
        viewModelScope.launch {
            when (val r = repo.applyReferral(code)) {
                is ApiResult.Ok -> {
                    _statusMessage.value = r.value.message ?: "Referral applied"
                    loadAll()
                }
                is ApiResult.Fail -> _statusMessage.value = formatFail(r)
            }
        }
    }

    fun redeemReferral() {
        viewModelScope.launch {
            when (val r = repo.redeemReferralBill()) {
                is ApiResult.Ok -> {
                    _statusMessage.value = r.value.message ?: "Reward redeemed to bill"
                    loadAll()
                }
                is ApiResult.Fail -> _statusMessage.value = formatFail(r)
            }
        }
    }

    fun requestPackageChange(packageId: Int, note: String) {
        viewModelScope.launch {
            when (val r = repo.requestPackageChange(packageId, note)) {
                is ApiResult.Ok -> {
                    _statusMessage.value = "Package change request sent"
                    loadAll()
                }
                is ApiResult.Fail -> _statusMessage.value = formatFail(r)
            }
        }
    }

    fun toggleRouterAdminAccess(enabled: Boolean) {
        viewModelScope.launch {
            when (val r = repo.setRouterAdminAccess(enabled)) {
                is ApiResult.Ok -> {
                    _router.value = r.value
                    _statusMessage.value = if (enabled) "Admin remote access enabled" else "Admin remote access disabled"
                }
                is ApiResult.Fail -> {
                    _router.value = (_router.value ?: RouterStatusDto()).copy(adminAccessEnabled = enabled)
                    _statusMessage.value = formatFail(r)
                }
            }
        }
    }

    fun rebootRouter() {
        viewModelScope.launch {
            when (val r = repo.rebootRouter()) {
                is ApiResult.Ok -> _statusMessage.value = r.value.message ?: "Router reboot requested"
                is ApiResult.Fail -> _statusMessage.value = formatFail(r)
            }
        }
    }

    fun updateWifi(ssid: String, password: String) {
        viewModelScope.launch {
            when (val r = repo.updateRouterWifi(ssid, password)) {
                is ApiResult.Ok -> _statusMessage.value = r.value.message ?: "Wi-Fi settings saved"
                is ApiResult.Fail -> _statusMessage.value = formatFail(r)
            }
        }
    }
}

@Composable
private fun HubCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = Brand.CardSurface),
        border = BorderStroke(1.dp, Brand.CardBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            content()
        }
    }
}

@Composable
fun MoreHubScreen(
    customer: CustomerDto,
    vm: MoreHubViewModel,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val referral by vm.referral.collectAsStateWithLifecycleCompat()
    val leaderboard by vm.leaderboard.collectAsStateWithLifecycleCompat()
    val packages by vm.packages.collectAsStateWithLifecycleCompat()
    val pkgRequests by vm.pkgRequests.collectAsStateWithLifecycleCompat()
    val router by vm.router.collectAsStateWithLifecycleCompat()
    val invoices by vm.recentInvoices.collectAsStateWithLifecycleCompat()
    val statusMsg by vm.statusMessage.collectAsStateWithLifecycleCompat()

    var refCodeInput by remember { mutableStateOf("") }
    var pkgNote by remember { mutableStateOf("") }
    var wifiSsid by remember { mutableStateOf("") }
    var wifiPass by remember { mutableStateOf("") }

    var pingResults by remember { mutableStateOf<List<PingTargetResult>>(emptyList()) }
    var pinging by remember { mutableStateOf(false) }
    var speedResult by remember { mutableStateOf<SpeedTestResult?>(null) }
    var testingSpeed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.loadAll()
    }

    LaunchedEffect(router) {
        val r = router ?: return@LaunchedEffect
        wifiSsid = r.resolvedSsid().orEmpty()
        wifiPass = r.resolvedPassword().orEmpty()
    }

    ScreenScaffold(
        title = stringResource(R.string.nav_more),
        onBack = onBack,
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            statusMsg?.let { msg ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Brand.NavySoft),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(msg, modifier = Modifier.weight(1f), color = Brand.Navy, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            stringResource(R.string.action_ok),
                            color = Brand.Sky,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { vm.clearMessage() }.padding(start = 8.dp),
                        )
                    }
                }
            }

            // 1. Referral & Rewards + Leaderboard
            HubCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = Brand.Green)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.referral_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                val codeText = referral?.referralCode?.takeIf { it.isNotBlank() } ?: "TC-${customer.code}"
                Text("${stringResource(R.string.referral_code)}: $codeText", fontWeight = FontWeight.Bold, color = Brand.TextPrimary)
                Text(
                    "Referred: ${referral?.totalReferred ?: 0} | Reward: ${Fmt.money(referral?.rewardBalance ?: 0.0)}",
                    color = Brand.TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(
                    onClick = {
                        val shareBody = referral?.shareText ?: "Join Tech City Internet with my referral code: $codeText"
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareBody)
                        }
                        ctx.startActivity(Intent.createChooser(intent, codeText))
                    },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Brand.CardBorder),
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = Brand.TextPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.referral_share), color = Brand.TextPrimary, fontWeight = FontWeight.SemiBold)
                }

                OutlinedTextField(
                    value = refCodeInput,
                    onValueChange = { refCodeInput = it },
                    label = { Text(stringResource(R.string.referral_apply_hint)) },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            if (refCodeInput.isNotBlank()) {
                                vm.applyReferral(refCodeInput)
                                refCodeInput = ""
                            }
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Brand.CardBorder),
                        modifier = Modifier.weight(1f).height(42.dp),
                    ) {
                        Text(stringResource(R.string.referral_apply_btn), color = Brand.TextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = vm::redeemReferral,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = Brand.Navy, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(42.dp),
                    ) {
                        Text(stringResource(R.string.referral_redeem_btn), fontWeight = FontWeight.SemiBold)
                    }
                }

                if (leaderboard.isNotEmpty()) {
                    HorizontalDivider(color = Brand.DividerLight)
                    Text(stringResource(R.string.referral_leaderboard), fontWeight = FontWeight.SemiBold)
                    leaderboard.take(5).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("#${row.rank} ${row.name}")
                            Text("${row.count} refs", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 2. Monthly Bill Chart + Due & Expiry Summary
            HubCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "${stringResource(R.string.home_due)}: ${Fmt.money(customer.dueTotal)}",
                        fontWeight = FontWeight.Bold,
                        color = if (customer.dueTotal > 0.5) Brand.Red else Brand.Green,
                    )
                    Text(
                        "${stringResource(R.string.home_expiry)}: ${customer.expiryDate?.let { Fmt.date(it) } ?: "-"}",
                        color = Brand.TextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text("Monthly Bill History Chart", fontWeight = FontWeight.SemiBold)
                val chartItems = if (invoices.isNotEmpty()) {
                    invoices.take(6).reversed().map { it.billingMonth.ifBlank { "#${it.id}" } to it.amount }
                } else {
                    listOf("Current" to customer.monthlyBill)
                }
                val maxAmt = (chartItems.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)
                Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                    val barCount = chartItems.size.coerceAtLeast(1)
                    val gap = 16.dp.toPx()
                    val barWidth = ((size.width - gap * (barCount + 1)) / barCount).coerceAtLeast(12f)
                    chartItems.forEachIndexed { idx, (_, amt) ->
                        val ratio = (amt / maxAmt).toFloat().coerceIn(0.05f, 1f)
                        val barH = size.height * ratio
                        val left = gap + idx * (barWidth + gap)
                        val top = size.height - barH
                        drawRect(
                            color = Brand.Sky,
                            topLeft = Offset(left, top),
                            size = Size(barWidth, barH),
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    chartItems.forEach { (lbl, amt) ->
                        Text("$lbl (${amt.toInt()}৳)", style = MaterialTheme.typography.labelSmall, color = Brand.TextSecondary)
                    }
                }
            }

            // 3. Packages Sync & Package Change Request
            HubCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = Brand.Sky)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.packages_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Current: ${customer.pkg?.name ?: "-"} (${customer.pkg?.downloadMbps ?: 0}/${customer.pkg?.uploadMbps ?: 0} Mbps)",
                    color = Brand.TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = pkgNote,
                    onValueChange = { pkgNote = it },
                    label = { Text(stringResource(R.string.pkg_note_hint)) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (packages.isNotEmpty()) {
                    packages.forEach { p ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Brand.CardSubtle),
                            border = BorderStroke(1.dp, Brand.CardBorder),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.name, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${p.downloadMbps}/${p.uploadMbps} Mbps · ${Fmt.money(p.price)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Brand.TextSecondary,
                                    )
                                }
                                Button(
                                    onClick = { vm.requestPackageChange(p.id, pkgNote) },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = Brand.Navy, contentColor = Color.White),
                                ) {
                                    Text(stringResource(R.string.pkg_request_btn))
                                }
                            }
                        }
                    }
                }
                if (pkgRequests.isNotEmpty()) {
                    Text(
                        "Recent Requests: ${pkgRequests.joinToString { "${it.packageName} (${it.status})" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Brand.TextSecondary,
                    )
                }
            }

            // 4. Ping & Speed Test
            HubCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.NetworkPing, contentDescription = null, tint = Brand.Green)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.speed_ping_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                pinging = true
                                pingResults = NetDiagnostics.defaultTargets.map { (lbl, host) ->
                                    NetDiagnostics.pingHost(lbl, host)
                                }
                                pinging = false
                            }
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Brand.CardBorder),
                        modifier = Modifier.weight(1f).height(42.dp),
                    ) {
                        Text(
                            if (pinging) "Pinging…" else stringResource(R.string.run_ping_all),
                            color = Brand.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                testingSpeed = true
                                speedResult = NetDiagnostics.runSpeedTest()
                                testingSpeed = false
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = Brand.Navy, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(42.dp),
                    ) {
                        Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (testingSpeed) "Testing…" else stringResource(R.string.run_speed_test), fontWeight = FontWeight.SemiBold)
                    }
                }
                pingResults.forEach { res ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${res.label} (${res.host})", style = MaterialTheme.typography.bodySmall, color = Brand.TextSecondary)
                        Text(
                            if (res.reachable && res.latencyMs != null) "${res.latencyMs} ms" else "Timeout",
                            color = if (res.reachable) Brand.Green else Brand.Red,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                speedResult?.let { sp ->
                    Text(
                        "Download: ${sp.downloadMbps} Mbps (${sp.sourceLabel}, ${sp.elapsedMs} ms)",
                        fontWeight = FontWeight.Bold,
                        color = Brand.Sky,
                    )
                }
            }


            }
        }
    }

@Composable
private fun <T> StateFlow<T>.collectAsStateWithLifecycleCompat(): androidx.compose.runtime.State<T> {
    val state = remember { mutableStateOf(value) }
    LaunchedEffect(this) {
        collect { state.value = it }
    }
    return state
}
