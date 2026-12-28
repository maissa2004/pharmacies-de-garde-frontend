package tn.pharmaciesdegarde.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class ErreurRequest(val type: String, val detail: String? = null)

@Serializable
data class ErreurAdminDto(
    val id: Long, val pharmacieNom: String, val type: String, val detail: String? = null,
    val valeurActuelle: String? = null, val email: String, val date: String
)