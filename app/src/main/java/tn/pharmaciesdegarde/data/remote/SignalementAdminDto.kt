package tn.pharmaciesdegarde.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class SignalementAdminDto(
    val id: Long,
    val pharmacieNom: String,
    val email: String,
    val role: String,
    val type: String,
    val date: String,
    val suspect: Boolean,
    val invalide: Boolean,
    val confirme: Boolean = false
)