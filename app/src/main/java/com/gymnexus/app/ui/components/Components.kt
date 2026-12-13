package com.gymnexus.app.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymnexus.app.R
import com.gymnexus.app.data.MemberStatus
import com.gymnexus.app.ui.theme.Pastel
import com.gymnexus.app.util.Actions

@Composable
fun PastelCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val m = if (onClick != null) modifier.clip(MaterialTheme.shapes.medium).clickable(onClick = onClick) else modifier
    Card(
        modifier = m,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) { Column(Modifier.padding(16.dp)) { content() } }
}

@Composable
fun StatusChip(status: MemberStatus, text: String = Pastel.statusLabel(status)) {
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(Pastel.status(status)).padding(horizontal = 10.dp, vertical = 4.dp)
    ) { Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Pastel.Ink) }
}

@Composable
fun Avatar(name: String, status: MemberStatus, size: Dp = 44.dp) {
    val initials = name.trim().split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
    Box(
        Modifier.size(size).clip(CircleShape).background(Pastel.status(status).copy(alpha = 0.8f)),
        contentAlignment = Alignment.Center
    ) { Text(initials.ifEmpty { "?" }, fontWeight = FontWeight.Bold, color = Pastel.Ink) }
}

/** Business logo if set, else the GymNexus mark. */
@Composable
fun BusinessLogo(path: String?, size: Dp = 40.dp) {
    val bmp = remember(path) { Actions.logoFile(path)?.let { BitmapFactory.decodeFile(it.absolutePath)?.asImageBitmap() } }
    if (bmp != null) {
        Image(bmp, null, Modifier.size(size).clip(RoundedCornerShape(size / 4)), contentScale = ContentScale.Crop)
    } else {
        Box(Modifier.size(size).clip(RoundedCornerShape(size / 4)).background(Pastel.Navy), contentAlignment = Alignment.Center) {
            Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(size * 1.5f))
        }
    }
}

@Composable
fun StatTile(
    label: String, value: Int, color: Color, icon: ImageVector, modifier: Modifier = Modifier,
    prefix: String = "", onClick: (() -> Unit)? = null
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val anim by animateFloatAsState(if (started) value.toFloat() else 0f, tween(900), label = "count")
    PastelCard(modifier, color = color, onClick = onClick) {
        Column {
            Icon(icon, null, tint = Pastel.Ink.copy(alpha = 0.75f))
            Spacer(Modifier.height(8.dp))
            Text(prefix + "%,d".format(anim.toInt()), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Pastel.Ink)
            Text(label, fontSize = 13.sp, color = Pastel.Ink.copy(alpha = 0.7f))
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, subtitle: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(96.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(Pastel.Lavender, Pastel.Mint))),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, Modifier.size(44.dp), tint = Pastel.Plum) }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
fun BarChart(values: List<Pair<String, Double>>, modifier: Modifier = Modifier) {
    val max = (values.maxOfOrNull { it.second } ?: 0.0).coerceAtLeast(1.0)
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val f by animateFloatAsState(if (started) 1f else 0f, tween(900), label = "bars")
    val colors = listOf(Pastel.Lavender, Pastel.Mint, Pastel.Peach, Pastel.Sky, Pastel.Coral, Pastel.Butter)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val n = values.size.coerceAtLeast(1)
            val slot = size.width / n
            val bw = slot * 0.55f
            values.forEachIndexed { i, (_, v) ->
                val h = (v / max).toFloat() * size.height * f
                drawRoundRect(
                    colors[i % colors.size], Offset(i * slot + (slot - bw) / 2, size.height - h), Size(bw, h),
                    CornerRadius(14f, 14f)
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            values.forEach { Text(it.first, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
fun Field(
    value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier.fillMaxWidth(),
    keyboard: KeyboardType = KeyboardType.Text, singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, modifier = modifier,
        singleLine = singleLine, shape = MaterialTheme.shapes.small,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard)
    )
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
        color = Pastel.Plum, modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}
