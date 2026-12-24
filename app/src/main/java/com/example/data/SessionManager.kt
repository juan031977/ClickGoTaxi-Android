package com.example.data

import android.content.Context

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("clickgo_taxi_prefs", Context.MODE_PRIVATE)

    // ---- Passenger ----
    fun savePassengerSession(session: PassengerSession) {
        prefs.edit()
            .putString("pas_tel", session.telefono)
            .putString("pas_nombre", session.nombre)
            .putString("pas_foto", session.foto)
            .apply()
    }

    fun getPassengerSession(): PassengerSession? {
        val tel = prefs.getString("pas_tel", null) ?: return null
        if (tel.isBlank()) return null
        return PassengerSession(
            telefono = tel,
            nombre = prefs.getString("pas_nombre", "") ?: "",
            foto = prefs.getString("pas_foto", "") ?: ""
        )
    }

    fun clearPassengerSession() {
        prefs.edit()
            .remove("pas_tel")
            .remove("pas_nombre")
            .remove("pas_foto")
            .apply()
    }

    fun saveActiveTripId(passengerTel: String, tripId: String) {
        val clean = IntentUtils.normalizePanamaPhone(passengerTel)
        prefs.edit()
            .putString("viaje_activo_$clean", tripId)
            .putString("viaje_activo_global", tripId)
            .apply()
    }

    fun getActiveTripId(passengerTel: String): String? {
        val clean = IntentUtils.normalizePanamaPhone(passengerTel)
        return prefs.getString("viaje_activo_$clean", null)
            ?: prefs.getString("viaje_activo_global", null)
    }

    fun clearActiveTripId(passengerTel: String) {
        val clean = IntentUtils.normalizePanamaPhone(passengerTel)
        prefs.edit()
            .remove("viaje_activo_$clean")
            .remove("viaje_activo_global")
            .apply()
    }

    // ---- Driver ----
    fun saveDriverSession(session: DriverSession) {
        prefs.edit()
            .putString("drv_tel", session.telefono)
            .putString("drv_nombre", session.nombre)
            .putString("drv_email", session.email)
            .putString("drv_vehiculo", session.vehiculo)
            .putString("drv_color", session.color)
            .putString("drv_placa", session.placa)
            .apply()
    }

    fun getDriverSession(): DriverSession? {
        val tel = prefs.getString("drv_tel", null) ?: return null
        if (tel.isBlank()) return null
        return DriverSession(
            telefono = tel,
            nombre = prefs.getString("drv_nombre", "") ?: "",
            email = prefs.getString("drv_email", "") ?: "",
            vehiculo = prefs.getString("drv_vehiculo", "") ?: "",
            color = prefs.getString("drv_color", "") ?: "",
            placa = prefs.getString("drv_placa", "") ?: ""
        )
    }

    fun clearDriverSession() {
        prefs.edit()
            .remove("drv_tel")
            .remove("drv_nombre")
            .remove("drv_email")
            .remove("drv_vehiculo")
            .remove("drv_color")
            .remove("drv_placa")
            .remove("drv_en_servicio")
            .remove("drv_heartbeat_tel")
            .commit()
    }

    fun setDriverOnlinePreference(online: Boolean) {
        prefs.edit().putBoolean("drv_en_servicio", online).commit()
    }

    fun isDriverOnlinePreference(): Boolean = prefs.getBoolean("drv_en_servicio", false)

    fun setDriverAvailabilityActive(phone: String) {
        val clean = phone.filter { it.isDigit() }
        prefs.edit()
            .putBoolean("drv_en_servicio", true)
            .putString("drv_heartbeat_tel", clean)
            .commit()
    }

    fun getDriverAvailabilityPhone(): String? {
        val saved = prefs.getString("drv_heartbeat_tel", null)
        if (!saved.isNullOrBlank()) return saved
        return prefs.getString("drv_tel", null)?.filter { it.isDigit() }?.takeIf { it.isNotEmpty() }
    }

    fun clearDriverAvailabilityActive() {
        prefs.edit()
            .putBoolean("drv_en_servicio", false)
            .remove("drv_heartbeat_tel")
            .commit()
    }

    // ---- Admin ----
    fun saveAdminSession(session: AdminSession) {
        prefs.edit()
            .putString("admin_user", session.user)
            .putString("admin_nombre", session.nombre)
            .apply()
    }

    fun getAdminSession(): AdminSession? {
        val user = prefs.getString("admin_user", null) ?: return null
        return AdminSession(
            user = user,
            nombre = prefs.getString("admin_nombre", user) ?: user
        )
    }

    fun clearAdminSession() {
        prefs.edit()
            .remove("admin_user")
            .remove("admin_nombre")
            .apply()
    }
}
