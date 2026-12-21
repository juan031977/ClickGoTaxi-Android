package com.example.data

object FirebaseConfig {
    const val PROJECT_ID = "preetytaxiapp"
    const val GCM_SENDER_ID = "862430101484"
    const val RTDB_BASE_URL = "https://preetytaxiapp-default-rtdb.firebaseio.com"
    const val STORAGE_BUCKET = "preetytaxiapp.firebasestorage.app"
    const val STORAGE_UPLOAD_BASE = "https://firebasestorage.googleapis.com/v0/b/$STORAGE_BUCKET/o"

    const val FCM_CHANNEL_ID = "clickgo_viajes_nuevo"
    const val EXTRA_OPEN_ROUTE = "open_route"
    const val EXTRA_TRIP_ID = "trip_id"
    const val ROUTE_DRIVER_PANEL = "driver_panel"

    // Assets found in the user's GitHub repo (juan031977/PreetyTaxi) and Firebase Storage
    const val GITHUB_TAXI_LOGO_URL =
        "https://raw.githubusercontent.com/juan031977/PreetyTaxi/main/taxi-logo.png"
    const val AUDIO_WHISTLE_URL =
        "https://cdn.jsdelivr.net/gh/juan031977/PreetyTaxi@main/silbido.mp3"
    const val AUDIO_DRIVER_ARRIVED_URL =
        "https://raw.githubusercontent.com/juan031977/PreetyTaxi/main/su%20taxi%20llego.mp3"
    const val AUDIO_PASSENGER_ARRIVED_URL =
        "https://raw.githubusercontent.com/juan031977/PreetyTaxi/main/taxi%20llego.mp3"

    const val HERO_BANNER_URL =
        "https://firebasestorage.googleapis.com/v0/b/preetytaxiapp.firebasestorage.app/o/taxi%20banner.jpg?alt=media&token=7433caf7-edf1-4fa3-b413-083f5066f90d"
    const val PROMO_LEONARDO_URL =
        "https://firebasestorage.googleapis.com/v0/b/preetytaxiapp.firebasestorage.app/o/publicidad%2Fpromocion%20leonardo.jpg?alt=media&token=379a1b00-7f3c-40a7-ae61-3ed06136849e"
    const val PROMO_SALON_URL =
        "https://images.unsplash.com/photo-1560066984-138dadb4c035?w=600&h=600&fit=crop"
}
