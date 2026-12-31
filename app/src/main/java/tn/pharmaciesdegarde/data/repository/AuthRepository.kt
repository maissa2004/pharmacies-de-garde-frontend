package tn.pharmaciesdegarde.data.repository

import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import tn.pharmaciesdegarde.data.local.TokenStore
import tn.pharmaciesdegarde.data.remote.ApiService
import tn.pharmaciesdegarde.data.remote.AuthResponse
import tn.pharmaciesdegarde.data.remote.ErrorResponse
import tn.pharmaciesdegarde.data.remote.LoginRequest
import tn.pharmaciesdegarde.data.remote.RegisterPharmacienRequest
import tn.pharmaciesdegarde.data.remote.RegisterRequest
import tn.pharmaciesdegarde.data.remote.UpdateProfileRequest
import tn.pharmaciesdegarde.data.remote.UserProfileResponse
import java.io.IOException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

@Singleton
class
AuthRepository @Inject constructor(
    private val api: ApiService,
    private val tokenStore: TokenStore,
    private val json: Json
) {
    suspend fun login(email: String, password: String): Result<String> =
        call { api.login(LoginRequest(email.trim().lowercase(), password)) }

    suspend fun register(nom: String, email: String, password: String): Result<String> =
        call { api.register(RegisterRequest(nom.trim(), email.trim().lowercase(), password)) }

    private suspend fun call(block: suspend () -> AuthResponse): Result<String> = try {
        val r = block()
        tokenStore.save(r.token, r.nom, r.role, r.email)
        Result.success(r.role)
    } catch (e: HttpException) {
        val msg = e.response()?.errorBody()?.string()
            ?.let { runCatching { json.decodeFromString<ErrorResponse>(it).message }.getOrNull() }
        Result.failure(Exception(msg ?: "Erreur serveur (${e.code()})"))
    } catch (e: IOException) {
        Result.failure(Exception("Impossible de joindre le serveur"))
    }

    suspend fun registerPharmacien(
        nom: String, email: String, password: String,
        numeroAutorisation: String, justificatif: String?
    ): Result<String> = try {
        api.registerPharmacien(
            RegisterPharmacienRequest(nom.trim(), email.trim().lowercase(), password, numeroAutorisation.trim(), justificatif?.trim()?.ifBlank { null })
        )
        Result.success("EN_ATTENTE")
    } catch (e: HttpException) {
        val msg = e.response()?.errorBody()?.string()
            ?.let { runCatching { json.decodeFromString<ErrorResponse>(it).message }.getOrNull() }
        Result.failure(Exception(msg ?: "Erreur serveur (${e.code()})"))
    } catch (e: IOException) {
        Result.failure(Exception("Impossible de joindre le serveur"))
    }

    suspend fun updateProfile(
        nom: String?,
        ancienMotDePasse: String? = null,
        nouveauMotDePasse: String? = null
    ): Result<UserProfileResponse> = try {
        val res = api.updateProfile(
            UpdateProfileRequest(
                nom = nom?.trim()?.ifBlank { null },
                ancienMotDePasse = ancienMotDePasse?.ifEmpty { null },
                nouveauMotDePasse = nouveauMotDePasse?.ifEmpty { null }
            )
        )
        tokenStore.updateNom(res.nom)
        Result.success(res)
    } catch (e: HttpException) {
        val msg = e.response()?.errorBody()?.string()
            ?.let { runCatching { json.decodeFromString<ErrorResponse>(it).message }.getOrNull() }
        Result.failure(Exception(msg ?: "Erreur serveur (${e.code()})"))
    } catch (e: IOException) {
        Result.failure(Exception("Impossible de joindre le serveur"))
    }

    suspend fun uploadJustificatif(file: File): Result<String> = try {
        val ext = file.extension.lowercase()
        val mime = when (ext) {
            "pdf" -> "application/pdf"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            else -> "application/octet-stream"
        }
        val part = MultipartBody.Part.createFormData(
            "file", file.name, file.asRequestBody(mime.toMediaType())
        )
        val res = api.uploadJustificatif(part)
        Result.success(res["url"] ?: res["filename"] ?: "")
    } catch (e: HttpException) {
        val msg = e.response()?.errorBody()?.string()
            ?.let { runCatching { json.decodeFromString<ErrorResponse>(it).message }.getOrNull() }
        Result.failure(Exception(msg ?: "Erreur upload (${e.code()})"))
    } catch (e: IOException) {
        Result.failure(Exception("Impossible de joindre le serveur"))
    }
}