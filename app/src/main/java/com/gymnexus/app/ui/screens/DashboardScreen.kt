package com.gymnexus.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymnexus.app.data.Calc
import com.gymnexus.app.data.Dates
import com.gymnexus.app.data.MemberStatus
import com.gymnexus.app.ui.AppViewModel
import com.gymnexus.app.ui.Screen
import com.gymnexus.app.ui.components.BarChart
import com.gymnexus.app.ui.components.PastelCard
import com.gymnexus.app.ui.components.StatTile
import com.gymnexus.app.ui.theme.Pastel
import java.time.LocalDate

@Composable
fun DashboardScreen(vm: AppViewModel, go: (Screen) -> Unit) {
    val rows by vm.dashboardRows.collectAsStateWithLifecycle()
    val payments by vm.payments.collectAsStateWithLifecycle()
    val selected by vm.selectedLocation.collectAsStateWithLifecycle()
    val locations by vm.locations.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val cur = profile?.currency ?: "₹"

    val active = rows.filter { it.member.active }
    val pays = payments.filter { selected == null || it.locationId == selected }
    val month = LocalDate.now().withDayOfMonth(1)
    val monthStart = month.toEpochDay()
    val collected = pays.filter { it.epochDay >= monthStart }.sumOf { it.amount }
    val outstanding = active.sumOf { it.balance }

    val chart = (5 downTo 0).map { back ->
        val m = month.minusMonths(back.toLong())
        val s = m.toEpochDay(); val e = m.plusMonths(1).toEpochDay()
        m.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() } to pays.filter { it.epochDay in s until e }.sumOf { it.amount }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Hello${profile?.ownerName?.takeIf { it.isNotBlank() }?.let { ", $it" } ?: ""} 👋",
            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold
        )
        Text(
            (locations.firstOrNull { it.id == selected }?.name ?: "All locations") + " · " + Dates.format(Dates.today()),
            color = Pastel.Slate
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Members", active.size, Pastel.Lavender, Icons.Filled.Groups, Modifier.weight(1f)) { go(Screen.Members) }
            StatTile("Active", active.count { it.status == MemberStatus.ACTIVE }, Pastel.Mint, Icons.Filled.CheckCircle, Modifier.weight(1f)) { go(Screen.Members) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Expiring ≤7d", active.count { it.status == MemberStatus.EXPIRING }, Pastel.Peach, Icons.Filled.HourglassBottom, Modifier.weight(1f)) { go(Screen.Dues) }
            StatTile("Overdue", active.count { it.status == MemberStatus.OVERDUE }, Pastel.Coral, Icons.Filled.Warning, Modifier.weight(1f)) { go(Screen.Dues) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Collected this month", collected.toInt(), Pastel.Sky, Icons.Filled.CurrencyRupee, Modifier.weight(1f), prefix = cur)
            StatTile("Frozen", active.count { it.status == MemberStatus.FROZEN }, Pastel.Butter, Icons.Filled.AcUnit, Modifier.weight(1f))
        }
        PastelCard(Modifier.fillMaxWidth()) {
            Column {
                Text("Collections · last 6 months", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                BarChart(chart)
            }
        }
        PastelCard(Modifier.fillMaxWidth(), color = Pastel.Peach.copy(alpha = 0.45f), onClick = { go(Screen.Dues) }) {
            Column {
                Text("Outstanding balance", color = Pastel.Ink)
                Text(Calc.money(cur, outstanding), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Pastel.Ink)
                Text("${active.count { it.partlyPaid }} members partly paid · tap to open due list", color = Pastel.Ink.copy(alpha = 0.7f))
            }
        }
        if (selected == null && locations.size > 1) {
            Text("By location", fontWeight = FontWeight.SemiBold)
            val all by vm.rows.collectAsStateWithLifecycle()
            locations.forEach { l ->
                val r = all.filter { it.member.locationId == l.id && it.member.active }
                PastelCard(Modifier.fillMaxWidth(), onClick = { vm.selectLocation(l.id) }) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(l.name, fontWeight = FontWeight.SemiBold)
                        Text("${r.size} members · ${r.count { it.status == MemberStatus.OVERDUE }} overdue", color = Pastel.Slate)
                    }
                }
            }
        }
    }
}
