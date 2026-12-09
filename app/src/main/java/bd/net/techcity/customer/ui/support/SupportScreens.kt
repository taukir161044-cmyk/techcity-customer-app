package bd.net.techcity.customer.ui.support

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import bd.net.techcity.customer.R
import bd.net.techcity.customer.core.Fmt
import bd.net.techcity.customer.data.api.TicketDto
import bd.net.techcity.customer.ui.common.ScreenScaffold
import bd.net.techcity.customer.ui.common.StatusChip
import bd.net.techcity.customer.ui.theme.Brand

private fun resolveTechName(t: TicketDto): String? =
    t.assignedTechnician?.name?.takeIf { it.isNotBlank() } ?: t.technicianName?.takeIf { it.isNotBlank() }

private fun resolveTechPhone(t: TicketDto): String? =
    t.assignedTechnician?.phone?.takeIf { it.isNotBlank() } ?: t.technicianPhone?.takeIf { it.isNotBlank() }

@Composable
fun SupportScreen(
    vm: SupportViewModel,
    onOpenTicket: (Int) -> Unit,
    onNew: () -> Unit,
) {
    val st by vm.state.collectAsState()
    val ctx = LocalContext.current

    ScreenScaffold(
        title = stringResource(R.string.support_title),
        actions = {
            IconButton(onClick = vm::refresh) {
                Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.action_retry))
            }
        },
        floatingActionButton = {
            Button(onClick = onNew) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.ticket_new))
            }
        },
    ) { pad ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            if (st.tickets.isEmpty() && !st.loading) {
                Text(stringResource(R.string.ticket_empty), color = Brand.TextSecondary)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(st.tickets, key = { it.id }) { t ->
                        val techName = resolveTechName(t)
                        val techPhone = resolveTechPhone(t)

                        Card(
                            colors = CardDefaults.cardColors(containerColor = Brand.CardSurface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenTicket(t.id) },
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        t.ticketNo?.let { stringResource(R.string.ticket_no, it) } ?: "#${t.id}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Brand.TextSecondary,
                                    )
                                    StatusChip(t.status.uppercase(), Brand.Navy)
                                }
                                Text(t.subject, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                if (techName != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "${stringResource(R.string.ticket_tech)}: $techName${techPhone?.let { " ($it)" } ?: ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Brand.Teal,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (techPhone != null) {
                                            IconButton(onClick = {
                                                ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$techPhone")))
                                            }) {
                                                Icon(Icons.Filled.Call, contentDescription = null, tint = Brand.Teal)
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        stringResource(R.string.ticket_tech_pending),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Brand.TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NewTicketScreen(
    vm: NewTicketViewModel,
    onBack: () -> Unit,
    onCreated: (Int) -> Unit,
) {
    val st by vm.state.collectAsState()
    var subject by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    LaunchedEffect(st.createdId) {
        st.createdId?.let { onCreated(it) }
    }

    ScreenScaffold(title = stringResource(R.string.ticket_new), onBack = onBack) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text(stringResource(R.string.ticket_subject)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(R.string.ticket_description)) },
                minLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
            st.error?.let { err ->
                Text(err, color = Brand.Red, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = { vm.submit(st.categories.firstOrNull()?.id, subject, description) },
                enabled = subject.isNotBlank() && !st.submitting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (st.submitting) stringResource(R.string.loading) else stringResource(R.string.ticket_submit))
            }
        }
    }
}

@Composable
fun TicketDetailScreen(
    vm: TicketDetailViewModel,
    onBack: () -> Unit,
) {
    val st by vm.state.collectAsState()
    val ctx = LocalContext.current
    val t = st.ticket

    var replyText by remember { mutableStateOf("") }
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    LaunchedEffect(t?.id, t?.rating, t?.feedback) {
        if (t != null) {
            rating = t.rating ?: 5
            comment = t.feedback.orEmpty()
        }
    }

    val techName = t?.let { resolveTechName(it) }
    val techPhone = t?.let { resolveTechPhone(it) }

    ScreenScaffold(
        title = t?.ticketNo?.let { stringResource(R.string.ticket_no, it) } ?: stringResource(R.string.support_title),
        onBack = onBack,
        actions = {
            IconButton(onClick = vm::refresh) {
                Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.action_retry))
            }
        },
    ) { pad ->
        if (t != null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Brand.CardSurface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    t.subject,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                StatusChip(t.status.uppercase(), Brand.Navy)
                            }
                            t.description?.takeIf { it.isNotBlank() }?.let { desc ->
                                Text(desc, style = MaterialTheme.typography.bodyMedium)
                            }
                            t.resolution?.takeIf { it.isNotBlank() }?.let { res ->
                                HorizontalDivider()
                                Text(
                                    "${stringResource(R.string.ticket_resolution)}: $res",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Brand.Green,
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Brand.CardSurface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Engineering, contentDescription = null, tint = Brand.Teal)
                                Text(
                                    stringResource(R.string.assigned_tech_title),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            if (techName != null) {
                                Text(techName, fontWeight = FontWeight.SemiBold)
                                techPhone?.let { ph ->
                                    Text(ph, style = MaterialTheme.typography.bodySmall, color = Brand.TextSecondary)
                                    OutlinedButton(
                                        onClick = { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$ph"))) },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("${stringResource(R.string.tech_call)} ($ph)")
                                    }
                                }
                            } else {
                                Text(
                                    stringResource(R.string.ticket_tech_pending),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Brand.TextSecondary,
                                )
                            }

                            HorizontalDivider()
                            Text(stringResource(R.string.feedback_title), fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (1..5).forEach { star ->
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (star <= rating) Brand.Amber else Color.Gray.copy(alpha = 0.35f),
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clickable { rating = star },
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = comment,
                                onValueChange = { comment = it },
                                label = { Text(stringResource(R.string.feedback_comment_hint)) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = { vm.submitTicketFeedback(rating, comment) },
                                enabled = !st.submittingFeedback,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(if (st.submittingFeedback) stringResource(R.string.loading) else stringResource(R.string.feedback_submit))
                            }
                            st.feedbackStatus?.let { msg ->
                                Text(msg, style = MaterialTheme.typography.bodySmall, color = Brand.Teal, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }

                items(t.replies) { rep ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Brand.CardSurface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(rep.from.uppercase(), style = MaterialTheme.typography.labelSmall, color = Brand.Navy)
                            Text(rep.body, style = MaterialTheme.typography.bodyMedium)
                            rep.createdAt?.let { dt ->
                                Text(Fmt.date(dt), style = MaterialTheme.typography.labelSmall, color = Brand.TextSecondary)
                            }
                        }
                    }
                }

                if (!t.status.equals("closed", true)) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = replyText,
                                onValueChange = { replyText = it },
                                placeholder = { Text(stringResource(R.string.ticket_reply_hint)) },
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    vm.sendReply(replyText)
                                    replyText = ""
                                },
                                enabled = replyText.isNotBlank() && !st.sending,
                            ) {
                                Icon(Icons.Filled.Send, contentDescription = stringResource(R.string.action_send))
                            }
                        }
                    }
                } else {
                    item {
                        Text(stringResource(R.string.ticket_closed_note), color = Brand.TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
