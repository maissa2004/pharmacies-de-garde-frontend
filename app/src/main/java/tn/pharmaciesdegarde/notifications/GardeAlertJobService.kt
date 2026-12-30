package tn.pharmaciesdegarde.notifications

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.data.local.GardeAlertStore
import tn.pharmaciesdegarde.data.repository.GardeRepository

@EntryPoint
@InstallIn(SingletonComponent::class)
interface GardeAlertEntryPoint {
    fun gardeRepository(): GardeRepository
    fun gardeAlertStore(): GardeAlertStore
}

class GardeAlertJobService : JobService() {
    private var job: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        job = CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val ep = EntryPointAccessors.fromApplication(
                    applicationContext,
                    GardeAlertEntryPoint::class.java
                )
                val store = ep.gardeAlertStore()
                val config = store.getConfig()
                if (config.enabled) {
                    val regionParam = if (config.userLat != null) null else config.gouvernorat
                    ep.gardeRepository().list(regionParam).onSuccess { gardes ->
                        GardeNotificationHelper.checkAndNotify(applicationContext, gardes, store)
                    }
                }
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        job?.cancel()
        return true
    }
}

object GardeAlertScheduler {
    private const val JOB_ID = 4201
    private const val INTERVAL_MS = 30L * 60L * 1000L

    fun schedule(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
        val component = ComponentName(context, GardeAlertJobService::class.java)
        val info = JobInfo.Builder(JOB_ID, component)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(INTERVAL_MS)
            .setPersisted(false)
            .build()
        scheduler.schedule(info)
    }

    fun cancel(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
        scheduler.cancel(JOB_ID)
    }
}
