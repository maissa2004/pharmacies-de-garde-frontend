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
    val telephone: String = "",
    val quantite: Int,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val statut: String = "NON_CONFIRMEE"
)

@Serializable
data class MouvementStockDto(
    val id: Long,
    val medicamentId: Long,
    val nomCommercial: String,
    val type: String,
    val quantite: Int,
    val date: String
)

@Serializable
data class StockImportResultDto(
    val importes: Int,
    val erreurs: List<String> = emptyList()
)

@Serializable
data class StockMouvementRequest(val medicamentId: Long, val quantite: Int)

@Serializable
data class SignalementMedicamentRequest(val type: String)