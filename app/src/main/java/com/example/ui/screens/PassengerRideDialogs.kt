package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.IntentUtils
import com.example.data.PassengerSession
import com.example.data.PromoBanner
import com.example.data.Trip
import com.example.ui.components.DarkTextField
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.StarRatingSelector
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.OnGold
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TaxiCyan
import com.example.ui.theme.TaxiGold
import com.example.ui.theme.TaxiGreen
import com.example.ui.theme.TaxiRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhatsAppGreen

@Composable
fun RateDriverDialog(
    trip: Trip,
    onSubmit: (stars: Int, comment: String) -> Unit,
    onDismiss: () -> Unit
) {
    var stars by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    val labels = mapOf(
        1 to "Muy Malo",
        2 to "Malo",
        3 to "Regular",
        4 to "Bueno",
        5 to "Excelente"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CardSurface,
            border = BorderStroke(1.5.dp, TaxiCyan)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "¡Llegaste a tu destino!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TaxiGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    "¿Qué tal fue tu viaje con ${trip.conductorNombre.ifBlank { "el conductor" }}?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                StarRatingSelector(selectedStars = stars, onSelect = { stars = it })
                Text(
                    labels[stars].orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = TaxiGold
                )
                DarkTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = "Comentario opcional",
                    placeholder = "Escribe sobre el conductor...",
                    singleLine = false,
                    maxLines = 3
                )
                PrimaryGoldButton(
                    text = "ENVIAR CALIFICACIÓN",
                    onClick = { onSubmit(stars, comment) },
                    testTag = "submit_driver_rating"
                )
            }
        }
    }
}

@Composable
fun TripCompletedSummaryDialog(
    trip: Trip,
    onNewTrip: () -> Unit
) {
    val totalText = if (trip.precioNumerico > 0.0) {
        IntentUtils.formatMoney(trip.precioNumerico)
    } else trip.precio

    Dialog(onDismissRequest = onNewTrip) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CardSurface,
            border = BorderStroke(1.5.dp, TaxiGreen)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = TaxiGreen,
                    modifier = Modifier.height(54.dp)
                )
                Text(
                    "Viaje Finalizado",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TaxiGreen
                )
                Text(
                    "Gracias por viajar con Click & Go Taxi",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ElevatedSurface,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Text(
                        "Total: $totalText",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TaxiGold
                    )
                }
                PrimaryGoldButton(text = "NUEVO VIAJE", onClick = onNewTrip)
            }
        }
    }
}

@Composable
fun SupportComplaintDialog(
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var message by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Servicio al Cliente", color = TaxiRed) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "¿Tuviste algún problema con el conductor o el viaje?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                DarkTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = "Tu reporte",
                    placeholder = "Describe lo sucedido...",
                    singleLine = false,
                    maxLines = 4
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (message.isNotBlank()) onSubmit(message) },
                colors = ButtonDefaults.buttonColors(containerColor = TaxiRed)
            ) {
                Text("ENVIAR REPORTE", color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}

@Composable
fun PromoBannerDetailDialog(
    banner: PromoBanner,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, SubtleBorder)
        ) {
            Column {
                Box {
                    AsyncImage(
                        model = banner.img,
                        contentDescription = banner.titulo,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.65f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cerrar",
                                tint = TextPrimary,
                                modifier = Modifier.padding(6.dp)
                            )
                        }
                    }
                    Surface(
                        color = TaxiGold,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = banner.badge,
                            color = OnGold,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(banner.titulo, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(banner.promo, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Button(
                        onClick = { IntentUtils.openUrl(context, banner.whatsapp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen)
                    ) {
                        Text("Pedir por WhatsApp", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { IntentUtils.openUrl(context, banner.instagram) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD62976))
                        ) {
                            Text("Instagram", color = TextPrimary, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                IntentUtils.shareText(
                                    context,
                                    banner.titulo,
                                    "${banner.titulo}: ${banner.promo}\n${banner.whatsapp}"
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElevatedSurface)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = TextPrimary)
                            Spacer(Modifier.height(0.dp))
                            Text(" Compartir", color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditPassengerProfileDialog(
    session: PassengerSession,
    initialEmail: String,
    onSave: (nombre: String, newTel: String, email: String) -> Unit,
    onDismiss: () -> Unit
) {
    var nombre by remember { mutableStateOf(session.nombre) }
    var tel by remember { mutableStateOf(session.telefono) }
    var email by remember { mutableStateOf(initialEmail) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Editar mis datos", color = TaxiCyan) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DarkTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = "Nombre"
                )
                DarkTextField(
                    value = tel,
                    onValueChange = { tel = it },
                    label = "Celular / WhatsApp",
                    keyboardType = KeyboardType.Phone
                )
                DarkTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = "Correo electrónico",
                    keyboardType = KeyboardType.Email
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val clean = IntentUtils.normalizePanamaPhone(tel)
                    if (nombre.isNotBlank() && clean.length >= 8) {
                        onSave(nombre, clean, email)
                    }
                }
            ) {
                Text("GUARDAR", color = TaxiGold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}
