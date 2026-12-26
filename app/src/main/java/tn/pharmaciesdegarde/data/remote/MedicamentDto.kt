package tn.pharmaciesdegarde.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class MedicamentDto(
    val id: Long,
    val nomCommercial: String,
    val nomGenerique: String,
    val forme: String? = null,
    val dosage: String? = null
)

@Serializable
data class MedicamentStockDto(
    val medicamentId: Long,
    val nomCommercial: String,
    val nomGenerique: String,
    val forme: String? = null,
    val dosage: String? = null,
    val quantite: Int
)
@Serializable
data class StockItemDto(
    val stockId: Long,
    val medicamentId: Long,
    val nomCommercial: String,
    val nomGenerique: String,
    val forme: String? = null,
    val dosage: String? = null,
    val quantite: Int
)

@Serializable
data class PharmacieStockDto(
    val pharmacieId: Long,
    val pharmacieNom: String,
    val ville: String,
    val gouvernorat: String,
    val telephone: String="",
    val quantite: Int
)

@Serializable
data class StockMouvementRequest(val medicamentId: Long, val quantite: Int)

@Serializable
data class SignalementMedicamentRequest(val type: String)