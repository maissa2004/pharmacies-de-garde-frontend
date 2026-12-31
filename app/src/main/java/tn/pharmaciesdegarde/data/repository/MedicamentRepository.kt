package tn.pharmaciesdegarde.data.repository

import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import tn.pharmaciesdegarde.data.remote.ApiService
import tn.pharmaciesdegarde.data.remote.ErrorResponse
import tn.pharmaciesdegarde.data.remote.MedicamentDto
import tn.pharmaciesdegarde.data.remote.MedicamentStockDto
import tn.pharmaciesdegarde.data.remote.NotificationDto
import tn.pharmaciesdegarde.data.remote.PharmacieStockDto
import tn.pharmaciesdegarde.data.remote.SignalementMedicamentRequest

@Singleton
class MedicamentRepository @Inject constructor(
    private val api: ApiService,
    private val json: Json
) {
    suspend fun search(q: String?): Result<List<MedicamentDto>> = safe { api.searchMedicaments(q) }
    suspend fun pharmacies(id: Long): Result<List<PharmacieStockDto>> = safe { api.getPharmaciesPourMedicament(id) }
    suspend fun signaler(id: Long, pid: Long, type: String): Result<Unit> = safe {
        api.signalerMedicament(id, pid, SignalementMedicamentRequest(type))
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

    suspend fun medicamentsParPharmacie(pharmacieId: Long): Result<List<MedicamentStockDto>> =
        safe { api.getMedicamentsPourPharmacie(pharmacieId) }

    suspend fun mesAlertes(): Result<List<Long>> = safe { api.getMesAlertes() }
    suspend fun activerAlerte(id: Long): Result<Unit> = safe { api.activerAlerte(id); Unit }
    suspend fun desactiverAlerte(id: Long): Result<Unit> = safe { api.desactiverAlerte(id) }
    suspend fun notifications(): Result<List<NotificationDto>> = safe { api.getNotifications() }
    suspend fun unreadNotificationsCount(): Result<Long> = safe {
        api.getUnreadNotificationsCount()["count"] ?: 0L
    }
    suspend fun marquerToutesNotificationsLues(): Result<Int> = safe {
        api.marquerToutesNotificationsLues()["updated"] ?: 0
    }
    suspend fun marquerNotificationLue(id: Long): Result<Unit> = safe {
        api.marquerNotificationLue(id); Unit
    }
}