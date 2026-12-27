package tn.pharmaciesdegarde.data.repository

import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import tn.pharmaciesdegarde.data.remote.ApiService
import tn.pharmaciesdegarde.data.remote.ErrorResponse
import tn.pharmaciesdegarde.data.remote.GardeDto
import tn.pharmaciesdegarde.data.remote.PharmacieDto
import tn.pharmaciesdegarde.data.remote.PharmacieUpdateRequest
import tn.pharmaciesdegarde.data.remote.PharmacienDto
import tn.pharmaciesdegarde.data.remote.RefusRequest
import tn.pharmaciesdegarde.data.remote.SignalementPharmacieRequest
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
        lat: Double? = null, lng: Double? = null, horaires: String? = null
    ): Result<PharmacieDto> = safe {
        api.updateMaPharmacie(
            PharmacieUpdateRequest(
                nom.trim(), adresse.trim(), telephone.trim(),
                latitude = lat, longitude = lng, horaires = horaires?.trim()?.ifBlank { null }
            )
        )
    }

    suspend fun mesGardes(): Result<List<GardeDto>> = safe { api.getMesGardes() }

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