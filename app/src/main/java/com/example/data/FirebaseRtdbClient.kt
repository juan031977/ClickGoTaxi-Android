package com.example.data

import android.content.Context
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class FirebaseRtdbClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val jpegMedia = "image/jpeg".toMediaType()

    private fun urlFor(path: String): String {
        val clean = path.trimStart('/')
        return "${FirebaseConfig.RTDB_BASE_URL}/$clean.json"
    }

    suspend fun getJsonObject(path: String): JSONObject? = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(urlFor(path)).get().build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw RuntimeException("HTTP ${res.code}")
            val body = res.body?.string()?.trim().orEmpty()
            if (body.isEmpty() || body == "null") return@withContext null
            JSONObject(body)
        }
    }

    suspend fun putJson(path: String, payload: Any) = withContext(Dispatchers.IO) {
        val bodyStr = when (payload) {
            is JSONObject -> payload.toString()
            is String -> payload
            else -> JSONObject.quote(payload.toString())
        }
        val req = Request.Builder()
            .url(urlFor(path))
            .put(bodyStr.toRequestBody(jsonMedia))
            .build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw RuntimeException("HTTP ${res.code}")
        }
    }

    suspend fun patchJson(path: String, payload: JSONObject) = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(urlFor(path))
            .patch(payload.toString().toRequestBody(jsonMedia))
            .build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw RuntimeException("HTTP ${res.code}")
        }
    }

    suspend fun deletePath(path: String) = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(urlFor(path)).delete().build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw RuntimeException("HTTP ${res.code}")
        }
    }

    /** Upload JPEG bytes directly to Firebase Storage REST API and return its public download URL */
    suspend fun uploadJpegToStorage(objectPath: String, jpegBytes: ByteArray): String =
        withContext(Dispatchers.IO) {
            try {
                val encodedName = URLEncoder.encode(objectPath, "UTF-8")
                val url = "${FirebaseConfig.STORAGE_UPLOAD_BASE}?uploadType=media&name=$encodedName"
                val req = Request.Builder()
                    .url(url)
                    .post(jpegBytes.toRequestBody(jpegMedia))
                    .build()
                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@withContext ""
                    val body = res.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val name = json.optString("name", objectPath)
                    val token = json.optString("downloadTokens", "").split(",").firstOrNull().orEmpty()
                    val encodedDownload = URLEncoder.encode(name, "UTF-8")
                    if (token.isNotEmpty()) {
                        "${FirebaseConfig.STORAGE_UPLOAD_BASE}/$encodedDownload?alt=media&token=$token"
                    } else {
                        "${FirebaseConfig.STORAGE_UPLOAD_BASE}/$encodedDownload?alt=media"
                    }
                }
            } catch (_: Exception) {
                ""
            }
        }

    // ---- PROMOS & NOTICES ----

    suspend fun fetchActivePromo(): ActivePromo? = try {
        getJsonObject("promo_activa")?.let {
            ActivePromo(
                activa = it.optBoolean("activa", false),
                tipo = it.optString("tipo", ""),
                mensaje = it.optString("mensaje", ""),
                descuento = it.optDouble("descuento", 0.0).let { d -> if (d.isNaN()) 0.0 else d }
            )
        }
    } catch (_: Exception) {
        null
    }

    suspend fun fetchGlobalNotice(): GlobalNotice? = try {
        getJsonObject("sistema/aviso_global")?.let {
            GlobalNotice(
                activo = it.optBoolean("activo", false),
                texto = it.optString("texto", "")
            )
        }
    } catch (_: Exception) {
        null
    }

    suspend fun fetchDriverUpdateConfig(): DriverUpdateConfig? = try {
        val obj = getJsonObject("config/versionConductor") ?: return null
        if (!obj.has("versionCode") || !obj.has("mensaje") || !obj.has("urlDescarga") || !obj.has("soloPrueba")) {
            return null
        }

        val versionCode = when (val raw = obj.opt("versionCode")) {
            is Number -> raw.toInt()
            is String -> raw.trim().toIntOrNull() ?: return null
            else -> return null
        }
        val mensaje = obj.optString("mensaje", "").trim()
        val urlDescarga = obj.optString("urlDescarga", "").trim()
        if (mensaje.isEmpty() || urlDescarga.isEmpty()) return null

        val soloPrueba = when (val raw = obj.opt("soloPrueba")) {
            is Boolean -> raw
            is String -> raw.trim().lowercase().let {
                when (it) {
                    "true" -> true
                    "false" -> false
                    else -> return null
                }
            }
            else -> return null
        }

        val telefonosPrueba = mutableListOf<String>()
        val rawPhones = obj.opt("telefonosPrueba")
        when (rawPhones) {
            is org.json.JSONArray -> {
                for (i in 0 until rawPhones.length()) {
                    val v = rawPhones.opt(i)?.toString()?.trim().orEmpty()
                    if (v.isNotEmpty() && v != "null") telefonosPrueba.add(v)
                }
            }
            is JSONObject -> {
                val keys = rawPhones.keys()
                while (keys.hasNext()) {
                    val v = rawPhones.opt(keys.next())?.toString()?.trim().orEmpty()
                    if (v.isNotEmpty() && v != "null") telefonosPrueba.add(v)
                }
            }
        }
        if (soloPrueba && telefonosPrueba.isEmpty()) return null

        DriverUpdateConfig(
            versionCode = versionCode,
            mensaje = mensaje,
            urlDescarga = urlDescarga,
            soloPrueba = soloPrueba,
            telefonosPrueba = telefonosPrueba
        )
    } catch (_: Exception) {
        null
    }

    // ---- PASSENGERS ----

    private fun parsePassenger(key: String, o: JSONObject): Passenger = Passenger(
        telefono = key,
        nombre = o.optString("nombre", ""),
        cedula = o.optString("cedula", ""),
        password = o.optString("password", ""),
        email = o.optString("email", ""),
        estado = o.optString("estado", "activo").lowercase(Locale.ROOT),
        fotoPasajero = o.optString("foto_pasajero", ""),
        fotoCedula = o.optString("foto_cedula", ""),
        fotoSelfieCedula = o.optString("foto_selfie_cedula", ""),
        autoAprobado = o.optBoolean("auto_aprobado", false),
        verificacion = o.optBoolean("verificacion", false),
        fechaRegistro = o.optString("fecha_registro", ""),
        estrellasPasajero = safeDouble(o, "estrellas_pasajero", safeDouble(o, "calificacion", 5.0)),
        viajesCompletados = o.optInt("viajes_completados", 0)
    )

    suspend fun getPassenger(tel: String): Passenger? {
        val clean = IntentUtils.normalizePanamaPhone(tel)
        if (clean.isEmpty()) return null
        val obj = getJsonObject("pasajeros/$clean") ?: return null
        return parsePassenger(clean, obj)
    }

    suspend fun getAllPassengers(): List<Passenger> {
        val obj = getJsonObject("pasajeros") ?: return emptyList()
        val list = mutableListOf<Passenger>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val child = obj.optJSONObject(k) ?: continue
            list.add(parsePassenger(k, child))
        }
        return list.sortedByDescending { it.fechaRegistro }
    }

    suspend fun registerPassenger(
        nombre: String,
        cedula: String,
        tel: String,
        password: String,
        fotoPerfilUrl: String,
        fotoCedulaUrl: String,
        fotoSelfieUrl: String
    ) {
        val ahora = isoNow()
        val base = JSONObject().apply {
            put("nombre", nombre.trim())
            put("cedula", cedula.trim().uppercase(Locale.ROOT))
            put("celular", tel)
            put("password", password)
            put("email", "")
            put("foto_pasajero", fotoPerfilUrl)
            put("foto_cedula", fotoCedulaUrl)
            put("foto_selfie_cedula", fotoSelfieUrl)
            put("estado", "aprobado")
            put("auto_aprobado", true)
            put("fecha_registro", ahora)
            put("fecha_aprobacion", ahora)
            put("metodo_registro", "android_nativo")
        }
        val cedKey = cedula.trim().uppercase(Locale.ROOT).replace(Regex("[^A-Za-z0-9]"), "_")
        val idx = JSONObject().apply {
            put("celular", tel)
            put("nombre", nombre.trim())
            put("fecha", ahora)
        }
        putJson("pasajeros/$tel", base)
        putJson("indice_cedulas/$cedKey", idx)
    }

    suspend fun updatePassengerProfile(
        oldTel: String,
        newTel: String,
        nombre: String,
        email: String
    ) {
        val fields = JSONObject().apply {
            put("nombre", nombre.trim())
            put("email", email.trim())
            put("celular", newTel)
        }
        if (oldTel == newTel) {
            patchJson("pasajeros/$oldTel", fields)
        } else {
            val existing = getJsonObject("pasajeros/$newTel")
            if (existing != null) throw RuntimeException("Ese número ya está registrado.")
            val oldObj = getJsonObject("pasajeros/$oldTel") ?: JSONObject()
            oldObj.put("nombre", nombre.trim())
            oldObj.put("email", email.trim())
            oldObj.put("celular", newTel)
            oldObj.put("telefono_anterior", oldTel)
            oldObj.put("migrado_en", isoNow())
            putJson("pasajeros/$newTel", oldObj)
            deletePath("pasajeros/$oldTel")
        }
    }

    suspend fun setPassengerStatus(tel: String, status: String) {
        patchJson("pasajeros/$tel", JSONObject().apply { put("estado", status) })
    }

    suspend fun deletePassenger(tel: String) {
        deletePath("pasajeros/$tel")
    }

    // ---- DRIVERS ----

    private fun parseDriver(key: String, o: JSONObject): Driver {
        val ratingsList = mutableListOf<DriverRating>()
        val califsObj = o.optJSONObject("calificaciones")
        if (califsObj != null) {
            val cKeys = califsObj.keys()
            while (cKeys.hasNext()) {
                val ck = cKeys.next()
                val co = califsObj.optJSONObject(ck) ?: continue
                val stars = safeDouble(co, "estrellas", safeDouble(co, "calificacion", 0.0))
                val texto = co.optString("comentario")
                    .ifBlank { co.optString("comentario_pasajero") }
                    .ifBlank { co.optString("texto") }
                    .ifBlank { "Sin comentario" }
                val rawFecha = co.opt("fecha")
                val fechaMs = when (rawFecha) {
                    is Number -> rawFecha.toLong()
                    is String -> rawFecha.toLongOrNull() ?: 0L
                    else -> 0L
                }
                ratingsList.add(
                    DriverRating(
                        id = ck,
                        estrellas = stars,
                        comentario = texto,
                        pasajero = co.optString("pasajero", co.optString("nombre_pasajero", "")),
                        telefonoPasajero = co.optString("telefono_pasajero", ""),
                        fechaMs = fechaMs,
                        fechaTexto = co.optString("fecha_texto", "")
                    )
                )
            }
        }
        val blockedSet = mutableSetOf<String>()
        val blockedObj = o.optJSONObject("pasajeros_bloqueados")
        if (blockedObj != null) {
            val bKeys = blockedObj.keys()
            while (bKeys.hasNext()) {
                blockedSet.add(bKeys.next())
            }
        }
        return Driver(
            telefono = key,
            nombre = o.optString("nombre", "Conductor"),
            email = o.optString("email", o.optString("correo", "")),
            vehiculo = o.optString("vehiculo", ""),
            color = o.optString("color", ""),
            placa = o.optString("placa", ""),
            pass = o.optString("pass", ""),
            estado = o.optString("estado", "pendiente").lowercase(Locale.ROOT),
            enServicio = o.optBoolean("enServicio", false),
            ultimaActividad = safeLong(o, "ultimaActividad"),
            totalGeneradoHoy = safeDouble(o, "totalGeneradoHoy", 0.0),
            ultimoDiaRegistrado = o.optString("ultimoDiaRegistrado", ""),
            deuda = safeDouble(o, "deuda", 0.0),
            ultimoDiaCobro = o.optString("ultimoDiaCobro", ""),
            fotoConductor = o.optString("foto_conductor", ""),
            fotoCarro = o.optString("foto_carro", ""),
            calificaciones = ratingsList.sortedByDescending { it.fechaMs },
            pasajerosBloqueados = blockedSet
        )
    }

    suspend fun getDriver(tel: String): Driver? {
        val clean = tel.filter { it.isDigit() }
        if (clean.isEmpty()) return null
        val obj = getJsonObject("conductores/$clean") ?: return null
        return parseDriver(clean, obj)
    }

    suspend fun getAllDrivers(): List<Driver> {
        val obj = getJsonObject("conductores") ?: return emptyList()
        val list = mutableListOf<Driver>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val child = obj.optJSONObject(k) ?: continue
            list.add(parseDriver(k, child))
        }
        return list.sortedBy { it.nombre.lowercase(Locale.ROOT) }
    }

    suspend fun countAvailableDrivers(): Int {
        val now = System.currentTimeMillis()
        val maxMs = 3 * 60 * 1000L
        return getAllDrivers().count {
            it.estado == "activo" && it.enServicio && it.ultimaActividad > 0L && (now - it.ultimaActividad) <= maxMs
        }
    }

    suspend fun registerDriver(nombre: String, celular: String, placa: String, pass: String) {
        val body = JSONObject().apply {
            put("nombre", nombre.trim())
            put("celular", celular.trim())
            put("telefono", celular.trim())
            put("placa", placa.trim().uppercase(Locale.ROOT))
            put("pass", pass)
            put("estado", "pendiente")
        }
        putJson("conductores/$celular", body)
    }

    suspend fun updateDriverHeartbeat(tel: String, online: Boolean) {
        patchJson(
            "conductores/$tel",
            JSONObject().apply {
                put("enServicio", online)
                put("ultimaActividad", System.currentTimeMillis())
            }
        )
    }

    suspend fun setDriverEnServicio(tel: String, enServicio: Boolean) {
        val clean = tel.filter { it.isDigit() }
        if (clean.isEmpty()) return
        patchJson(
            "conductores/$clean",
            JSONObject().apply {
                put("enServicio", enServicio)
            }
        )
    }

    suspend fun writeDriverLastActivity(tel: String, timestampMs: Long = System.currentTimeMillis()) {
        val clean = tel.filter { it.isDigit() }
        if (clean.isEmpty()) return
        patchJson(
            "conductores/$clean",
            JSONObject().apply {
                put("ultimaActividad", timestampMs)
            }
        )
    }

    suspend fun saveDriverFcmToken(tel: String, fcmToken: String) {
        val clean = tel.filter { it.isDigit() }
        if (clean.isEmpty() || fcmToken.isBlank()) return
        patchJson(
            "conductores/$clean",
            JSONObject().apply {
                put("fcmToken", fcmToken)
            }
        )
    }

    suspend fun setDriverStatus(tel: String, estado: String) {
        val p = JSONObject().apply { put("estado", estado) }
        if (estado != "activo") p.put("enServicio", false)
        patchJson("conductores/$tel", p)
    }

    suspend fun markDriverPaid(tel: String) {
        patchJson(
            "conductores/$tel",
            JSONObject().apply {
                put("deuda", 0)
                put("estado", "activo")
                put("ultimoDiaCobro", IntentUtils.todayPanama())
            }
        )
    }

    suspend fun deleteDriver(tel: String) {
        deletePath("conductores/$tel")
    }

    suspend fun massBlockDriversDailyQuota() {
        val all = getAllDrivers()
        val patch = JSONObject()
        all.filter { it.estado != "pendiente" }.forEach { d ->
            patch.put("${d.telefono}/estado", "bloqueado")
            patch.put("${d.telefono}/deuda", 2.00)
            patch.put("${d.telefono}/enServicio", false)
        }
        if (patch.length() > 0) patchJson("conductores", patch)
    }

    suspend fun totalSystemReset() {
        deletePath("viajes")
        val all = getAllDrivers()
        val patch = JSONObject()
        all.forEach { d ->
            patch.put("${d.telefono}/deuda", 0)
            patch.put("${d.telefono}/estado", "activo")
        }
        if (patch.length() > 0) patchJson("conductores", patch)
    }

    suspend fun clearDriverCommentTexts(tel: String) {
        val califs = getJsonObject("conductores/$tel/calificaciones") ?: return
        val keys = califs.keys()
        while (keys.hasNext()) {
            val ck = keys.next()
            patchJson(
                "conductores/$tel/calificaciones/$ck",
                JSONObject().apply {
                    put("comentario", JSONObject.NULL)
                    put("comentario_pasajero", JSONObject.NULL)
                }
            )
        }
    }

    suspend fun blockPassengerForDriver(driverTel: String, passengerTel: String, passengerName: String) {
        val cleanPas = passengerTel.filter { it.isDigit() }
        if (cleanPas.isEmpty()) return
        putJson(
            "conductores/$driverTel/pasajeros_bloqueados/$cleanPas",
            JSONObject().apply {
                put("nombre", passengerName)
                put("fecha", isoNow())
                put("motivo", "bloqueo_desde_panel")
            }
        )
    }

    suspend fun checkAndResetDriverDailyEarnings(driver: Driver): Double {
        val hoy = IntentUtils.todayPanama()
        val ult = driver.ultimoDiaRegistrado.ifBlank { hoy }
        if (ult != hoy) {
            if (driver.totalGeneradoHoy > 0.0) {
                val repObj = getJsonObject("reportes_diarios/${driver.telefono}/$ult") ?: JSONObject()
                repObj.put("total", driver.totalGeneradoHoy)
                repObj.put("fecha", ult)
                repObj.put("diaNombre", IntentUtils.dayLabel(ult))
                putJson("reportes_diarios/${driver.telefono}/$ult", repObj)
            }
            patchJson(
                "conductores/${driver.telefono}",
                JSONObject().apply {
                    put("totalGeneradoHoy", 0.0)
                    put("ultimoDiaRegistrado", hoy)
                }
            )
            return 0.0
        } else if (driver.ultimoDiaRegistrado.isBlank()) {
            patchJson("conductores/${driver.telefono}", JSONObject().apply { put("ultimoDiaRegistrado", hoy) })
        }
        return driver.totalGeneradoHoy
    }

    suspend fun getDriverLast6DaysReports(tel: String): List<DailyReport> {
        val obj = getJsonObject("reportes_diarios/$tel") ?: return emptyList()
        val list = mutableListOf<DailyReport>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val r = obj.optJSONObject(k) ?: continue
            var total = safeDouble(r, "total", 0.0)
            if (total == 0.0) {
                val viajesObj = r.optJSONObject("viajes")
                if (viajesObj != null) {
                    val vk = viajesObj.keys()
                    while (vk.hasNext()) {
                        val vo = viajesObj.optJSONObject(vk.next()) ?: continue
                        total += safeDouble(vo, "precio", 0.0)
                    }
                }
            }
            val fecha = r.optString("fecha", k)
            val diaNombre = r.optString("diaNombre", fecha)
            if (total > 0.0 || r.has("fecha") || r.has("diaNombre")) {
                list.add(DailyReport(fechaKey = k, diaNombre = diaNombre, total = total))
            }
        }
        return list.sortedByDescending { it.fechaKey }.take(6)
    }

    suspend fun saveOrMigrateDriverProfile(
        oldTel: String,
        newTel: String,
        nombre: String,
        email: String,
        vehiculo: String,
        color: String,
        placa: String
    ) {
        val basicos = JSONObject().apply {
            put("nombre", nombre.trim())
            put("telefono", newTel)
            put("celular", newTel)
            put("email", email.trim())
            put("vehiculo", vehiculo.trim())
            put("color", color.trim())
            put("placa", placa.trim())
        }
        if (oldTel.isBlank() || oldTel == newTel) {
            patchJson("conductores/$newTel", basicos)
            return
        }
        if (getJsonObject("conductores/$newTel") != null) {
            throw RuntimeException("Ese número ya está registrado como conductor.")
        }
        val oldData = getJsonObject("conductores/$oldTel") ?: JSONObject()
        oldData.put("nombre", nombre.trim())
        oldData.put("telefono", newTel)
        oldData.put("celular", newTel)
        oldData.put("email", email.trim())
        oldData.put("vehiculo", vehiculo.trim())
        oldData.put("color", color.trim())
        oldData.put("placa", placa.trim())
        oldData.put("telefono_anterior", oldTel)
        oldData.put("migrado_en", isoNow())
        putJson("conductores/$newTel", oldData)

        val rep = getJsonObject("reportes_diarios/$oldTel")
        if (rep != null) {
            putJson("reportes_diarios/$newTel", rep)
            deletePath("reportes_diarios/$oldTel")
        }
        val viajes = getAllTrips()
        viajes.filter { it.conductorCel == oldTel }.forEach { v ->
            patchJson(
                "viajes/${v.id}",
                JSONObject().apply {
                    put("conductorCel", newTel)
                    put("conductorNombre", nombre.trim())
                }
            )
        }
        deletePath("conductores/$oldTel")
    }

    suspend fun uploadDriverPhoto(tel: String, type: String, jpegBytes: ByteArray): String {
        val url = uploadJpegToStorage("conductores/$tel/$type.jpg", jpegBytes)
        if (url.isNotEmpty()) {
            val field = if (type == "perfil") "foto_conductor" else "foto_carro"
            patchJson("conductores/$tel", JSONObject().apply { put(field, url) })
        }
        return url
    }

    // ---- TRIPS ----

    private fun parseTrip(key: String, o: JSONObject): Trip = Trip(
        id = key,
        origen = o.optString("origen", ""),
        destino = o.optString("destino", ""),
        precio = o.optString("precio", "B/. 0.00"),
        precioNumerico = safeDouble(
            o,
            "precio_numerico",
            o.optString("precio", "0").replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
        ),
        estado = o.optString("estado", "pendiente"),
        timestamp = safeLong(o, "timestamp"),
        tiempoAsignacion = safeLong(o, "tiempoAsignacion"),
        pasajeroNombre = o.optString("pasajero_nombre", o.optString("nombre", "Pasajero")),
        telefono = o.optString("telefono", o.optString("pasajero_celular", o.optString("celular", ""))),
        metodoPago = o.optString("metodo_pago", "efectivo"),
        fotoPasajero = o.optString("foto_pasajero", ""),
        tipoRuta = o.optString("tipo_ruta", "externa"),
        conductorNombre = o.optString("conductorNombre", o.optString("conductor_nombre", "")),
        conductorCel = o.optString("conductorCel", o.optString("telefono_conductor", "")),
        conductorVehiculo = o.optString("conductorVehiculo", ""),
        conductorColor = o.optString("conductorColor", ""),
        conductorPlaca = o.optString("conductorPlaca", ""),
        devueltoPorTiempo = o.optBoolean("devuelto_por_tiempo", false)
    )

    suspend fun getTrip(id: String): Trip? {
        val obj = getJsonObject("viajes/$id") ?: return null
        return parseTrip(id, obj)
    }

    suspend fun getAllTrips(): List<Trip> {
        val obj = getJsonObject("viajes") ?: return emptyList()
        val list = mutableListOf<Trip>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val child = obj.optJSONObject(k) ?: continue
            list.add(parseTrip(k, child))
        }
        return list.sortedByDescending { it.timestamp }
    }

    suspend fun createTrip(
        origen: String,
        destino: String,
        precioText: String,
        precioNumeric: Double,
        pasajeroNombre: String,
        telefono: String,
        metodoPago: String,
        fotoPasajero: String?,
        tipoRuta: String
    ): String {
        val id = System.currentTimeMillis().toString()
        val body = JSONObject().apply {
            put("origen", origen)
            put("destino", destino)
            put("precio", precioText)
            put("precio_numerico", precioNumeric)
            put("estado", "pendiente")
            put("timestamp", id.toLong())
            put("pasajero_nombre", pasajeroNombre)
            put("telefono", telefono)
            put("metodo_pago", metodoPago)
            if (!fotoPasajero.isNullOrBlank()) put("foto_pasajero", fotoPasajero)
            put("tipo_ruta", tipoRuta)
        }
        putJson("viajes/$id", body)
        enqueuePush(id, origen, destino, precioText)
        return id
    }

    suspend fun enqueuePush(viajeId: String, origen: String, destino: String, precio: String) {
        try {
            putJson(
                "cola_push/$viajeId",
                JSONObject().apply {
                    put("viajeId", viajeId)
                    put("title", "🚕 ¡Nuevo viaje disponible!")
                    put("body", "De $origen a $destino - $precio")
                    put("origen", origen)
                    put("destino", destino)
                    put("precio", precio)
                    put("url", "/PreetyTaxi/panel_trabajo.html")
                    put("creado_en", System.currentTimeMillis())
                    put("enviado", false)
                }
            )
        } catch (_: Exception) {
        }
    }

    suspend fun acceptTrip(tripId: String, driver: DriverSession) {
        patchJson(
            "viajes/$tripId",
            JSONObject().apply {
                put("estado", "conductor_asignado")
                put("conductorNombre", driver.nombre)
                put("conductorCel", driver.telefono)
                put("conductorVehiculo", driver.vehiculo)
                put("conductorColor", driver.color)
                put("conductorPlaca", driver.placa)
                put("tiempoAsignacion", System.currentTimeMillis())
            }
        )
    }

    suspend fun updateTripStatus(tripId: String, status: String) {
        patchJson("viajes/$tripId", JSONObject().apply { put("estado", status) })
    }

    suspend fun revertTripToPending(tripId: String, autoTimeout: Boolean) {
        val patch = JSONObject().apply {
            put("estado", "pendiente")
            put("conductorCel", JSONObject.NULL)
            put("conductorNombre", JSONObject.NULL)
            put("conductorVehiculo", JSONObject.NULL)
            put("conductorColor", JSONObject.NULL)
            put("conductorPlaca", JSONObject.NULL)
            put("tiempoAsignacion", JSONObject.NULL)
            if (autoTimeout) {
                put("devuelto_por_tiempo", true)
                put("devuelto_en", System.currentTimeMillis())
            }
        }
        patchJson("viajes/$tripId", patch)
    }

    suspend fun cancelTrip(tripId: String, reason: String = "cliente") {
        patchJson(
            "viajes/$tripId",
            JSONObject().apply {
                put("estado", "cancelado")
                put("motivo_cancelacion", reason)
                put("reseteado_en", System.currentTimeMillis())
            }
        )
    }

    suspend fun adminResetTrip(tripId: String, conductorCel: String, adminUser: String) {
        patchJson(
            "viajes/$tripId",
            JSONObject().apply {
                put("estado", "cancelado_por_admin")
                put("motivo_cancelacion", "reseteo_admin_panel")
                put("reseteado_por", adminUser)
                put("reseteado_en", System.currentTimeMillis())
            }
        )
        val cleanCond = conductorCel.filter { it.isDigit() }
        if (cleanCond.isNotEmpty()) {
            patchJson(
                "conductores/$cleanCond",
                JSONObject().apply {
                    put("enServicio", false)
                    put("viajeActivo", JSONObject.NULL)
                    put("viaje_actual", JSONObject.NULL)
                }
            )
        }
    }

    suspend fun completeTripAndRecordEarnings(trip: Trip, driverTel: String) {
        val hoy = IntentUtils.todayPanama()
        val price = if (trip.precioNumerico > 0.0) {
            trip.precioNumerico
        } else {
            trip.precio.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
        }

        patchJson(
            "viajes/${trip.id}",
            JSONObject().apply {
                put("estado", "completado")
                put("precio_numerico", price)
            }
        )

        val currentDriver = getJsonObject("conductores/$driverTel") ?: JSONObject()
        val newTodayTotal = safeDouble(currentDriver, "totalGeneradoHoy", 0.0) + price
        patchJson(
            "conductores/$driverTel",
            JSONObject().apply {
                put("totalGeneradoHoy", newTodayTotal)
                put("ultimoDiaRegistrado", hoy)
            }
        )

        putJson(
            "reportes_diarios/$driverTel/$hoy/viajes/${trip.id}",
            JSONObject().apply {
                put("origen", trip.origen.ifBlank { "No especificado" })
                put("destino", trip.destino.ifBlank { "No especificado" })
                put("precio", price)
                put("cliente", trip.pasajeroNombre.ifBlank { "Cliente" })
                put("timestamp", System.currentTimeMillis())
            }
        )

        val currentRep = getJsonObject("reportes_diarios/$driverTel/$hoy") ?: JSONObject()
        val newRepTotal = safeDouble(currentRep, "total", 0.0) + price
        patchJson(
            "reportes_diarios/$driverTel/$hoy",
            JSONObject().apply {
                put("total", newRepTotal)
                put("fecha", hoy)
                put("diaNombre", IntentUtils.dayLabel(hoy))
            }
        )
    }

    suspend fun submitDriverRating(
        tripId: String,
        driverCel: String,
        stars: Int,
        comment: String,
        passengerName: String,
        passengerPhone: String
    ) {
        val cleanComment = comment.trim().ifBlank { "Sin comentario" }
        patchJson(
            "viajes/$tripId",
            JSONObject().apply {
                put("calificacion_conductor", stars)
                put("comentario_pasajero", cleanComment)
            }
        )
        val cleanDriver = driverCel.filter { it.isDigit() }
        if (cleanDriver.isNotEmpty()) {
            putJson(
                "conductores/$cleanDriver/calificaciones/$tripId",
                JSONObject().apply {
                    put("estrellas", stars)
                    put("comentario", cleanComment)
                    put("comentario_pasajero", cleanComment)
                    put("pasajero", passengerName.ifBlank { "Pasajero" })
                    put("telefono_pasajero", passengerPhone)
                    put("fecha", System.currentTimeMillis())
                    put("fecha_texto", IntentUtils.readableNow())
                }
            )
        }
    }

    suspend fun submitComplaint(
        viajeId: String,
        pasajero: String,
        telefonoPasajero: String,
        mensaje: String
    ) {
        val id = System.currentTimeMillis().toString()
        putJson(
            "quejas/$id",
            JSONObject().apply {
                put("viajeID", viajeId.ifBlank { "Sin viaje activo" })
                put("pasajero", pasajero.ifBlank { "Anónimo" })
                put("telefono_pasajero", telefonoPasajero)
                put("mensaje", mensaje.trim())
                put("fecha", IntentUtils.readableNow())
                put("estado", "pendiente_revision")
            }
        )
    }

    // ---- ADMIN AUTH ----

    suspend fun loginAdmin(user: String, pass: String): AdminSession? {
        val cleanUser = user.trim().lowercase(Locale.ROOT)
        val data = getJsonObject("admins/$cleanUser") ?: return null
        val passwordNode = data.opt("password")
        val valid = when (passwordNode) {
            is String -> passwordNode == pass
            is Number -> passwordNode.toString() == pass
            is JSONObject -> passwordNode.has(pass)
            else -> data.has(pass)
        }
        return if (valid) {
            AdminSession(user = cleanUser, nombre = data.optString("nombre", cleanUser))
        } else {
            null
        }
    }

    // ---- EXTERNAL DISTANCE ESTIMATE (Android Geocoder + Haversine road factor) ----

    @Suppress("DEPRECATION")
    suspend fun estimateExternalDistanceKm(
        context: Context,
        originLabel: String,
        destinationQuery: String
    ): Double? = withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(context, Locale("es", "PA"))
            val origRes = geocoder.getFromLocationName(
                "$originLabel, Brisas del Golf, San Miguelito, Panamá",
                1
            )
            val destRes = geocoder.getFromLocationName(
                "$destinationQuery, Panamá",
                1
            )
            val origLat = origRes?.firstOrNull()?.latitude ?: 9.0729
            val origLng = origRes?.firstOrNull()?.longitude ?: -79.4451
            val destLoc = destRes?.firstOrNull() ?: return@withContext null
            val airKm = haversineKm(origLat, origLng, destLoc.latitude, destLoc.longitude)
            // Multiply straight-line distance by 1.32 typical urban road factor
            (airKm * 1.32).coerceAtLeast(0.8)
        } catch (_: Exception) {
            null
        }
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    private fun safeDouble(o: JSONObject, key: String, fallback: Double): Double {
        val v = o.opt(key) ?: return fallback
        return when (v) {
            is Number -> v.toDouble()
            is String -> v.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: fallback
            else -> fallback
        }
    }

    private fun safeLong(o: JSONObject, key: String): Long {
        val v = o.opt(key) ?: return 0L
        return when (v) {
            is Number -> v.toLong()
            is String -> v.toLongOrNull() ?: 0L
            else -> 0L
        }
    }

    private fun isoNow(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
}
