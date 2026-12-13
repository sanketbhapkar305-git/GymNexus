package com.gymnexus.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymnexus.app.ui.components.BusinessLogo
import com.gymnexus.app.ui.screens.DashboardScreen
import com.gymnexus.app.ui.screens.DuesScreen
import com.gymnexus.app.ui.screens.MemberDetailScreen
import com.gymnexus.app.ui.screens.MemberEditScreen
import com.gymnexus.app.ui.screens.MembersScreen
import com.gymnexus.app.ui.screens.OnboardingScreen
import com.gymnexus.app.ui.screens.SettingsScreen
import com.gymnexus.app.ui.theme.Pastel

sealed interface Screen {
    data object Dashboard : Screen
    data object Members : Screen
    data object Dues : Screen
    data object Settings : Screen
    data class MemberDetail(val id: Long) : Screen
    data class MemberEdit(val id: Long?) : Screen
}

private val tabs = listOf(Screen.Dashboard, Screen.Members, Screen.Dues, Screen.Settings)

@Composable
fun GymNexusRoot(vm: AppViewModel, openDues: Boolean) {
    val ready by vm.ready.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val locations by vm.locations.collectAsStateWithLifecycle()

    if (!ready) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    if (profile == null || locations.isEmpty()) {
        OnboardingScreen(vm)
        return
    }

    val stack = remember { mutableStateListOf<Screen>(if (openDues) Screen.Dues else Screen.Dashboard) }
    val current = stack.last()
    fun go(s: Screen) { if (s in tabs) { stack.clear(); stack.add(s) } else stack.add(s) }
    fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
    BackHandler(enabled = stack.size > 1) { back() }

    val isTab = current in tabs
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    if (!isTab) IconButton(onClick = { back() }) { Icon(Icons.Filled.ArrowBack, "Back") }
                    else Box(Modifier.padding(start = 12.dp)) { BusinessLogo(profile?.logoPath, 36.dp) }
                },
                title = {
                    Column {
                        Text(
                            profile?.name ?: "GymNexus", fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = { LocationSwitcher(vm, allowAll = current == Screen.Dashboard) }
            )
        },
        bottomBar = {
            if (isTab) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                val items = listOf(
                    Triple(Screen.Dashboard, "Home", Icons.Filled.Dashboard),
                    Triple(Screen.Members, "Members", Icons.Filled.People),
                    Triple(Screen.Dues, "Dues", Icons.Filled.NotificationsActive),
                    Triple(Screen.Settings, "Settings", Icons.Filled.Settings)
                )
                items.forEach { (s, label, icon) ->
                    NavigationBarItem(
                        selected = current == s, onClick = { go(s) },
                        icon = { Icon(icon, label) }, label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = Pastel.Lavender)
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            AnimatedContent(current, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "screen") { s ->
                when (s) {
                    Screen.Dashboard -> DashboardScreen(vm, ::go)
                    Screen.Members -> MembersScreen(vm, ::go)
                    Screen.Dues -> DuesScreen(vm, ::go)
                    Screen.Settings -> SettingsScreen(vm)
                    is Screen.MemberDetail -> MemberDetailScreen(vm, s.id, ::go, ::back)
                    is Screen.MemberEdit -> MemberEditScreen(vm, s.id, onDone = { id ->
                        back(); if (s.id == null) go(Screen.MemberDetail(id))
                    })
                }
            }
        }
    }
}

@Composable
private fun LocationSwitcher(vm: AppViewModel, allowAll: Boolean) {
    val locations by vm.locations.collectAsStateWithLifecycle()
    val selected by vm.selectedLocation.collectAsStateWithLifecycle()
    val scoped by vm.scopedLocation.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf(false) }
    val shownId = if (allowAll) selected else scoped
    val label = locations.firstOrNull { it.id == shownId }?.name ?: "All locations"
    Box {
        TextButton(onClick = { open = true }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(110.dp))
                Spacer(Modifier.width(2.dp))
                Icon(Icons.Filled.ArrowDropDown, null)
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (allowAll) DropdownMenuItem(text = { Text("All locations") }, onClick = { vm.selectLocation(null); open = false })
            locations.forEach { l ->
                DropdownMenuItem(text = { Text(l.name) }, onClick = { vm.selectLocation(l.id); open = false })
            }
        }
    }
}
