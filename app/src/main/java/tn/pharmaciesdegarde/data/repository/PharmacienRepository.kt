package tn.pharmaciesdegarde.data.repository

import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import tn.pharmaciesdegarde.data.remote.ApiService
import tn.pharmaciesdegarde.data.remote.ErrorResponse
import tn.pharmaciesdegarde.data.remote.PharmacienDto
import tn.pharmaciesdegarde.data.remote.RefusRequest

@Singleton
class PharmacienRepository @Inject constructor(
    private val api: ApiService,
    private val json: Json
) {
    suspend fun enAttente(): Result<List<PharmacienDto>> = safe { api.getPharmaciensEnAttente() }
    suspend fun valider(id: Long): Result<PharmacienDto> = safe { api.validerPharmacien(id) }
    suspend fun refuser(id: Long, motif: String): Result<PharmacienDto> = safe { api.refuserPharmacien(id, RefusRequest(motif.trim())) }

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
}