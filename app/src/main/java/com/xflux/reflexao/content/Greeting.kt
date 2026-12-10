package com.xflux.reflexao.content

import java.time.DayOfWeek
import java.time.LocalDate

/** Saudação do dia da semana. Nunca escreve "bom dia". */
object Greeting {
    fun forDate(date: LocalDate): String = when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> "Uma boa segunda"
        DayOfWeek.TUESDAY -> "Uma boa terça"
        DayOfWeek.WEDNESDAY -> "Uma boa quarta"
        DayOfWeek.THURSDAY -> "Uma boa quinta"
        DayOfWeek.FRIDAY -> "Uma boa sexta"
        DayOfWeek.SATURDAY -> "Um bom fim de semana"
        DayOfWeek.SUNDAY -> "Um bom domingo"
    }
}