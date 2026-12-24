package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DailyReport
import com.example.data.DriverSession
import com.example.data.FirebaseRtdbClient
import com.example.data.GlobalNotice
import com.example.data.IntentUtils
import com.example.data.PassengerVerificationInfo
import com.example.data.SessionManager
import com.example.data.TaxiAudioManager
import com.example.data.Trip
import com.example.notifications.DriverAvailabilityService
import com.example.notifications.TripNotificationHelper
import com.example.ui.components.AvatarImage
import com.example.ui.components.BrandTopBar
import com.example.ui.components.DarkCard
import com.example.ui.components.DarkTextField
import com.example.ui.components.GlobalNoticeBanner
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BlueInfo
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DangerTintBg
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SuccessTintBg
import com.example.ui.theme.TaxiCyan
import com.example.ui.theme.TaxiGold
import com.example.ui.theme.TaxiGreen
import com.example.ui.theme.TaxiRed
import com.example.ui.theme.TaxiRedSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhatsAppGreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DriverPanelScreen(
    client: FirebaseRtdbClient,
    sessionManager: SessionManager,
    audioManager: TaxiAudioManager,
    initialSession: DriverSession,
    onBack: () -> Unit,
    onLogout: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var session by remember { mutableStateOf(initialSession) }
    var adminEstado by remember { mutableStateOf("pendiente") }
    var isOnline by remember { mutableStateOf(sessionManager.isDriverOnlinePreference()) }
    var driverEnServicio by remember { mutableStateOf(false) }
    val heartbeatRunning by DriverAvailabilityService.heartbeatRunning.collectAsStateWithLifecycle()
    val enServicioSynced by DriverAvailabilityService.enServicioSynced.collectAsStateWithLifecycle()
    var batteryExempt by remember {
        mutableStateOf(DriverAvailabilityService.isIgnoringBatteryOptimizations(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var todayEarnings by remember { mutableDoubleStateOf(0.0) }
    var blockedPassengers by remember { mutableStateOf<Set<String>>(emptySet()) }
    var globalNotice by remember { mutableStateOf<GlobalNotice?>(null) }
    var historyReports by remember { mutableStateOf<List<DailyReport>>(emptyList()) }

    var activeTrip by remember { mutableStateOf<Trip?>(null) }
    var pendingTrips by remember { mutableStateOf<List<Trip>>(emptyList()) }
    val knownPendingIds = remember { mutableStateSetOf<String>() }
    val rejectedIds = remember { mutableStateSetOf<String>() }
    val verifications = remember { mutableStateMapOf<String, PassengerVerificationInfo>() }

    var nowTickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showEditDialog by remember { mutableStateOf(false) }
    var tripToFinish by remember { mutableStateOf<Trip?>(null) }
    var firstLoadDone by remember { mutableStateOf(false) }
    var notifStatusOk by remember { mutableStateOf(false) }
    var notifStatusText by remember { mutableStateOf("Activando notificaciones push...") }

    val registerFcmToken: () -> Unit = {
        TripNotificationHelper.fetchAndSaveDriverFcmToken(
            context = context,
            client = client,
            driverTel = session.telefono
        ) { ok, msg ->
            notifStatusOk = ok
            notifStatusText = msg
        }
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            registerFcmToken()
            if (isOnline && adminEstado == "activo") {
                DriverAvailabilityService.start(context, session.telefono)
            }
        } else {
            notifStatusOk = false
            notifStatusText = "Permiso de notificaciones denegado. Toca ACTIVAR para ver el estado disponible."
        }
    }

    DisposableEffect(lifecycleOwner, isOnline, adminEstado, session.telefono) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                batteryExempt = DriverAvailabilityService.isIgnoringBatteryOptimizations(context)
                if (isOnline && adminEstado == "activo") {
                    DriverAvailabilityService.start(context, session.telefono)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Request notification permission & save native FCM token when driver enters panel
    LaunchedEffect(session.telefono) {
        TripNotificationHelper.ensureNotificationChannel(context)
        DriverAvailabilityService.ensureChannel(context)
        if (TripNotificationHelper.hasNotificationPermission(context)) {
            registerFcmToken()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            registerFcmToken()
        }
    }

    // Initial load: driver status, midnight earnings reset, 6-day history, notice
    LaunchedEffect(session.telefono) {
        try {
            globalNotice = client.fetchGlobalNotice()
            val drv = client.getDriver(session.telefono)
            if (drv != null) {
                adminEstado = drv.estado
                blockedPassengers = drv.pasajerosBloqueados
                todayEarnings = client.checkAndResetDriverDailyEarnings(drv)
                session = session.copy(
                    nombre = drv.nombre,
                    email = drv.email,
                    vehiculo = drv.vehiculo,
                    color = drv.color,
                    placa = drv.placa
                )
                sessionManager.saveDriverSession(session)
                driverEnServicio = drv.enServicio
                if (drv.estado == "activo") {
                    val shouldBeOnline = drv.enServicio || sessionManager.isDriverOnlinePreference()
                    isOnline = shouldBeOnline
                    if (shouldBeOnline) {
                        sessionManager.setDriverAvailabilityActive(session.telefono)
                        DriverAvailabilityService.start(context, session.telefono)
                    }
                } else {
                    isOnline = false
                }
            }
            historyReports = client.getDriverLast6DaysReports(session.telefono)
        } catch (_: Exception) {
        }
    }

    // Heartbeat runs exclusively inside DriverAvailabilityService (foreground service).

    // Poll trips & driver state every 3s
    LaunchedEffect(session.telefono, isOnline, adminEstado) {
        while (true) {
            try {
                val drv = client.getDriver(session.telefono)
                if (drv != null) {
                    adminEstado = drv.estado
                    driverEnServicio = drv.enServicio
                    todayEarnings = drv.totalGeneradoHoy
                    blockedPassengers = drv.pasajerosBloqueados
                    if (drv.estado != "activo") isOnline = false
                }
                val allTrips = client.getAllTrips()
                val myActive = allTrips.firstOrNull {
                    it.conductorCel == session.telefono &&
                        it.estado in listOf("conductor_asignado", "conductor_llego", "viaje_iniciado")
                }
                activeTrip = myActive

                if (myActive == null && isOnline && adminEstado == "activo") {
                    val pendings = allTrips.filter { t ->
                        val telPas = t.telefono.filter { it.isDigit() }
                        t.estado == "pendiente" &&
                            !rejectedIds.contains(t.id) &&
                            !blockedPassengers.contains(telPas)
                    }
                    val newTrip = pendings.firstOrNull { !knownPendingIds.contains(it.id) }
                    if (firstLoadDone && newTrip != null) {
                        audioManager.playNewTripAlert()
                        TripNotificationHelper.showNewTripNotification(
                            context = context,
                            title = "🚕 ¡Nuevo viaje disponible!",
                            body = "De ${newTrip.origen} a ${newTrip.destino} - ${newTrip.precio}",
                            tripId = newTrip.id
                        )
                    }
                    knownPendingIds.clear()
                    knownPendingIds.addAll(pendings.map { it.id })
                    pendingTrips = pendings
                    firstLoadDone = true

                    // Fetch passenger verification badges lazily
                    pendings.forEach { t ->
                        val cleanPas = IntentUtils.normalizePanamaPhone(t.telefono)
                        if (cleanPas.isNotEmpty() && !verifications.containsKey(cleanPas)) {
                            val pas = client.getPassenger(cleanPas)
                            if (pas != null) {
                                val ver = pas.estado == "aprobado" || pas.autoAprobado || pas.verificacion
                                verifications[cleanPas] = PassengerVerificationInfo(
                                    verificado = ver,
                                    cedulaTapada = IntentUtils.maskCedula(pas.cedula),
                                    estrellas = pas.estrellasPasajero,
                                    viajes = pas.viajesCompletados
                                )
                            }
                        }
                    }
                } else {
                    pendingTrips = emptyList()
                }
            } catch (_: Exception) {
            }
            delay(3000)
        }
    }

    // Countdown ticker while en route
    LaunchedEffect(activeTrip?.estado, activeTrip?.tiempoAsignacion) {
        if (activeTrip?.estado != "conductor_asignado") return@LaunchedEffect
        while (true) {
            nowTickMs = System.currentTimeMillis()
            delay(1000)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BrandTopBar(
            title = "Panel de Trabajo",
            subtitle = session.nombre,
            onBack = onBack,
            trailing = {
                IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("driver_edit_btn")) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Editar mis datos", tint = TaxiCyan)
                }
                IconButton(onClick = onLogout, modifier = Modifier.testTag("driver_logout_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Cerrar turno", tint = TextSecondary)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Global Notice
                val notice = globalNotice
                AnimatedVisibility(visible = notice != null && notice.activo && notice.texto.isNotBlank()) {
                    if (notice != null) GlobalNoticeBanner(text = notice.texto)
                }

                // Header Status + Earnings Card
                DarkCard(borderColor = if (adminEstado == "activo") TaxiCyan else TaxiRed) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusBadge(
                                text = when (adminEstado) {
                                    "activo" -> "CUENTA ACTIVA"
                                    "bloqueado" -> "CUENTA BLOQUEADA"
                                    else -> "CUENTA PENDIENTE"
                                },
                                color = if (adminEstado == "activo") TaxiGreen else TaxiRed
                            )
                            Text(session.nombre, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text(
                                "${session.vehiculo} ${session.color} • ${session.placa}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("GANANCIA HOY", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                IntentUtils.formatMoney(todayEarnings),
                                style = MaterialTheme.typography.headlineMedium,
                                color = TaxiCyan
                            )
                            Text("Reinicio medianoche", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }

                // Native FCM Push Status Pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (notifStatusOk) SuccessTintBg else ElevatedSurface,
                    border = BorderStroke(1.dp, if (notifStatusOk) TaxiGreen else TaxiGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (notifStatusOk) TaxiGreen else TaxiGold
                        )
                        Text(
                            text = notifStatusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (!notifStatusOk) {
                            TextButton(
                                onClick = {
                                    if (!TripNotificationHelper.hasNotificationPermission(context) &&
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                    ) {
                                        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        registerFcmToken()
                                    }
                                },
                                modifier = Modifier.testTag("driver_enable_notifications_btn")
                            ) {
                                Text("ACTIVAR", color = TaxiGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Battery Optimization Exemption Banner (needed so Doze does not stop the 60s heartbeat)
                AnimatedVisibility(visible = !batteryExempt) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedSurface,
                        border = BorderStroke(1.dp, TaxiGold.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryAlert,
                                contentDescription = null,
                                tint = TaxiGold
                            )
                            Text(
                                text = "Permite uso de batería sin restricciones para seguir visible con pantalla apagada.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    DriverAvailabilityService.requestIgnoreBatteryOptimizations(context)
                                },
                                modifier = Modifier.testTag("driver_battery_exempt_btn")
                            ) {
                                Text("PERMITIR", color = TaxiGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Visibility indicator & DISPONIBLE / NO DISPONIBLE toggle
                val restricted = adminEstado != "activo"
                val hasEnServicioTrue = enServicioSynced || (isOnline && driverEnServicio)
                val isVisibleToPassengers = !restricted && isOnline && hasEnServicioTrue && heartbeatRunning

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isVisibleToPassengers) SuccessTintBg else DangerTintBg,
                    border = BorderStroke(1.5.dp, if (isVisibleToPassengers) TaxiGreen else TaxiRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("driver_visibility_indicator")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isVisibleToPassengers) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                            contentDescription = null,
                            tint = if (isVisibleToPassengers) TaxiGreen else TaxiRed
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isVisibleToPassengers) "VISIBLE PARA PASAJEROS" else "NO VISIBLE",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isVisibleToPassengers) TaxiGreen else TaxiRed
                        )
                    }
                }

                Button(
                    onClick = {
                        if (restricted) {
                            Toast.makeText(
                                context,
                                "Tu cuenta está en revisión o bloqueada por el administrador.",
                                Toast.LENGTH_LONG
                            ).show()
                            return@Button
                        }
                        if (!isOnline) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !TripNotificationHelper.hasNotificationPermission(context)
                            ) {
                                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            isOnline = true
                            sessionManager.setDriverAvailabilityActive(session.telefono)
                            DriverAvailabilityService.start(context, session.telefono)
                            if (!DriverAvailabilityService.isIgnoringBatteryOptimizations(context)) {
                                DriverAvailabilityService.requestIgnoreBatteryOptimizations(context)
                            }
                        } else {
                            isOnline = false
                            driverEnServicio = false
                            DriverAvailabilityService.stop(context, session.telefono)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("driver_toggle_online"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isVisibleToPassengers) TaxiGreen else TaxiRed,
                        contentColor = TextPrimary
                    ),
                    border = BorderStroke(
                        1.5.dp,
                        if (isVisibleToPassengers) TaxiGreen else TaxiRed
                    )
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (isOnline && !restricted) "PONERME NO DISPONIBLE" else "PONERME DISPONIBLE",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Active Trip Section OR Pending Trips Section
                val currentTrip = activeTrip
                if (currentTrip != null) {
                    DriverActiveTripCard(
                        trip = currentTrip,
                        nowTickMs = nowTickMs,
                        onNotifyArrived = {
                            audioManager.playDriverMarkedArrived()
                            scope.launch {
                                try {
                                    client.updateTripStatus(currentTrip.id, "conductor_llego")
                                    activeTrip = currentTrip.copy(estado = "conductor_llego")
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Error actualizando estado", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onStartTrip = {
                            scope.launch {
                                try {
                                    client.updateTripStatus(currentTrip.id, "viaje_iniciado")
                                    activeTrip = currentTrip.copy(estado = "viaje_iniciado")
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Error iniciando viaje", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onFinishTrip = { tripToFinish = currentTrip }
                    )
                } else if (pendingTrips.isEmpty()) {
                    DarkCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = if (isVisibleToPassengers) TaxiGreen else TextMuted
                            )
                            Text(
                                text = if (isVisibleToPassengers) "VISIBLE PARA PASAJEROS. Buscando viajes cercanos..."
                                else "NO VISIBLE. Ponte disponible para recibir viajes.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isVisibleToPassengers) TaxiCyan else TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    pendingTrips.forEach { trip ->
                        val verKey = IntentUtils.normalizePanamaPhone(trip.telefono)
                        DriverPendingTripCard(
                            trip = trip,
                            verification = verifications[verKey],
                            onAccept = {
                                scope.launch {
                                    try {
                                        client.acceptTrip(trip.id, session)
                                        Toast.makeText(context, "Viaje aceptado", Toast.LENGTH_SHORT).show()
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "No se pudo aceptar el viaje", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onReject = {
                                rejectedIds.add(trip.id)
                                pendingTrips = pendingTrips.filterNot { it.id == trip.id }
                            },
                            onBlockPassenger = {
                                scope.launch {
                                    try {
                                        client.blockPassengerForDriver(
                                            session.telefono,
                                            trip.telefono,
                                            trip.pasajeroNombre
                                        )
                                        pendingTrips = pendingTrips.filterNot { it.id == trip.id }
                                        Toast.makeText(context, "Pasajero bloqueado", Toast.LENGTH_SHORT).show()
                                    } catch (_: Exception) {
                                    }
                                }
                            }
                        )
                    }
                }

                // Last 6 Days Earnings History Card
                DarkCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = TaxiCyan)
                            Text(
                                "Historial de Ganancias (últimos 6 días)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TaxiCyan
                            )
                        }
                        if (historyReports.isEmpty()) {
                            Text(
                                "Aún no hay reportes de días anteriores.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        } else {
                            historyReports.forEach { r ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ElevatedSurface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(r.diaNombre, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                        Text(
                                            IntentUtils.formatMoney(r.total),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = TaxiGreen
                                        )
                                    }
                                }
                            }
                            val total6 = historyReports.sumOf { it.total }
                            Text(
                                "Total últimos 6 días: ${IntentUtils.formatMoney(total6)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = TaxiGold,
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    }
                }
            }
        }
    }

    // Confirm Finish Trip Dialog
    if (tripToFinish != null) {
        val tf = tripToFinish!!
        AlertDialog(
            onDismissRequest = { tripToFinish = null },
            containerColor = CardSurface,
            title = { Text("Finalizar Viaje", color = TaxiCyan) },
            text = {
                Text(
                    "¿Deseas finalizar este viaje y registrar la ganancia de ${tf.precio}?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        tripToFinish = null
                        scope.launch {
                            try {
                                client.completeTripAndRecordEarnings(tf, session.telefono)
                                activeTrip = null
                                historyReports = client.getDriverLast6DaysReports(session.telefono)
                                Toast.makeText(context, "Ganancia registrada", Toast.LENGTH_SHORT).show()
                            } catch (_: Exception) {
                                Toast.makeText(context, "Error finalizando viaje", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TaxiGreen)
                ) {
                    Text("FINALIZAR", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { tripToFinish = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    // Edit Driver Profile Dialog (with phone migration)
    if (showEditDialog) {
        EditDriverDialog(
            session = session,
            onDismiss = { showEditDialog = false },
            onSave = { newSession ->
                scope.launch {
                    try {
                        client.saveOrMigrateDriverProfile(
                            oldTel = session.telefono,
                            newTel = newSession.telefono,
                            nombre = newSession.nombre,
                            email = newSession.email,
                            vehiculo = newSession.vehiculo,
                            color = newSession.color,
                            placa = newSession.placa
                        )
                        val oldTel = session.telefono
                        session = newSession
                        sessionManager.saveDriverSession(newSession)
                        if (isOnline && oldTel != newSession.telefono) {
                            DriverAvailabilityService.stop(context, oldTel)
                            DriverAvailabilityService.start(context, newSession.telefono)
                        }
                        showEditDialog = false
                        Toast.makeText(context, "Datos guardados", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, e.message ?: "Error al guardar", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }
}

@Composable
private fun DriverPendingTripCard(
    trip: Trip,
    verification: PassengerVerificationInfo?,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onBlockPassenger: () -> Unit
) {
    DarkCard(borderColor = TaxiCyan) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AvatarImage(url = trip.fotoPasajero, contentDescription = "Foto pasajero", size = 54.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(trip.pasajeroNombre, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    if (verification == null) {
                        Text("Verificando pasajero...", style = MaterialTheme.typography.labelSmall, color = TaxiGold)
                    } else if (verification.verificado) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = TaxiGreen, modifier = Modifier.height(14.dp))
                            Text(
                                "VERIFICADO • Cédula ${verification.cedulaTapada} • ⭐ ${String.format("%.1f", verification.estrellas)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TaxiGreen
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = TaxiRed, modifier = Modifier.height(14.dp))
                            Text("SIN VERIFICAR - Ten cuidado", style = MaterialTheme.typography.labelSmall, color = TaxiRedSoft)
                        }
                    }
                }
            }
            Text("📍 Origen: ${trip.origen}", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text("🏁 Destino: ${trip.destino}", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Total: ${trip.precio}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TaxiGold
                )
                StatusBadge(
                    text = trip.metodoPago.uppercase(),
                    color = TaxiGold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAccept,
                    colors = ButtonDefaults.buttonColors(containerColor = TaxiGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(2f).height(50.dp).testTag("driver_accept_trip_${trip.id}")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = TextPrimary)
                    Spacer(Modifier.width(6.dp))
                    Text("ACEPTAR", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onReject,
                    colors = ButtonDefaults.buttonColors(containerColor = ElevatedSurface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Rechazar", tint = TextSecondary)
                }
            }
            OutlinedButton(
                onClick = onBlockPassenger,
                border = BorderStroke(1.dp, TaxiRed.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.Block, contentDescription = null, tint = TaxiRedSoft)
                Spacer(Modifier.width(6.dp))
                Text("Bloquear a este pasajero", color = TaxiRedSoft)
            }
        }
    }
}

@Composable
private fun DriverActiveTripCard(
    trip: Trip,
    nowTickMs: Long,
    onNotifyArrived: () -> Unit,
    onStartTrip: () -> Unit,
    onFinishTrip: () -> Unit
) {
    val context = LocalContext.current
    val arrived = trip.estado == "conductor_llego"

    DarkCard(borderColor = TaxiGreen) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                color = if (arrived) TaxiGreen else SuccessTintBg,
                border = BorderStroke(1.dp, TaxiGreen),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (arrived) "🟢 PASAJERO NOTIFICADO" else "✅ VIAJE EN CURSO",
                    modifier = Modifier.padding(12.dp),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AvatarImage(url = trip.fotoPasajero, contentDescription = "Foto cliente", size = 56.dp)
                Column {
                    Text(trip.pasajeroNombre, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text("Tel: ${trip.telefono} • ${trip.metodoPago.uppercase()}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
            Text("📍 Origen: ${trip.origen}", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text("🏁 Destino: ${trip.destino}", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text("Total: ${trip.precio}", style = MaterialTheme.typography.headlineMedium, color = TaxiGold)

            if (trip.estado == "conductor_asignado" && trip.tiempoAsignacion > 0L) {
                val rem = ((7 * 60 * 1000L) - (nowTickMs - trip.tiempoAsignacion)).coerceAtLeast(0L)
                val mins = rem / 60000
                val secs = (rem % 60000) / 1000
                Text(
                    text = if (rem > 0L) String.format("⏱ Tienes %d:%02d para llegar", mins, secs)
                    else "TIEMPO AGOTADO. El pasajero puede cancelar.",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (rem > 0L) TaxiGold else TaxiRedSoft,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            Button(
                onClick = onNotifyArrived,
                colors = ButtonDefaults.buttonColors(containerColor = if (arrived) ElevatedSurface else BlueInfo),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = TextPrimary)
                Spacer(Modifier.width(6.dp))
                Text(
                    if (arrived) "PASAJERO YA NOTIFICADO" else "LLEGUÉ AL PUNTO",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            Button(
                onClick = { IntentUtils.openWhatsApp(context, trip.telefono) },
                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("WHATSAPP CLIENTE", color = TextPrimary, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onStartTrip,
                colors = ButtonDefaults.buttonColors(containerColor = TaxiGreen),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = TextPrimary)
                Spacer(Modifier.width(6.dp))
                Text("INICIAR VIAJE", color = TextPrimary, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onFinishTrip,
                colors = ButtonDefaults.buttonColors(containerColor = TaxiRed),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Rounded.Flag, contentDescription = null, tint = TextPrimary)
                Spacer(Modifier.width(6.dp))
                Text("FINALIZAR VIAJE", color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun EditDriverDialog(
    session: DriverSession,
    onDismiss: () -> Unit,
    onSave: (DriverSession) -> Unit
) {
    var nombre by remember { mutableStateOf(session.nombre) }
    var tel by remember { mutableStateOf(session.telefono) }
    var email by remember { mutableStateOf(session.email) }
    var vehiculo by remember { mutableStateOf(session.vehiculo) }
    var color by remember { mutableStateOf(session.color) }
    var placa by remember { mutableStateOf(session.placa) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Editar mis datos", color = TaxiCyan) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DarkTextField(value = nombre, onValueChange = { nombre = it }, label = "Tu Nombre")
                DarkTextField(value = tel, onValueChange = { tel = it.filter { c -> c.isDigit() } }, label = "WhatsApp (celular)", keyboardType = KeyboardType.Phone)
                DarkTextField(value = email, onValueChange = { email = it }, label = "Correo electrónico", keyboardType = KeyboardType.Email)
                DarkTextField(value = vehiculo, onValueChange = { vehiculo = it }, label = "Vehículo")
                DarkTextField(value = color, onValueChange = { color = it }, label = "Color")
                DarkTextField(value = placa, onValueChange = { placa = it }, label = "Placa")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nombre.isNotBlank() && tel.length >= 8) {
                        onSave(DriverSession(tel, nombre, email, vehiculo, color, placa))
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TaxiGreen)
            ) {
                Text("GUARDAR DATOS", color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = TextSecondary) }
        }
    )
}
