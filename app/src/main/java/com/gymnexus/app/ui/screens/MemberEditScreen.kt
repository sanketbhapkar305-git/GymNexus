package com.gymnexus.app.ui.screens

import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymnexus.app.data.Dates
import com.gymnexus.app.data.Member
import com.gymnexus.app.ui.AppViewModel
import com.gymnexus.app.ui.components.Field
import com.gymnexus.app.ui.components.SectionTitle
import com.gymnexus.app.ui.theme.Pastel
import kotlinx.coroutines.flow.first

@Composable
fun MemberEditScreen(vm: AppViewModel, id: Long?, onDone: (Long) -> Unit) {
    val ctx = LocalContext.current
    val locationId by vm.scopedLocation.collectAsStateWithLifecycle()
    var existing by remember { mutableStateOf<Member?>(null) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var altPhone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var emergencyName by remember { mutableStateOf("") }
    var emergencyPhone by remember { mutableStateOf("") }
    var health by remember { mutableStateOf("") }

    LaunchedEffect(id) {
        if (id != null) vm.repo.member(id).first()?.let { m ->
            existing = m; name = m.name; phone = m.phone; altPhone = m.altPhone; email = m.email
            address = m.address; gender = m.gender; emergencyName = m.emergencyName
            emergencyPhone = m.emergencyPhone; health = m.healthNotes
        }
    }

    val pickContact = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val uri: Uri = res.data?.data ?: return@rememberLauncherForActivityResult
        runCatching {
            ctx.contentResolver.query(
                uri,
                arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
                null, null, null
            )?.use { c ->
                if (c.moveToFirst()) {
                    name = c.getString(0) ?: name
                    phone = c.getString(1)?.filter { ch -> ch.isDigit() || ch == '+' } ?: phone
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (id == null) OutlinedButton(onClick = { pickContact.launch(android.content.Intent(android.content.Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)) }, Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Contacts, null); Text("  Pick from phone contacts")
        }
        SectionTitle("Contact details")
        Field(name, { name = it }, "Full name *")
        Field(phone, { phone = it }, "Mobile (WhatsApp) *", keyboard = KeyboardType.Phone)
        Field(altPhone, { altPhone = it }, "Alternate phone", keyboard = KeyboardType.Phone)
        Field(email, { email = it }, "Email", keyboard = KeyboardType.Email)
        Field(address, { address = it }, "Address", singleLine = false)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Male", "Female", "Other").forEach { g ->
                FilterChip(gender == g, { gender = if (gender == g) "" else g }, { Text(g) })
            }
        }
        SectionTitle("Emergency & health")
        Field(emergencyName, { emergencyName = it }, "Emergency contact name")
        Field(emergencyPhone, { emergencyPhone = it }, "Emergency contact phone", keyboard = KeyboardType.Phone)
        Field(health, { health = it }, "Health notes (injuries, conditions)", singleLine = false)

        Button(
            onClick = {
                val base = existing ?: Member(locationId = locationId ?: return@Button, name = "", phone = "", joinEpochDay = Dates.today())
                vm.saveMember(
                    base.copy(
                        name = name.trim(), phone = phone.trim(), altPhone = altPhone.trim(), email = email.trim(),
                        address = address.trim(), gender = gender, emergencyName = emergencyName.trim(),
                        emergencyPhone = emergencyPhone.trim(), healthNotes = health.trim()
                    ), onDone
                )
            },
            enabled = name.isNotBlank() && phone.isNotBlank() && (existing != null || locationId != null),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Pastel.Plum)
        ) { Text(if (id == null) "Save member" else "Save changes") }
    }
}
