package com.gymnexus.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymnexus.app.data.Calc
import com.gymnexus.app.data.MemberRow
import com.gymnexus.app.data.MemberStatus
import com.gymnexus.app.ui.AppViewModel
import com.gymnexus.app.ui.Screen
import com.gymnexus.app.ui.components.Avatar
import com.gymnexus.app.ui.components.EmptyState
import com.gymnexus.app.ui.components.PastelCard
import com.gymnexus.app.ui.components.StatusChip
import com.gymnexus.app.ui.theme.Pastel

@Composable
fun MembersScreen(vm: AppViewModel, go: (Screen) -> Unit) {
    val rows by vm.scopedRows.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<MemberStatus?>(null) }
    var showInactive by remember { mutableStateOf(false) }

    val shown = rows
        .filter { showInactive || it.member.active }
        .filter { filter == null || it.status == filter }
        .filter {
            query.isBlank() || it.member.name.contains(query, true) || it.member.phone.contains(query)
        }
        .sortedBy { it.member.name.lowercase() }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            OutlinedTextField(
                query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                placeholder = { Text("Search name or phone") }, leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true, shape = MaterialTheme.shapes.large
            )
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(filter == null, { filter = null }, { Text("All ${rows.count { it.member.active }}") })
                MemberStatus.entries.forEach { s ->
                    FilterChip(
                        filter == s, { filter = if (filter == s) null else s },
                        { Text("${Pastel.statusLabel(s)} ${rows.count { it.status == s && it.member.active }}") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Pastel.status(s))
                    )
                }
                FilterChip(showInactive, { showInactive = !showInactive }, { Text("Show inactive") })
            }
            if (shown.isEmpty()) {
                EmptyState(
                    if (rows.isEmpty()) Icons.Filled.PersonAdd else Icons.Filled.PersonSearch,
                    if (rows.isEmpty()) "No members yet" else "No matches",
                    if (rows.isEmpty()) "Tap “Add member” to register your first member at this location." else "Try another search or filter."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(shown, key = { it.member.id }) { r ->
                        MemberCard(r, profile?.currency ?: "₹") { go(Screen.MemberDetail(r.member.id)) }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { go(Screen.MemberEdit(null)) },
            icon = { Icon(Icons.Filled.PersonAdd, null) }, text = { Text("Add member") },
            containerColor = Pastel.Lavender, contentColor = Pastel.Ink,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        )
    }
}

@Composable
fun MemberCard(r: MemberRow, currency: String, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    PastelCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(r.member.name, r.status)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.member.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(
                            r.subscription?.planName,
                            r.daysLeft?.let { if (it < 0) "${-it}d overdue" else "${it}d left" },
                            if (r.balance > 0) "Due ${Calc.money(currency, r.balance)}" else null
                        ).joinToString(" · ").ifEmpty { r.member.phone },
                        color = Pastel.Slate, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                StatusChip(r.status, if (!r.member.active) "Inactive" else Pastel.statusLabel(r.status))
            }
            trailing?.invoke()
        }
    }
}
