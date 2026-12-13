package com.gymnexus.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymnexus.app.data.BusinessProfile
import com.gymnexus.app.data.Calc
import com.gymnexus.app.data.MemberRow
import com.gymnexus.app.data.MemberStatus
import com.gymnexus.app.ui.AppViewModel
import com.gymnexus.app.ui.Screen
import com.gymnexus.app.ui.components.EmptyState
import com.gymnexus.app.ui.theme.Pastel
import com.gymnexus.app.util.Actions

@Composable
fun DuesScreen(vm: AppViewModel, go: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val rows by vm.scopedRows.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val locMap by vm.locationMap.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    var window by remember { mutableIntStateOf(7) }

    val active = rows.filter { it.member.active && it.subscription != null }
    val overdue = active.filter { it.status == MemberStatus.OVERDUE && (it.daysLeft ?: 0) >= -30 }.sortedBy { it.daysLeft }
    val expiring = active.filter { it.status != MemberStatus.FROZEN && (it.daysLeft ?: -1) in 0..window.toLong() }.sortedBy { it.daysLeft }
    val partly = active.filter { it.partlyPaid }.sortedByDescending { it.balance }
    val expired = active.filter { (it.daysLeft ?: 0) < -30 }.sortedByDescending { it.daysLeft }
    val lists = listOf(overdue, expiring, partly, expired)
    val titles = listOf("Overdue", "Expiring", "Partly paid", "Expired 30d+")
    val list = lists[tab]

    Column(Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 12.dp) {
            titles.forEachIndexed { i, t ->
                Tab(tab == i, { tab = i }, text = { Text("$t (${lists[i].size})") })
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (tab == 1) Row {
                listOf(7, 15, 30).forEach { d ->
                    TextButton(onClick = { window = d }) { Text(if (window == d) "• ${d}d" else "${d}d") }
                }
            } else Text(
                "Total due " + Calc.money(profile?.currency ?: "₹", list.sumOf { it.balance.takeIf { b -> b > 0 } ?: (it.subscription?.payable ?: 0.0) }),
                color = Pastel.Slate
            )
            TextButton(onClick = {
                val name = "gymnexus_dues_${titles[tab].lowercase().replace(" ", "_").replace("+", "")}.csv"
                val msg = Actions.saveToDownloads(ctx, name, "text/csv", Actions.duesCsv(list, locMap))
                android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_LONG).show()
            }) { Icon(Icons.Filled.FileDownload, null); Text(" Export") }
        }
        if (list.isEmpty()) {
            EmptyState(Icons.Filled.Celebration, "All clear!", "No members in “${titles[tab]}” right now.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(list, key = { it.member.id }) { r ->
                    MemberCard(r, profile?.currency ?: "₹", trailing = {
                        ReminderButtons(r, profile, locMap[r.member.locationId]?.name ?: "")
                    }) { go(Screen.MemberDetail(r.member.id)) }
                }
            }
        }
    }
}

@Composable
fun ReminderButtons(r: MemberRow, profile: BusinessProfile?, location: String) {
    val ctx = LocalContext.current
    val msg = Calc.fillTemplate(
        profile?.reminderTemplate ?: BusinessProfile.DEFAULT_TEMPLATE, r,
        profile?.name ?: "our gym", location, profile?.currency ?: "₹"
    )
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
    ) {
        FilledTonalIconButton(
            onClick = { Actions.whatsapp(ctx, r.member.phone, msg) },
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Pastel.Mint)
        ) { Icon(Icons.Filled.Chat, "WhatsApp") }
        FilledTonalIconButton(
            onClick = { Actions.sms(ctx, r.member.phone, msg) },
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Pastel.Sky)
        ) { Icon(Icons.Filled.Sms, "SMS") }
        FilledTonalIconButton(
            onClick = { Actions.call(ctx, r.member.phone) },
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Pastel.Peach)
        ) { Icon(Icons.Filled.Call, "Call") }
    }
}
