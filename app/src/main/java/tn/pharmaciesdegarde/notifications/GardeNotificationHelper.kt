@file:android.annotation.SuppressLint("NewApi")
package tn.pharmaciesdegarde.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.text.Normalizer
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.*
import tn.pharmaciesdegarde.MainActivity
import tn.pharmaciesdegarde.R
import tn.pharmaciesdegarde.data.local.GardeAlertConfig
import tn.pharmaciesdegarde.data.local.GardeAlertStore
import tn.pharmaciesdegarde.data.remote.GardeDto
import tn.pharmaciesdegarde.data.remote.NotificationDto

object GardeNotificationHelper {
    const val CHANNEL_ID = "gardes_quartier"
    const val EXTRA_PHARMACIE_ID = "pharmacie_id"

    private val DIACRITICS = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val HOUR_FMT = DateTimeFormatter.ofPattern("HH:mm")
    private val ISO_FMT = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notif_channel_gardes),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.notif_channel_gardes_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun String.foldNorm(): String =
        Normalizer.normalize(this, Normalizer.Form.NFD)
            .replace(DIACRITICS, "")
            .lowercase()
            .trim()

    private fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return 2 * r * asin(sqrt(a))
    }

    fun matchesNeighborhood(g: GardeDto, config: GardeAlertConfig): Boolean {
        val p = g.pharmacie
        if (!p.gouvernorat.equals(config.gouvernorat, ignoreCase = true) &&
            config.userLat == null
        ) {
            return false
        }
        val q = config.quartier.foldNorm()
        val lat = config.userLat
        val lng = config.userLng

        val textMatch = q.isNotBlank() && (
            q in p.ville.foldNorm() ||
                q in p.adresse.foldNorm() ||
                q in p.nom.foldNorm()
            )
        val gpsMatch = lat != null && lng != null &&
            distanceKm(lat, lng, p.latitude, p.longitude) <= config.radiusKm

        return when {
            q.isNotBlank() && lat != null && lng != null -> textMatch || gpsMatch
            q.isNotBlank() -> textMatch
            lat != null && lng != null -> gpsMatch
            else -> p.gouvernorat.equals(config.gouvernorat, ignoreCase = true)
        }
    }

    suspend fun checkAndNotify(
        context: Context,
        gardes: List<GardeDto>,
        store: GardeAlertStore
    ): Int {
        val config = store.getConfig()
        if (!config.enabled) return 0

        val now = LocalDateTime.now()
        val soon = now.plusHours(2)
        val today = now.toLocalDate()

        val candidates = gardes.filter { g ->
            val debut = runCatching { LocalDateTime.parse(g.dateDebut) }.getOrNull() ?: return@filter false
            val fin = runCatching { LocalDateTime.parse(g.dateFin) }.getOrNull() ?: return@filter false
            val activeOrSoon = !fin.isBefore(now) && !debut.isAfter(soon)
            val closed = g.pharmacie.statut in listOf("FERMEE_PHARMACIE", "CONFIRMEE_FERMEE")
            activeOrSoon && !closed && matchesNeighborhood(g, config)
        }

        if (candidates.isEmpty()) return 0

        val already = store.getNotifiedKeys()
        val toNotify = candidates.filter { g -> "${g.id}_$today" !in already }
        if (toNotify.isEmpty()) return 0

        ensureChannel(context)
        val canPost = hasNotificationPermission(context)
        val newNotifs = mutableListOf<NotificationDto>()
        val newKeys = mutableListOf<String>()

        toNotify.forEach { g ->
            val debut = LocalDateTime.parse(g.dateDebut).format(HOUR_FMT)
            val fin = LocalDateTime.parse(g.dateFin).format(HOUR_FMT)
            val p = g.pharmacie
            val key = "${g.id}_$today"
            newKeys.add(key)

            val message = context.getString(
                R.string.notif_garde_quartier_msg,
                p.nom,
                p.ville,
                debut,
                fin
            )
            newNotifs.add(
                NotificationDto(
                    id = -(System.currentTimeMillis() + g.id),
                    message = message,
                    medicamentId = 0L,
                    pharmacieId = p.id,
                    date = now.format(ISO_FMT),
                    lu = false
                )
            )

            if (canPost) {
                val intent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(EXTRA_PHARMACIE_ID, p.id)
                }
                val pending = PendingIntent.getActivity(
                    context,
                    g.id.toInt(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notif = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.logo_pharmacie)
                    .setContentTitle(context.getString(R.string.notif_garde_quartier_titre))
                    .setContentText(message)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true)
                    .setContentIntent(pending)
                    .build()

                NotificationManagerCompat.from(context).notify(g.id.toInt(), notif)
            }
        }

        store.markNotified(newKeys, newNotifs)
        return toNotify.size
    }
}
