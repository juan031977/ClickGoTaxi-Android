package com.example.data

data class Passenger(
    val telefono: String = "",
    val nombre: String = "",
    val cedula: String = "",
    val password: String = "",
    val email: String = "",
    val estado: String = "activo",
    val fotoPasajero: String = "",
    val fotoCedula: String = "",
    val fotoSelfieCedula: String = "",
    val autoAprobado: Boolean = false,
    val verificacion: Boolean = false,
    val fechaRegistro: String = "",
    val estrellasPasajero: Double = 5.0,
    val viajesCompletados: Int = 0
)

data class DriverRating(
    val id: String = "",
    val estrellas: Double = 0.0,
    val comentario: String = "",
    val pasajero: String = "",
    val telefonoPasajero: String = "",
    val fechaMs: Long = 0L,
    val fechaTexto: String = ""
)

data class Driver(
    val telefono: String = "",
    val nombre: String = "",
    val email: String = "",
    val vehiculo: String = "",
    val color: String = "",
    val placa: String = "",
    val pass: String = "",
    val estado: String = "pendiente",
    val enServicio: Boolean = false,
    val ultimaActividad: Long = 0L,
    val totalGeneradoHoy: Double = 0.0,
    val ultimoDiaRegistrado: String = "",
    val deuda: Double = 0.0,
    val ultimoDiaCobro: String = "",
    val fotoConductor: String = "",
    val fotoCarro: String = "",
    val calificaciones: List<DriverRating> = emptyList(),
    val pasajerosBloqueados: Set<String> = emptySet()
) {
    val promedioEstrellas: Double
        get() = if (calificaciones.isEmpty()) 5.0
        else calificaciones.map { it.estrellas }.average()

    val textoRating: String
        get() = if (calificaciones.isEmpty()) "5.0 ⭐ (Nuevo)"
        else "${String.format("%.1f", promedioEstrellas)} ⭐ (${calificaciones.size} viajes)"
}

data class Trip(
    val id: String = "",
    val origen: String = "",
    val destino: String = "",
    val precio: String = "B/. 0.00",
    val precioNumerico: Double = 0.0,
    val estado: String = "pendiente",
    val timestamp: Long = 0L,
    val tiempoAsignacion: Long = 0L,
    val pasajeroNombre: String = "Pasajero",
    val telefono: String = "",
    val metodoPago: String = "efectivo",
    val fotoPasajero: String = "",
    val tipoRuta: String = "externa",
    val conductorNombre: String = "",
    val conductorCel: String = "",
    val conductorVehiculo: String = "",
    val conductorColor: String = "",
    val conductorPlaca: String = "",
    val devueltoPorTiempo: Boolean = false
)

data class DailyReport(
    val fechaKey: String = "",
    val diaNombre: String = "",
    val total: Double = 0.0
)

data class ActivePromo(
    val activa: Boolean = false,
    val tipo: String = "",
    val mensaje: String = "",
    val descuento: Double = 0.0
)

data class GlobalNotice(
    val activo: Boolean = false,
    val texto: String = ""
)

data class DriverUpdateConfig(
    val versionCode: Int,
    val mensaje: String,
    val urlDescarga: String,
    val soloPrueba: Boolean,
    val telefonosPrueba: List<String>
)

data class PromoBanner(
    val id: String,
    val titulo: String,
    val promo: String,
    val img: String,
    val badge: String,
    val whatsapp: String,
    val instagram: String
)

data class PassengerVerificationInfo(
    val verificado: Boolean,
    val cedulaTapada: String,
    val estrellas: Double,
    val viajes: Int
)

enum class TariffCategory(val id: String, val label: String) {
    CALLE("calle", "Calles Brisas"),
    MALL("mall", "Super/Mall"),
    PH("ph", "PH"),
    VILLAS("villas", "Villas del Golf"),
    ESCUELAS("escuelas", "Escuelas"),
    OTROS("otros", "Otras Zonas"),
    ESTACION("estacion", "Estación L2")
}

data class DriverSession(
    val telefono: String,
    val nombre: String,
    val email: String = "",
    val vehiculo: String = "",
    val color: String = "",
    val placa: String = ""
)

data class PassengerSession(
    val telefono: String,
    val nombre: String,
    val foto: String = ""
)

data class AdminSession(
    val user: String,
    val nombre: String
)
