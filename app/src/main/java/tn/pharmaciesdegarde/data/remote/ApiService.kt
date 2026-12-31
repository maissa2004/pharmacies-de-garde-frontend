package tn.pharmaciesdegarde.data.remote

import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    // ---------- Auth ----------
    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @PUT("api/auth/me")
    suspend fun updateProfile(@Body body: UpdateProfileRequest): UserProfileResponse

    // ---------- Pharmacies (public) ----------
    @GET("api/pharmacies")
    suspend fun getPharmacies(
        @Query("ville") ville: String? = null
    ): List<PharmacieDto>

    @GET("api/pharmacies/{id}")
    suspend fun getPharmacie(@Path("id") id: Long): PharmacieDto

    // ---------- Pharmacies (admin) ----------
    @POST("api/admin/pharmacies")
    suspend fun createPharmacie(@Body body: PharmacieRequest): PharmacieDto

    @PUT("api/admin/pharmacies/{id}")
    suspend fun updatePharmacie(
        @Path("id") id: Long,
        @Body body: PharmacieUpdateRequest
    ): PharmacieDto

    @DELETE("api/admin/pharmacies/{id}")
    suspend fun deletePharmacie(@Path("id") id: Long)

    @POST("api/admin/pharmacies/geocode")
    suspend fun geocode(@Body body: GeocodeRequest): GeocodeResponse

    @GET("api/admin/pharmacies/reverse-geocode")
    suspend fun reverseGeocode(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double
    ): ReverseGeocodeResponse

    // ---------- Gardes ----------
    @GET("api/gardes")
    suspend fun getGardes(
        @Query("gouvernorat") gouvernorat: String? = null
    ): List<GardeDto>

    @POST("api/admin/gardes")
    suspend fun createGarde(@Body body: GardeRequest): GardeDto

    // ---------- Auth pharmacien ----------
    @POST("api/auth/register-pharmacien")
    suspend fun registerPharmacien(@Body body: RegisterPharmacienRequest): Map<String, String>

    @Multipart
    @POST("api/auth/upload-justificatif")
    suspend fun uploadJustificatif(@Part file: MultipartBody.Part): Map<String, String>

    // ---------- Admin pharmaciens ----------
    @GET("api/admin/pharmaciens/en-attente")
    suspend fun getPharmaciensEnAttente(): List<PharmacienDto>

    @POST("api/admin/pharmaciens/{id}/valider")
    suspend fun validerPharmacien(@Path("id") id: Long, @Body body: ValiderRequest): PharmacienDto

    @POST("api/admin/pharmaciens/{id}/refuser")
    suspend fun refuserPharmacien(@Path("id") id: Long, @Body body: RefusRequest): PharmacienDto

    // ---------- Pharmacien ----------
    @POST("api/pharmacien/associer-pharmacie")
    suspend fun associerPharmacie(@Body body: AssocierPharmacieRequest): PharmacieDto

    @GET("api/pharmacien/ma-pharmacie")
    suspend fun getMaPharmacie(): PharmacieDto

    @PUT("api/pharmacien/ma-pharmacie")
    suspend fun updateMaPharmacie(@Body body: PharmacieUpdateRequest): PharmacieDto

    @GET("api/pharmacien/mes-gardes")
    suspend fun getMesGardes(): List<GardeDto>

    @POST("api/pharmacien/mes-gardes")
    suspend fun addMaGarde(@Body body: PharmacienGardeRequest): GardeDto

    @PUT("api/pharmacien/mes-gardes/{id}")
    suspend fun updateMaGarde(@Path("id") id: Long, @Body body: PharmacienGardeRequest): GardeDto

    @DELETE("api/pharmacien/mes-gardes/{id}")
    suspend fun deleteMaGarde(@Path("id") id: Long): retrofit2.Response<Unit>


    // ---------- Médicaments ----------
    @GET("api/medicaments")
    suspend fun searchMedicaments(@Query("q") q: String? = null): List<MedicamentDto>

    @GET("api/medicaments/{id}/pharmacies")
    suspend fun getPharmaciesPourMedicament(@Path("id") id: Long): List<PharmacieStockDto>

    @POST("api/medicaments/{id}/pharmacies/{pid}/signalements")
    suspend fun signalerMedicament(
        @Path("id") id: Long,
        @Path("pid") pid: Long,
        @Body body: SignalementMedicamentRequest
    ): Map<String, String>


    @GET("api/pharmacies/{id}/medicaments")
    suspend fun getMedicamentsPourPharmacie(@Path("id") id: Long): List<MedicamentStockDto>

    // ---------- Stock pharmacien ----------
    @GET("api/pharmacien/stock")
    suspend fun getMonStock(): List<StockItemDto>

    @POST("api/pharmacien/stock/entree")
    suspend fun stockEntree(@Body body: StockMouvementRequest): StockItemDto

    @POST("api/pharmacien/stock/sortie")
    suspend fun stockSortie(@Body body: StockMouvementRequest): StockItemDto

    @GET("api/pharmacien/stock/mouvements")
    suspend fun getStockMouvements(): List<MouvementStockDto>

    @Multipart
    @POST("api/pharmacien/stock/import")
    suspend fun importStockCsv(@Part file: MultipartBody.Part): StockImportResultDto

    // ---------- Admin Stats, Audit & Export ----------
    @GET("api/admin/stats")
    suspend fun getAdminStats(): tn.pharmaciesdegarde.ui.screens.AdminStatsDto

    @GET("api/admin/audit")
    suspend fun getAdminAudit(): List<tn.pharmaciesdegarde.ui.screens.AuditLogDto>

    @GET("api/admin/export/gardes")
    suspend fun exportGardesCsv(): okhttp3.ResponseBody

    @GET("api/admin/export/pharmacies")
    suspend fun exportPharmaciesCsv(): okhttp3.ResponseBody

    @POST("api/pharmacies/{id}/signalements")
    suspend fun signalerPharmacie(
        @Path("id") id: Long,
        @Body body: SignalementPharmacieRequest
    ): Map<String, String>

    @POST("api/pharmacien/ma-pharmacie/confirmer-ouverture")
    suspend fun confirmerOuverture(): Map<String, String>

    @GET("api/pharmacien/etat")
    suspend fun getEtat(): EtatDto

    @POST("api/pharmacien/etat")
    suspend fun declarerEtat(@Body body: DeclarationRequest): Map<String, String>

    @DELETE("api/pharmacien/etat/{id}")
    suspend fun annulerEtat(@Path("id") id: Long): Map<String, String>

    @GET("api/admin/signalements")
    suspend fun getSignalements(): List<SignalementAdminDto>

    @POST("api/admin/signalements/{id}/invalider")
    suspend fun invaliderSignalement(@Path("id") id: Long): Map<String, String>

    @POST("api/admin/signalements/{id}/confirmer")
    suspend fun confirmerSignalement(@Path("id") id: Long): Map<String, String>

    @POST("api/pharmacies/{id}/erreurs")
    suspend fun signalerErreur(@Path("id") id: Long, @Body body: ErreurRequest): Map<String, String>

    @GET("api/admin/erreurs")
    suspend fun getErreurs(): List<ErreurAdminDto>

    @POST("api/admin/erreurs/{id}/{decision}")
    suspend fun deciderErreur(
        @Path("id") id: Long,
        @Path("decision") decision: String
    ): Map<String, String>

    @PUT("api/admin/gardes/{id}")
    suspend fun updateGarde(@Path("id") id: Long, @Body body: GardeRequest): GardeDto

    @DELETE("api/admin/gardes/{id}")
    suspend fun deleteGarde(@Path("id") id: Long)

    @GET("api/favoris")
    suspend fun getFavoris(): List<PharmacieDto>

    @PUT("api/favoris/{id}")
    suspend fun ajouterFavori(@Path("id") id: Long): Map<String, String>

    @DELETE("api/favoris/{id}")
    suspend fun retirerFavori(@Path("id") id: Long): Map<String, String>

    @POST("api/alertes/{id}")
    suspend fun activerAlerte(@Path("id") id: Long): Map<String, String>

    @DELETE("api/alertes/{id}")
    suspend fun desactiverAlerte(@Path("id") id: Long)

    @GET("api/alertes")
    suspend fun getMesAlertes(): List<Long>

    @GET("api/notifications")
    suspend fun getNotifications(): List<NotificationDto>

    @GET("api/notifications/non-lues/count")
    suspend fun getUnreadNotificationsCount(): Map<String, Long>

    @PUT("api/notifications/lire-tout")
    suspend fun marquerToutesNotificationsLues(): Map<String, Int>

    @PUT("api/notifications/{id}/lire")
    suspend fun marquerNotificationLue(@Path("id") id: Long): Map<String, String>

    @Multipart
    @POST("api/admin/gardes/import")
    suspend fun importerGardes(@Part file: MultipartBody.Part): ImportResultDto
}


