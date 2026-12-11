package com.xflux.reflexao.content

import android.content.Context
import com.xflux.reflexao.data.BibleBooks
import com.xflux.reflexao.data.Book
import com.xflux.reflexao.data.DayPlan
import com.xflux.reflexao.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import kotlin.random.Random

/**
 * Busca versículos em bible-api.com (tradução Almeida, grátis, sem chave).
 * Se a fonte falhar, usa versículos de reserva ligados ao tema e informa o motivo.
 */
object BibleSource : ContentSource {
    override val id: String = "bible"
    override val label: String = "Bíblia"

    /** Último motivo de falha da fonte online (para diagnóstico). */
    @Volatile
    var lastError: String = ""

    override suspend fun generate(
        context: Context,
        date: LocalDate,
        plan: DayPlan,
        variant: Int
    ): CoreContent = withContext(Dispatchers.IO) {
        val settings = Store.getSettings(context)
        val bookName = plan.book.ifBlank { settings.defaultBook }
        val book = BibleBooks.find(bookName) ?: BibleBooks.find("Salmos")!!
        val day = date.toEpochDay()
        val seed = day * 31L + variant * 7919L + BibleBooks.all.indexOf(book)
        val chapter = (((day + variant) % book.chapters).toInt()) + 1

        lastError = ""
        val online = try {
            fetchRandom(book, chapter, seed)
        } catch (e: Exception) {
            lastError = e.javaClass.simpleName + ": " + (e.message ?: "")
            null
        }
        online ?: fallbackFor(plan.theme, seed, Store.getRecentRefs(context), book.pt)
            .copy(offlineReason = lastError)
    }

    /** Versículo de reserva que combina com o texto informado. */
    fun fallbackFor(text: String, seed: Long, recent: List<String>, bookPt: String = ""): CoreContent {
        val v = FallbackVerses.pick(text, seed, recent, bookPt)
        return CoreContent(v.text, v.ref)
    }

    /** Busca exatamente Livro capítulo:versículo. Devolve null se a fonte falhar. */
    fun fetchExact(book: Book, chapter: Int, verse: Int): CoreContent? {
        return try {
            val verses = getVerses(book.en + " " + chapter + ":" + verse)
            val first = verses?.firstOrNull()
            if (first == null) null
            else CoreContent(first.second, book.pt + " " + chapter + ":" + first.first)
        } catch (e: Exception) {
            lastError = e.javaClass.simpleName + ": " + (e.message ?: "")
            null
        }
    }

    private fun fetchRandom(book: Book, chapter: Int, seed: Long): CoreContent? {
        val query = if (book.chapters == 1) {
            book.en + " 1:1-" + book.lastVerse
        } else {
            book.en + " " + chapter
        }
        val verses = getVerses(query) ?: return null
        val good = verses.filter { it.second.length in 40..280 }
        val pool = if (good.isNotEmpty()) good else verses
        val pick = pool[Random(seed).nextInt(pool.size)]
        val usedChapter = if (book.chapters == 1) 1 else chapter
        return CoreContent(pick.second, book.pt + " " + usedChapter + ":" + pick.first)
    }

    private fun getVerses(query: String): List<Pair<Int, String>>? {
        val attempts = listOf(query.replace(" ", "+"), query.replace(" ", "+").replace(":", "%3A"))
        for (q in attempts) {
            val conn = URL("https://bible-api.com/" + q + "?translation=almeida")
                .openConnection() as HttpURLConnection
            conn.connectTimeout = 10000
            conn.readTimeout = 15000
            conn.setRequestProperty("User-Agent", "Reflexao/1.0")
            try {
                val code = conn.responseCode
                if (code != 200) {
                    lastError = "HTTP " + code
                    continue
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONObject(body).getJSONArray("verses")
                val verses = mutableListOf<Pair<Int, String>>()
                for (i in 0 until arr.length()) {
                    val v = arr.getJSONObject(i)
                    val t = v.getString("text").replace(Regex("\\s+"), " ").trim()
                    if (t.isNotEmpty()) verses.add(Pair(v.getInt("verse"), t))
                }
                if (verses.isEmpty()) {
                    lastError = "resposta sem versículos"
                    continue
                }
                return verses
            } finally {
                conn.disconnect()
            }
        }
        return null
    }
}