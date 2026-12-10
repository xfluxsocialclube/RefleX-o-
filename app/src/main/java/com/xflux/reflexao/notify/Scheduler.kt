package com.xflux.reflexao.notify

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.xflux.reflexao.data.Store
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Agenda a próxima notificação diária com o WorkManager (econômico e sobrevive a reinícios). */
object Scheduler {
    private const val WORK_NAME = "reflexao_daily"

    enum class Mode { KEEP, REPLACE, FROM_WORKER }

    fun schedule(context: Context, mode: Mode) {
        val s = Store.getSettings(context)
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(s.hour, s.minute)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val delay = Duration.between(now, next).toMillis()

        val request = OneTimeWorkRequestBuilder<DailyWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()

        val policy = when (mode) {
            Mode.KEEP -> ExistingWorkPolicy.KEEP
            Mode.REPLACE -> ExistingWorkPolicy.REPLACE
            Mode.FROM_WORKER -> ExistingWorkPolicy.APPEND_OR_REPLACE
        }
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(WORK_NAME, policy, request)
    }
}