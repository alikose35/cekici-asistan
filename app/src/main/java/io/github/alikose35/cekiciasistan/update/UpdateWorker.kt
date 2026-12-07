package io.github.alikose35.cekiciasistan.update

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import io.github.alikose35.cekiciasistan.BuildConfig
import io.github.alikose35.cekiciasistan.R
import io.github.alikose35.cekiciasistan.notify.Channels
import io.github.alikose35.cekiciasistan.notify.RequestCodes
import io.github.alikose35.cekiciasistan.ui.MainActivity
import java.util.concurrent.TimeUnit

/** MainActivity bu extra ile açılırsa güncellemeyi doğrudan indirip kurar. */
const val EXTRA_START_UPDATE = "startUpdate"

/** Günde bir kez GitHub'da yeni sürüm var mı diye bakar, varsa bildirim gösterir. */
class UpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val info = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME) ?: return Result.success()
        notify(applicationContext, info)
        return Result.success()
    }

    companion object {
        private const val NOTIFICATION_ID = 2001

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<UpdateWorker>(24, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork("update-check", ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun notify(context: Context, info: ReleaseInfo) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
            val open = PendingIntent.getActivity(
                context, RequestCodes.UPDATE_OPEN_APP,
                Intent(context, MainActivity::class.java).putExtra(EXTRA_START_UPDATE, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val n = NotificationCompat.Builder(context, Channels.UPDATE)
                .setSmallIcon(R.drawable.ic_stat_notify)
                .setContentTitle("Yeni sürüm var (${info.tag})")
                .setContentText("Güncellemek için dokun")
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, n)
        }
    }
}
