package bd.net.techcity.customer.ui.bills

import android.content.Context
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bd.net.techcity.customer.BuildConfig
import bd.net.techcity.customer.R
import bd.net.techcity.customer.core.Fmt
import bd.net.techcity.customer.data.api.InvoiceDto
import bd.net.techcity.customer.ui.common.ErrorBox
import bd.net.techcity.customer.ui.common.LabelValue
import bd.net.techcity.customer.ui.common.ScreenScaffold
import bd.net.techcity.customer.ui.common.StatusChip
import bd.net.techcity.customer.ui.common.failText
import bd.net.techcity.customer.ui.theme.Brand

/** Gateway URL shudhu https (debug e local http o) hole-i kholo. */
fun openCustomTab(context: Context, url: String) {
    val ok = url.startsWith("https://") || (BuildConfig.DEBUG && url.startsWith("http://"))
    if (!ok) return
    CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, Uri.parse(url))
}

@Composable
fun InvoiceDetailScreen(vm: InvoiceDetailViewModel, onBack: () -> Unit, onPaid: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var showPick by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.openUrl.collect { openCustomTab(ctx, it) } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.onResume() }

    val result = ui.pay as? PayUi.Result
    LaunchedEffect(result?.status) { if (result?.status == "completed") onPaid() }

    val inv = ui.invoice

    ScreenScaffold(
        title = inv?.invoiceNo ?: stringResource(R.string.bills_title),
        onBack = onBack,
        bottomBar = {
            if (inv != null && inv.due > 0.5) {
                Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.navigationBarsPadding().padding(16.dp)) {
                        if (ui.pay is PayUi.InBrowser) {
                            Text(stringResource(R.string.pay_in_browser), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                        }
                        (ui.pay as? PayUi.Error)?.let {
                            Text(failText(it.fail), color = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.height(8.dp))
                        }
                        if (!ui.methods.bkash && !ui.methods.nagad) {
                            Text(stringResource(R.string.pay_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Button(
                                onClick = { showPick = true },
                                enabled = ui.pay is PayUi.Idle || ui.pay is PayUi.Error,
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                            ) { Text(stringResource(R.string.pay_now, Fmt.money(inv.due))) }
                        }
                    }
                }
            }
        },
    ) { pad ->
        val err = ui.error
        when {
            inv == null && err != null -> ErrorBox(err, onRetry = vm::load)
            inv == null -> Column(Modifier.padding(pad).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                CircularProgressIndicator()
            }
            else -> InvoiceBody(inv, Modifier.padding(pad))
        }
    }

    if (showPick) {
        AlertDialog(
            onDismissRequest = { showPick = false },
            title = { Text(stringResource(R.string.pay_choose)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (ui.methods.bkash) {
                        Button(onClick = { showPick = false; vm.pay("bkash") }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.pay_bkash)) }
                    }
                    if (ui.methods.nagad) {
                        Button(onClick = { showPick = false; vm.pay("nagad") }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.pay_nagad)) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showPick = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    when (val p = ui.pay) {
        is PayUi.Starting -> BusyDialog(stringResource(R.string.pay_starting))
        is PayUi.Checking -> BusyDialog(stringResource(R.string.pay_checking))
        is PayUi.Result -> ResultDialog(p, onClose = vm::dismissPay, onRecheck = { vm.recheck(p.opId) })
        else -> {}
    }
}

@Composable
private fun InvoiceBody(i: InvoiceDto, modifier: Modifier) {
    val (label, color) = invoiceStatus(i)
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(Fmt.month(i.billingMonth), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    StatusChip(label, color)
                }
                Spacer(Modifier.height(8.dp))
                LabelValue(stringResource(R.string.bill_amount), Fmt.money(i.amount))
                if (i.discount > 0) LabelValue(stringResource(R.string.bill_discount), Fmt.money(i.discount))
                LabelValue(stringResource(R.string.bill_paid_amount), Fmt.money(i.paid))
                LabelValue(stringResource(R.string.home_due), Fmt.money(i.due))
                i.dueDate?.let { LabelValue(stringResource(R.string.bill_due_date), Fmt.date(it)) }
            }
        }
        if (i.payments.isNotEmpty()) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.bill_payments), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    i.payments.forEach { p ->
                        LabelValue(
                            Fmt.date(p.paidAt) + (p.method?.let { " · " + it.uppercase() } ?: ""),
                            Fmt.money(p.amount),
                        )
                        p.trxId?.takeIf { it.isNotBlank() }?.let {
                            Text(stringResource(R.string.pay_trx, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BusyDialog(text: String) {
    Dialog(onDismissRequest = {}) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                Text(text)
            }
        }
    }
}

@Composable
private fun ResultDialog(r: PayUi.Result, onClose: () -> Unit, onRecheck: () -> Unit) {
    val ok = r.status == "completed"
    val bad = r.status == "failed" || r.status == "cancelled"
    AlertDialog(
        onDismissRequest = onClose,
        title = {
            Text(
                when {
                    ok -> stringResource(R.string.pay_success)
                    bad -> stringResource(R.string.pay_failed)
                    else -> stringResource(R.string.pay_pending)
                },
                color = if (ok) Brand.Green else if (bad) Brand.Red else Brand.Amber,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column {
                if (r.amount > 0) Text(Fmt.money(r.amount), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                r.trxId?.takeIf { it.isNotBlank() }?.let { Text(stringResource(R.string.pay_trx, it)) }
                if (!ok && !bad) {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.pay_pending_desc), textAlign = TextAlign.Start)
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.action_ok)) } },
        dismissButton = if (!ok && !bad) {
            { OutlinedButton(onClick = onRecheck) { Text(stringResource(R.string.pay_check_again)) } }
        } else null,
    )
}
