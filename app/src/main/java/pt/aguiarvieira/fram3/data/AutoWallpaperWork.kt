package pt.aguiarvieira.fram3.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import pt.aguiarvieira.fram3.Fram3Application

fun interface AutoWallpaperSchedule {
    /** Starts, changes or stops the automatic changes. Starting makes the first change at once. */
    fun update(settings: AutoSettings)
}

class WorkAutoWallpaperSchedule(context: Context) : AutoWallpaperSchedule {
    private val context = context.applicationContext

    override fun update(settings: AutoSettings) {
        val work = WorkManager.getInstance(context)
        if (!settings.on) {
            work.cancelUniqueWork(NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (settings.onlyWifi) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresCharging(settings.onlyCharging)
            .build()
        val request = PeriodicWorkRequestBuilder<AutoWallpaperWorker>(settings.everyHours.toLong(), TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        // Keeps the time of the last change, so new settings don't change the wallpaper at once.
        work.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    companion object {
        const val NAME = "auto_wallpaper"
    }
}

class AutoWallpaperWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as Fram3Application).container
        if (!container.autoWallpaperStore.settings.first().on) return Result.success()
        container.blocks.refresh()
        val passing = when (container.autoWallpaper.change().error) {
            ApiError.OFFLINE, ApiError.SERVER, ApiError.RATE_LIMITED -> true
            else -> false
        }
        // Otherwise it waits for the next time.
        return if (passing && runAttemptCount < MAX_RETRIES) Result.retry() else Result.success()
    }

    private companion object {
        const val MAX_RETRIES = 3
    }
}
