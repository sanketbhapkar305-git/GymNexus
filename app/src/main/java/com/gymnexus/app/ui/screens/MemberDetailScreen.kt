package com.gymnexus.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymnexus.app.data.Calc
import com.gymnexus.app.data.Dates
import com.gymnexus.app.data.MemberRow
import com.gymnexus.app.data.Payment
import com.gymnexus.app.data.Plan
import com.gymnexus.app.data.SubStatus
import com.gymnexus.app.ui.AppViewModel
import com.gymnexus.app.ui.Screen
import com.gymnexus.app.ui.components.Avatar
import com.gymnexus.app.ui.components.Field
import com.gymnexus.app.ui.components.PastelCard
import com.gymnexus.app.ui.components.SectionTitle
import com.gymnexus.app.ui.components.StatusChip
import com.gymnexus.app.ui.theme.Pastel
import com.gymnexus.app.util.Actions

@Composable
fun MemberDetailScreen(vm: AppViewModel, id: Long, go: (Screen) -> Unit, back: () -> Unit) {
    val ctx = LocalContext.current
    val rows by vm.rows.collectAsStateWithLifecycle()
    val subs by vm.subscriptions.collectAsStateWithLifecycle()
    val payments by vm.payments.collectAsStateWithLifecycle()
    val plans by vm.plans.collectAsStateWithLifecycle()
    val locMap by vm.locationMap.collectAsStateWithLifecycle()
    val locations by vm.locations.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val row = rows.firstOrNull { it.member.id == id } ?: return
    val m = row.member
    val cur = profile?.currency ?: "₹"
    val memberPays = payments.filter { it.memberId == id }.sortedByDescending { it.id }
    val history = subs.filter { it.memberId == id }.sortedByDescending { it.startEpochDay }

    var showPlan by remember { mutableStateOf(false) }
    var showPay by remember { mutableStateOf(false) }
    var showMove by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun receipt(p: Payment) {
        val pf = profile ?: return
        val sub = subs.firstOrNull { it.id == p.subscriptionId } ?: return
        val prior = payments.filter { it.subscriptionId == sub.id }
        val total = prior.sumOf { it.amount } + if (prior.none { it.id == p.id }) p.amount else 0.0
        val bytes = Actions.receiptPdf(pf, locMap[m.locationId], m, sub, p, total)
        val msg = Actions.saveToDownloads(ctx, "Receipt_${p.receiptNo}.pdf", "application/pdf", bytes)
        Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
    }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            PastelCard(color = Pastel.status(row.status).copy(alpha = 0.35f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(m.name, row.status, 56.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${m.phone} · ${locMap[m.locationId]?.name ?: ""}", color = Pastel.Slate)
                        Spacer(Modifier.padding(2.dp)); StatusChip(row.status)
                    }
                    IconButton(onClick = { go(Screen.MemberEdit(id)) }) { Icon(Icons.Filled.Edit, "Edit") }
                }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { Actions.call(ctx, m.phone) }) { Icon(Icons.Filled.Call, null); Text(" Call") }
                    OutlinedButton(onClick = {
                        val pf = profile ?: return@OutlinedButton
                        Actions.whatsapp(ctx, m.phone, Calc.fillTemplate(pf.reminderTemplate, row, pf.name, locMap[m.locationId]?.name ?: "", cur))
                    }) { Icon(Icons.Filled.Chat, null); Text(" Remind") }
                }
            }
        }
        item { MembershipCard(row, cur, onRenew = { showPlan = true }, onPay = { showPay = true }, onFreeze = {
            row.subscription?.let { s -> vm.launch { if (s.status == SubStatus.FROZEN) vm.repo.unfreeze(s) else vm.repo.freeze(s) } }
        }) }
        item {
            SectionTitle("Contact & health")
            PastelCard {
                InfoLine("Alternate phone", m.altPhone); InfoLine("Email", m.email); InfoLine("Address", m.address)
                InfoLine("Gender", m.gender); InfoLine("Emergency", listOf(m.emergencyName, m.emergencyPhone).filter { it.isNotBlank() }.joinToString(" · "))
                InfoLine("Health notes", m.healthNotes); InfoLine("Joined", Dates.format(m.joinEpochDay))
            }
        }
        if (memberPays.isNotEmpty()) {
            item { SectionTitle("Payments") }
            items(memberPays, key = { "p${it.id}" }) { p ->
                PastelCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(Calc.money(cur, p.amount), fontWeight = FontWeight.SemiBold)
                            Text("${p.receiptNo} · ${Dates.format(p.epochDay)} · ${p.mode}", color = Pastel.Slate)
                        }
                        IconButton(onClick = { receipt(p) }) { Icon(Icons.Filled.PictureAsPdf, "Receipt", tint = Pastel.Plum) }
                    }
                }
            }
        }
        if (history.size > 1) {
            item { SectionTitle("Membership history") }
            items(history, key = { "s${it.id}" }) { s ->
                Text("${s.planName}: ${Dates.format(s.startEpochDay)} → ${Dates.format(s.endEpochDay)} · ${s.status.lowercase()}", color = Pastel.Slate)
            }
        }
        item {
            Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (locations.size > 1) OutlinedButton(onClick = { showMove = true }) { Text("Move location") }
                OutlinedButton(onClick = { vm.launch { vm.repo.saveMember(m.copy(active = !m.active)) } }) {
                    Text(if (m.active) "Mark inactive" else "Mark active")
                }
                IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, "Delete", tint = Pastel.CoralDeep) }
            }
        }
    }

    if (showPlan) PlanDialog(plans.filter { it.locationId == m.locationId && !it.archived }, row, cur, onDismiss = { showPlan = false }) { plan, start, disc, paid, mode ->
        vm.launch { vm.repo.subscribe(m, plan, start, disc, paid, mode) }; showPlan = false
    }
    if (showPay) row.subscription?.let { s ->
        AmountDialog("Record payment", row.balance, onDismiss = { showPay = false }) { amt, mode ->
            vm.launch { val p = vm.repo.addPayment(s, amt, mode); receipt(p) }; showPay = false
        }
    }
    if (showMove) AlertDialog(
        onDismissRequest = { showMove = false },
        title = { Text("Move to location") },
        text = {
            Column {
                Text("Current membership will end. Choose a plan from the new location afterwards.", color = Pastel.Slate)
                locations.filter { it.id != m.locationId }.forEach { l ->
                    TextButton(onClick = { vm.launch { vm.repo.moveMember(m.id, l.id) }; vm.selectLocation(l.id); showMove = false }) { Text(l.name) }
                }
            }
        },
        confirmButton = {}, dismissButton = { TextButton(onClick = { showMove = false }) { Text("Cancel") } }
    )
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete ${m.name}?") },
        text = { Text("This removes the member, memberships and payments. It cannot be undone.") },
        confirmButton = { TextButton(onClick = { vm.launch { vm.repo.deleteMember(m.id) }; confirmDelete = false; back() }) { Text("Delete", color = Pastel.CoralDeep) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
    )
}

@Composable
private fun InfoLine(label: String, value: String) {
    if (value.isBlank()) return
    Row(Modifier.padding(vertical = 2.dp)) {
        Text(label, color = Pastel.Slate, modifier = Modifier.width(120.dp))
        Text(value, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun MembershipCard(row: MemberRow, cur: String, onRenew: () -> Unit, onPay: () -> Unit, onFreeze: () -> Unit) {
    val s = row.subscription
    SectionTitle("Membership")
    PastelCard(color = Pastel.Lavender.copy(alpha = 0.35f)) {
        if (s == null) {
            Text("No active plan", fontWeight = FontWeight.SemiBold)
        } else {
            Text(s.planName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${Dates.format(s.startEpochDay)} → ${Dates.format(s.endEpochDay)}", color = Pastel.Slate)
            val d = row.daysLeft ?: 0
            Text(
                when {
                    s.status == SubStatus.FROZEN -> "Frozen since ${Dates.format(s.frozenOnEpochDay)}"
                    d < 0 -> "Expired ${-d} days ago"
                    else -> "$d days left"
                }, fontWeight = FontWeight.SemiBold, color = Pastel.Plum
            )
            Text("Payable ${Calc.money(cur, s.payable)} · Paid ${Calc.money(cur, row.paid)} · Balance ${Calc.money(cur, row.balance)}")
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onRenew, colors = ButtonDefaults.buttonColors(containerColor = Pastel.Plum)) { Text(if (s == null) "Add plan" else "Renew") }
            if (s != null && row.balance > 0) OutlinedButton(onClick = onPay) { Text("Pay") }
            if (s != null) OutlinedButton(onClick = onFreeze) { Text(if (s.status == SubStatus.FROZEN) "Unfreeze" else "Freeze") }
        }
    }
}

private val modes = listOf("Cash", "UPI", "Card", "Bank")

@Composable
private fun PlanDialog(
    plans: List<Plan>, row: MemberRow, cur: String, onDismiss: () -> Unit,
    onSave: (Plan, Long, Double, Double, String) -> Unit
) {
    var plan by remember { mutableStateOf(plans.firstOrNull()) }
    var discount by remember { mutableStateOf("") }
    var paid by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("Cash") }
    val prevEnd = row.subscription?.endEpochDay
    val start = if (prevEnd != null && prevEnd >= Dates.today()) prevEnd + 1 else Dates.today()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose plan") },
        text = {
            if (plans.isEmpty()) Text("No plans for this location yet. Add plans in Settings → Plans.")
            else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                plans.forEach { p ->
                    FilterChip(plan?.id == p.id, { plan = p; paid = "" }, { Text("${p.name} · ${p.durationDays}d · ${Calc.money(cur, p.price)}") }, modifier = Modifier.fillMaxWidth())
                }
                Text("Starts ${Dates.format(start)}", color = Pastel.Slate)
                Field(discount, { discount = it }, "Discount", keyboard = KeyboardType.Decimal)
                val payable = ((plan?.price ?: 0.0) - (discount.toDoubleOrNull() ?: 0.0)).coerceAtLeast(0.0)
                Field(paid, { paid = it }, "Paid now (payable ${Calc.money(cur, payable)})", keyboard = KeyboardType.Decimal)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { modes.forEach { md -> FilterChip(mode == md, { mode = md }, { Text(md) }) } }
            }
        },
        confirmButton = {
            TextButton(enabled = plan != null, onClick = {
                val p = plan ?: return@TextButton
                val disc = discount.toDoubleOrNull() ?: 0.0
                onSave(p, start, disc, paid.toDoubleOrNull() ?: (p.price - disc).coerceAtLeast(0.0), mode)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AmountDialog(title: String, suggested: Double, onDismiss: () -> Unit, onSave: (Double, String) -> Unit) {
    var amount by remember { mutableStateOf(if (suggested > 0) "%.0f".format(suggested) else "") }
    var mode by remember { mutableStateOf("Cash") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Field(amount, { amount = it }, "Amount", keyboard = KeyboardType.Decimal)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { modes.forEach { md -> FilterChip(mode == md, { mode = md }, { Text(md) }) } }
            }
        },
        confirmButton = {
            TextButton(enabled = (amount.toDoubleOrNull() ?: 0.0) > 0, onClick = { onSave(amount.toDouble(), mode) }) { Text("Save & receipt") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
