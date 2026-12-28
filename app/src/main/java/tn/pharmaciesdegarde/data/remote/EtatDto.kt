package tn.pharmaciesdegarde.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class DeclarationDto(
    val id: Long,
    val type: String,
    val motif: String? = null,
    val debut: String,
    val fin: String
)

@Serializable
data class EtatDto(
    val statut: String,
    val jusqua: String? = null,
    val finGarde: String? = null,
    val declarations: List<DeclarationDto> = emptyList()
)

@Serializable
data class DeclarationRequest(
    val type: String,
    val motif: String? = null,
    val debut: String? = null,
    val fin: String
)