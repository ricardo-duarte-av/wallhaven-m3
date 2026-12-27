package pt.aguiarvieira.fram3.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.icu.text.ListFormatter
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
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
import pt.aguiarvieira.fram3.MainActivity
import pt.aguiarvieira.fram3.R

fun interface SubscriptionSchedule {
    /** Starts, changes or stops looking for new wallpapers in the background, which only notifications need. */
    fun update(settings: AppSettings)
}

class WorkSubscriptionSchedule(context: Context) : SubscriptionSchedule {
    private val context = context.applicationContext

    override fun update(settings: AppSettings) {
        val work = WorkManager.getInstance(context)
        if (!settings.notifyNews) {
            work.cancelUniqueWork(NAME)
            return
        }
        val network = if (settings.newsOnlyWifi) NetworkType.UNMETERED else NetworkType.CONNECTED
        val request = PeriodicWorkRequestBuilder<SubscriptionWorker>(settings.newsEveryHours.toLong(), TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(network).build())
            .build()
        work.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    companion object {
        const val NAME = "subscriptions"
    }
}

class SubscriptionWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as Fram3Application).container
        container.blocks.refresh()
        val result = container.subscriptions.check()
        if (result.found) {
            val fresh = container.subscriptions.all.first().filter { it.fresh > 0 }.map { it.subscription }
            SubscriptionNotifier(applicationContext).show(container.subscriptions.news.first().size, fresh)
        }
        val passing = result.error in setOf(ApiError.OFFLINE, ApiError.SERVER, ApiError.RATE_LIMITED)
        // Otherwise it waits for the next time.
        return if (passing && runAttemptCount < MAX_RETRIES) Result.retry() else Result.success()
    }

    private companion object {
        const val MAX_RETRIES = 3
    }
}

/** One notification for everything new. It never has pictures: others may see the screen. */
class SubscriptionNotifier(context: Context) {
    private val context = context.applicationContext.inChosenLanguage()
    private val manager = NotificationManagerCompat.from(context)

    fun show(count: Int, from: List<Subscription>) {
        if (count == 0) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.subscriptions), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val title = context.resources.getQuantityString(R.plurals.news_count, count, count)
        val names = from.map { it.title.ifEmpty { context.getString(R.string.search_everything) } }
        val text = context.getString(R.string.news_from, ListFormatter.getInstance(context.resources.configuration.locales[0]).format(names))
        val open = Intent(context, MainActivity::class.java).setAction(OPEN_SUBSCRIPTIONS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setAutoCancel(true)
            .setContentIntent(
                PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT),
            )
        // On a lock screen that hides what is private, only how many there are.
        builder.setPublicVersion(builder.build())
        builder.setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text))
        manager.notify(ID, builder.build())
    }

    fun clear() = manager.cancel(ID)

    companion object {
        /** The action of an intent that opens the subscriptions. */
        const val OPEN_SUBSCRIPTIONS = "pt.aguiarvieira.fram3.SUBSCRIPTIONS"
        private const val CHANNEL = "subscriptions"
        private const val ID = 1
    }
}
