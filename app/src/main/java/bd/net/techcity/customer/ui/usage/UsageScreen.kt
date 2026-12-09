package bd.net.techcity.customer.ui.usage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bd.net.techcity.customer.R
import bd.net.techcity.customer.core.Fmt
import bd.net.techcity.customer.data.api.UsageDayDto
import bd.net.techcity.customer.ui.common.ErrorBox
import bd.net.techcity.customer.ui.common.LabelValue
import bd.net.techcity.customer.ui.common.NoInsets
import bd.net.techcity.customer.ui.common.ScreenScaffold
import bd.net.techcity.customer.ui.theme.Brand

@Composable
fun UsageScreen(vm: UsageViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()

    ScreenScaffold(
        title = stringResource(R.string.usage_title),
        insets = NoInsets,
        actions = {
            if (ui.loading) {
                CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = vm::refresh) { Icon(Icons.Filled.Refresh, contentDescription = null) }
            }
        },
    ) { pad ->
        val d = ui.data
        val err = ui.error
        if (d == null) {
            Box(Modifier.padding(pad).fillMaxSize()) {
                if (err != null) ErrorBox(err, onRetry = vm::refresh)
            }
        } else {
            Column(
                Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(if (d.online) Brand.Green else Color.Gray))
                            Text(
                                if (d.online) stringResource(R.string.home_online) else stringResource(R.string.usage_offline),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        d.session?.let { s ->
                            Spacer(Modifier.height(6.dp))
                            s.since?.let { Text(stringResource(R.string.usage_online_since, Fmt.dateTime(it)), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            s.ip?.takeIf { it.isNotBlank() }?.let { LabelValue(stringResource(R.string.usage_ip), it) }
                        }
                    }
                }

                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.usage_month), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(stringResource(R.string.usage_download), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(Fmt.bytes(d.month.downloadBytes), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(stringResource(R.string.usage_upload), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(Fmt.bytes(d.month.uploadBytes), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }

                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.usage_last_days, d.daily.size), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        UsageBars(d.daily)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Legend(MaterialTheme.colorScheme.primary, stringResource(R.string.usage_download))
                            Legend(MaterialTheme.colorScheme.secondary, stringResource(R.string.usage_upload))
                        }
                    }
                }
                Text(stringResource(R.string.usage_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Legend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun UsageBars(days: List<UsageDayDto>) {
    val maxV = (days.maxOfOrNull { it.downloadBytes + it.uploadBytes } ?: 0L).coerceAtLeast(1L).toFloat()
    val dl = MaterialTheme.colorScheme.primary
    val ul = MaterialTheme.colorScheme.secondary
    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
        val n = days.size
        if (n == 0) return@Canvas
        val gap = 2.dp.toPx()
        val bw = (size.width - gap * (n - 1)) / n
        days.forEachIndexed { i, day ->
            val x = i * (bw + gap)
            val dh = size.height * (day.downloadBytes / maxV)
            val uh = size.height * (day.uploadBytes / maxV)
            drawRect(color = dl, topLeft = Offset(x, size.height - dh), size = Size(bw, dh))
            drawRect(color = ul, topLeft = Offset(x, size.height - dh - uh), size = Size(bw, uh))
        }
    }
}
