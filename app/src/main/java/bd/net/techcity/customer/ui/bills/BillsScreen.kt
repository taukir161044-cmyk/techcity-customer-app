package bd.net.techcity.customer.ui.bills

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bd.net.techcity.customer.R
import bd.net.techcity.customer.core.Fmt
import bd.net.techcity.customer.data.api.InvoiceDto
import bd.net.techcity.customer.data.api.PaymentRowDto
import bd.net.techcity.customer.ui.common.EmptyBox
import bd.net.techcity.customer.ui.common.ErrorBox
import bd.net.techcity.customer.ui.common.NoInsets
import bd.net.techcity.customer.ui.common.ScreenScaffold
import bd.net.techcity.customer.ui.common.StatusChip
import bd.net.techcity.customer.ui.theme.Brand

@Composable
fun invoiceStatus(i: InvoiceDto): Pair<String, Color> = when {
    i.status == "paid" -> stringResource(R.string.bill_status_paid) to Brand.Green
    i.status == "partial" -> stringResource(R.string.bill_status_partial) to Brand.Amber
    i.overdue -> stringResource(R.string.bill_overdue) to Brand.Red
    else -> stringResource(R.string.bill_status_unpaid) to Brand.Red
}

@Composable
fun BillsScreen(vm: BillsViewModel, onOpenInvoice: (Int) -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(0) }

    ScreenScaffold(
        title = stringResource(R.string.bills_title),
        insets = NoInsets,
        actions = {
            if (ui.loading) {
                CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = vm::refresh) { Icon(Icons.Filled.Refresh, contentDescription = null) }
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.tab_bills)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.tab_payments)) })
            }

            val err = ui.error
            if (err != null && ui.invoices.isEmpty()) {
                ErrorBox(err, onRetry = vm::refresh)
            } else if (tab == 0) {
                if (ui.invoices.isEmpty() && !ui.loading) {
                    EmptyBox(stringResource(R.string.bills_empty))
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (ui.totalDue > 0.5) {
                            item {
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                                    Row(Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(stringResource(R.string.bills_total_due), fontWeight = FontWeight.SemiBold)
                                        Text(Fmt.money(ui.totalDue), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Brand.Red)
                                    }
                                }
                            }
                        }
                        items(ui.invoices, key = { it.id }) { i -> InvoiceRow(i) { onOpenInvoice(i.id) } }
                        if (ui.invPage < ui.invLast) {
                            item { OutlinedButton(onClick = vm::moreInvoices, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_more)) } }
                        }
                    }
                }
            } else {
                if (ui.payments.isEmpty() && !ui.loading) {
                    EmptyBox(stringResource(R.string.payments_empty))
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(ui.payments, key = { it.id }) { p -> PaymentRow(p) }
                        if (ui.payPage < ui.payLast) {
                            item { OutlinedButton(onClick = vm::morePayments, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_more)) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InvoiceRow(i: InvoiceDto, onClick: () -> Unit) {
    val (label, color) = invoiceStatus(i)
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(Fmt.month(i.billingMonth), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(i.invoiceNo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (i.due > 0.5 && i.dueDate != null) {
                    Text(stringResource(R.string.home_due_date, Fmt.date(i.dueDate)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(Fmt.money(if (i.due > 0.5) i.due else i.amount), fontWeight = FontWeight.Bold)
                StatusChip(label, color)
            }
        }
    }
}

@Composable
private fun PaymentRow(p: PaymentRowDto) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(Fmt.month(p.billingMonth), fontWeight = FontWeight.Bold)
                Text(
                    Fmt.date(p.paidAt) + (p.method?.let { " · " + it.uppercase() } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                p.trxId?.takeIf { it.isNotBlank() }?.let {
                    Text(stringResource(R.string.pay_trx, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(Fmt.money(p.amount), fontWeight = FontWeight.Bold, color = Brand.Green)
        }
    }
}
