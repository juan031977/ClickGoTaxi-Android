package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Pin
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DriverSession
import com.example.data.FirebaseRtdbClient
import com.example.data.SessionManager
import com.example.ui.components.BrandTopBar
import com.example.ui.components.DarkCard
import com.example.ui.components.DarkTextField
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.SecondaryCyanButton
import com.example.ui.theme.DangerTintBg
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TaxiCyan
import com.example.ui.theme.TaxiRed
import com.example.ui.theme.TaxiRedSoft
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun DriverLoginScreen(
    client: FirebaseRtdbClient,
    sessionManager: SessionManager,
    onBack: () -> Unit,
    onGoRegister: () -> Unit,
    onLoginSuccess: (DriverSession) -> Unit
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()

    var phone by remember { mutableStateOf(sessionManager.getDriverSession()?.telefono.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BrandTopBar(title = "Panel de Chofer", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DarkCard(
                modifier = Modifier.widthIn(max = 440.dp),
                borderColor = TaxiCyan.copy(alpha = 0.45f),
                contentPadding = PaddingValues(22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Iniciar Turno",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Accede con tu número de celular y contraseña de conductor.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    DarkTextField(
                        value = phone,
                        onValueChange = { phone = it; errorMsg = null },
                        label = "Número de Celular",
                        placeholder = "Ej: 60001234",
                        keyboardType = KeyboardType.Phone,
                        leadingIcon = Icons.Rounded.Phone,
                        testTag = "driver_login_phone"
                    )
                    DarkTextField(
                        value = password,
                        onValueChange = { password = it; errorMsg = null },
                        label = "Contraseña",
                        isPassword = true,
                        leadingIcon = Icons.Rounded.Lock,
                        testTag = "driver_login_password"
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
                        text = "INICIAR TURNO",
                        loading = loading,
                        icon = Icons.Rounded.Login,
                        testTag = "driver_login_submit",
                        onClick = {
                            val clean = phone.filter { it.isDigit() }
                            if (clean.isEmpty() || password.isEmpty()) {
                                errorMsg = "Completa los campos."
                                return@PrimaryGoldButton
                            }
                            loading = true
                            errorMsg = null
                            scope.launch {
                                try {
                                    val driver = client.getDriver(clean)
                                    if (driver != null && driver.pass == password) {
                                        val session = DriverSession(
                                            telefono = clean,
                                            nombre = driver.nombre,
                                            email = driver.email,
                                            vehiculo = driver.vehiculo.ifBlank { "Auto" },
                                            color = driver.color.ifBlank { "Sin color" },
                                            placa = driver.placa.ifBlank { "Sin placa" }
                                        )
                                        sessionManager.saveDriverSession(session)
                                        onLoginSuccess(session)
                                    } else {
                                        errorMsg = "Celular o contraseña incorrectos."
                                    }
                                } catch (_: Exception) {
                                    errorMsg = "Error de conexión, intenta de nuevo."
                                } finally {
                                    loading = false
                                }
                            }
                        }
                    )

                    SecondaryCyanButton(
                        text = "¿No tienes cuenta? Postúlate",
                        onClick = onGoRegister,
                        icon = Icons.Rounded.DirectionsCar,
                        testTag = "driver_go_register"
                    )
                }
            }
        }
    }
}

@Composable
fun DriverRegisterScreen(
    client: FirebaseRtdbClient,
    onBack: () -> Unit,
    onRegistered: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var nombre by remember { mutableStateOf("") }
    var celular by remember { mutableStateOf("") }
    var placa by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BrandTopBar(title = "Registro de Chofer", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DarkCard(
                modifier = Modifier.widthIn(max = 440.dp),
                borderColor = TaxiCyan.copy(alpha = 0.45f),
                contentPadding = PaddingValues(22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Postulación de Conductor",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Envía tus datos. El administrador activará tu cuenta.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    DarkTextField(
                        value = nombre,
                        onValueChange = { nombre = it; errorMsg = null },
                        label = "Nombre Completo",
                        leadingIcon = Icons.Rounded.Person,
                        testTag = "reg_drv_name"
                    )
                    DarkTextField(
                        value = celular,
                        onValueChange = {
                            if (it.length <= 8) celular = it.filter { c -> c.isDigit() }
                            errorMsg = null
                        },
                        label = "Celular (8 dígitos)",
                        placeholder = "60001234",
                        keyboardType = KeyboardType.Phone,
                        leadingIcon = Icons.Rounded.Phone,
                        testTag = "reg_drv_phone"
                    )
                    DarkTextField(
                        value = placa,
                        onValueChange = { placa = it; errorMsg = null },
                        label = "Placa del Vehículo",
                        placeholder = "Ej: AB1234",
                        leadingIcon = Icons.Rounded.Pin,
                        testTag = "reg_drv_plate"
                    )
                    DarkTextField(
                        value = password,
                        onValueChange = { password = it; errorMsg = null },
                        label = "Crea una Contraseña",
                        isPassword = true,
                        leadingIcon = Icons.Rounded.Lock,
                        testTag = "reg_drv_password"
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

                    Spacer(Modifier.height(4.dp))
                    SecondaryCyanButton(
                        text = if (loading) "ENVIANDO..." else "ENVIAR POSTULACIÓN",
                        filled = true,
                        enabled = !loading,
                        testTag = "reg_drv_submit",
                        onClick = {
                            if (nombre.isBlank() || celular.length < 8 || placa.isBlank() || password.isBlank()) {
                                errorMsg = "Por favor, llena todos los campos correctamente."
                                return@SecondaryCyanButton
                            }
                            loading = true
                            scope.launch {
                                try {
                                    client.registerDriver(nombre, celular, placa, password)
                                    Toast.makeText(
                                        context,
                                        "¡Registro exitoso! Ahora aparecerás en el Admin.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    onRegistered()
                                } catch (e: Exception) {
                                    errorMsg = "Error de conexión: ${e.message}"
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
