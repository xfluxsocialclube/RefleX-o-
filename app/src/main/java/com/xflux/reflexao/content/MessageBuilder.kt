package com.xflux.reflexao.content

import android.content.Context
import com.xflux.reflexao.ai.GeminiRefiner
import com.xflux.reflexao.data.PostContent
import com.xflux.reflexao.data.Store
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/** Monta (ou recupera do cache) a mensagem do dia. */
object MessageBuilder {
    private val mutex = Mutex()

    suspend fun getOrCreate(context: Context, date: LocalDate, force: Boolean = false): PostContent =
        mutex.withLock {
            val cached = if (force) null else Store.getMessage(context, date)
            cached ?: build(context, date)
        }

    private suspend fun build(context: Context, date: LocalDate): PostContent {
        val plan = Store.getPlan(context, date)
        val variant = Store.getVariant(context, date)
        val source: ContentSource =
            if (plan.customText.isNotBlank()) CustomTextSource else ContentSources.byId(plan.sourceId)
        val core = source.generate(context, date, plan, variant)

        var content = PostContent(
            text = core.text,
            reference = core.reference,
            theme = plan.theme.trim(),
            caption = compose(core, date),
            usedAi = false
        )

        val s = Store.getSettings(context)
        if (s.aiEnabled && s.apiKey.isNotBlank() && !Store.aiUsedToday(context, date)) {
            // Marca antes de chamar: garante no máximo 1 tentativa por dia.
            Store.markAiUsed(context, date)
            val refined = GeminiRefiner.refine(s, content)
            if (refined != null) {
                content = content.copy(caption = refined, usedAi = true)
            }
        }

        Store.saveMessage(context, date, content)
        return content
    }

    /** Versículo, saudação do dia (sem "bom dia") e fechamento. */
    fun compose(core: CoreContent, date: LocalDate): String {
        val sb = StringBuilder()
        if (core.reference.isNotBlank()) {
            sb.append("“").append(core.text).append("”")
            sb.append("\n— ").append(core.reference)
        } else {
            sb.append(core.text)
        }
        sb.append("\n\n").append(Greeting.forDate(date)).append("!")
        sb.append("\n\nGraça e paz a todos.")
        return sb.toString()
    }
}