package com.xflux.reflexao.ai

import com.xflux.reflexao.data.AppSettings
import com.xflux.reflexao.data.PostContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Refina a mensagem com o Gemini (plano gratuito). É opcional: qualquer falha devolve null
 * e o app usa a mensagem normal.
 */
object GeminiRefiner {

    suspend fun refine(s: AppSettings, content: PostContent): String? = withContext(Dispatchers.IO) {
        try {
            val themeLine = if (content.theme.isNotBlank()) content.theme else "livre"
            val prompt = "Você ajuda a escrever uma mensagem curta para o status do WhatsApp, em português do Brasil.\n" +
                "Tema do dia: " + themeLine + "\n\n" +
                "Mensagem atual:\n---\n" + content.caption + "\n---\n\n" +
                "Regras:\n" +
                "1) Mantenha o versículo e a referência EXATAMENTE como estão.\n" +
                "2) Você pode acrescentar UMA frase curta de reflexão (até 25 palavras) logo depois da referência, ligada ao tema.\n" +
                "3) Depois, apenas a saudação que já está na mensagem.\n" +
                "4) Termine com: Graça e paz a todos.\n" +
                "5) Nunca escreva \"bom dia\".\n" +
                "6) Sem markdown, sem asteriscos, sem explicações.\n" +
                "Devolva somente o texto final."

            val body = JSONObject().put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt))
                    )
                )
            )

            val url = "https://generativelanguage.googleapis.com/v1beta/models/" +
                s.model.trim() + ":generateContent"
            val conn = URL(url).openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 15000
                conn.readTimeout = 30000
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("x-goog-api-key", s.apiKey.trim())
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

                if (conn.responseCode != 200) return@withContext null
                val resp = conn.inputStream.bufferedReader().use { it.readText() }
                val raw = JSONObject(resp)
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                val text = raw.replace("*", "").trim()
                if (isValid(text, content)) text else null
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun norm(s: String): String = s.lowercase().filter { it.isLetterOrDigit() }

    /** Só aceita a resposta se o versículo, a referência e o fechamento estiverem intactos. */
    private fun isValid(text: String, content: PostContent): Boolean {
        if (text.isBlank() || text.length > 900) return false
        val n = norm(text)
        if (!n.contains(norm(content.text))) return false
        if (content.reference.isNotBlank() && !n.contains(norm(content.reference))) return false
        if (n.contains("bomdia")) return false
        if (!n.endsWith("graçaepazatodos")) return false
        return true
    }
}