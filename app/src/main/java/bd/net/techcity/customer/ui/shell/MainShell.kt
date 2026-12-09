package bd.net.techcity.customer.ui.shell

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import bd.net.techcity.customer.AppContainer
import bd.net.techcity.customer.R
import bd.net.techcity.customer.core.AlertChannels
import bd.net.techcity.customer.data.api.ApiResult
import bd.net.techcity.customer.data.api.AppConfigDto
import bd.net.techcity.customer.data.api.CustomerDto
import bd.net.techcity.customer.ui.bills.BillsScreen
import bd.net.techcity.customer.ui.bills.BillsViewModel
import bd.net.techcity.customer.ui.bills.InvoiceDetailScreen
import bd.net.techcity.customer.ui.bills.InvoiceDetailViewModel
import bd.net.techcity.customer.ui.common.NoInsets
import bd.net.techcity.customer.ui.home.HomeScreen
import bd.net.techcity.customer.ui.more.MoreHubScreen
import bd.net.techcity.customer.ui.more.MoreHubViewModel
import bd.net.techcity.customer.ui.support.NewTicketScreen
import bd.net.techcity.customer.ui.support.NewTicketViewModel
import bd.net.techcity.customer.ui.support.SupportScreen
import bd.net.techcity.customer.ui.support.SupportViewModel
import bd.net.techcity.customer.ui.support.TicketDetailScreen
import bd.net.techcity.customer.ui.support.TicketDetailViewModel
import bd.net.techcity.customer.ui.theme.Brand
import bd.net.techcity.customer.ui.usage.UsageScreen
import bd.net.techcity.customer.ui.usage.UsageViewModel

@Composable
fun MainShell(
    customer: CustomerDto,
    config: AppConfigDto?,
    refreshing: Boolean,
    lockEnabled: Boolean,
    container: AppContainer,
    onRefresh: () -> Unit,
    onLockChange: (Boolean) -> Unit,
    onLogout: () -> Unit,
) {
    val ctx = LocalContext.current
    var tab by rememberSaveable { mutableStateOf(0) }
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    var showExitDialog by remember { mutableStateOf(false) }

    LaunchedEffect(customer.expiryDate) {
        AlertChannels.checkOneDayBeforeExpiry(ctx, customer.expiryDate)
    }

    LaunchedEffect(Unit) {
        when (val n = container.serviceRepo.latestNotifications()) {
            is ApiResult.Ok -> {
                n.value.firstOrNull()?.let {
                    AlertChannels.showNotification(
                        context = ctx,
                        channelId = AlertChannels.ADMIN_PUSH_CHANNEL,
                        notificationId = 9002 + (it.id % 1000),
                        title = it.title.ifBlank { ctx.getString(R.string.admin_push_title) },
                        message = it.body,
                    )
                }
            }
            else -> Unit
        }
    }

    val repo = container.serviceRepo
    val billsVm: BillsViewModel = viewModel(key = "bills", factory = container.factory { BillsViewModel(repo) })
    val usageVm: UsageViewModel = viewModel(key = "usage", factory = container.factory { UsageViewModel(repo) })
    val supportVm: SupportViewModel = viewModel(key = "support", factory = container.factory { SupportViewModel(repo) })
    val moreVm: MoreHubViewModel = viewModel(key = "more", factory = container.factory { MoreHubViewModel(repo) })

    BackHandler(enabled = detail != null) { detail = null }
    BackHandler(enabled = detail == null && tab != 0) { tab = 0 }
    BackHandler(enabled = detail == null && tab == 0) { showExitDialog = true }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(stringResource(R.string.exit_title)) },
            text = { Text(stringResource(R.string.exit_desc)) },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    (ctx as? Activity)?.finishAffinity()
                }) { Text(stringResource(R.string.action_exit)) }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    val d = detail
    if (d != null) {
        val id = d.substringAfter(":", "").toIntOrNull()
        when {
            d.startsWith("inv:") && id != null -> {
                val vm: InvoiceDetailViewModel = viewModel(key = "inv-$id", factory = container.factory { InvoiceDetailViewModel(repo, id) })
                InvoiceDetailScreen(
                    vm = vm,
                    onBack = { detail = null },
                    onPaid = {
                        onRefresh()
                        billsVm.refresh()
                    },
                )
            }
            d.startsWith("tkt:") && id != null -> {
                val vm: TicketDetailViewModel = viewModel(key = "tkt-$id", factory = container.factory { TicketDetailViewModel(repo, id) })
                TicketDetailScreen(vm = vm, onBack = {
                    detail = null
                    supportVm.refresh()
                })
            }
            d == "new" -> {
                val vm: NewTicketViewModel = viewModel(key = "newticket", factory = container.factory { NewTicketViewModel(repo) })
                NewTicketScreen(vm = vm, onBack = { detail = null }, onCreated = {
                    supportVm.refresh()
                    detail = "tkt:$it"
                })
            }
            else -> detail = null
        }
        return
    }

    data class NavItem(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
    val items = listOf(
        NavItem(stringResource(R.string.nav_home), Icons.Filled.Home),
        NavItem(stringResource(R.string.nav_bills), Icons.Filled.Receipt),
        NavItem(stringResource(R.string.nav_usage), Icons.Filled.BarChart),
        NavItem(stringResource(R.string.nav_support), Icons.Filled.SupportAgent),
        NavItem(stringResource(R.string.nav_more), Icons.Filled.MoreHoriz),
    )

    Scaffold(
        contentWindowInsets = NoInsets,
        containerColor = Brand.Bg,
        bottomBar = {
            Surface(
                color = Brand.CardSurface,
                border = BorderStroke(1.dp, Brand.CardBorder),
            ) {
                NavigationBar(
                    containerColor = Color.Transparent,
                    tonalElevation = 0.dp,
                ) {
                    items.forEachIndexed { i, item ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = {
                                Text(
                                    text = item.label,
                                    maxLines = 1,
                                    fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Brand.Sky,
                                selectedTextColor = Brand.Sky,
                                unselectedIconColor = Brand.TextSecondary,
                                unselectedTextColor = Brand.TextSecondary,
                                indicatorColor = Brand.SkySoft,
                            ),
                        )
                    }
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad)) {
            when (tab) {
                0 -> HomeScreen(
                    customer = customer,
                    config = config,
                    refreshing = refreshing,
                    lockEnabled = lockEnabled,
                    container = container,
                    onRefresh = onRefresh,
                    onPay = { tab = 1 },
                    onOpenUsage = { tab = 2 },
                    onOpenSupport = { tab = 3 },
                    onOpenMore = { tab = 4 },
                    onLockChange = onLockChange,
                    onLogout = onLogout,
                )
                1 -> BillsScreen(vm = billsVm, onOpenInvoice = { detail = "inv:$it" })
                2 -> UsageScreen(vm = usageVm)
                3 -> SupportScreen(vm = supportVm, onOpenTicket = { detail = "tkt:$it" }, onNew = { detail = "new" })
                else -> MoreHubScreen(customer = customer, vm = moreVm, onBack = { tab = 0 })
            }
        }
    }
}
