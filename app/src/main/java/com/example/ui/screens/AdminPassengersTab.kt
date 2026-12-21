package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.FirebaseRtdbClient
import com.example.data.IntentUtils
import com.example.data.Passenger
import com.example.ui.components.DarkCard
import com.example.ui.components.DarkTextField
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DangerTintBg
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TaxiGold
import com.example.ui.theme.TaxiGreen
import com.example.ui.theme.TaxiRed
import com.example.ui.theme.TaxiRedSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhatsAppGreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPassengersTab(
    passengers: List<Passenger>,
    client: FirebaseRtdbClient,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("todos") }
    var zoomedImageUrl by remember { mutableStateOf<String?>(null) }

    val filtered = passengers.filter { p ->
        val matchesStatus = filter == "todos" || p.estado == filter
        val q = query.trim().lowercase()
        val matchesQuery = q.isEmpty() ||
            p.nombre.lowercase().contains(q) ||
            p.telefono.contains(q) ||
            p.email.lowercase().contains(q)
        matchesStatus && matchesQuery
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DarkTextField(
            value = query,
            onValueChange = { query = it },
            label = "Buscar pasajero",
            placeholder = "Teléfono, correo o nombre",
            leadingIcon = Icons.Rounded.Search
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("todos" to "Todos", "pendiente" to "Pendientes", "activo" to "Activos", "aprobado" to "Aprobados", "bloqueado" to "Bloqueados").forEach { (id, label) ->
                FilterChip(
                    selected = filter == id,
                    onClick = { filter = id },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = when (id) {
                            "pendiente" -> TaxiGold
                            "activo", "aprobado" -> TaxiGreen
                            "bloqueado" -> TaxiRed
                            else -> TextPrimary
                        },
                        selectedLabelColor = if (id == "activo" || id == "aprobado" || id == "bloqueado") TextPrimary else ObsidianBg
                    )
                )
            }
        }
        Text("${filtered.size} pasajeros • ${passengers.size} total", style = MaterialTheme.typography.labelSmall, color = TextMuted)

        filtered.forEach { p ->
            DarkCard(borderColor = if (p.estado == "pendiente") TaxiGold else SubtleBorder) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.nombre.ifBlank { "Sin nombre" }, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("📱 ${p.telefono}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("✉️ ${p.email.ifBlank { "—" }} • Cédula: ${p.cedula.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        StatusBadge(
                            text = p.estado.uppercase(),
                            color = when (p.estado) {
                                "activo", "aprobado" -> TaxiGreen
                                "pendiente" -> TaxiGold
                                else -> TaxiRed
                            }
                        )
                    }

                    // 3 verification photo thumbnails
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PhotoThumb(p.fotoPasajero, "Cara", Modifier.weight(1f)) { zoomedImageUrl = it }
                        PhotoThumb(p.fotoCedula, "Cédula", Modifier.weight(1f)) { zoomedImageUrl = it }
                        PhotoThumb(p.fotoSelfieCedula, "Selfie+Céd", Modifier.weight(1f)) { zoomedImageUrl = it }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (p.estado == "pendiente" || p.estado == "bloqueado") {
                            Button(
                                onClick = {
                                    scope.launch {
                                        client.setPassengerStatus(p.telefono, "activo")
                                        IntentUtils.openWhatsApp(
                                            context,
                                            p.telefono,
                                            "Hola ${p.nombre}, tu cuenta en *Click & Go Taxi* fue *APROBADA*. ✅\n\nYa puedes iniciar sesión y pedir taxis.\n\n¡Bienvenido!"
                                        )
                                        onRefresh()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TaxiGreen),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Aprobar + WA")
                            }
                        }
                        if (p.estado != "bloqueado") {
                            Button(
                                onClick = {
                                    scope.launch {
                                        client.setPassengerStatus(p.telefono, "bloqueado")
                                        onRefresh()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TaxiRed),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Block, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Bloquear")
                            }
                        }
                        Button(
                            onClick = {
                                IntentUtils.openWhatsApp(
                                    context,
                                    p.telefono,
                                    "Hola ${p.nombre}, te contactamos desde Click & Go Taxi."
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("WhatsApp", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { scope.launch { client.deletePassenger(p.telefono); onRefresh() } },
                            colors = ButtonDefaults.buttonColors(containerColor = DangerTintBg),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar", tint = TaxiRedSoft)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (zoomedImageUrl != null) {
        Dialog(onDismissRequest = { zoomedImageUrl = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black)
            ) {
                AsyncImage(
                    model = zoomedImageUrl,
                    contentDescription = "Foto ampliada",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                )
                IconButton(
                    onClick = { zoomedImageUrl = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun PhotoThumb(
    url: String,
    label: String,
    modifier: Modifier = Modifier,
    onZoom: (String) -> Unit
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ElevatedSurface)
                .clickable(enabled = url.isNotBlank()) { onZoom(url) },
            contentAlignment = Alignment.Center
        ) {
            if (url.isNotBlank()) {
                AsyncImage(
                    model = url,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text("Sin foto", style = MaterialTheme.typography.labelSmall, color = TextMuted, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
