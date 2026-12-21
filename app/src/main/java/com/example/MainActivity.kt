package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.data.DriverSession
import com.example.data.FirebaseConfig
import com.example.data.FirebaseRtdbClient
import com.example.data.PassengerSession
import com.example.data.SessionManager
import com.example.data.TaxiAudioManager
import com.example.notifications.TripNotificationHelper
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.DriverLoginScreen
import com.example.ui.screens.DriverPanelScreen
import com.example.ui.screens.DriverRegisterScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PassengerLoginScreen
import com.example.ui.screens.PassengerRegisterScreen
import com.example.ui.screens.PassengerRideScreen
import com.example.ui.theme.ClickGoTaxiTheme

private enum class AppRoute {
    HOME,
    PASSENGER_LOGIN,
    PASSENGER_REGISTER,
    PASSENGER_RIDE,
    DRIVER_LOGIN,
    DRIVER_REGISTER,
    DRIVER_PANEL,
    ADMIN_PANEL
}

class MainActivity : ComponentActivity() {

    private lateinit var audioManager: TaxiAudioManager
    private val openDriverPanelTrigger = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        TripNotificationHelper.ensureNotificationChannel(applicationContext)
        handleNotificationIntent(intent)

        val client = FirebaseRtdbClient()
        val sessionManager = SessionManager(applicationContext)
        audioManager = TaxiAudioManager(applicationContext)

        setContent {
            ClickGoTaxiTheme {
                ClickGoTaxiApp(
                    client = client,
                    sessionManager = sessionManager,
                    audioManager = audioManager,
                    openDriverPanelTrigger = openDriverPanelTrigger.intValue
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent == null) return
        val openRoute = intent.getStringExtra(FirebaseConfig.EXTRA_OPEN_ROUTE)
        val hasTripPayload = !intent.getStringExtra(FirebaseConfig.EXTRA_TRIP_ID).isNullOrBlank() ||
            !intent.getStringExtra("viajeId").isNullOrBlank() ||
            (intent.getStringExtra("url")?.contains("panel_trabajo") == true)
        if (openRoute == FirebaseConfig.ROUTE_DRIVER_PANEL || hasTripPayload) {
            openDriverPanelTrigger.intValue += 1
        }
    }

    override fun onDestroy() {
        audioManager.release()
        super.onDestroy()
    }
}

@Composable
private fun ClickGoTaxiApp(
    client: FirebaseRtdbClient,
    sessionManager: SessionManager,
    audioManager: TaxiAudioManager,
    openDriverPanelTrigger: Int
) {
    var route by rememberSaveable { mutableStateOf(AppRoute.HOME) }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var passengerSession by remember { mutableStateOf<PassengerSession?>(sessionManager.getPassengerSession()) }
    var driverSession by remember { mutableStateOf<DriverSession?>(sessionManager.getDriverSession()) }

    LaunchedEffect(openDriverPanelTrigger) {
        if (openDriverPanelTrigger > 0) {
            showSplash = false
            val existing = sessionManager.getDriverSession()
            if (existing != null) {
                driverSession = existing
                route = AppRoute.DRIVER_PANEL
            } else {
                route = AppRoute.DRIVER_LOGIN
            }
        }
    }

    when (route) {
        AppRoute.HOME -> HomeScreen(
            client = client,
            showSplashInitially = showSplash,
            onSplashFinished = { showSplash = false },
            onPassengerLogin = {
                val existing = sessionManager.getPassengerSession()
                if (existing != null) {
                    passengerSession = existing
                    route = AppRoute.PASSENGER_RIDE
                } else {
                    route = AppRoute.PASSENGER_LOGIN
                }
            },
            onPassengerRegister = { route = AppRoute.PASSENGER_REGISTER },
            onDriverLogin = {
                val existing = sessionManager.getDriverSession()
                if (existing != null) {
                    driverSession = existing
                    route = AppRoute.DRIVER_PANEL
                } else {
                    route = AppRoute.DRIVER_LOGIN
                }
            },
            onDriverRegister = { route = AppRoute.DRIVER_REGISTER },
            onOpenAdmin = { route = AppRoute.ADMIN_PANEL }
        )

        AppRoute.PASSENGER_LOGIN -> PassengerLoginScreen(
            client = client,
            sessionManager = sessionManager,
            onBack = { route = AppRoute.HOME },
            onGoRegister = { route = AppRoute.PASSENGER_REGISTER },
            onLoginSuccess = { s ->
                passengerSession = s
                route = AppRoute.PASSENGER_RIDE
            }
        )

        AppRoute.PASSENGER_REGISTER -> PassengerRegisterScreen(
            client = client,
            sessionManager = sessionManager,
            onBack = { route = AppRoute.HOME },
            onGoLogin = { route = AppRoute.PASSENGER_LOGIN },
            onRegisterSuccess = { s ->
                passengerSession = s
                route = AppRoute.PASSENGER_RIDE
            }
        )

        AppRoute.PASSENGER_RIDE -> {
            val s = passengerSession ?: sessionManager.getPassengerSession()
            if (s == null) {
                route = AppRoute.PASSENGER_LOGIN
            } else {
                PassengerRideScreen(
                    client = client,
                    sessionManager = sessionManager,
                    audioManager = audioManager,
                    initialSession = s,
                    onBack = { route = AppRoute.HOME },
                    onLogout = {
                        sessionManager.clearPassengerSession()
                        passengerSession = null
                        route = AppRoute.HOME
                    }
                )
            }
        }

        AppRoute.DRIVER_LOGIN -> DriverLoginScreen(
            client = client,
            sessionManager = sessionManager,
            onBack = { route = AppRoute.HOME },
            onGoRegister = { route = AppRoute.DRIVER_REGISTER },
            onLoginSuccess = { s ->
                driverSession = s
                route = AppRoute.DRIVER_PANEL
            }
        )

        AppRoute.DRIVER_REGISTER -> DriverRegisterScreen(
            client = client,
            onBack = { route = AppRoute.HOME },
            onRegistered = { route = AppRoute.HOME }
        )

        AppRoute.DRIVER_PANEL -> {
            val s = driverSession ?: sessionManager.getDriverSession()
            if (s == null) {
                route = AppRoute.DRIVER_LOGIN
            } else {
                DriverPanelScreen(
                    client = client,
                    sessionManager = sessionManager,
                    audioManager = audioManager,
                    initialSession = s,
                    onBack = { route = AppRoute.HOME },
                    onLogout = {
                        sessionManager.clearDriverSession()
                        driverSession = null
                        route = AppRoute.HOME
                    }
                )
            }
        }

        AppRoute.ADMIN_PANEL -> AdminPanelScreen(
            client = client,
            sessionManager = sessionManager,
            onBack = { route = AppRoute.HOME }
        )
    }
}
