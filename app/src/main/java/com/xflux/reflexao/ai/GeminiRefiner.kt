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


    /** Testa a chave/modelo e devolve um diagnóstico legível; null significa sucesso. */
    suspend fun testConnection(s: AppSettings): String? = withContext(Dispatchers.IO) {
        if (s.apiKey.isBlank()) return@withContext "Informe a chave da API antes de testar."
        val model = s.model.trim().ifBlank { "gemini-3.5-flash-lite" }
        try {
            val body = JSONObject().put("contents", JSONArray().put(
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", "Responda somente: OK")))
            ))
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
            val conn = URL(url).openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 15000
                conn.readTimeout = 30000
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("x-goog-api-key", s.apiKey.trim())
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code in 200..299) {
                    val text = JSONObject(response).getJSONArray("candidates").getJSONObject(0)
                        .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                    if (text.isNotBlank()) null else "A API respondeu, mas não retornou texto."
                } else {
                    val message = try {
                        JSONObject(response).getJSONObject("error").optString("message")
                    } catch (_: Exception) { response.take(240) }
                    when (code) {
                        400 -> "Requisição inválida (400): $message"
                        401, 403 -> "Chave sem autorização (HTTP $code): $message"
                        404 -> "Modelo não encontrado (404). Confira o nome do modelo: $model. $message"
                        429 -> "Limite de uso da API atingido (429): $message"
                        else -> "Erro da Gemini API (HTTP $code): $message"
                    }
                }
            } finally { conn.disconnect() }
        } catch (e: java.net.UnknownHostException) {
            "Sem conexão com a internet ou servidor DNS indisponível."
        } catch (e: java.net.SocketTimeoutException) {
            "A Gemini demorou para responder. Tente novamente."
        } catch (e: Exception) {
            "Falha ao testar a Gemini: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    /** Gera três opções curtas a partir do sentimento e/ou tema informado. */
    suspend fun suggest(s: AppSettings, feeling: String, theme: String): List<String>? =
        withContext(Dispatchers.IO) {
            try {
                if (s.apiKey.isBlank()) return@withContext null
                val prompt = """Você é o assistente do aplicativo Reflexão. Escreva exatamente três sugestões diferentes de mensagens inspiradoras em português do Brasil.
Tema escolhido: ${theme.ifBlank { "livre" }}
O que a pessoa está sentindo ou pediu: ${feeling.ifBlank { "Uma mensagem positiva para hoje" }}
Cada sugestão deve ter um título curto e um texto acolhedor de 2 a 3 frases. Respeite o sentimento sem julgar, sem prometer cura ou resultados. Não invente citações bíblicas nem referências. Separe cada opção em uma linha iniciada por 1., 2. e 3. Não inclua introdução nem conclusão."""
                val body = JSONObject().put("contents", JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                ))
                val url = "https://generativelanguage.googleapis.com/v1beta/models/" +
                    s.model.trim().ifBlank { "gemini-3.5-flash-lite" } + ":generateContent"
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
                    val raw = JSONObject(resp).getJSONArray("candidates").getJSONObject(0)
                        .getJSONObject("content").getJSONArray("parts").getJSONObject(0)
                        .getString("text")
                    val options = raw.lines().map { it.trim().replace(Regex("^[-*]\\s*"), "") }
                        .filter { it.matches(Regex("^[123][.)]\\s*.+")) }
                        .map { it.replace(Regex("^[123][.)]\\s*"), "").trim() }
                        .filter { it.length > 20 }.take(3)
                    if (options.size == 3) options else null
                } finally { conn.disconnect() }
            } catch (e: Exception) { null }
        }


    /** Cria a reflexão completa usando um versículo obtido da fonte bíblica do app. */
    suspend fun createReflection(
        s: AppSettings,
        selected: String,
        theme: String,
        verse: String,
        reference: String
    ): String? = withContext(Dispatchers.IO) {
        try {
            if (s.apiKey.isBlank()) return@withContext null
            val prompt = """Você escreve para o aplicativo cristão Reflexão, em português do Brasil.
            Sugestão escolhida pelo usuário: $selected
            Tema: ${theme.ifBlank { "escolhido pela IA" }}
            Versículo bíblico (copie exatamente, sem alterar): "$verse"
            Referência (copie exatamente): $reference
            A sugestão escolhida deve aparecer INTEGRALMENTE e EXATAMENTE como foi escrita, sem trocar palavras, resumir ou criar outra mensagem.
            Comece a resposta copiando literalmente a sugestão escolhida, incluindo título e frases.
            Depois apresente o versículo entre aspas e, na linha seguinte, — e a referência.
            Em seguida escreva somente DOIS parágrafos curtos, com no máximo uma frase cada e até 20 palavras por parágrafo. A reflexão deve complementar a sugestão sem repeti-la.
            Mantenha a resposta inteira objetiva, com no máximo 120 palavras. Não invente outros versículos ou referências. Não prometa cura, dinheiro ou resultados.
            Finalize exatamente com: Graça e paz a todos.
            Devolva somente o texto final."""
            val body = JSONObject().put("contents", JSONArray().put(
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            ))
            val url = "https://generativelanguage.googleapis.com/v1beta/models/" +
                s.model.trim().ifBlank { "gemini-3.5-flash-lite" } + ":generateContent"
            val conn = URL(url).openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 15000
                conn.readTimeout = 45000
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("x-goog-api-key", s.apiKey.trim())
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode != 200) return@withContext null
                val resp = conn.inputStream.bufferedReader().use { it.readText() }
                val result = JSONObject(resp).getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text").trim()
                val normalized = norm(result)
                if (result.length < 120 || result.length > 1200 ||
                    !normalized.contains(norm(verse)) ||
                    !normalized.contains(norm(reference)) ||
                    !normalized.contains(norm(selected)) ||
                    !normalized.endsWith("graçaepazatodos")) null else result
            } finally { conn.disconnect() }
        } catch (e: Exception) { null }
    }

    /** Conversa livre com a IA; quando editar a reflexão atual, devolve uma versão aplicável. */
    suspend fun chat(s: AppSettings, conversation: String, currentReflection: String): String? =
        withContext(Dispatchers.IO) {
            try {
                if (s.apiKey.isBlank()) return@withContext null
                val prompt = """Você é a assistente conversacional do aplicativo Reflexão. Converse em português do Brasil com acolhimento, clareza e naturalidade.
A pessoa pode fazer perguntas, pedir ideias, temas, mensagens, explicações bíblicas ou solicitar ajustes na reflexão atual.
Histórico da conversa:
$conversation
Reflexão atual do aplicativo:
${currentReflection.ifBlank { "(nenhuma reflexão foi gerada ainda)" }}
Se a pessoa pedir para corrigir, encurtar, ampliar, mudar o tom ou alterar a reflexão atual, devolva a reflexão COMPLETA revisada, preservando exatamente o versículo e a referência bíblica existentes e mantendo "Graça e paz a todos." no final. Nesse caso, comece a resposta exatamente com [[REFLEXAO_ATUALIZADA]] em uma linha separada e depois escreva a versão completa.
Se a pessoa fizer uma pergunta ou pedir algo que não seja uma alteração da reflexão atual, responda como uma conversa normal, sem usar o marcador.
Nunca invente referências bíblicas, não prometa cura, dinheiro ou resultados. Não afirme que alterou a tela ou salvou algo sem que a pessoa toque em Aplicar.
Responda de forma objetiva e útil."""
                val body = JSONObject().put("contents", JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                ))
                val url = "https://generativelanguage.googleapis.com/v1beta/models/" +
                    s.model.trim().ifBlank { "gemini-3.5-flash-lite" } + ":generateContent"
                val conn = URL(url).openConnection() as HttpURLConnection
                try {
                    conn.requestMethod = "POST"
                    conn.doOutput = true
                    conn.connectTimeout = 15000
                    conn.readTimeout = 45000
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.setRequestProperty("x-goog-api-key", s.apiKey.trim())
                    conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                    if (conn.responseCode != 200) return@withContext null
                    val resp = conn.inputStream.bufferedReader().use { it.readText() }
                    JSONObject(resp).getJSONArray("candidates").getJSONObject(0)
                        .getJSONObject("content").getJSONArray("parts").getJSONObject(0)
                        .getString("text").trim().takeIf { it.isNotBlank() }
                } finally { conn.disconnect() }
            } catch (e: Exception) { null }
        }

    /**
     * Pede à IA APENAS a passagem (Livro|capítulo|versículo) que combina com o tema e a mensagem.
     * O texto do versículo é sempre buscado depois na fonte bíblica, nunca escrito pela IA.
     */
    suspend fun suggestReference(
        s: AppSettings,
        selected: String,
        feeling: String,
        theme: String,
        recent: List<String>
    ): Triple<com.xflux.reflexao.data.Book, Int, Int>? = withContext(Dispatchers.IO) {
        try {
            if (s.apiKey.isBlank()) return@withContext null
            val names = com.xflux.reflexao.data.BibleBooks.all.joinToString(", ") { it.pt }
            val prompt = "Escolha UM versículo bíblico (Almeida) que combine de verdade com a mensagem abaixo.\n" +
                "Tema: " + theme.ifBlank { "livre" } + "\n" +
                "O que a pessoa sente ou pediu: " + feeling.ifBlank { "uma mensagem positiva para hoje" } + "\n" +
                "Mensagem escolhida: " + selected + "\n\n" +
                "Responda SOMENTE neste formato, em uma linha: Livro|capítulo|versículo\n" +
                "Exemplo: Salmos|34|18\n" +
                "Use exatamente um destes nomes de livro: " + names + ".\n" +
                "Indique um único versículo (não um intervalo). Varie: não repita estas passagens recentes: " +
                (if (recent.isEmpty()) "nenhuma" else recent.take(25).joinToString("; ")) + ".\n" +
                "Sem explicações."
            val body = JSONObject().put("contents", JSONArray().put(
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            ))
            val url = "https://generativelanguage.googleapis.com/v1beta/models/" +
                s.model.trim().ifBlank { "gemini-3.5-flash-lite" } + ":generateContent"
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
                val raw = JSONObject(resp).getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0)
                    .getString("text")
                val line = raw.lines().map { it.trim().trim('`') }.firstOrNull { it.contains("|") }
                    ?: return@withContext null
                val parts = line.split("|").map { it.trim() }
                if (parts.size < 3) return@withContext null
                val book = com.xflux.reflexao.data.BibleBooks.find(parts[0]) ?: return@withContext null
                val chapter = parts[1].toIntOrNull() ?: return@withContext null
                val verse = parts[2].toIntOrNull() ?: return@withContext null
                if (chapter < 1 || chapter > book.chapters || verse < 1) return@withContext null
                if (recent.contains(book.pt + " " + chapter + ":" + verse)) return@withContext null
                Triple(book, chapter, verse)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            null
        }
    }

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
                s.model.trim().ifBlank { "gemini-3.5-flash-lite" } + ":generateContent"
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