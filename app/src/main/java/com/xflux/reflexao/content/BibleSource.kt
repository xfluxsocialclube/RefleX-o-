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
 * Busca um versículo do livro escolhido em bible-api.com (tradução Almeida, grátis, sem chave).
 * Sem internet, usa a lista de reserva.
 */
object BibleSource : ContentSource {
    override val id: String = "bible"
    override val label: String = "Bíblia"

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

        val online = try {
            fetchVerse(book, chapter, seed)
        } catch (e: Exception) {
            null
        }
        online ?: fallback(book, seed)
    }

    private fun fetchVerse(book: Book, chapter: Int, seed: Long): CoreContent? {
        val query = if (book.chapters == 1) {
            book.en + " 1:1-" + book.lastVerse
        } else {
            book.en + " " + chapter
        }
        val urlStr = "https://bible-api.com/" + query.replace(" ", "+") + "?translation=almeida"
        val conn = URL(urlStr).openConnection() as HttpURLConnection
        conn.connectTimeout = 10000
        conn.readTimeout = 15000
        conn.setRequestProperty("User-Agent", "Reflexao/1.0")
        try {
            if (conn.responseCode != 200) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val arr = JSONObject(body).getJSONArray("verses")
            val verses = mutableListOf<Pair<Int, String>>()
            for (i in 0 until arr.length()) {
                val v = arr.getJSONObject(i)
                val t = v.getString("text").replace(Regex("\\s+"), " ").trim()
                if (t.isNotEmpty()) verses.add(Pair(v.getInt("verse"), t))
            }
            if (verses.isEmpty()) return null
            val good = verses.filter { it.second.length in 40..280 }
            val pool = if (good.isNotEmpty()) good else verses
            val pick = pool[Random(seed).nextInt(pool.size)]
            val usedChapter = if (book.chapters == 1) 1 else chapter
            return CoreContent(pick.second, book.pt + " " + usedChapter + ":" + pick.first)
        } finally {
            conn.disconnect()
        }
    }

    private fun fallback(book: Book, seed: Long): CoreContent {
        val sameBook = FallbackVerses.all.filter { it.book == book.pt }
        val pool = if (sameBook.isNotEmpty()) sameBook else FallbackVerses.all
        val v = pool[Random(seed).nextInt(pool.size)]
        return CoreContent(v.text, v.ref)
    }
}