package com.example.data

import kotlin.math.abs
import kotlin.math.ceil

object TariffData {
    const val STATION_NAME = "Estación Brisas del Golf Línea 2"

    val STREET_ZONES = listOf("Asur", "Occidente", "Norte", "Sur", "Oeste", "Este")

    val PRECIOS_MALL: Map<String, Double> = linkedMapOf(
        "Super 99 Brisas del Golf" to 1.50,
        "Machetazo" to 1.50,
        "Riba Smith" to 1.50,
        "Super Xtra" to 1.50,
        "El Rey Brisas del Golf" to 1.50,
        "Brisas Capital" to 1.50,
        "Kennedy Golf Plaza" to 1.50,
        "Signature" to 1.50,
        "Premier Plaza" to 1.50,
        "Plaza Point" to 1.50,
        "Plaza Caja de Ahorro" to 1.50,
        "Brisas Mall" to 1.50,
        "Plaza Mcdonalds" to 1.50,
        "Paseo Drive" to 2.50,
        "Northside Galleries" to 2.00,
        "Yappy Park" to 3.50
    )

    val PRECIOS_PH: Map<String, Double> = linkedMapOf(
        "PH La Riviera Colonial" to 1.75,
        "Brisas del Pacífico" to 1.75,
        "PH Brisas Point" to 1.75,
        "PH Brisas Heights" to 1.75,
        "PH Golf Gardens" to 2.50,
        "Club De Golf" to 2.50,
        "PH Alpes" to 2.50,
        "PH Everest" to 2.50,
        "PH Bejin" to 2.50,
        "PH Olimpus" to 2.50,
        "PH Mont Blanc" to 2.50,
        "PH Sierra Nevada" to 2.50,
        "PH Aventura" to 3.00,
        "PH Vallarta" to 3.00,
        "PH Noura" to 3.00,
        "PH Cavana" to 3.00,
        "Parque Rash" to 3.00,
        "PH Lagun" to 1.50,
        "PH Royal Village" to 2.00,
        "Oxford School" to 3.00,
        "Green City" to 6.00,
        "Golf Garden" to 2.50,
        "PH Ventura" to 3.00,
        "PH L La Montañesa" to 2.50,
        "Hacienda Golf" to 1.50
    )

    val PRECIOS_VILLAS: Map<String, Double> = linkedMapOf(
        "Lomas del Golf (Garita)" to 1.50,
        "Lomas del Golf (Adentro)" to 1.75,
        "Villas del Golf (Garita)" to 1.50,
        "Villas del Golf (Adentro)" to 1.75,
        "Monticello 1 (Garita)" to 1.50,
        "Monticello 1 (Adentro)" to 1.75,
        "Monticello 2 (Garita)" to 1.50,
        "Monticello 2 (Adentro)" to 1.75,
        "Villa Lido (Garita)" to 1.50,
        "Villa Lido (Adentro)" to 1.75,
        "Villa Alta (Garita)" to 1.50,
        "Villa Alta (Adentro)" to 1.75,
        "Villa Tivoli (Garita)" to 1.50,
        "Villa Tivoli (Adentro)" to 1.75,
        "Villa Navona (Garita)" to 1.50,
        "Villa Navona (Adentro)" to 1.75,
        "Villa Tiber (Garita)" to 1.50,
        "Villa Tiber (Adentro)" to 1.75
    )

    val PRECIOS_ESCUELAS: Map<String, Double> = linkedMapOf(
        "El IJA" to 2.50,
        "La Internacional" to 2.50,
        "Panamerican School" to 2.50,
        "Saint George" to 1.75,
        "SAP" to 1.50,
        "Smart Academy" to 1.50,
        "Preparatory High School" to 1.50,
        "AIP" to 1.50,
        "Oxford School" to 3.00,
        "Metropolitan School of Panama" to 6.00
    )

    val PRECIOS_OTROS: Map<String, Double> = linkedMapOf(
        "Cerro Viento Rural" to 1.75,
        "Las Trancas" to 1.50,
        "Club de golf" to 2.50
    )

    val SPONSORED_BANNERS: List<PromoBanner> = listOf(
        PromoBanner(
            id = "salon",
            titulo = "Salon Glam Brisas",
            promo = "20% OFF en Keratina + Lavado Gratis! Solo esta semana.",
            img = FirebaseConfig.PROMO_SALON_URL,
            badge = "BELLEZA",
            whatsapp = "https://wa.me/50760000000?text=Hola%20Salon%20Glam%20vi%20promo%20ClickGoTaxi",
            instagram = "https://instagram.com/"
        ),
        PromoBanner(
            id = "leonardo",
            titulo = "Leonardo Pizzas",
            promo = "Pizza Familiar 3 ingredientes a B/. 5.99",
            img = FirebaseConfig.PROMO_LEONARDO_URL,
            badge = "COMIDA",
            whatsapp = "https://wa.me/50760000000?text=Hola%20Leonardo",
            instagram = "https://instagram.com/leonardo_pizzapty_"
        )
    )

    fun itemsForCategory(category: TariffCategory): Map<String, Double> = when (category) {
        TariffCategory.MALL -> PRECIOS_MALL
        TariffCategory.PH -> PRECIOS_PH
        TariffCategory.VILLAS -> PRECIOS_VILLAS
        TariffCategory.ESCUELAS -> PRECIOS_ESCUELAS
        TariffCategory.OTROS -> PRECIOS_OTROS
        TariffCategory.CALLE, TariffCategory.ESTACION -> emptyMap()
    }

    fun calculateInternalFare(
        originCategory: TariffCategory?,
        originSelection: String?,
        originPrice: Double,
        originStreetNumber: Int?,
        destCategory: TariffCategory?,
        destSelection: String?,
        destPrice: Double,
        destStreetNumber: Int?
    ): Double {
        val isOriginStation = originSelection == STATION_NAME
        val isDestStation = destSelection == STATION_NAME

        return when {
            isOriginStation || isDestStation -> {
                val otherName = if (isOriginStation) destSelection else originSelection
                val otherCat = if (isOriginStation) destCategory else originCategory
                val otherStreet = if (isOriginStation) destStreetNumber else originStreetNumber
                val otherPrice = if (isOriginStation) destPrice else originPrice

                when {
                    otherName == "PH Ventura" -> 3.00
                    otherCat == TariffCategory.CALLE -> {
                        if (otherStreet != null) {
                            if (otherStreet <= 36) 1.50 else 1.75
                        } else 0.0
                    }
                    !otherName.isNullOrBlank() -> otherPrice
                    else -> 0.0
                }
            }
            originCategory == TariffCategory.CALLE && destCategory == TariffCategory.CALLE -> {
                if (originStreetNumber != null && destStreetNumber != null) {
                    val maxStreet = maxOf(originStreetNumber, destStreetNumber)
                    if (maxStreet <= 36) 1.50 else 1.75
                } else 0.0
            }
            originCategory == TariffCategory.CALLE && !destSelection.isNullOrBlank() -> destPrice
            destCategory == TariffCategory.CALLE && !originSelection.isNullOrBlank() -> originPrice
            !originSelection.isNullOrBlank() && !destSelection.isNullOrBlank() -> maxOf(originPrice, destPrice)
            else -> 0.0
        }
    }

    /** Matches the original external formula: B/. 1.00 base + B/. 0.50/km rounded up to $0.25 */
    fun calculateExternalFareFromKm(distanceKm: Double): Double {
        if (distanceKm <= 0.0) return 0.0
        val raw = 1.00 + (distanceKm * 0.50)
        val presets = listOf(1.00, 1.25, 1.50, 2.00)
        return if (raw <= 2.00) {
            presets.minByOrNull { abs(it - raw) } ?: 1.50
        } else {
            ceil(raw * 4.0) / 4.0
        }
    }
}
