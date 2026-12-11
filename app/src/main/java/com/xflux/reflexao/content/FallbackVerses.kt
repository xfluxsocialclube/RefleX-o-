package com.xflux.reflexao.content

data class FallbackVerse(val book: String, val ref: String, val text: String)

/** Versículos de reserva, usados quando não há internet (texto Almeida Corrigida). */
object FallbackVerses {
    val all: List<FallbackVerse> = listOf(
        FallbackVerse("Salmos", "Salmos 23:1", "O Senhor é o meu pastor, nada me faltará."),
        FallbackVerse("Salmos", "Salmos 46:1", "Deus é o nosso refúgio e fortaleza, socorro bem presente na angústia."),
        FallbackVerse("Salmos", "Salmos 121:1-2", "Levantarei os meus olhos para os montes, de onde vem o meu socorro. O meu socorro vem do Senhor, que fez o céu e a terra."),
        FallbackVerse("Salmos", "Salmos 37:5", "Entrega o teu caminho ao Senhor; confia nele, e ele o fará."),
        FallbackVerse("João", "João 3:16", "Porque Deus amou o mundo de tal maneira que deu o seu Filho unigênito, para que todo aquele que nele crê não pereça, mas tenha a vida eterna."),
        FallbackVerse("Filipenses", "Filipenses 4:13", "Posso todas as coisas em Cristo que me fortalece."),
        FallbackVerse("Josué", "Josué 1:9", "Não to mandei eu? Esforça-te, e tem bom ânimo; não pasmes, nem te espantes, porque o Senhor teu Deus é contigo, por onde quer que andares."),
        FallbackVerse("Provérbios", "Provérbios 3:5", "Confia no Senhor de todo o teu coração, e não te estribes no teu próprio entendimento."),
        FallbackVerse("Isaías", "Isaías 41:10", "Não temas, porque eu sou contigo; não te assombres, porque eu sou o teu Deus; eu te fortaleço, e te ajudo, e te sustento com a destra da minha justiça."),
        FallbackVerse("Mateus", "Mateus 11:28", "Vinde a mim, todos os que estais cansados e oprimidos, e eu vos aliviarei."),
        FallbackVerse("Mateus", "Mateus 6:33", "Mas buscai primeiro o reino de Deus, e a sua justiça, e todas estas coisas vos serão acrescentadas."),
        FallbackVerse("Romanos", "Romanos 8:28", "E sabemos que todas as coisas contribuem juntamente para o bem daqueles que amam a Deus, daqueles que são chamados segundo o seu propósito."),
        FallbackVerse("Jeremias", "Jeremias 29:11", "Porque eu bem sei os pensamentos que penso de vós, diz o Senhor; pensamentos de paz, e não de mal, para vos dar o fim que esperais."),
        FallbackVerse("1 Pedro", "1 Pedro 5:7", "Lançando sobre ele toda a vossa ansiedade, porque ele tem cuidado de vós.")
    )

    fun pick(text: String, seed: Long, recent: List<String>, bookPt: String = ""): FallbackVerse {
        val normalized = text.lowercase()
        val themed = when {
            listOf("família", "familia", "amor", "amizade", "relacionamento").any { normalized.contains(it) } ->
                all.filter { it.ref in listOf("João 3:16", "Romanos 8:28", "Salmos 133:1") }
            listOf("medo", "ansiedade", "triste", "angústia", "angustia", "preocup").any { normalized.contains(it) } ->
                all.filter { it.ref in listOf("Salmos 46:1", "Isaías 41:10", "Mateus 11:28", "1 Pedro 5:7") }
            listOf("fé", "fe", "esperança", "esperanca", "força", "forca", "coragem").any { normalized.contains(it) } ->
                all.filter { it.ref in listOf("Filipenses 4:13", "Josué 1:9", "Jeremias 29:11") }
            listOf("sabedoria", "decisão", "decisao", "caminho", "direção", "direcao").any { normalized.contains(it) } ->
                all.filter { it.ref in listOf("Provérbios 3:5", "Salmos 37:5", "Mateus 6:33") }
            else -> all
        }
        val allowed = themed.filter { !recent.contains(it.ref) && (bookPt.isBlank() || it.book.equals(bookPt, true)) }
        val pool = allowed.ifEmpty { all.filter { !recent.contains(it.ref) } }.ifEmpty { all }
        return pool[Math.floorMod(seed, pool.size.toLong()).toInt()]
    }
}