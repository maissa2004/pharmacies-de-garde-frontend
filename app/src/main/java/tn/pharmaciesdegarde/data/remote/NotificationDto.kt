package tn.pharmaciesdegarde.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class NotificationDto(
    val id: Long,
    val message: String,
    val medicamentId: Long,
    val pharmacieId: Long,
    val date: String,
    val lu: Boolean = false
)