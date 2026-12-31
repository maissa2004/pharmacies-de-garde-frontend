package tn.pharmaciesdegarde.data.remote

import kotlinx.serialization.Serializable

@Serializable data class LoginRequest(val email: String, val password: String)
@Serializable data class RegisterRequest(val nom: String, val email: String, val password: String)

@Serializable data class RegisterPharmacienRequest(
    val nom: String,
    val email: String,
    val password: String,
    val numeroAutorisation: String,
    val justificatif: String? = null
)

@Serializable data class AuthResponse(
    val token: String,
    val email: String,
    val nom: String = "",
    val role: String
)

@Serializable data class UpdateProfileRequest(
    val nom: String? = null,
    val ancienMotDePasse: String? = null,
    val nouveauMotDePasse: String? = null
)

@Serializable data class UserProfileResponse(
    val email: String,
    val nom: String,
    val role: String
)

@Serializable data class ErrorResponse(val message: String)

@Serializable data class PharmacienDto(
    val id: Long,
    val nom: String,
    val email: String,
    val statut: String,
    val numeroAutorisation: String? = null,
    val justificatif: String? = null,
    val motifRefus: String? = null,
    val pharmacieId: Long? = null,
    val pharmacieNom: String? = null
)

@Serializable data class RefusRequest(val motif: String)
@Serializable data class ValiderRequest(val pharmacieId: Long? = null)