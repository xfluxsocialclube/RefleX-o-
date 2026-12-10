package com.xflux.reflexao.data

import org.json.JSONObject

/** Programação de um dia: de onde vem o conteúdo, livro, tema e texto próprio opcional. */
data class DayPlan(
    val sourceId: String = "bible",
    val book: String = "",
    val theme: String = "",
    val customText: String = ""
) {
    fun toJson(): JSONObject = JSONObject()
        .put("sourceId", sourceId)
        .put("book", book)
        .put("theme", theme)
        .put("customText", customText)

    companion object {
        fun fromJson(o: JSONObject): DayPlan = DayPlan(
            sourceId = o.optString("sourceId", "bible"),
            book = o.optString("book", ""),
            theme = o.optString("theme", ""),
            customText = o.optString("customText", "")
        )
    }
}

/** Mensagem pronta do dia (texto principal, referência, tema e legenda completa). */
data class PostContent(
    val text: String,
    val reference: String,
    val theme: String,
    val caption: String,
    val usedAi: Boolean = false
) {
    fun displayText(): String = if (reference.isNotBlank()) "“" + text + "”" else text

    fun toJson(): JSONObject = JSONObject()
        .put("text", text)
        .put("reference", reference)
        .put("theme", theme)
        .put("caption", caption)
        .put("usedAi", usedAi)

    companion object {
        fun fromJson(o: JSONObject): PostContent = PostContent(
            text = o.getString("text"),
            reference = o.optString("reference", ""),
            theme = o.optString("theme", ""),
            caption = o.getString("caption"),
            usedAi = o.optBoolean("usedAi", false)
        )
    }
}

data class AppSettings(
    val hour: Int = 7,
    val minute: Int = 0,
    val aiEnabled: Boolean = false,
    val apiKey: String = "",
    val model: String = "gemini-3.5-flash-lite",
    val defaultBook: String = "Salmos"
)