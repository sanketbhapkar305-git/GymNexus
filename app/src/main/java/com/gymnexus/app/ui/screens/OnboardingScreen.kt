package com.gymnexus.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymnexus.app.R
import com.gymnexus.app.data.BusinessProfile
import com.gymnexus.app.ui.AppViewModel
import com.gymnexus.app.ui.components.BusinessLogo
import com.gymnexus.app.ui.components.Field
import com.gymnexus.app.ui.components.PastelCard
import com.gymnexus.app.ui.theme.Pastel
import com.gymnexus.app.util.Actions

/** 3 steps: Welcome → Business profile (name + logo) → First location. */
@Composable
fun OnboardingScreen(vm: AppViewModel) {
    val ctx = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var gym by remember { mutableStateOf("") }
    var owner by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("₹") }
    var logo by remember { mutableStateOf<String?>(null) }
    var locName by remember { mutableStateOf("") }
    var locAddr by remember { mutableStateOf("") }
    var locPhone by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) logo = Actions.saveLogo(ctx, uri)
    }

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Pastel.Lavender.copy(alpha = 0.55f), Pastel.Mint.copy(alpha = 0.35f), MaterialTheme.colorScheme.background)))
            .statusBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(96.dp).clip(RoundedCornerShape(24.dp)).background(Pastel.Navy), contentAlignment = Alignment.Center) {
            Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(144.dp))
        }
        Spacer(Modifier.height(16.dp))
        Row {
            Text("Gym", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Pastel.Navy)
            Text("Nexus", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Pastel.DeepSky)
        }
        Text("All your gyms, one connected hub", color = Pastel.Slate)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { i ->
                Box(Modifier.size(if (i == step) 22.dp else 8.dp, 8.dp).clip(RoundedCornerShape(50))
                    .background(if (i <= step) Pastel.Plum else Pastel.Lavender))
            }
        }
        Spacer(Modifier.height(24.dp))

        PastelCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (step) {
                    0 -> {
                        Text("Welcome 👋", style = MaterialTheme.typography.titleLarge)
                        Text("Manage members, memberships and dues across all your gym locations. Data stays on your phone — back it up to Google Drive anytime.")
                        Button(onClick = { step = 1 }, Modifier.fillMaxWidth()) { Text("Get started") }
                    }
                    1 -> {
                        Text("Business profile", style = MaterialTheme.typography.titleLarge)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BusinessLogo(logo, 64.dp)
                            Spacer(Modifier.size(16.dp))
                            OutlinedButton(onClick = {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }) { Text(if (logo == null) "Add gym logo" else "Change logo") }
                        }
                        Field(gym, { gym = it }, "Gym / business name *")
                        Field(owner, { owner = it }, "Owner name")
                        Field(phone, { phone = it }, "Business phone", keyboard = KeyboardType.Phone)
                        Field(currency, { currency = it.take(3) }, "Currency symbol")
                        Button(onClick = { step = 2 }, enabled = gym.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Next") }
                    }
                    else -> {
                        Text("First location", style = MaterialTheme.typography.titleLarge)
                        Text("You can add more branches later in Settings. Each location keeps its own members, plans and dues.", color = Pastel.Slate)
                        Field(locName, { locName = it }, "Location name * (e.g. Downtown)")
                        Field(locAddr, { locAddr = it }, "Address", singleLine = false)
                        Field(locPhone, { locPhone = it }, "Location phone", keyboard = KeyboardType.Phone)
                        Button(
                            onClick = {
                                vm.completeOnboarding(
                                    BusinessProfile(name = gym.trim(), ownerName = owner.trim(), phone = phone.trim(), logoPath = logo, currency = currency.ifBlank { "₹" }),
                                    locName, locAddr, locPhone
                                )
                            },
                            enabled = locName.isNotBlank(), modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Pastel.Plum)
                        ) { Text("Finish setup") }
                        OutlinedButton(onClick = { step = 1 }, Modifier.fillMaxWidth()) { Text("Back") }
                    }
                }
            }
        }
    }
}
