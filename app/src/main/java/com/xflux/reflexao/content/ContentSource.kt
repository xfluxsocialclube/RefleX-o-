package com.xflux.reflexao.content

import android.content.Context
import com.xflux.reflexao.data.DayPlan
import java.time.LocalDate

/** Texto principal + referência (a referência pode ficar vazia). */
data class CoreContent(
    val text: String,
    val reference: String,
    /** Preenchido quando foi usado um versículo de reserva (explica o motivo). */
    val offlineReason: String = ""
)

/**
 * Para ampliar o app (reflexões, frases, outros conteúdos): crie um novo objeto que
 * implemente esta interface e adicione-o em ContentSources.all.
 */
interface ContentSource {
    val id: String
    val label: String
    suspend fun generate(context: Context, date: LocalDate, plan: DayPlan, variant: Int): CoreContent
}

/** Usa o texto que você mesmo escreveu para o dia. */
object CustomTextSource : ContentSource {
    override val id: String = "custom"
    override val label: String = "Texto próprio"

    override suspend fun generate(
        context: Context,
        date: LocalDate,
        plan: DayPlan,
        variant: Int
    ): CoreContent = CoreContent(plan.customText.trim(), "")
}

object ContentSources {
    val all: List<ContentSource> = listOf(BibleSource, CustomTextSource)

    fun byId(id: String): ContentSource = all.firstOrNull { it.id == id } ?: BibleSource
}