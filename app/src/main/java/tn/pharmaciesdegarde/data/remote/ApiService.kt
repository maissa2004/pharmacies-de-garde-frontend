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

}