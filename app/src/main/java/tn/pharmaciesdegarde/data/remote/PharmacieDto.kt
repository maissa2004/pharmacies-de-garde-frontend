package tn.pharmaciesdegarde.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class PharmacieDto(
    val id: Long,
    val nom: String,
    val adresse: String,
    val ville: String,
    val gouvernorat: String,
    val latitude: Double,
    val longitude: Double,
    val telephone: String,
    val photo: String? = null,
    val horaires: String?= null,
    val statut: String = "NON_CONFIRMEE",
    val statutJusqua: String? = null,
    val confiance: String = "FAIBLE",
    val verificationRequise: Boolean = false
)
@Serializable
data class PharmacieRequest(
    val nom: String,
    val adresse: String,
    val telephone: String,
    val ville: String,
    val gouvernorat: String,
    val latitude: Double,
    val longitude: Double,
    val horaires: String?= null

)

@Serializable
data class PharmacieUpdateRequest(
    val nom: String,
    val adresse: String,
    val telephone: String,
    val ville: String? = null,
    val gouvernorat: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val horaires: String? = null,
    val photo: String? = null

)


@Serializable
data class AssocierPharmacieRequest(val pharmacieId: Long)

@Serializable
data class GeocodeRequest(val adresse: String, val ville: String, val gouvernorat: String)

@Serializable
data class GeocodeResponse(val latitude: Double, val longitude: Double, val precise: Boolean)
@Serializable
data class ReverseGeocodeResponse(
    val adresse: String = "",
    val ville: String = "",
    val gouvernorat: String = ""
)
@Serializable
data class SignalementPharmacieRequest(val type: String)