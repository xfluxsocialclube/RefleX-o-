package com.xflux.reflexao.data

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate

/** Guarda tudo em SharedPreferences (simples, leve e sem dependências extras). */
object Store {
    private const val FILE = "reflexao_prefs"

    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    // ---------- Ajustes ----------
    fun getSettings(c: Context): AppSettings {
        val p = prefs(c)
        val d = AppSettings()
        return AppSettings(
            hour = p.getInt("hour", d.hour),
            minute = p.getInt("minute", d.minute),
            aiEnabled = p.getBoolean("aiEnabled", d.aiEnabled),
            apiKey = p.getString("apiKey", d.apiKey) ?: d.apiKey,
            model = p.getString("model", d.model) ?: d.model,
            defaultBook = p.getString("defaultBook", d.defaultBook) ?: d.defaultBook
        )
    }

    fun saveSettings(c: Context, s: AppSettings): Boolean {
        val committed = prefs(c).edit()
            .putInt("hour", s.hour)
            .putInt("minute", s.minute)
            .putBoolean("aiEnabled", s.aiEnabled)
            .putString("apiKey", s.apiKey)
            .putString("model", s.model)
            .putString("defaultBook", s.defaultBook)
            .commit()
        val stored = getSettings(c)
        return committed &&
            stored.hour == s.hour &&
            stored.minute == s.minute &&
            stored.aiEnabled == s.aiEnabled &&
            stored.apiKey == s.apiKey &&
            stored.model == s.model &&
            stored.defaultBook == s.defaultBook
    }

    // ---------- Programação do mês ----------
    fun getPlans(c: Context): MutableMap<String, DayPlan> {
        val out = mutableMapOf<String, DayPlan>()
        val raw = prefs(c).getString("plans", null) ?: return out
        try {
            val o = JSONObject(raw)
            for (k in o.keys()) {
                out[k] = DayPlan.fromJson(o.getJSONObject(k))
            }
        } catch (e: Exception) {
            // dados antigos ou corrompidos: começa vazio
        }
        return out
    }

    fun savePlans(c: Context, plans: Map<String, DayPlan>) {
        val o = JSONObject()
        for ((k, v) in plans) {
            o.put(k, v.toJson())
        }
        prefs(c).edit().putString("plans", o.toString()).apply()
    }

    fun getPlan(c: Context, date: LocalDate): DayPlan =
        getPlans(c)[date.toString()] ?: DayPlan()

    // ---------- Mensagem do dia (cache) ----------
    fun getMessage(c: Context, date: LocalDate): PostContent? {
        val raw = prefs(c).getString("msg_$date", null) ?: return null
        return try {
            PostContent.fromJson(JSONObject(raw))
        } catch (e: Exception) {
            null
        }
    }

    fun saveMessage(c: Context, date: LocalDate, content: PostContent) {
        prefs(c).edit().putString("msg_$date", content.toJson().toString()).apply()
    }

    fun clearMessage(c: Context, date: LocalDate) {
        prefs(c).edit().remove("msg_$date").apply()
    }

    // ---------- Variação ("outro versículo") ----------
    fun getVariant(c: Context, date: LocalDate): Int = prefs(c).getInt("variant_$date", 0)

    fun setVariant(c: Context, date: LocalDate, value: Int) {
        prefs(c).edit().putInt("variant_$date", value).apply()
    }

    // ---------- Limite de 1 uso da IA por dia ----------
    fun aiUsedToday(c: Context, date: LocalDate): Boolean =
        prefs(c).getString("ai_used_date", "") == date.toString()

    fun markAiUsed(c: Context, date: LocalDate) {
        prefs(c).edit().putString("ai_used_date", date.toString()).apply()
    }

    // ---------- Versículos recentes (evita repetir) ----------
    fun getRecentRefs(c: Context): List<String> =
        (prefs(c).getString("recent_refs", "") ?: "").split("|").filter { it.isNotBlank() }

    fun addRecentRef(c: Context, ref: String) {
        val list = (listOf(ref) + getRecentRefs(c).filter { it != ref }).take(40)
        prefs(c).edit().putString("recent_refs", list.joinToString("|")).apply()
    }

    // ---------- Limpeza ----------
    fun cleanOld(c: Context, today: LocalDate) {
        val p = prefs(c)
        val limit = today.toString()
        val e = p.edit()
        for (k in p.all.keys) {
            val d: String? = when {
                k.startsWith("msg_") -> k.removePrefix("msg_")
                k.startsWith("variant_") -> k.removePrefix("variant_")
                else -> null
            }
            if (d != null && d < limit) e.remove(k)
        }
        e.apply()
    }
}