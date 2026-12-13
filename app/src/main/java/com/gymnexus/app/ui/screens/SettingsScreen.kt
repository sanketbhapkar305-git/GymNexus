package com.gymnexus.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymnexus.app.R
import com.gymnexus.app.data.Calc
import com.gymnexus.app.data.GymLocation
import com.gymnexus.app.data.Plan
import com.gymnexus.app.ui.AppViewModel
import com.gymnexus.app.ui.components.BusinessLogo
import com.gymnexus.app.ui.components.Field
import com.gymnexus.app.ui.components.PastelCard
import com.gymnexus.app.ui.components.SectionTitle
import com.gymnexus.app.ui.theme.Pastel
import com.gymnexus.app.util.Actions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val locations by vm.locations.collectAsStateWithLifecycle()
    val plans by vm.plans.collectAsStateWithLifecycle()
    val pf = profile ?: return

    var name by remember(pf) { mutableStateOf(pf.name) }
    var owner by remember(pf) { mutableStateOf(pf.ownerName) }
    var phone by remember(pf) { mutableStateOf(pf.phone) }
    var email by remember(pf) { mutableStateOf(pf.email) }
    var currency by remember(pf) { mutableStateOf(pf.currency) }
    var template by remember(pf) { mutableStateOf(pf.reminderTemplate) }
    var editLoc by remember { mutableStateOf<GymLocation?>(null) }
    var addLoc by remember { mutableStateOf(false) }
    var editPlan by remember { mutableStateOf<Plan?>(null) }
    var confirmRestore by remember { mutableStateOf<android.net.Uri?>(null) }

    val pickLogo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) Actions.saveLogo(ctx, uri)?.let { path -> vm.launch { vm.repo.saveProfile(pf.copy(logoPath = path)) } }
    }
    // Storage Access Framework: the system picker lets the owner choose Google Drive,
    // so backups land in their own Drive with no API keys or server needed.
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val ok = runCatching {
                val json = vm.repo.exportJson()
                withContext(Dispatchers.IO) { ctx.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) } }
            }.isSuccess
            Toast.makeText(ctx, if (ok) "Backup saved" else "Backup failed", Toast.LENGTH_LONG).show()
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> confirmRestore = uri }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            SectionTitle("Business profile")
            PastelCard(color = Pastel.Lavender.copy(alpha = 0.3f)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BusinessLogo(pf.logoPath, 64.dp)
                        Spacer(Modifier.width(12.dp))
                        OutlinedButton(onClick = {
                            pickLogo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) { Text(if (pf.logoPath == null) "Add gym logo" else "Change logo") }
                    }
                    Field(name, { name = it }, "Gym / brand name")
                    Field(owner, { owner = it }, "Owner name")
                    Field(phone, { phone = it }, "Phone", keyboard = KeyboardType.Phone)
                    Field(email, { email = it }, "Email", keyboard = KeyboardType.Email)
                    Field(currency, { currency = it.take(3) }, "Currency symbol")
                    Button(
                        onClick = {
                            vm.launch { vm.repo.saveProfile(pf.copy(name = name.trim(), ownerName = owner.trim(), phone = phone.trim(), email = email.trim(), currency = currency.ifBlank { "₹" })) }
                            Toast.makeText(ctx, "Profile saved", Toast.LENGTH_SHORT).show()
                        },
                        enabled = name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = Pastel.Plum)
                    ) { Text("Save profile") }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { SectionTitle("Locations & plans") }
                IconButton(onClick = { addLoc = true }) { Icon(Icons.Filled.Add, "Add location", tint = Pastel.Plum) }
            }
        }
        items(locations, key = { it.id }) { loc ->
            PastelCard(color = Pastel.Mint.copy(alpha = 0.3f)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(loc.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            if (loc.address.isNotBlank()) Text(loc.address, color = Pastel.Slate)
                        }
                        IconButton(onClick = { editLoc = loc }) { Icon(Icons.Filled.Edit, "Edit location") }
                    }
                    plans.filter { it.locationId == loc.id && !it.archived }.forEach { p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${p.name} · ${p.durationDays} days", Modifier.weight(1f))
                            Text(Calc.money(pf.currency, p.price), fontWeight = FontWeight.SemiBold)
                            IconButton(onClick = { editPlan = p }) { Icon(Icons.Filled.Edit, "Edit plan", tint = Pastel.Slate) }
                        }
                    }
                    TextButton(onClick = { editPlan = Plan(locationId = loc.id, name = "", durationDays = 30, price = 0.0) }) { Text("+ Add plan") }
                }
            }
        }

        item {
            SectionTitle("Reminder message")
            PastelCard(color = Pastel.Peach.copy(alpha = 0.3f)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Placeholders: {name} {plan} {gym} {location} {status} {date} {due}", color = Pastel.Slate)
                    Field(template, { template = it }, "WhatsApp / SMS template", singleLine = false)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { vm.launch { vm.repo.saveProfile(pf.copy(reminderTemplate = template)) } }, colors = ButtonDefaults.buttonColors(containerColor = Pastel.Plum)) { Text("Save") }
                        OutlinedButton(onClick = { template = com.gymnexus.app.data.BusinessProfile.DEFAULT_TEMPLATE }) { Text("Reset") }
                    }
                }
            }
        }

        item {
            SectionTitle("Backup & restore")
            PastelCard(color = Pastel.Sky.copy(alpha = 0.35f)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Data lives on this phone. Back up to Google Drive (choose \"Drive\" in the picker) or any folder. Restore on a new phone to continue.", color = Pastel.Slate)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { backupLauncher.launch("GymNexus_backup_${LocalDate.now()}.json") }, colors = ButtonDefaults.buttonColors(containerColor = Pastel.Plum)) { Text("Back up now") }
                        OutlinedButton(onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }) { Text("Restore") }
                    }
                }
            }
        }

        item {
            PastelCard(color = Pastel.Navy) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Row {
                            Text("Gym", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                            Text("Nexus", color = Pastel.DeepSky, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        }
                        Text("GYM MANAGEMENT · v1.0", color = Pastel.Slate, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Spacer(Modifier.padding(12.dp))
        }
    }

    if (addLoc || editLoc != null) {
        val l = editLoc
        var ln by remember(l) { mutableStateOf(l?.name ?: "") }
        var la by remember(l) { mutableStateOf(l?.address ?: "") }
        var lp by remember(l) { mutableStateOf(l?.phone ?: "") }
        AlertDialog(
            onDismissRequest = { addLoc = false; editLoc = null },
            title = { Text(if (l == null) "New location" else "Edit location") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Field(ln, { ln = it }, "Location name")
                    Field(la, { la = it }, "Address")
                    Field(lp, { lp = it }, "Phone", keyboard = KeyboardType.Phone)
                    if (l == null) Text("Default plans are created – edit prices after saving.", color = Pastel.Slate)
                }
            },
            confirmButton = {
                TextButton(enabled = ln.isNotBlank(), onClick = {
                    vm.launch {
                        if (l == null) vm.selectLocation(vm.repo.addLocation(ln, la, lp))
                        else vm.repo.updateLocation(l.copy(name = ln.trim(), address = la.trim(), phone = lp.trim()))
                    }
                    addLoc = false; editLoc = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { addLoc = false; editLoc = null }) { Text("Cancel") } }
        )
    }

    editPlan?.let { p ->
        var pn by remember(p) { mutableStateOf(p.name) }
        var pd by remember(p) { mutableStateOf(p.durationDays.toString()) }
        var pp by remember(p) { mutableStateOf(if (p.price > 0) "%.0f".format(p.price) else "") }
        AlertDialog(
            onDismissRequest = { editPlan = null },
            title = { Text(if (p.id == 0L) "New plan" else "Edit plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Field(pn, { pn = it }, "Plan name")
                    Field(pd, { pd = it.filter(Char::isDigit) }, "Duration (days)", keyboard = KeyboardType.Number)
                    Field(pp, { pp = it }, "Price", keyboard = KeyboardType.Decimal)
                }
            },
            confirmButton = {
                TextButton(enabled = pn.isNotBlank() && (pd.toIntOrNull() ?: 0) > 0, onClick = {
                    vm.launch { vm.repo.savePlan(p.copy(name = pn.trim(), durationDays = pd.toInt(), price = pp.toDoubleOrNull() ?: 0.0)) }
                    editPlan = null
                }) { Text("Save") }
            },
            dismissButton = {
                Row {
                    if (p.id != 0L) TextButton(onClick = { vm.launch { vm.repo.savePlan(p.copy(archived = true)) }; editPlan = null }) { Text("Archive", color = Pastel.CoralDeep) }
                    TextButton(onClick = { editPlan = null }) { Text("Cancel") }
                }
            }
        )
    }

    confirmRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { confirmRestore = null },
            title = { Text("Restore backup?") },
            text = { Text("This replaces ALL current data on this phone with the backup file.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestore = null
                    scope.launch {
                        val ok = runCatching {
                            val text = withContext(Dispatchers.IO) { ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() } }
                            vm.repo.importJson(text)
                        }.isSuccess
                        Toast.makeText(ctx, if (ok) "Data restored" else "Not a valid GymNexus backup", Toast.LENGTH_LONG).show()
                    }
                }) { Text("Restore", color = Pastel.CoralDeep) }
            },
            dismissButton = { TextButton(onClick = { confirmRestore = null }) { Text("Cancel") } }
        )
    }
}
