package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ActivePromo
import com.example.data.FirebaseRtdbClient
import com.example.data.IntentUtils
import com.example.ui.components.DarkCard
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.SecondaryCyanButton
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnCyan
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SuccessTintBg
import com.example.ui.theme.TaxiCyan
import com.example.ui.theme.TaxiCyanDark
import com.example.ui.theme.TaxiGold
import com.example.ui.theme.TaxiGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    client: FirebaseRtdbClient,
    showSplashInitially: Boolean,
    onSplashFinished: () -> Unit,
    onPassengerLogin: () -> Unit,
    onPassengerRegister: () -> Unit,
    onDriverLogin: () -> Unit,
    onDriverRegister: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    var selectedRole by rememberSaveable { mutableStateOf("pasajero") }
    var activePromo by remember { mutableStateOf<ActivePromo?>(null) }

    LaunchedEffect(Unit) {
        activePromo = client.fetchActivePromo()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Subtle atmospheric hero image at the top
        Image(
            painter = painterResource(id = R.drawable.img_taxi_hero_banner_1797816603551),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(265.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBg.copy(alpha = 0.45f),
                            ObsidianBg.copy(alpha = 0.85f),
                            ObsidianBg
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(28.dp))

                // Emblem badge
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CardSurface,
                    border = BorderStroke(1.5.dp, TaxiCyan.copy(alpha = 0.6f)),
                    tonalElevation = 6.dp
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_taxi_logo_1797816600969),
                        contentDescription = "Logo Click & Go Taxi",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(84.dp)
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Click & Go",
                        style = MaterialTheme.typography.displayLarge,
                        color = TaxiCyan
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = TaxiGold,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "TAXI",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = ObsidianBg,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.tagline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )

                Spacer(Modifier.height(22.dp))

                // Live promo_activa banner from Firebase RTDB
                val promo = activePromo
                AnimatedVisibility(visible = promo != null && promo.activa) {
                    if (promo != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = SuccessTintBg,
                            border = BorderStroke(1.5.dp, TaxiGreen)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CardGiftcard,
                                    contentDescription = null,
                                    tint = TaxiGreen,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = "PROMO ACTIVA: ${promo.tipo} - ${promo.mensaje} - Descuento ${IntentUtils.formatMoney(promo.descuento)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Role Selector Pill
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(999.dp),
                    color = ElevatedSurface,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RoleTab(
                            title = stringResource(R.string.role_passenger),
                            icon = Icons.Rounded.Person,
                            selected = selectedRole == "pasajero",
                            onClick = { selectedRole = "pasajero" },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("role_passenger_tab")
                        )
                        RoleTab(
                            title = stringResource(R.string.role_driver),
                            icon = Icons.Rounded.LocalTaxi,
                            selected = selectedRole == "conductor",
                            onClick = { selectedRole = "conductor" },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("role_driver_tab")
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Role Card
                AnimatedContent(
                    targetState = selectedRole,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    label = "role_card_transition"
                ) { role ->
                    if (role == "pasajero") {
                        DarkCard(
                            borderColor = SubtleBorder,
                            contentPadding = PaddingValues(22.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.passenger_card_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Rutas internas y externas en Brisas del Golf y todo Panamá con tarifas claras.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                PrimaryGoldButton(
                                    text = stringResource(R.string.btn_login_passenger),
                                    onClick = onPassengerLogin,
                                    icon = Icons.Rounded.LocalTaxi,
                                    testTag = "btn_passenger_login"
                                )
                                SecondaryCyanButton(
                                    text = stringResource(R.string.btn_register_passenger),
                                    onClick = onPassengerRegister,
                                    icon = Icons.Rounded.PersonAdd,
                                    testTag = "btn_passenger_register"
                                )
                            }
                        }
                    } else {
                        DarkCard(
                            borderColor = TaxiCyan.copy(alpha = 0.45f),
                            contentPadding = PaddingValues(22.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.driver_card_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Recibe alertas sonoras en tiempo real, administra tus viajes y mira tus ganancias diarias.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                PrimaryGoldButton(
                                    text = stringResource(R.string.btn_login_driver),
                                    onClick = onDriverLogin,
                                    icon = Icons.Rounded.Login,
                                    testTag = "btn_driver_login"
                                )
                                SecondaryCyanButton(
                                    text = stringResource(R.string.btn_register_driver),
                                    onClick = onDriverRegister,
                                    icon = Icons.Rounded.DirectionsCar,
                                    testTag = "btn_driver_register"
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(26.dp))

                // Subtle Admin access pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenAdmin)
                        .testTag("btn_open_admin")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "Acceso Administrador",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Panel Administrador",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.footer_copyright),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(12.dp))
            }
        }

        // Animated cinematic splash overlay (tap anywhere to skip)
        AnimatedVisibility(
            visible = showSplashInitially,
            exit = fadeOut(tween(420))
        ) {
            SplashIntroOverlay(onFinish = onSplashFinished)
        }
    }
}

@Composable
private fun RoleTab(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) TaxiCyan else Color.Transparent
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) OnCyan else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) OnCyan else TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SplashIntroOverlay(onFinish: () -> Unit) {
    var phase by remember { mutableStateOf(1) }

    LaunchedEffect(Unit) {
        delay(1200)
        phase = 2
        delay(1200)
        onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (phase == 1) Brush.verticalGradient(listOf(ObsidianBg, ObsidianBg))
                else Brush.linearGradient(listOf(TaxiCyan, TaxiCyanDark))
            )
            .clickable { onFinish() },
        contentAlignment = Alignment.Center
    ) {
        if (phase == 1) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .border(3.dp, TaxiCyan, CircleShape)
                        .background(CardSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "CGT",
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary,
                        letterSpacing = 2.sp
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "CLICK & GO TAXI",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    letterSpacing = 1.5.sp
                )
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "TU TAXI",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 44.sp),
                    color = TextPrimary
                )
                Text(
                    text = "A UN CLICK",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 44.sp),
                    color = TaxiGold
                )
            }
        }
    }
}
