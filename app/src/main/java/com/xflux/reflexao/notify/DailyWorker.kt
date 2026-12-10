package com.xflux.reflexao.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.xflux.reflexao.content.MessageBuilder
import com.xflux.reflexao.data.Store
import java.time.LocalDate

/** Roda uma vez por dia: prepara a mensagem, mostra a notificação e agenda a próxima. */
class DailyWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        try {
            val today = LocalDate.now()
            Store.cleanOld(applicationContext, today)
            val content = MessageBuilder.getOrCreate(applicationContext, today)
            Notifier.show(applicationContext, content)
        } catch (e: Exception) {
            // não deixa a rotina diária parar por causa de um erro
        } finally {
            Scheduler.schedule(applicationContext, Scheduler.Mode.FROM_WORKER)
        }
        return Result.success()
    }
}