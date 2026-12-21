package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.FirebaseRtdbClient
import com.example.data.IntentUtils
import com.example.data.PassengerSession
import com.example.data.SessionManager
import com.example.ui.components.BrandTopBar
import com.example.ui.components.DarkCard
import com.example.ui.components.DarkTextField
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.SecondaryCyanButton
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
import kotlinx.coroutines.launch

@Composable
fun PassengerLoginScreen(
    client: FirebaseRtdbClient,
    sessionManager: SessionManager,
    onBack: () -> Unit,
    onGoRegister: () -> Unit,
    onLoginSuccess: (PassengerSession) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var phone by remember { mutableStateOf(sessionManager.getPassengerSession()?.telefono.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showRecoverDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BrandTopBar(title = "Entrar Pasajero", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DarkCard(
                modifier = Modifier.widthIn(max = 440.dp),
                contentPadding = PaddingValues(22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Bienvenido de vuelta",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Ingresa tu número de celular registrado en Click & Go Taxi.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    DarkTextField(
                        value = phone,
                        onValueChange = { phone = it; errorMsg = null },
                        label = "Número Celular",
                        placeholder = "Ej: 60001234",
                        keyboardType = KeyboardType.Phone,
                        leadingIcon = Icons.Rounded.Phone,
                        testTag = "passenger_login_phone"
                    )
                    DarkTextField(
                        value = password,
                        onValueChange = { password = it; errorMsg = null },
                        label = "Tu Contraseña",
                        isPassword = true,
                        leadingIcon = Icons.Rounded.Lock,
                        testTag = "passenger_login_password"
                    )

                    if (errorMsg != null) {
                        Surface(
                            color = DangerTintBg,
                            border = BorderStroke(1.dp, TaxiRed),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMsg.orEmpty(),
                                modifier = Modifier.padding(12.dp),
                                color = TaxiRedSoft,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    PrimaryGoldButton(
                        text = "INGRESAR",
                        loading = loading,
                        icon = Icons.Rounded.Login,
                        testTag = "passenger_login_submit",
                        onClick = {
                            val cleanPhone = IntentUtils.normalizePanamaPhone(phone)
                            if (cleanPhone.length < 8 || password.isEmpty()) {
                                errorMsg = "Por favor completa los campos."
                                return@PrimaryGoldButton
                            }
                            loading = true
                            errorMsg = null
                            scope.launch {
                                try {
                                    val user = client.getPassenger(cleanPhone)
                                    if (user == null || user.password != password) {
                                        errorMsg = "Celular o clave incorrectos."
                                    } else when (user.estado) {
                                        "pendiente" -> errorMsg =
                                            "Tu cuenta está EN REVISIÓN. El administrador debe verificar tus fotos y cédula."
                                        "bloqueado" -> errorMsg = "Tu cuenta ha sido bloqueada."
                                        else -> {
                                            val session = PassengerSession(
                                                telefono = cleanPhone,
                                                nombre = user.nombre,
                                                foto = user.fotoPasajero
                                            )
                                            sessionManager.savePassengerSession(session)
                                            onLoginSuccess(session)
                                        }
                                    }
                                } catch (_: Exception) {
                                    errorMsg = "Error de conexión. Intenta de nuevo."
                                } finally {
                                    loading = false
                                }
                            }
                        }
                    )

                    SecondaryCyanButton(
                        text = "CREAR CUENTA NUEVA",
                        onClick = onGoRegister,
                        testTag = "passenger_go_register"
                    )

                    TextButton(
                        onClick = { showRecoverDialog = true },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("passenger_forgot_password")
                    ) {
                        Text(
                            text = "¿Olvidaste tu contraseña?",
                            color = TaxiCyan,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }

    if (showRecoverDialog) {
        var recTel by remember { mutableStateOf("") }
        var recEmail by remember { mutableStateOf("") }
        var recResult by remember { mutableStateOf<String?>(null) }
        var recLoading by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showRecoverDialog = false },
            containerColor = CardSurface,
            title = { Text("Recuperar Clave", color = TaxiCyan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Ingresa tu número de celular y correo registrados:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    DarkTextField(
                        value = recTel,
                        onValueChange = { recTel = it },
                        label = "Celular",
                        placeholder = "Ej: 60001234",
                        keyboardType = KeyboardType.Phone
                    )
                    DarkTextField(
                        value = recEmail,
                        onValueChange = { recEmail = it },
                        label = "Correo electrónico",
                        keyboardType = KeyboardType.Email
                    )
                    if (recResult != null) {
                        Text(recResult.orEmpty(), color = TaxiGold, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !recLoading,
                    onClick = {
                        if (recTel.isBlank() || recEmail.isBlank()) {
                            recResult = "Por favor completa ambos campos."
                            return@TextButton
                        }
                        recLoading = true
                        scope.launch {
                            try {
                                val u = client.getPassenger(recTel)
                                recResult = if (u != null && u.email.equals(recEmail.trim(), ignoreCase = true)) {
                                    "Tu contraseña es: ${u.password}"
                                } else {
                                    "Datos incorrectos. No coinciden en nuestros registros."
                                }
                            } catch (_: Exception) {
                                Toast.makeText(context, "Error de conexión", Toast.LENGTH_SHORT).show()
                            } finally {
                                recLoading = false
                            }
                        }
                    }
                ) {
                    Text("ACEPTAR", color = TaxiGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRecoverDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
fun PassengerRegisterScreen(
    client: FirebaseRtdbClient,
    sessionManager: SessionManager,
    onBack: () -> Unit,
    onGoLogin: () -> Unit,
    onRegisterSuccess: (PassengerSession) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var nombre by remember { mutableStateOf("") }
    var cedula by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    var uriPerfil by remember { mutableStateOf<Uri?>(null) }
    var uriCedula by remember { mutableStateOf<Uri?>(null) }
    var uriSelfie by remember { mutableStateOf<Uri?>(null) }

    var loading by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val pickPerfil = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) uriPerfil = it
    }
    val pickCedula = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) uriCedula = it
    }
    val pickSelfie = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) uriSelfie = it
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BrandTopBar(title = "Crear Cuenta Pasajero", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DarkCard(
                modifier = Modifier.widthIn(max = 460.dp),
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Tus datos",
                        style = MaterialTheme.typography.titleMedium,
                        color = TaxiCyan
                    )
                    DarkTextField(
                        value = nombre,
                        onValueChange = { nombre = it },
                        label = "Nombre Completo",
                        leadingIcon = Icons.Rounded.Person,
                        testTag = "reg_pas_name"
                    )
                    DarkTextField(
                        value = cedula,
                        onValueChange = { cedula = it },
                        label = "Cédula",
                        placeholder = "Ej: 8-123-456",
                        leadingIcon = Icons.Rounded.Badge,
                        testTag = "reg_pas_cedula"
                    )
                    DarkTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = "Número Celular / WhatsApp",
                        placeholder = "Ej: 60001234",
                        keyboardType = KeyboardType.Phone,
                        leadingIcon = Icons.Rounded.Phone,
                        testTag = "reg_pas_phone"
                    )
                    DarkTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = "Crea tu Clave (mín. 4 caracteres)",
                        isPassword = true,
                        leadingIcon = Icons.Rounded.Lock,
                        testTag = "reg_pas_password"
                    )

                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Fotos obligatorias (las 3)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TaxiGold
                    )

                    PhotoPickerTile(
                        title = "1. Foto de tu cara",
                        uri = uriPerfil,
                        round = true,
                        onClick = {
                            pickPerfil.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        testTag = "pick_photo_perfil"
                    )
                    PhotoPickerTile(
                        title = "2. Foto de tu cédula",
                        uri = uriCedula,
                        round = false,
                        onClick = {
                            pickCedula.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        testTag = "pick_photo_cedula"
                    )
                    PhotoPickerTile(
                        title = "3. Tú + cédula en la mano",
                        uri = uriSelfie,
                        round = false,
                        onClick = {
                            pickSelfie.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        testTag = "pick_photo_selfie"
                    )

                    if (statusText != null) {
                        Surface(
                            color = if (isError) DangerTintBg else SuccessTintBg,
                            border = BorderStroke(1.dp, if (isError) TaxiRed else TaxiGreen),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = statusText.orEmpty(),
                                modifier = Modifier.padding(12.dp),
                                color = if (isError) TaxiRedSoft else TextPrimary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    PrimaryGoldButton(
                        text = if (loading) (statusText ?: "Creando cuenta...") else "CREAR CUENTA Y ENTRAR",
                        loading = loading,
                        testTag = "reg_pas_submit",
                        onClick = {
                            val cleanTel = IntentUtils.normalizePanamaPhone(phone)
                            when {
                                nombre.trim().isEmpty() -> {
                                    isError = true; statusText = "Escribe tu nombre"
                                    return@PrimaryGoldButton
                                }
                                cedula.trim().isEmpty() -> {
                                    isError = true; statusText = "Escribe tu cédula"
                                    return@PrimaryGoldButton
                                }
                                cleanTel.length < 8 -> {
                                    isError = true; statusText = "Escribe tu celular (8 dígitos)"
                                    return@PrimaryGoldButton
                                }
                                password.length < 4 -> {
                                    isError = true; statusText = "Crea una clave de mínimo 4 caracteres"
                                    return@PrimaryGoldButton
                                }
                                uriPerfil == null -> {
                                    isError = true; statusText = "Falta la foto 1: tu cara"
                                    return@PrimaryGoldButton
                                }
                                uriCedula == null -> {
                                    isError = true; statusText = "Falta la foto 2: tu cédula"
                                    return@PrimaryGoldButton
                                }
                                uriSelfie == null -> {
                                    isError = true; statusText = "Falta la foto 3: tú sosteniendo la cédula"
                                    return@PrimaryGoldButton
                                }
                            }

                            loading = true
                            isError = false
                            statusText = "Verificando número..."
                            scope.launch {
                                try {
                                    if (client.getPassenger(cleanTel) != null) {
                                        isError = true
                                        statusText = "Ese número ya tiene cuenta. Ve a Iniciar sesión."
                                        loading = false
                                        return@launch
                                    }
                                    statusText = "Subiendo foto 1/3..."
                                    val urlPerfil = IntentUtils.compressUriToJpeg(context, uriPerfil!!)
                                        ?.let { client.uploadJpegToStorage("pasajeros/$cleanTel/perfil.jpg", it) }
                                        .orEmpty()
                                    statusText = "Subiendo cédula 2/3..."
                                    val urlCedula = IntentUtils.compressUriToJpeg(context, uriCedula!!)
                                        ?.let { client.uploadJpegToStorage("pasajeros/$cleanTel/cedula.jpg", it) }
                                        .orEmpty()
                                    statusText = "Subiendo selfie 3/3..."
                                    val urlSelfie = IntentUtils.compressUriToJpeg(context, uriSelfie!!)
                                        ?.let { client.uploadJpegToStorage("pasajeros/$cleanTel/selfie_cedula.jpg", it) }
                                        .orEmpty()

                                    statusText = "Guardando cuenta..."
                                    client.registerPassenger(
                                        nombre = nombre,
                                        cedula = cedula,
                                        tel = cleanTel,
                                        password = password,
                                        fotoPerfilUrl = urlPerfil,
                                        fotoCedulaUrl = urlCedula,
                                        fotoSelfieUrl = urlSelfie
                                    )
                                    val session = PassengerSession(
                                        telefono = cleanTel,
                                        nombre = nombre.trim(),
                                        foto = urlPerfil
                                    )
                                    sessionManager.savePassengerSession(session)
                                    Toast.makeText(context, "¡Cuenta creada!", Toast.LENGTH_SHORT).show()
                                    onRegisterSuccess(session)
                                } catch (e: Exception) {
                                    isError = true
                                    statusText = "Error: ${e.message ?: "no se pudo registrar"}"
                                } finally {
                                    loading = false
                                }
                            }
                        }
                    )

                    TextButton(
                        onClick = onGoLogin,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = "¿Ya tienes cuenta? Iniciar sesión",
                            color = TaxiCyan,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PhotoPickerTile(
    title: String,
    uri: Uri?,
    round: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = if (round) CircleShape else RoundedCornerShape(12.dp)
    val selected = uri != null

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = ElevatedSurface,
        border = BorderStroke(1.dp, if (selected) TaxiGreen else SubtleBorder)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(shape)
                    .background(CardSurface)
                    .border(2.dp, if (selected) TaxiGreen else TaxiCyan, shape),
                contentAlignment = Alignment.Center
            ) {
                if (uri != null) {
                    AsyncImage(
                        model = uri,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(shape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AddAPhoto,
                        contentDescription = null,
                        tint = TaxiCyan,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = if (selected) "Foto lista — toca para cambiar" else "Toca para elegir de la galería",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) TaxiGreen else TextMuted
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Foto seleccionada",
                    tint = TaxiGreen,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
