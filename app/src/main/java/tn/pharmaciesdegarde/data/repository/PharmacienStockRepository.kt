package tn.pharmaciesdegarde.data.repository

import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MultipartBody
import retrofit2.HttpException
import tn.pharmaciesdegarde.data.remote.ApiService
import tn.pharmaciesdegarde.data.remote.ErrorResponse
import tn.pharmaciesdegarde.data.remote.MouvementStockDto
import tn.pharmaciesdegarde.data.remote.StockImportResultDto
import tn.pharmaciesdegarde.data.remote.StockItemDto
import tn.pharmaciesdegarde.data.remote.StockMouvementRequest

@Singleton
class PharmacienStockRepository @Inject constructor(
    private val api: ApiService,
    private val json: Json
) {
    suspend fun monStock(): Result<List<StockItemDto>> = safe { api.getMonStock() }
    suspend fun entree(medicamentId: Long, quantite: Int): Result<StockItemDto> =
        safe { api.stockEntree(StockMouvementRequest(medicamentId, quantite)) }
    suspend fun sortie(medicamentId: Long, quantite: Int): Result<StockItemDto> =
        safe { api.stockSortie(StockMouvementRequest(medicamentId, quantite)) }
    suspend fun mouvements(): Result<List<MouvementStockDto>> = safe { api.getStockMouvements() }
    suspend fun importCsv(file: MultipartBody.Part): Result<StockImportResultDto> =
        safe { api.importStockCsv(file) }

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