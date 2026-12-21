package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Comment
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AdminSession
import com.example.data.Driver
import com.example.data.FirebaseRtdbClient
import com.example.data.IntentUtils
import com.example.data.Passenger
import com.example.data.SessionManager
import com.example.data.Trip
import com.example.ui.components.BrandTopBar
import com.example.ui.components.DarkCard
import com.example.ui.components.DarkTextField
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AlertBannerBg
import com.example.ui.theme.BlueInfo
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DangerTintBg
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnGold
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TaxiCyan
import com.example.ui.theme.TaxiGold
import com.example.ui.theme.TaxiGreen
import com.example.ui.theme.TaxiPurple
import com.example.ui.theme.TaxiRed
import com.example.ui.theme.TaxiRedSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun AdminPanelScreen(
    client: FirebaseRtdbClient,
    sessionManager: SessionManager,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    var adminSession by remember { mutableStateOf(sessionManager.getAdminSession()) }

    if (adminSession == null) {
        AdminLoginView(
            client = client,
            onBack = onBack,
            onLoginSuccess = { s ->
                sessionManager.saveAdminSession(s)
                adminSession = s
            }
        )
        return
    }

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var drivers by remember { mutableStateOf<List<Driver>>(emptyList()) }
    var passengers by remember { mutableStateOf<List<Passenger>>(emptyList()) }
    var trips by remember { mutableStateOf<List<Trip>>(emptyList()) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshKey) {
        try {
            drivers = client.getAllDrivers()
            passengers = client.getAllPassengers()
            trips = client.getAllTrips()
        } catch (_: Exception) {
            Toast.makeText(context, "Error cargando datos de Firebase", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BrandTopBar(
            title = "Admin Click & Go",
            subtitle = "Hola, ${adminSession?.nombre.orEmpty()}",
            onBack = onBack,
            trailing = {
                IconButton(onClick = { refreshKey++ }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar", tint = TaxiCyan)
                }
                IconButton(onClick = {
                    sessionManager.clearAdminSession()
                    adminSession = null
                }) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Cerrar sesión", tint = TextSecondary)
                }
            }
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = CardSurface,
            contentColor = TaxiCyan
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Conductores (${drivers.size})", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Pasajeros (${passengers.size})", fontWeight = FontWeight.Bold) }
            )
        }

        if (selectedTab == 0) {
            AdminDriversTab(
                drivers = drivers,
                trips = trips,
                adminUser = adminSession?.user.orEmpty(),
                client = client,
                onRefresh = { refreshKey++ }
            )
        } else {
            AdminPassengersTab(
                passengers = passengers,
                client = client,
                onRefresh = { refreshKey++ }
            )
        }
    }
}

@Composable
private fun AdminLoginView(
    client: FirebaseRtdbClient,
    onBack: () -> Unit,
    onLoginSuccess: (AdminSession) -> Unit
) {
    val scope = rememberCoroutineScope()
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BrandTopBar(title = "Admin Click & Go", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DarkCard(
                modifier = Modifier.widthIn(max = 420.dp),
                contentPadding = PaddingValues(22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Acceso Autorizado", style = MaterialTheme.typography.headlineMedium, color = TaxiCyan)
                    DarkTextField(
                        value = user,
                        onValueChange = { user = it; errorMsg = null },
                        label = "Usuario",
                        leadingIcon = Icons.Rounded.Person,
                        testTag = "admin_login_user"
                    )
                    DarkTextField(
                        value = pass,
                        onValueChange = { pass = it; errorMsg = null },
                        label = "Contraseña",
                        isPassword = true,
                        leadingIcon = Icons.Rounded.Lock,
                        testTag = "admin_login_pass"
                    )
                    if (errorMsg != null) {
                        Text(errorMsg.orEmpty(), color = TaxiRedSoft, style = MaterialTheme.typography.bodyMedium)
                    }
                    PrimaryGoldButton(
                        text = "ENTRAR",
                        loading = loading,
                        testTag = "admin_login_submit",
                        onClick = {
                            if (user.isBlank() || pass.isBlank()) {
                                errorMsg = "Completa usuario y contraseña"
                                return@PrimaryGoldButton
                            }
                            loading = true
                            scope.launch {
                                try {
                                    val session = client.loginAdmin(user, pass)
                                    if (session != null) onLoginSuccess(session)
                                    else errorMsg = "Usuario o contraseña incorrectos"
                                } catch (_: Exception) {
                                    errorMsg = "Error de conexión con la base de datos"
                                } finally {
                                    loading = false
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminDriversTab(
    drivers: List<Driver>,
    trips: List<Trip>,
    adminUser: String,
    client: FirebaseRtdbClient,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("todos") }
    var stuckPhone by remember { mutableStateOf("") }
    var commentsDriver by remember { mutableStateOf<Driver?>(null) }
    var confirmMassBlock by remember { mutableStateOf(false) }
    var confirmTotalReset by remember { mutableStateOf(false) }

    val filtered = drivers.filter { d ->
        val matchesStatus = filter == "todos" || d.estado == filter
        val q = query.trim().lowercase()
        val matchesQuery = q.isEmpty() ||
            d.nombre.lowercase().contains(q) ||
            d.telefono.contains(q) ||
            d.email.lowercase().contains(q)
        matchesStatus && matchesQuery
    }

    val activeStates = listOf("pendiente", "buscando", "conductor_asignado", "asignado", "en_camino", "llegando", "en_curso")
    val stuckMatches = if (stuckPhone.filter { it.isDigit() }.length >= 7) {
        val clean = stuckPhone.filter { it.isDigit() }
        trips.filter { t ->
            val tPhone = t.telefono.filter { it.isDigit() }
            t.estado in activeStates && (tPhone == clean || tPhone.endsWith(clean) || clean.endsWith(tPhone))
        }
    } else emptyList()
    val pendingTrips = trips.filter { it.estado == "pendiente" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick System Actions
        Button(
            onClick = { confirmMassBlock = true },
            colors = ButtonDefaults.buttonColors(containerColor = TaxiPurple),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("BLOQUEO GENERAL (Cuota B/. 2.00)", color = TextPrimary, fontWeight = FontWeight.Bold)
        }
        Button(
            onClick = { confirmTotalReset = true },
            colors = ButtonDefaults.buttonColors(containerColor = ElevatedSurface),
            border = BorderStroke(1.dp, SubtleBorder),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("RESETEO TOTAL (Borrar Deudas y Viajes)", color = TextPrimary, fontWeight = FontWeight.Bold)
        }

        // Stuck Trip Reset Box
        DarkCard(borderColor = TaxiRed, containerColor = AlertBannerBg) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "🆘 Resetear viaje colgado del cliente",
                    style = MaterialTheme.typography.titleMedium,
                    color = TaxiRedSoft
                )
                DarkTextField(
                    value = stuckPhone,
                    onValueChange = { stuckPhone = it },
                    label = "Celular del cliente",
                    placeholder = "Ej: 67604007",
                    keyboardType = KeyboardType.Phone,
                    leadingIcon = Icons.Rounded.Search
                )
                val listToShow = if (stuckMatches.isNotEmpty()) stuckMatches else pendingTrips
                if (listToShow.isEmpty()) {
                    Text("No hay viajes pendientes/colgados ahora mismo.", style = MaterialTheme.typography.bodyMedium, color = TaxiGreen)
                } else {
                    listToShow.forEach { t ->
                        Surface(
                            color = CardSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, SubtleBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${t.pasajeroNombre} (${t.telefono}) • ${t.estado}", color = TaxiGold, style = MaterialTheme.typography.labelLarge)
                                Text("${t.origen} → ${t.destino}", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                                Button(
                                    onClick = {
                                        scope.launch {
                                            try {
                                                client.adminResetTrip(t.id, t.conductorCel, adminUser)
                                                Toast.makeText(context, "Viaje reseteado y conductor liberado", Toast.LENGTH_SHORT).show()
                                                onRefresh()
                                            } catch (_: Exception) {
                                                Toast.makeText(context, "Error reseteando", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TaxiRed),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("RESETEAR ESTE VIAJE", color = TextPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Search & Filter
        DarkTextField(
            value = query,
            onValueChange = { query = it },
            label = "Buscar conductor",
            placeholder = "Teléfono, correo o nombre",
            leadingIcon = Icons.Rounded.Search
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("todos" to "Todos", "pendiente" to "Pendientes", "activo" to "Activos", "bloqueado" to "Bloqueados").forEach { (id, label) ->
                FilterChip(
                    selected = filter == id,
                    onClick = { filter = id },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = when (id) {
                            "pendiente" -> TaxiGold
                            "activo" -> TaxiGreen
                            "bloqueado" -> TaxiRed
                            else -> TextPrimary
                        },
                        selectedLabelColor = if (id == "activo" || id == "bloqueado") TextPrimary else ObsidianBg
                    )
                )
            }
        }
        Text("${filtered.size} conductores • ${drivers.size} total", style = MaterialTheme.typography.labelSmall, color = TextMuted)

        // Driver Cards
        filtered.forEach { d ->
            DarkCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(d.nombre, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("📱 ${d.telefono} • ${d.email.ifBlank { "Sin correo" }}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        StatusBadge(
                            text = d.estado.uppercase(),
                            color = when (d.estado) {
                                "activo" -> TaxiGreen
                                "pendiente" -> TaxiGold
                                else -> TaxiRed
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Deuda: ${IntentUtils.formatMoney(d.deuda)}",
                            color = if (d.deuda > 0.0) TaxiRedSoft else TaxiGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Text(d.textoRating, color = TaxiGold, style = MaterialTheme.typography.labelMedium)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (d.estado == "activo") {
                            Button(
                                onClick = { scope.launch { client.setDriverStatus(d.telefono, "bloqueado"); onRefresh() } },
                                colors = ButtonDefaults.buttonColors(containerColor = TaxiRed),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Block, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Bloquear")
                            }
                        } else {
                            Button(
                                onClick = { scope.launch { client.setDriverStatus(d.telefono, "activo"); onRefresh() } },
                                colors = ButtonDefaults.buttonColors(containerColor = TaxiGreen),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Activar")
                            }
                        }
                        Button(
                            onClick = { scope.launch { client.markDriverPaid(d.telefono); onRefresh() } },
                            colors = ButtonDefaults.buttonColors(containerColor = BlueInfo),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Paid, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Pagó")
                        }
                        Button(
                            onClick = { commentsDriver = d },
                            colors = ButtonDefaults.buttonColors(containerColor = ElevatedSurface),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Comment, contentDescription = "Comentarios", tint = TaxiCyan)
                        }
                        Button(
                            onClick = { scope.launch { client.deleteDriver(d.telefono); onRefresh() } },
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

    if (commentsDriver != null) {
        val cd = commentsDriver!!
        AlertDialog(
            onDismissRequest = { commentsDriver = null },
            containerColor = CardSurface,
            title = { Text("Comentarios de ${cd.nombre}", color = TaxiCyan) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (cd.calificaciones.isEmpty()) {
                        Text("No hay comentarios aún.", color = TextMuted)
                    } else {
                        cd.calificaciones.forEach { c ->
                            Surface(color = ElevatedSurface, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("${c.estrellas.toInt()} ★ • ${c.pasajero}", color = TaxiGold, fontWeight = FontWeight.Bold)
                                    Text(c.comentario, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        client.clearDriverCommentTexts(cd.telefono)
                        commentsDriver = null
                        onRefresh()
                    }
                }) { Text("Borrar solo textos", color = TaxiRedSoft) }
            },
            dismissButton = {
                TextButton(onClick = { commentsDriver = null }) { Text("Cerrar", color = TextSecondary) }
            }
        )
    }

    if (confirmMassBlock) {
        AlertDialog(
            onDismissRequest = { confirmMassBlock = false },
            containerColor = CardSurface,
            title = { Text("Bloqueo General", color = TaxiGold) },
            text = { Text("¿Forzar bloqueo masivo con cuota de B/. 2.00 a todos los conductores activos?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmMassBlock = false
                        scope.launch {
                            client.massBlockDriversDailyQuota()
                            Toast.makeText(context, "Conductores bloqueados con cuota B/. 2.00", Toast.LENGTH_SHORT).show()
                            onRefresh()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TaxiPurple)
                ) { Text("CONFIRMAR") }
            },
            dismissButton = { TextButton(onClick = { confirmMassBlock = false }) { Text("Cancelar") } }
        )
    }

    if (confirmTotalReset) {
        AlertDialog(
            onDismissRequest = { confirmTotalReset = false },
            containerColor = CardSurface,
            title = { Text("Reseteo Total", color = TaxiRedSoft) },
            text = { Text("Se borrarán todos los viajes y se perdonarán las deudas a B/. 0.00. ¿Continuar?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmTotalReset = false
                        scope.launch {
                            client.totalSystemReset()
                            Toast.makeText(context, "Sistema limpio.", Toast.LENGTH_SHORT).show()
                            onRefresh()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TaxiRed)
                ) { Text("RESETEAR") }
            },
            dismissButton = { TextButton(onClick = { confirmTotalReset = false }) { Text("Cancelar") } }
        )
    }
}
