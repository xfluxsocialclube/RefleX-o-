package com.xflux.reflexao.content

import com.xflux.reflexao.ai.GeminiRefiner
import com.xflux.reflexao.data.AppSettings
import com.xflux.reflexao.data.BibleBooks
import com.xflux.reflexao.data.Book
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * A IA escolhe somente a referência. O texto bíblico é sempre obtido pela BibleSource.
 */
suspend fun GeminiRefiner.suggestReference(
    s: AppSettings,
    selected: String,
    feeling: String,
    theme: String,
    recent: List<String>
): Triple<Book, Int, Int>? = withContext(Dispatchers.IO) {
    try {
        if (s.apiKey.isBlank()) return@withContext null
        val names = BibleBooks.all.joinToString(", ") { it.pt }
        val prompt = "Escolha UM versículo bíblico que combine com a mensagem.\n" +
            "Tema: " + theme.ifBlank { "livre" } + "\n" +
            "Sentimento/pedido: " + feeling.ifBlank { "mensagem positiva" } + "\n" +
            "Mensagem escolhida: " + selected + "\n" +
            "Responda somente Livro|capítulo|versículo. Use um destes livros: " + names + ". " +
            "Não repita estas referências: " + recent.take(25).joinToString("; ") + "."
        val body = JSONObject().put("contents", JSONArray().put(
            JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
        ))
        val model = s.model.trim().ifBlank { "gemini-3.5-flash-lite" }
        val conn = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
            .openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("x-goog-api-key", s.apiKey.trim())
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode != 200) return@withContext null
            val response = conn.inputStream.bufferedReader().use { it.readText() }
            val raw = JSONObject(response).getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
            val line = raw.lines().map { it.trim().trim('`') }.firstOrNull { it.contains("|") }
                ?: return@withContext null
            val parts = line.split("|").map { it.trim() }
            if (parts.size < 3) return@withContext null
            val book = BibleBooks.find(parts[0]) ?: return@withContext null
            val chapter = parts[1].toIntOrNull() ?: return@withContext null
            val verse = parts[2].toIntOrNull() ?: return@withContext null
            if (chapter !in 1..book.chapters || verse < 1) return@withContext null
            if (recent.contains(book.pt + " " + chapter + ":" + verse)) return@withContext null
            Triple(book, chapter, verse)
        } finally {
            conn.disconnect()
        }
    } catch (_: Exception) {
        null
    }
}
