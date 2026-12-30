package tn.pharmaciesdegarde.data.repository

import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.HttpException
import tn.pharmaciesdegarde.data.remote.ApiService
import tn.pharmaciesdegarde.data.remote.ErrorResponse
import tn.pharmaciesdegarde.data.remote.GardeDto
import tn.pharmaciesdegarde.data.remote.PharmacieDto
import tn.pharmaciesdegarde.data.remote.PharmacieUpdateRequest
import tn.pharmaciesdegarde.data.remote.PharmacienDto
import tn.pharmaciesdegarde.data.remote.PharmacienGardeRequest
import tn.pharmaciesdegarde.data.remote.RefusRequest
import tn.pharmaciesdegarde.data.remote.SignalementPharmacieRequest
import tn.pharmaciesdegarde.data.remote.TypeGarde
import tn.pharmaciesdegarde.data.remote.ValiderRequest

@Singleton
class PharmacienRepository @Inject constructor(
    private val api: ApiService,
    private val json: Json
) {
    suspend fun enAttente(): Result<List<PharmacienDto>> = safe { api.getPharmaciensEnAttente() }

    suspend fun valider(id: Long, pharmacieId: Long?): Result<PharmacienDto> =
        safe { api.validerPharmacien(id, ValiderRequest(pharmacieId)) }

    suspend fun refuser(id: Long, motif: String): Result<PharmacienDto> =
        safe { api.refuserPharmacien(id, RefusRequest(motif.trim())) }

    suspend fun maPharmacie(): Result<PharmacieDto> = safe { api.getMaPharmacie() }

    suspend fun updateMaPharmacie(
        nom: String, adresse: String, telephone: String,
        lat: Double? = null, lng: Double? = null, horaires: String? = null,
        photo: String? = null
    ): Result<PharmacieDto> = safe {
        api.updateMaPharmacie(
            PharmacieUpdateRequest(
                nom.trim(), adresse.trim(), telephone.trim(),
                latitude = lat, longitude = lng,
                horaires = horaires?.trim()?.ifBlank { null },
                photo = photo?.trim()?.ifBlank { null }
            )
        )
    }

    suspend fun uploadPhoto(file: File): Result<String> = safe {
        val mime = when (file.extension.lowercase()) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "image/jpeg"
        }
        val body = file.asRequestBody(mime.toMediaTypeOrNull())
        val part = MultipartBody.Part.createFormData("file", file.name, body)
        val res = api.uploadJustificatif(part)
        res["url"] ?: throw Exception("URL manquante")
    }

    suspend fun mesGardes(): Result<List<GardeDto>> = safe { api.getMesGardes() }

    suspend fun addMaGarde(
        debut: LocalDateTime,
        fin: LocalDateTime,
        type: TypeGarde
    ): Result<GardeDto> = safe {
        val iso = DateTimeFormatter.ISO_LOCAL_DATE_TIME
        api.addMaGarde(PharmacienGardeRequest(debut.format(iso), fin.format(iso), type.name))
    }

    suspend fun updateMaGarde(
        id: Long,
        debut: LocalDateTime,
        fin: LocalDateTime,
        type: TypeGarde
    ): Result<GardeDto> = safe {
        val iso = DateTimeFormatter.ISO_LOCAL_DATE_TIME
        api.updateMaGarde(id, PharmacienGardeRequest(debut.format(iso), fin.format(iso), type.name))
    }

    suspend fun deleteMaGarde(id: Long): Result<Unit> = safe {
        api.deleteMaGarde(id)
        Unit
    }

    private suspend fun <T> safe(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: HttpException) {
        val msg = e.response()?.errorBody()?.string()
            ?.let { runCatching { json.decodeFromString<ErrorResponse>(it).message }.getOrNull() }
        Result.failure(Exception(msg ?: "Erreur serveur (${e.code()})"))
    } catch (e: IOException) {
        Result.failure(Exception("Impossible de joindre le serveur"))
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(Exception("Réponse inattendue : ${e.message}"))
    }
    suspend fun confirmerOuverture(): Result<Map<String, String>> = safe { api.confirmerOuverture() }

}