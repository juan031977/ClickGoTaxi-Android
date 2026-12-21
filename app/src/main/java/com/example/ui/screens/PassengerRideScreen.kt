package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Driver
import com.example.data.FirebaseRtdbClient
import com.example.data.IntentUtils
import com.example.data.PassengerSession
import com.example.data.SessionManager
import com.example.data.TariffCategory
import com.example.data.TariffData
import com.example.data.TaxiAudioManager
import com.example.data.Trip
import com.example.ui.components.AvatarImage
import com.example.ui.components.DarkCard
import com.example.ui.components.DarkTextField
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DangerTintBg
import com.example.ui.theme.DestinationSectionBg
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnCyan
import com.example.ui.theme.OnGold
import com.example.ui.theme.OriginSectionBg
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PassengerRideScreen(
    client: FirebaseRtdbClient,
    sessionManager: SessionManager,
    audioManager: TaxiAudioManager,
    initialSession: PassengerSession,
    onBack: () -> Unit,
    onLogout: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var session by remember { mutableStateOf(initialSession) }
    var passengerEmail by remember { mutableStateOf("") }
    var showEditDialog by remember { mutableStateOf(false) }

    // Fleet availability
    var availableDrivers by remember { mutableIntStateOf(0) }
    var fleetLoaded by remember { mutableStateOf(false) }

    // Ride form state
    var routeMode by remember { mutableStateOf("externa") } // "externa" | "interna"
    var originCategory by remember { mutableStateOf<TariffCategory?>(null) }
    var originSelection by remember { mutableStateOf<String?>(null) }
    var originPrice by remember { mutableDoubleStateOf(0.0) }
    var originStreetNum by remember { mutableStateOf("") }
    var originStreetZone by remember { mutableStateOf("Asur") }

    var destCategory by remember { mutableStateOf<TariffCategory?>(null) }
    var destSelection by remember { mutableStateOf<String?>(null) }
    var destPrice by remember { mutableDoubleStateOf(0.0) }
    var destStreetNum by remember { mutableStateOf("") }
    var destStreetZone by remember { mutableStateOf("Asur") }
    var externalDestination by remember { mutableStateOf("") }
    var calculatingExternal by remember { mutableStateOf(false) }
    var estimatedFare by remember { mutableDoubleStateOf(0.0) }
    var estimatedKmText by remember { mutableStateOf<String?>(null) }
    var paymentMethod by remember { mutableStateOf("efectivo") }
    var requestingTrip by remember { mutableStateOf(false) }

    // Active trip tracking state
    var activeTripId by remember { mutableStateOf(sessionManager.getActiveTripId(initialSession.telefono)) }
    var activeTrip by remember { mutableStateOf<Trip?>(null) }
    var assignedDriver by remember { mutableStateOf<Driver?>(null) }
    var driverCardAccepted by remember { mutableStateOf(false) }
    var arrivalAudioPlayedForId by remember { mutableStateOf<String?>(null) }
    var autoRevertedForId by remember { mutableStateOf<String?>(null) }
    var nowTickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Modals
    var tripToRate by remember { mutableStateOf<Trip?>(null) }
    var tripCompletedSummary by remember { mutableStateOf<Trip?>(null) }
    var showSupportDialog by remember { mutableStateOf(false) }

    // Sponsored promos carousel
    val banners = TariffData.SPONSORED_BANNERS
    var promoIndex by remember { mutableIntStateOf(0) }
    var showPromoModal by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(4500)
            promoIndex = (promoIndex + 1) % banners.size
        }
    }

    // Load passenger latest photo/email
    LaunchedEffect(session.telefono) {
        try {
            val p = client.getPassenger(session.telefono)
            if (p != null) {
                passengerEmail = p.email
                session = session.copy(nombre = p.nombre, foto = p.fotoPasajero)
                sessionManager.savePassengerSession(session)
            }
        } catch (_: Exception) {
        }
    }

    // Poll available drivers count every 10s
    LaunchedEffect(Unit) {
        while (true) {
            try {
                availableDrivers = client.countAvailableDrivers()
                fleetLoaded = true
            } catch (_: Exception) {
                fleetLoaded = true
            }
            delay(10_000)
        }
    }

    // Auto-calculate internal fare whenever selection changes
    LaunchedEffect(
        routeMode, originCategory, originSelection, originPrice, originStreetNum,
        destCategory, destSelection, destPrice, destStreetNum
    ) {
        if (routeMode == "interna") {
            estimatedKmText = null
            estimatedFare = TariffData.calculateInternalFare(
                originCategory = originCategory,
                originSelection = originSelection,
                originPrice = originPrice,
                originStreetNumber = originStreetNum.toIntOrNull(),
                destCategory = destCategory,
                destSelection = destSelection,
                destPrice = destPrice,
                destStreetNumber = destStreetNum.toIntOrNull()
            )
        }
    }

    // Real-time trip polling loop (every 2.5s)
    LaunchedEffect(activeTripId) {
        val id = activeTripId ?: return@LaunchedEffect
        val twoHoursMs = 2 * 60 * 60 * 1000L
        while (activeTripId == id) {
            try {
                val trip = client.getTrip(id)
                if (trip == null) {
                    sessionManager.clearActiveTripId(session.telefono)
                    activeTripId = null
                    activeTrip = null
                    break
                }
                val ts = if (trip.timestamp > 0L) trip.timestamp else id.toLongOrNull() ?: System.currentTimeMillis()
                if (System.currentTimeMillis() - ts > twoHoursMs && trip.estado in listOf("pendiente", "conductor_asignado")) {
                    client.cancelTrip(id, "expirado_2h")
                    sessionManager.clearActiveTripId(session.telefono)
                    activeTripId = null
                    activeTrip = null
                    break
                }
                when (trip.estado) {
                    "cancelado_por_admin", "reseteado_admin" -> {
                        sessionManager.clearActiveTripId(session.telefono)
                        activeTripId = null
                        activeTrip = null
                        assignedDriver = null
                        Toast.makeText(
                            context,
                            "El admin reseteó tu viaje colgado. Ya puedes pedir otro taxi.",
                            Toast.LENGTH_LONG
                        ).show()
                        break
                    }
                    "cancelado" -> {
                        sessionManager.clearActiveTripId(session.telefono)
                        activeTripId = null
                        activeTrip = null
                        assignedDriver = null
                        Toast.makeText(context, "El viaje ha sido cancelado.", Toast.LENGTH_SHORT).show()
                        break
                    }
                    "completado" -> {
                        sessionManager.clearActiveTripId(session.telefono)
                        activeTripId = null
                        activeTrip = null
                        assignedDriver = null
                        tripToRate = trip
                        break
                    }
                    "conductor_asignado", "conductor_llego", "viaje_iniciado" -> {
                        activeTrip = trip
                        if (trip.conductorCel.isNotBlank() && assignedDriver?.telefono != trip.conductorCel) {
                            assignedDriver = client.getDriver(trip.conductorCel)
                        }
                        if (trip.estado == "conductor_llego" && arrivalAudioPlayedForId != trip.id) {
                            arrivalAudioPlayedForId = trip.id
                            audioManager.playPassengerTaxiArrived()
                        }
                    }
                    else -> {
                        activeTrip = trip
                        assignedDriver = null
                        driverCardAccepted = false
                    }
                }
            } catch (_: Exception) {
            }
            delay(2500)
        }
    }

    // 1-second countdown ticker while driver is assigned
    LaunchedEffect(activeTrip?.estado, activeTrip?.tiempoAsignacion) {
        val trip = activeTrip ?: return@LaunchedEffect
        if (trip.estado != "conductor_asignado" || trip.tiempoAsignacion <= 0L) return@LaunchedEffect
        while (true) {
            nowTickMs = System.currentTimeMillis()
            val remaining = (7 * 60 * 1000L) - (nowTickMs - trip.tiempoAsignacion)
            if (remaining <= 0L && autoRevertedForId != trip.id) {
                autoRevertedForId = trip.id
                try {
                    client.revertTripToPending(trip.id, autoTimeout = true)
                    driverCardAccepted = false
                } catch (_: Exception) {
                }
                break
            }
            delay(1000)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hero Banner Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_taxi_hero_banner_1797816603551),
                    contentDescription = "Click & Go Taxi Panamá",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ObsidianBg.copy(alpha = 0.55f),
                                    ObsidianBg.copy(alpha = 0.92f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ride_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
                    }
                    Text(
                        text = "ClickGoTaxi",
                        style = MaterialTheme.typography.titleLarge,
                        color = TaxiCyan,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("ride_edit_profile")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar datos", tint = TaxiCyan)
                    }
                    IconButton(onClick = onLogout, modifier = Modifier.testTag("ride_logout_button")) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Salir", tint = TextSecondary)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Active Trip Arrival Banner
                val trip = activeTrip
                AnimatedVisibility(visible = trip?.estado == "conductor_llego") {
                    if (trip != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = TaxiGreen,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = TextPrimary)
                                    Text(
                                        "¡Tu conductor llegó!",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary
                                    )
                                }
                                Text(
                                    "${trip.conductorNombre} • ${trip.conductorVehiculo} ${trip.conductorColor} (${trip.conductorPlaca})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                                Button(
                                    onClick = {
                                        IntentUtils.openWhatsApp(
                                            context,
                                            trip.conductorCel,
                                            "Hola ${trip.conductorNombre}, soy ${session.nombre}, ya estoy saliendo"
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TextPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Escribir por WhatsApp", color = TaxiGreen, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Passenger summary card
                DarkCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AvatarImage(url = session.foto, contentDescription = "Foto pasajero", size = 48.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.nombre.ifBlank { "Pasajero" }, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("WhatsApp: ${session.telefono}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }

                // If there is an active trip, show its live card prominently
                if (trip != null) {
                    ActiveTripPassengerCard(
                        trip = trip,
                        driver = assignedDriver,
                        driverCardAccepted = driverCardAccepted,
                        nowTickMs = nowTickMs,
                        onAcceptDriverCard = { driverCardAccepted = true },
                        onSearchAnotherDriver = {
                            scope.launch {
                                try {
                                    client.revertTripToPending(trip.id, autoTimeout = false)
                                    driverCardAccepted = false
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Error buscando otro taxi", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onCancelTrip = {
                            scope.launch {
                                try {
                                    client.cancelTrip(trip.id, "cliente")
                                    sessionManager.clearActiveTripId(session.telefono)
                                    activeTripId = null
                                    activeTrip = null
                                } catch (_: Exception) {
                                    Toast.makeText(context, "No se pudo cancelar", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onRescue = {
                            scope.launch {
                                try {
                                    client.cancelTrip(trip.id, "rescate_cliente")
                                } catch (_: Exception) {
                                }
                                sessionManager.clearActiveTripId(session.telefono)
                                activeTripId = null
                                activeTrip = null
                            }
                        },
                        onOpenSupport = { showSupportDialog = true }
                    )
                }

                // Booking Form (hidden while trip is assigned/in progress, shown otherwise)
                if (trip == null) {
                    // Mode toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModeChipButton(
                            label = "Rutas Externas",
                            selected = routeMode == "externa",
                            onClick = { routeMode = "externa"; estimatedFare = 0.0; estimatedKmText = null },
                            modifier = Modifier.weight(1f).testTag("mode_externa_btn")
                        )
                        ModeChipButton(
                            label = "Rutas Internas",
                            selected = routeMode == "interna",
                            onClick = { routeMode = "interna"; estimatedKmText = null },
                            modifier = Modifier.weight(1f).testTag("mode_interna_btn")
                        )
                    }

                    // Origin Section
                    LocationPickerSection(
                        title = "DONDE TE BUSCAMOS",
                        accentColor = TaxiCyan,
                        backgroundColor = OriginSectionBg,
                        selectedCategory = originCategory,
                        selectedItem = originSelection,
                        streetNum = originStreetNum,
                        streetZone = originStreetZone,
                        showPrices = routeMode == "interna",
                        onSelectCategory = { cat ->
                            originCategory = cat
                            if (cat == TariffCategory.ESTACION) {
                                originSelection = TariffData.STATION_NAME
                                originPrice = 0.0
                            } else {
                                originSelection = null
                                originPrice = 0.0
                            }
                        },
                        onSelectItem = { name, price ->
                            originSelection = name
                            originPrice = price
                        },
                        onStreetNumChange = { originStreetNum = it.filter { c -> c.isDigit() } },
                        onStreetZoneChange = { originStreetZone = it }
                    )

                    // Destination Section
                    if (routeMode == "externa") {
                        DarkCard(
                            borderColor = WhatsAppGreen.copy(alpha = 0.7f),
                            containerColor = DestinationSectionBg
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "A DONDE VAS",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = WhatsAppGreen
                                )
                                DarkTextField(
                                    value = externalDestination,
                                    onValueChange = { externalDestination = it },
                                    label = "Destino en Panamá",
                                    placeholder = "Ej: Río Abajo, Multiplaza, Albrook",
                                    testTag = "external_destination_input"
                                )
                                Button(
                                    onClick = {
                                        val originLabel = buildLocationLabel(
                                            originCategory, originSelection, originStreetNum, originStreetZone
                                        )
                                        if (originLabel.isBlank()) {
                                            Toast.makeText(context, "Selecciona primero dónde te buscamos", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                        if (externalDestination.isBlank()) {
                                            Toast.makeText(context, "Escribe tu destino", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                        calculatingExternal = true
                                        scope.launch {
                                            val km = client.estimateExternalDistanceKm(
                                                context, originLabel, externalDestination
                                            )
                                            calculatingExternal = false
                                            if (km != null) {
                                                estimatedFare = TariffData.calculateExternalFareFromKm(km)
                                                estimatedKmText = String.format("~%.1f km estimados", km)
                                            } else {
                                                estimatedFare = 3.50
                                                estimatedKmText = "Tarifa base estimada (confirma con el chofer)"
                                            }
                                        }
                                    },
                                    enabled = !calculatingExternal,
                                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    if (calculatingExternal) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = TextPrimary, strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.Calculate, contentDescription = null, tint = TextPrimary)
                                        Spacer(Modifier.width(8.dp))
                                        Text("CALCULAR TARIFA", color = TextPrimary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        LocationPickerSection(
                            title = "A DONDE VAS",
                            accentColor = WhatsAppGreen,
                            backgroundColor = DestinationSectionBg,
                            selectedCategory = destCategory,
                            selectedItem = destSelection,
                            streetNum = destStreetNum,
                            streetZone = destStreetZone,
                            showPrices = true,
                            onSelectCategory = { cat ->
                                destCategory = cat
                                if (cat == TariffCategory.ESTACION) {
                                    destSelection = TariffData.STATION_NAME
                                    destPrice = 0.0
                                } else {
                                    destSelection = null
                                    destPrice = 0.0
                                }
                            },
                            onSelectItem = { name, price ->
                                destSelection = name
                                destPrice = price
                            },
                            onStreetNumChange = { destStreetNum = it.filter { c -> c.isDigit() } },
                            onStreetZoneChange = { destStreetZone = it }
                        )
                    }

                    // Price Display
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardSurface,
                        border = BorderStroke(1.5.dp, TaxiGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("TARIFA ESTIMADA", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                text = IntentUtils.formatMoney(estimatedFare),
                                style = MaterialTheme.typography.displayMedium,
                                color = TaxiGold
                            )
                            if (estimatedKmText != null) {
                                Text(estimatedKmText.orEmpty(), style = MaterialTheme.typography.labelSmall, color = TaxiCyan)
                            }
                        }
                    }

                    // Tariff Info Note
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedSurface,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = TaxiGold, modifier = Modifier.size(20.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Información de Tarifas", style = MaterialTheme.typography.labelLarge, color = TaxiGold)
                                Text("• Feriados y Domingos: + B/. 0.25 al total.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text("• Pasajero adicional: + B/. 0.50 c/u.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }

                    // Payment Method
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModeChipButton(
                            label = "💵 Efectivo",
                            selected = paymentMethod == "efectivo",
                            onClick = { paymentMethod = "efectivo" },
                            modifier = Modifier.weight(1f).testTag("pay_efectivo_btn")
                        )
                        ModeChipButton(
                            label = "📱 Yappy",
                            selected = paymentMethod == "yappy",
                            onClick = { paymentMethod = "yappy" },
                            modifier = Modifier.weight(1f).testTag("pay_yappy_btn")
                        )
                    }

                    // Real-time Fleet Availability Box
                    val hasFleet = availableDrivers > 0
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (hasFleet) SuccessTintBg else DangerTintBg,
                        border = BorderStroke(1.dp, if (hasFleet) TaxiGreen else TaxiRed.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = when {
                                    !fleetLoaded -> "Buscando conductores..."
                                    availableDrivers == 1 -> "🟢 1 conductor disponible"
                                    availableDrivers > 1 -> "🟢 $availableDrivers conductores disponibles"
                                    else -> "🔴 No hay conductores disponibles"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (hasFleet) TaxiGreen else TaxiRedSoft,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (hasFleet) "Hay taxis en línea listos para tomar tu viaje"
                                else "Nadie en línea ahora. Puedes pedir y esperaremos.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    PrimaryGoldButton(
                        text = "SOLICITAR TAXI",
                        loading = requestingTrip,
                        icon = Icons.Rounded.LocalTaxi,
                        testTag = "btn_solicitar_taxi",
                        onClick = {
                            val origenFinal = buildLocationLabel(
                                originCategory, originSelection, originStreetNum, originStreetZone
                            )
                            val destinoFinal = if (routeMode == "externa") {
                                externalDestination.trim()
                            } else {
                                buildLocationLabel(destCategory, destSelection, destStreetNum, destStreetZone)
                            }
                            if (origenFinal.isBlank()) {
                                Toast.makeText(context, "Selecciona dónde te buscamos", Toast.LENGTH_SHORT).show()
                                return@PrimaryGoldButton
                            }
                            if (destinoFinal.isBlank()) {
                                Toast.makeText(context, "Completa el destino", Toast.LENGTH_SHORT).show()
                                return@PrimaryGoldButton
                            }
                            if (estimatedFare <= 0.0) {
                                Toast.makeText(context, "Calcula la tarifa antes de solicitar", Toast.LENGTH_SHORT).show()
                                return@PrimaryGoldButton
                            }
                            requestingTrip = true
                            scope.launch {
                                try {
                                    val pas = client.getPassenger(session.telefono)
                                    if (pas == null) {
                                        Toast.makeText(context, "Debes tener una cuenta registrada.", Toast.LENGTH_LONG).show()
                                        return@launch
                                    }
                                    if (pas.estado == "pendiente") {
                                        Toast.makeText(context, "Cuenta EN REVISIÓN. Espera aprobación.", Toast.LENGTH_LONG).show()
                                        return@launch
                                    }
                                    if (pas.estado == "bloqueado") {
                                        Toast.makeText(context, "Cuenta bloqueada.", Toast.LENGTH_LONG).show()
                                        return@launch
                                    }
                                    val priceStr = IntentUtils.formatMoney(estimatedFare)
                                    val newId = client.createTrip(
                                        origen = origenFinal,
                                        destino = destinoFinal,
                                        precioText = priceStr,
                                        precioNumeric = estimatedFare,
                                        pasajeroNombre = session.nombre.ifBlank { pas.nombre },
                                        telefono = session.telefono,
                                        metodoPago = paymentMethod,
                                        fotoPasajero = pas.fotoPasajero.ifBlank { session.foto }.ifBlank { null },
                                        tipoRuta = routeMode
                                    )
                                    sessionManager.saveActiveTripId(session.telefono, newId)
                                    activeTripId = newId
                                    activeTrip = Trip(
                                        id = newId,
                                        origen = origenFinal,
                                        destino = destinoFinal,
                                        precio = priceStr,
                                        precioNumerico = estimatedFare,
                                        estado = "pendiente",
                                        timestamp = newId.toLongOrNull() ?: System.currentTimeMillis(),
                                        pasajeroNombre = session.nombre,
                                        telefono = session.telefono,
                                        metodoPago = paymentMethod,
                                        tipoRuta = routeMode
                                    )
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                                } finally {
                                    requestingTrip = false
                                }
                            }
                        }
                    )
                }

                // Sponsored Promo Preview Card
                val promo = banners[promoIndex]
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showPromoModal = true }
                        .testTag("sponsored_promo_card"),
                    shape = RoundedCornerShape(16.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AsyncImage(
                            model = promo.img,
                            contentDescription = promo.titulo,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(promo.titulo, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Surface(color = TaxiGold, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        promo.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OnGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                "Patrocinado • Toca para ver",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (tripToRate != null) {
        val t = tripToRate!!
        RateDriverDialog(
            trip = t,
            onDismiss = {
                tripToRate = null
                tripCompletedSummary = t
            },
            onSubmit = { stars, comment ->
                scope.launch {
                    try {
                        client.submitDriverRating(
                            tripId = t.id,
                            driverCel = t.conductorCel,
                            stars = stars,
                            comment = comment,
                            passengerName = session.nombre,
                            passengerPhone = session.telefono
                        )
                    } catch (_: Exception) {
                    }
                    tripToRate = null
                    tripCompletedSummary = t
                }
            }
        )
    }

    if (tripCompletedSummary != null) {
        TripCompletedSummaryDialog(
            trip = tripCompletedSummary!!,
            onNewTrip = { tripCompletedSummary = null }
        )
    }

    if (showSupportDialog) {
        SupportComplaintDialog(
            onDismiss = { showSupportDialog = false },
            onSubmit = { msg ->
                scope.launch {
                    try {
                        client.submitComplaint(
                            viajeId = activeTrip?.id.orEmpty(),
                            pasajero = session.nombre,
                            telefonoPasajero = session.telefono,
                            mensaje = msg
                        )
                        Toast.makeText(context, "Reporte enviado a la administración.", Toast.LENGTH_LONG).show()
                    } catch (_: Exception) {
                        Toast.makeText(context, "Error enviando reporte", Toast.LENGTH_SHORT).show()
                    }
                    showSupportDialog = false
                }
            }
        )
    }

    if (showPromoModal) {
        PromoBannerDetailDialog(
            banner = banners[promoIndex],
            onDismiss = { showPromoModal = false }
        )
    }

    if (showEditDialog) {
        EditPassengerProfileDialog(
            session = session,
            initialEmail = passengerEmail,
            onDismiss = { showEditDialog = false },
            onSave = { newName, newTel, newEmail ->
                scope.launch {
                    try {
                        client.updatePassengerProfile(session.telefono, newTel, newName, newEmail)
                        session = session.copy(telefono = newTel, nombre = newName)
                        passengerEmail = newEmail
                        sessionManager.savePassengerSession(session)
                        Toast.makeText(context, "Datos actualizados", Toast.LENGTH_SHORT).show()
                        showEditDialog = false
                    } catch (e: Exception) {
                        Toast.makeText(context, e.message ?: "Error al guardar", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }
}

private fun buildLocationLabel(
    category: TariffCategory?,
    selection: String?,
    streetNum: String,
    streetZone: String
): String {
    return when {
        category == TariffCategory.CALLE && streetNum.isNotBlank() -> "Calle $streetNum $streetZone"
        !selection.isNullOrBlank() -> selection
        else -> ""
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocationPickerSection(
    title: String,
    accentColor: Color,
    backgroundColor: Color,
    selectedCategory: TariffCategory?,
    selectedItem: String?,
    streetNum: String,
    streetZone: String,
    showPrices: Boolean,
    onSelectCategory: (TariffCategory) -> Unit,
    onSelectItem: (String, Double) -> Unit,
    onStreetNumChange: (String) -> Unit,
    onStreetZoneChange: (String) -> Unit
) {
    DarkCard(
        borderColor = accentColor.copy(alpha = 0.6f),
        containerColor = backgroundColor
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = accentColor)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TariffCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(cat) },
                        label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accentColor,
                            selectedLabelColor = ObsidianBg,
                            containerColor = CardSurface,
                            labelColor = TextPrimary
                        )
                    )
                }
            }
            if (selectedCategory == TariffCategory.CALLE) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DarkTextField(
                        value = streetNum,
                        onValueChange = onStreetNumChange,
                        label = "N° Calle",
                        placeholder = "Ej: 34",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TariffData.STREET_ZONES.forEach { zone ->
                        FilterChip(
                            selected = streetZone == zone,
                            onClick = { onStreetZoneChange(zone) },
                            label = { Text(zone, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TaxiGold,
                                selectedLabelColor = OnGold,
                                containerColor = CardSurface,
                                labelColor = TextPrimary
                            )
                        )
                    }
                }
            } else if (selectedCategory == TariffCategory.ESTACION) {
                Text(
                    "Seleccionado: ${TariffData.STATION_NAME}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = accentColor
                )
            } else if (selectedCategory != null) {
                val items = TariffData.itemsForCategory(selectedCategory)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items.forEach { (name, price) ->
                        val active = selectedItem == name
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectItem(name, price) },
                            color = if (active) accentColor else CardSurface,
                            border = BorderStroke(1.dp, if (active) accentColor else SubtleBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                                Text(
                                    name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) ObsidianBg else TaxiGold,
                                    fontWeight = FontWeight.Bold
                                )
                                if (showPrices) {
                                    Text(
                                        IntentUtils.formatMoney(price),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) ObsidianBg else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChipButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) TaxiCyan else ElevatedSurface,
        border = BorderStroke(1.dp, if (selected) TaxiCyan else SubtleBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) OnCyan else TextPrimary
            )
        }
    }
}

@Composable
private fun ActiveTripPassengerCard(
    trip: Trip,
    driver: Driver?,
    driverCardAccepted: Boolean,
    nowTickMs: Long,
    onAcceptDriverCard: () -> Unit,
    onSearchAnotherDriver: () -> Unit,
    onCancelTrip: () -> Unit,
    onRescue: () -> Unit,
    onOpenSupport: () -> Unit
) {
    val context = LocalContext.current
    when (trip.estado) {
        "pendiente" -> {
            DarkCard(borderColor = TaxiGold) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = TaxiGold)
                    Text(
                        "Lanzando alerta a la flota...",
                        style = MaterialTheme.typography.titleMedium,
                        color = TaxiGold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "De ${trip.origen} → ${trip.destino} (${trip.precio})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onCancelTrip,
                        colors = ButtonDefaults.buttonColors(containerColor = TaxiRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Cancelar Búsqueda", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onRescue,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("¿Se quedó pegado? Reiniciar", color = TextSecondary)
                    }
                }
            }
        }
        "conductor_asignado" -> {
            DarkCard(borderColor = TaxiCyan) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        if (!driverCardAccepted) "Driver Card" else "¡Taxi en Camino!",
                        style = MaterialTheme.typography.titleLarge,
                        color = TaxiGold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AvatarImage(
                            url = driver?.fotoConductor.orEmpty(),
                            contentDescription = "Foto conductor",
                            size = 82.dp,
                            borderColor = TaxiGold,
                            round = driverCardAccepted
                        )
                        if (!driver?.fotoCarro.isNullOrBlank()) {
                            AsyncImage(
                                model = driver!!.fotoCarro,
                                contentDescription = "Foto vehículo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(128.dp)
                                    .height(82.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                    Text(trip.conductorNombre, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        driver?.textoRating ?: "5.0 ⭐ (Nuevo)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TaxiGold
                    )
                    Text(
                        "${trip.conductorVehiculo} ${trip.conductorColor} • ${trip.conductorPlaca}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    if (!driverCardAccepted) {
                        Button(
                            onClick = onAcceptDriverCard,
                            colors = ButtonDefaults.buttonColors(containerColor = TaxiGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = TextPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text("ACEPTAR VIAJE", color = TextPrimary, fontWeight = FontWeight.Bold)
                        }
                        PrimaryGoldButton(text = "NO, BUSCAR OTRO", onClick = onSearchAnotherDriver)
                    } else {
                        if (trip.tiempoAsignacion > 0L) {
                            val rem = ((7 * 60 * 1000L) - (nowTickMs - trip.tiempoAsignacion)).coerceAtLeast(0L)
                            val mins = rem / 60000
                            val secs = (rem % 60000) / 1000
                            Surface(
                                color = ElevatedSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Text(
                                    text = if (rem > 0L) String.format("⏱ Tiempo de llegada: %d:%02d", mins, secs)
                                    else "Buscando otro taxi automáticamente...",
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    color = TaxiGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Button(
                            onClick = {
                                IntentUtils.openWhatsApp(
                                    context,
                                    trip.conductorCel,
                                    "Hola ${trip.conductorNombre}, soy ${trip.pasajeroNombre}"
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Enviar WhatsApp", color = TextPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = onCancelTrip,
                        colors = ButtonDefaults.buttonColors(containerColor = TaxiRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Cancelar Viaje", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        "viaje_iniciado" -> {
            DarkCard(borderColor = TaxiGreen) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("🚗 Viaje en curso", style = MaterialTheme.typography.titleLarge, color = TaxiGreen)
                    Text("Buen viaje — ${trip.conductorNombre}", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                    Text("Tel: +${trip.conductorCel} • ${trip.precio}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Button(
                        onClick = onOpenSupport,
                        colors = ButtonDefaults.buttonColors(containerColor = TaxiRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = TextPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text("Reportar Problema", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
