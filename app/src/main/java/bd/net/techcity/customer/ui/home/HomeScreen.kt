package bd.net.techcity.customer.ui.home

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import bd.net.techcity.customer.AppContainer
import bd.net.techcity.customer.BuildConfig
import bd.net.techcity.customer.R
import bd.net.techcity.customer.core.Fmt
import bd.net.techcity.customer.core.NetDiagnostics
import bd.net.techcity.customer.core.PingTargetResult
import bd.net.techcity.customer.core.SpeedTestResult
import bd.net.techcity.customer.data.api.ApiResult
import bd.net.techcity.customer.data.api.AppConfigDto
import bd.net.techcity.customer.data.api.AppNotificationDto
import bd.net.techcity.customer.data.api.CustomerDto
import bd.net.techcity.customer.data.api.UsageDto
import bd.net.techcity.customer.ui.common.StatusChip
import bd.net.techcity.customer.ui.more.MoreHubViewModel
import bd.net.techcity.customer.ui.theme.Brand
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun HomeScreen(
    customer: CustomerDto,
    config: AppConfigDto?,
    refreshing: Boolean,
    lockEnabled: Boolean,
    container: AppContainer,
    onRefresh: () -> Unit,
    onPay: () -> Unit,
    onOpenUsage: () -> Unit = {},
    onOpenSupport: () -> Unit = {},
    onOpenMore: () -> Unit = {},
    onLockChange: (Boolean) -> Unit,
    onLogout: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val hubVm: MoreHubViewModel = viewModel(
        key = "home_hub",
        factory = container.factory { MoreHubViewModel(container.serviceRepo) },
    )

    val referral by hubVm.referral.collectAsState()
    val leaderboard by hubVm.leaderboard.collectAsState()
    val router by hubVm.router.collectAsState()
    val statusMsg by hubVm.statusMessage.collectAsState()

    var usageDto by remember { mutableStateOf<UsageDto?>(null) }
    var notifications by remember { mutableStateOf<List<AppNotificationDto>>(emptyList()) }

    var showNotifications by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf<String?>(null) }

    var wifiSsid by remember { mutableStateOf("") }
    var wifiPass by remember { mutableStateOf("") }
    var friendCode by remember { mutableStateOf("") }

    LaunchedEffect(router) {
        val r = router ?: return@LaunchedEffect
        r.resolvedSsid()?.let { wifiSsid = it }
        r.resolvedPassword()?.let { wifiPass = it }
    }

    LaunchedEffect(Unit) {
        when (val u = container.serviceRepo.usage(30)) {
            is ApiResult.Ok -> usageDto = u.value
            else -> Unit
        }
        when (val n = container.serviceRepo.latestNotifications()) {
            is ApiResult.Ok -> notifications = n.value
            else -> Unit
        }
        hubVm.loadAll()
    }

    val pingSeries = remember { mutableStateListOf(14f, 11f, 13f, 9f, 12f, 8f, 10f, 7f) }
    var pingResults by remember { mutableStateOf<List<PingTargetResult>>(emptyList()) }
    var speedResult by remember { mutableStateOf<SpeedTestResult?>(null) }
    var pinging by remember { mutableStateOf(false) }
    var testingSpeed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(3000)
            if (!pinging && !testingSpeed) {
                val sample = NetDiagnostics.pingHost("Live", "1.1.1.1", timeoutMs = 1200)
                val valMs = (sample.latencyMs ?: 20L).toFloat().coerceIn(3f, 120f)
                if (pingSeries.size >= 16) pingSeries.removeAt(0)
                pingSeries.add(valMs)
            }
        }
    }

    val headerTitle = "Tech City"
    val pkgName = customer.pkg?.name ?: stringResource(R.string.home_package)
    val isPaid = customer.dueTotal <= 0.5
    val isOnline = usageDto?.online ?: customer.online
    val latestPingMs: Long = pingResults.firstOrNull { it.latencyMs != null }?.latencyMs
        ?: pingSeries.lastOrNull()?.toLong()
        ?: 4L

    val daysLeft: Long? = remember(customer.expiryDate) {
        customer.expiryDate?.take(10)?.let { raw ->
            runCatching {
                ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(raw)).coerceAtLeast(0L)
            }.getOrNull()
        }
    }

    val totalMonthBytes = (usageDto?.month?.downloadBytes ?: 0L) + (usageDto?.month?.uploadBytes ?: 0L)
    val downSpeedText = speedResult?.let { "${"%.1f".format(it.downloadMbps)} Mbps" }
        ?: "${customer.pkg?.downloadMbps ?: 30} Mbps"
    val upSpeedText = "${customer.pkg?.uploadMbps ?: 25} Mbps"

    Box(modifier = Modifier.fillMaxSize().background(Brand.Bg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Navy Gradient Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Brand.NavyDeep, Brand.Navy, Brand.NavyElevated)
                        )
                    )
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
            ) {
                // Brand ("Tech City") + User chip + Notification icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Wifi,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = headerTitle,
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier.clickable { showAccountSheet = true },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = customer.name.ifBlank { customer.code },
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                showNotifications = true
                                scope.launch {
                                    when (val n = container.serviceRepo.latestNotifications()) {
                                        is ApiResult.Ok -> notifications = n.value
                                        else -> Unit
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f)),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsNone,
                                contentDescription = stringResource(R.string.admin_push_title),
                                tint = Color.White,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Package & Client Info Line
                Text(
                    text = "$pkgName • ${customer.code}",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                customer.address?.takeIf { it.isNotBlank() }?.let { addr ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = addr,
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.height(14.dp))

                // 3-Column Header Summary Strip (Current Bill | Validity | Connection)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Current Bill
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CURRENT BILL",
                                color = Color.White.copy(alpha = 0.68f),
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (customer.dueTotal > 0.0) Fmt.money(customer.dueTotal) else "৳ 0",
                                color = if (customer.dueTotal > 0.0) Brand.AmberBright else Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = customer.nextDueDate?.let { "Due: ${Fmt.date(it)}" }
                                    ?: "Expiry: ${Fmt.date(customer.expiryDate)}",
                                color = Color.White.copy(alpha = 0.72f),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(42.dp)
                                .background(Color.White.copy(alpha = 0.14f))
                        )

                        // Validity
                        Column(
                            modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                        ) {
                            Text(
                                text = "VALIDITY",
                                color = Color.White.copy(alpha = 0.68f),
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = daysLeft?.let { "$it Days" } ?: Fmt.date(customer.expiryDate),
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = Fmt.date(customer.expiryDate),
                                color = Color.White.copy(alpha = 0.72f),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(42.dp)
                                .background(Color.White.copy(alpha = 0.14f))
                        )

                        // Connection Status
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End,
                        ) {
                            Text(
                                text = "CONNECTION",
                                color = Color.White.copy(alpha = 0.68f),
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isOnline) Brand.GreenBright else Brand.AmberBright)
                                )
                                Text(
                                    text = if (isOnline) {
                                        stringResource(R.string.home_online).uppercase()
                                    } else {
                                        stringResource(R.string.home_offline).uppercase()
                                    },
                                    color = if (isOnline) Brand.GreenBright else Brand.AmberBright,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = usageDto?.session?.ip?.takeIf { it.isNotBlank() } ?: "PPPoE Active",
                                color = Color.White.copy(alpha = 0.72f),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Main Scrollable Dashboard Body
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (refreshing) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Brand.NavySoft,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                stringResource(R.string.loading),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                color = Brand.Navy,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }

                statusMsg?.let { msg ->
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Brand.NavySoft),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    msg,
                                    modifier = Modifier.weight(1f),
                                    color = Brand.Navy,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                TextButton(onClick = { hubVm.clearMessage() }) {
                                    Text(stringResource(R.string.action_ok))
                                }
                            }
                        }
                    }
                }

                if (!customer.suspendReason.isNullOrBlank()) {
                    item {
                        StylishCard {
                            Text(
                                customer.suspendReason.orEmpty(),
                                color = Brand.Red,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                // 1. Quick Billing & Pay Card
                item {
                    StylishCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Quick Billing & Pay",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Brand.TextPrimary,
                            )
                            StatusChip(
                                text = if (isPaid) stringResource(R.string.bill_status_paid) else stringResource(R.string.bill_status_unpaid),
                                color = if (isPaid) Brand.Green else Brand.Red,
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = if (customer.dueTotal > 0.0) {
                                "Current Bill: ${Fmt.money(customer.dueTotal)}"
                            } else {
                                "Current Bill: ৳ 0"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (customer.dueTotal > 0.0) Brand.Red else Brand.TextPrimary,
                        )

                        Spacer(Modifier.height(2.dp))

                        Text(
                            text = if (!customer.isResellerClient && !customer.isWaiver) {
                                "Client: ${customer.code} • ${stringResource(R.string.home_monthly)}: ${Fmt.money(customer.monthlyBill)}"
                            } else {
                                "Client: ${customer.code} • $pkgName"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Brand.TextSecondary,
                        )

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onPay,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFE2136E),
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.weight(1f).height(42.dp),
                            ) {
                                Text("bKash Pay", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onPay,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFF6921E),
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.weight(1f).height(42.dp),
                            ) {
                                Text("Nagad Pay", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // 2. Two-Column Telemetry Grid: Data Usage Ring + Connection Health Sparkline
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StylishCard(
                            modifier = Modifier.weight(1f).clickable(onClick = onOpenUsage)
                        ) {
                            Text(
                                text = "Data Usage",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Brand.TextPrimary,
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                UsageRingIndicator(
                                    progress = if (totalMonthBytes > 0L) 0.72f else 0.35f,
                                    color = Brand.Sky,
                                    modifier = Modifier.size(54.dp),
                                )
                                Column {
                                    Text(
                                        text = if (totalMonthBytes > 0L) Fmt.bytes(totalMonthBytes) else "0 MB",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Brand.TextPrimary,
                                    )
                                    Text(
                                        text = "/ Unlimited",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Brand.TextSecondary,
                                    )
                                    Text(
                                        text = "${customer.pkg?.downloadMbps ?: 0}M / ${customer.pkg?.uploadMbps ?: 0}M",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Brand.Sky,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Monthly cycle usage",
                                style = MaterialTheme.typography.labelMedium,
                                color = Brand.TextSecondary,
                            )
                        }

                        StylishCard(
                            modifier = Modifier.weight(1f).clickable {
                                pinging = true
                                scope.launch {
                                    val res = NetDiagnostics.runPingSuite()
                                    pingResults = res
                                    res.firstOrNull { it.latencyMs != null }?.latencyMs?.let { ms ->
                                        if (pingSeries.size >= 16) pingSeries.removeAt(0)
                                        pingSeries.add(ms.toFloat().coerceIn(3f, 120f))
                                    }
                                    pinging = false
                                }
                            }
                        ) {
                            Text(
                                text = "Connection Health",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Brand.TextPrimary,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDownward,
                                        contentDescription = null,
                                        tint = Brand.Green,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = downSpeedText,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Brand.TextPrimary,
                                        maxLines = 1,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowUpward,
                                        contentDescription = null,
                                        tint = Brand.Amber,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = upSpeedText,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Brand.TextSecondary,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            SparklineChart(
                                values = pingSeries,
                                lineColor = Brand.Sky,
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Ping: $latestPingMs ms • Tap to test",
                                style = MaterialTheme.typography.labelMedium,
                                color = Brand.TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // 3. Quick Actions Card
                item {
                    StylishCard {
                        Text(
                            text = "Quick Actions",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Brand.TextPrimary,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            QuickActionTile(
                                icon = Icons.Filled.Receipt,
                                tint = Brand.Sky,
                                bgTint = Brand.SkySoft,
                                label = "Bills",
                                onClick = onPay,
                                modifier = Modifier.weight(1f),
                            )
                            QuickActionTile(
                                icon = Icons.Filled.SupportAgent,
                                tint = Brand.Teal,
                                bgTint = Brand.TealSoft,
                                label = "Support Ticket",
                                onClick = onOpenSupport,
                                modifier = Modifier.weight(1f),
                            )
                            QuickActionTile(
                                icon = Icons.Filled.Router,
                                tint = Color(0xFF4F46E5),
                                bgTint = Color(0xFFEEF2FF),
                                label = "Router Control",
                                onClick = {
                                    hubVm.loadAll()
                                    activeSheet = "router"
                                },
                                modifier = Modifier.weight(1f),
                            )
                            QuickActionTile(
                                icon = Icons.Filled.CardGiftcard,
                                tint = Brand.Amber,
                                bgTint = Brand.AmberSoft,
                                label = "Refer & Win",
                                onClick = { activeSheet = "referral" },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // 4. Recent Activity & Notices Card (directly beneath Quick Actions)
                item {
                    StylishCard {
                        Text(
                            text = "Recent Activity & Notices",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Brand.TextPrimary,
                        )
                        Spacer(Modifier.height(10.dp))

                        val lastPayText = customer.lastPayment?.let { lp ->
                            "Last payment: ${Fmt.money(lp.amount)}${lp.paidAt?.let { " on ${Fmt.date(it)}" } ?: ""} (Paid)"
                        } ?: "Last payment: No recent payment recorded"

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Brand.Green,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = lastPayText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Brand.TextPrimary,
                            )
                        }

                        val noticeText = notifications.firstOrNull()?.let { n ->
                            "Notice: ${n.title.ifBlank { n.body }}"
                        } ?: "Notice: All network nodes operating normally"

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .clickable { showNotifications = true },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsNone,
                                contentDescription = null,
                                tint = Brand.Sky,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = noticeText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Brand.TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (pingResults.isNotEmpty() || speedResult != null) {
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = Brand.DividerLight)
                            Spacer(Modifier.height(6.dp))
                            speedResult?.let { sp ->
                                Text(
                                    text = "Speed Test: ${sp.downloadMbps} Mbps (${sp.sourceLabel}, ${sp.elapsedMs} ms)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Brand.Sky,
                                )
                            }
                            pingResults.forEach { p ->
                                val msVal: Long? = p.latencyMs
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(p.label, style = MaterialTheme.typography.labelMedium, color = Brand.TextSecondary)
                                    Text(
                                        text = if (p.reachable && msVal != null) "$msVal ms" else stringResource(R.string.home_offline),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (p.reachable) Brand.Green else Brand.Red,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showNotifications) {
            AlertDialog(
                onDismissRequest = { showNotifications = false },
                title = { Text(stringResource(R.string.admin_push_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (notifications.isEmpty()) {
                            Text("No new notices right now.", color = Brand.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                        } else {
                            notifications.take(6).forEach { n ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(n.title.ifBlank { "Notice" }, fontWeight = FontWeight.Bold, color = Brand.TextPrimary)
                                    if (n.body.isNotBlank()) {
                                        Text(n.body, style = MaterialTheme.typography.bodySmall, color = Brand.TextSecondary)
                                    }
                                    n.createdAt?.takeIf { it.isNotBlank() }?.let { dt ->
                                        Text(Fmt.dateTime(dt), style = MaterialTheme.typography.labelSmall, color = Brand.TextMuted)
                                    }
                                    HorizontalDivider(color = Brand.DividerLight)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showNotifications = false }) { Text(stringResource(R.string.action_close)) }
                },
            )
        }

        when (activeSheet) {
            "referral" -> {
                AlertDialog(
                    onDismissRequest = { activeSheet = null },
                    title = { Text(stringResource(R.string.referral_title)) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${stringResource(R.string.referral_code)}: ${referral?.referralCode ?: "-"}")
                            Text("${stringResource(R.string.referral_balance)}: ${Fmt.money(referral?.rewardBalance ?: 0.0)}", fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = {
                                    val shareTxt = referral?.shareText ?: referral?.referralCode.orEmpty()
                                    ctx.startActivity(
                                        Intent.createChooser(
                                            Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareTxt)
                                            },
                                            null
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.referral_share))
                            }
                            if (referral?.canApplyCode == true) {
                                OutlinedTextField(
                                    value = friendCode,
                                    onValueChange = { friendCode = it },
                                    label = { Text(stringResource(R.string.referral_apply_hint)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    onClick = {
                                        hubVm.applyReferral(friendCode)
                                        friendCode = ""
                                        activeSheet = null
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(R.string.referral_apply_btn))
                                }
                            }
                            if ((referral?.rewardBalance ?: 0.0) > 0.0) {
                                Button(
                                    onClick = {
                                        hubVm.redeemReferral()
                                        activeSheet = null
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(R.string.referral_redeem_btn))
                                }
                            }
                            if (leaderboard.isNotEmpty()) {
                                HorizontalDivider()
                                Text(stringResource(R.string.referral_leaderboard), fontWeight = FontWeight.SemiBold)
                                leaderboard.take(5).forEach { row ->
                                    Text("#${row.rank} ${row.name} (${row.count})", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { activeSheet = null }) { Text(stringResource(R.string.action_close)) }
                    },
                )
            }

            "router" -> {
                val rInfo = router
                val adminEnabled = rInfo?.adminAccessEnabled ?: false
                AlertDialog(
                    onDismissRequest = { activeSheet = null },
                    title = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(R.string.router_control_title))
                            Text(
                                text = "Sync",
                                style = MaterialTheme.typography.labelLarge,
                                color = Brand.Sky,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { hubVm.loadAll() },
                            )
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (rInfo == null) {
                                    "Syncing router details..."
                                } else {
                                    "SSID: ${rInfo.resolvedSsid() ?: "Not reported"} • Pass: ${rInfo.resolvedPassword() ?: "Hidden/Not sent"}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Brand.TextSecondary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(stringResource(R.string.router_admin_toggle), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = adminEnabled, onCheckedChange = hubVm::toggleRouterAdminAccess)
                            }
                            OutlinedTextField(
                                value = wifiSsid,
                                onValueChange = { wifiSsid = it },
                                label = { Text(stringResource(R.string.router_wifi_ssid)) },
                                leadingIcon = { Icon(Icons.Filled.Wifi, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = wifiPass,
                                onValueChange = { wifiPass = it },
                                label = { Text(stringResource(R.string.router_wifi_pass)) },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        if (wifiSsid.isNotBlank()) {
                                            hubVm.updateWifi(wifiSsid, wifiPass)
                                            wifiPass = ""
                                        }
                                        activeSheet = null
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(stringResource(R.string.router_wifi_save))
                                }
                                OutlinedButton(
                                    onClick = {
                                        hubVm.rebootRouter()
                                        activeSheet = null
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(stringResource(R.string.router_reboot))
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { activeSheet = null }) { Text(stringResource(R.string.action_close)) }
                    },
                )
            }
        }

        if (showAccountSheet) {
            AccountSheetDialog(
                customer = customer,
                config = config,
                lockEnabled = lockEnabled,
                onRefresh = onRefresh,
                onOpenMore = onOpenMore,
                onLockChange = onLockChange,
                onLogout = {
                    showAccountSheet = false
                    onLogout()
                },
                onDismiss = { showAccountSheet = false },
            )
        }
    }
}

@Composable
private fun UsageRingIndicator(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val trackColor = Brand.CardBorder
    Canvas(modifier = modifier) {
        val strokeWidth = 6.dp.toPx()
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * progress.coerceIn(0.05f, 1f),
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun SparklineChart(
    values: List<Float>,
    lineColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Brand.CardSubtle)
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        val w = size.width
        val h = size.height
        if (values.size > 1) {
            val maxV = (values.maxOrNull() ?: 100f).coerceAtLeast(10f)
            val stepX = w / (values.size - 1).coerceAtLeast(1)
            val linePath = Path()
            val fillPath = Path()
            values.forEachIndexed { idx, v ->
                val x = idx * stepX
                val y = h - ((v / maxV) * (h * 0.82f)).coerceIn(3f, h - 3f)
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
                if (idx == values.lastIndex) {
                    fillPath.lineTo(x, h)
                    fillPath.close()
                }
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent)
                ),
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.5f, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun StylishCard(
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
        Column(modifier = Modifier.padding(14.dp)) {
            content()
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    tint: Color,
    bgTint: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(bgTint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Brand.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AccountSheetDialog(
    customer: CustomerDto,
    config: AppConfigDto?,
    lockEnabled: Boolean,
    onRefresh: () -> Unit,
    onOpenMore: () -> Unit,
    onLockChange: (Boolean) -> Unit,
    onLogout: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    var lockError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(customer.name.ifBlank { stringResource(R.string.settings_title) }) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Client ID: ${customer.code}", style = MaterialTheme.typography.bodySmall, color = Brand.TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Lock, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(stringResource(R.string.settings_lock), fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.settings_lock_desc), style = MaterialTheme.typography.bodySmall, color = Brand.TextSecondary)
                        }
                    }
                    Switch(
                        checked = lockEnabled,
                        onCheckedChange = { want ->
                            if (want && !bd.net.techcity.customer.core.Biometrics.canUse(ctx)) {
                                lockError = ctx.getString(R.string.settings_lock_unavailable)
                            } else {
                                lockError = null
                                onLockChange(want)
                            }
                        },
                    )
                }
                lockError?.let {
                    Text(it, color = Brand.Red, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onRefresh()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.action_retry))
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenMore()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.nav_more))
                }
                config?.support?.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                    OutlinedButton(
                        onClick = { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${stringResource(R.string.settings_support)} ($phone)")
                    }
                }
                OutlinedButton(
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_logout))
                }
                Text(
                    stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = Brand.TextSecondary,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
    )
}
