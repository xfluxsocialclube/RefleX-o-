package com.xflux.reflexao.content

import android.content.Context
import com.xflux.reflexao.ai.GeminiRefiner
import com.xflux.reflexao.data.AppSettings
import com.xflux.reflexao.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Escolhe o versículo da reflexão criada na aba IA, de acordo com o sentimento, o tema e a
 * sugestão escolhida. A IA só indica a PASSAGEM; o texto sempre vem da fonte bíblica.
 * Nunca repete as passagens usadas recentemente.
 */
object VerseChooser {

    suspend fun choose(
        context: Context,
        s: AppSettings,
        selected: String,
        feeling: String,
        theme: String
    ): CoreContent = withContext(Dispatchers.IO) {
        val recent = Store.getRecentRefs(context)
        var reason: String

        if (s.apiKey.isBlank()) {
            reason = "sem chave da IA"
        } else {
            val ref = GeminiRefiner.suggestReference(s, selected, feeling, theme, recent)
            if (ref == null) {
                reason = "a IA não indicou uma passagem"
            } else {
                BibleSource.lastError = ""
                val core = BibleSource.fetchExact(ref.first, ref.second, ref.third)
                if (core != null) {
                    Store.addRecentRef(context, core.reference)
                    return@withContext core
                }
                reason = "não consegui baixar " + ref.first.pt + " " + ref.second + ":" +
                    ref.third + " (" + BibleSource.lastError.ifBlank { "falha de conexão" } + ")"
            }
        }

        val seed = System.nanoTime()
        val fb = BibleSource.fallbackFor(theme + " " + feeling + " " + selected, seed, recent)
        Store.addRecentRef(context, fb.reference)
        fb.copy(offlineReason = "Usei um versículo de reserva ligado ao tema porque " + reason + ".")
    }
}