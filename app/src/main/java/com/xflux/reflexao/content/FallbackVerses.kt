package com.xflux.reflexao.content

import java.text.Normalizer
import kotlin.random.Random

/** tags = palavras (sem acento) dos temas/sentimentos a que o versículo combina. */
data class FallbackVerse(val book: String, val ref: String, val text: String, val tags: String = "")

/**
 * Versículos de reserva (texto Almeida Corrigida), usados só quando a fonte online falha.
 * Cada um tem tags de tema, para o versículo combinar com o que foi pedido.
 */
object FallbackVerses {
    val all: List<FallbackVerse> = listOf(
        FallbackVerse("Salmos", "Salmos 23:1", "O Senhor é o meu pastor, nada me faltará.", "confianca protecao paz fe pastor"),
        FallbackVerse("Salmos", "Salmos 46:1", "Deus é o nosso refúgio e fortaleza, socorro bem presente na angústia.", "dific angustia protecao medo forca"),
        FallbackVerse("Salmos", "Salmos 121:1-2", "Levantarei os meus olhos para os montes, de onde vem o meu socorro. O meu socorro vem do Senhor, que fez o céu e a terra.", "protecao dific ajuda confianca"),
        FallbackVerse("Salmos", "Salmos 37:5", "Entrega o teu caminho ao Senhor; confia nele, e ele o fará.", "confianca conquista proposito trabalho"),
        FallbackVerse("João", "João 3:16", "Porque Deus amou o mundo de tal maneira que deu o seu Filho unigênito, para que todo aquele que nele crê não pereça, mas tenha a vida eterna.", "amor fe salvacao"),
        FallbackVerse("Filipenses", "Filipenses 4:13", "Posso todas as coisas em Cristo que me fortalece.", "forca coragem conquista superacao"),
        FallbackVerse("Josué", "Josué 1:9", "Não to mandei eu? Esforça-te, e tem bom ânimo; não pasmes, nem te espantes, porque o Senhor teu Deus é contigo, por onde quer que andares.", "forca coragem medo recome"),
        FallbackVerse("Provérbios", "Provérbios 3:5", "Confia no Senhor de todo o teu coração, e não te estribes no teu próprio entendimento.", "confianca sabedoria fe"),
        FallbackVerse("Isaías", "Isaías 41:10", "Não temas, porque eu sou contigo; não te assombres, porque eu sou o teu Deus; eu te fortaleço, e te ajudo, e te sustento com a destra da minha justiça.", "medo forca protecao solidao ansiedade"),
        FallbackVerse("Mateus", "Mateus 11:28", "Vinde a mim, todos os que estais cansados e oprimidos, e eu vos aliviarei.", "cansaco dific triste tristeza paz"),
        FallbackVerse("Mateus", "Mateus 6:33", "Mas buscai primeiro o reino de Deus, e a sua justiça, e todas estas coisas vos serão acrescentadas.", "prosperidade proposito fe prioridade"),
        FallbackVerse("Romanos", "Romanos 8:28", "E sabemos que todas as coisas contribuem juntamente para o bem daqueles que amam a Deus, daqueles que são chamados segundo o seu propósito.", "proposito dific confianca esperanca"),
        FallbackVerse("Jeremias", "Jeremias 29:11", "Porque eu bem sei os pensamentos que penso de vós, diz o Senhor; pensamentos de paz, e não de mal, para vos dar o fim que esperais.", "esperanca futuro paz proposito recome"),
        FallbackVerse("1 Pedro", "1 Pedro 5:7", "Lançando sobre ele toda a vossa ansiedade, porque ele tem cuidado de vós.", "ansiedade preocupacao medo paz"),
        FallbackVerse("Romanos", "Romanos 15:13", "Ora, o Deus de esperança vos encha de todo o gozo e paz em crença, para que abundeis em esperança pela virtude do Espírito Santo.", "esperanca alegria paz"),
        FallbackVerse("Lamentações", "Lamentações 3:22-23", "As misericórdias do Senhor são a causa de não sermos consumidos, porque as suas misericórdias não têm fim; novas são cada manhã; grande é a tua fidelidade.", "recome esperanca gratidao manha fidelidade"),
        FallbackVerse("1 Coríntios", "1 Coríntios 13:4", "O amor é sofredor, é benigno; o amor não é invejoso; o amor não trata com leviandade, não se ensoberbece.", "amor casamento relacionamento paciencia respeito"),
        FallbackVerse("1 João", "1 João 4:8", "Aquele que não ama não conhece a Deus, porque Deus é amor.", "amor fe"),
        FallbackVerse("João", "João 15:12", "O meu mandamento é este: Que vos ameis uns aos outros, assim como eu vos amei.", "amor amizade relacionamento familia"),
        FallbackVerse("Salmos", "Salmos 107:1", "Louvai ao Senhor, porque ele é bom, porque a sua benignidade dura para sempre.", "gratidao louvor alegria"),
        FallbackVerse("1 Tessalonicenses", "1 Tessalonicenses 5:18", "Em tudo dai graças, porque esta é a vontade de Deus em Cristo Jesus para convosco.", "gratidao fe"),
        FallbackVerse("João", "João 14:27", "Deixo-vos a paz, a minha paz vos dou; não vo-la dou como o mundo a dá. Não se turbe o vosso coração, nem se atemorize.", "paz ansiedade medo interior"),
        FallbackVerse("Filipenses", "Filipenses 4:7", "E a paz de Deus, que excede todo o entendimento, guardará os vossos corações e os vossos sentimentos em Cristo Jesus.", "paz ansiedade interior"),
        FallbackVerse("Colossenses", "Colossenses 3:13", "Suportando-vos uns aos outros, e perdoando-vos uns aos outros, se algum tiver queixa contra outro; assim como Cristo vos perdoou, assim fazei vós também.", "perdao relacionamento familia paciencia"),
        FallbackVerse("Efésios", "Efésios 4:32", "Antes sede uns para com os outros benignos, misericordiosos, perdoando-vos uns aos outros, como também Deus vos perdoou em Cristo.", "perdao respeito amizade familia"),
        FallbackVerse("Isaías", "Isaías 40:31", "Mas os que esperam no Senhor renovarão as forças, subirão com asas como águias; correrão, e não se cansarão; caminharão, e não se fatigarão.", "forca cansaco esperanca superacao"),
        FallbackVerse("Deuteronômio", "Deuteronômio 31:6", "Esforçai-vos, e tende bom ânimo; não temais, nem tenhais medo deles; porque o Senhor teu Deus é quem vai contigo; não te deixará, nem te desamparará.", "coragem medo solidao forca"),
        FallbackVerse("2 Timóteo", "2 Timóteo 1:7", "Porque Deus não nos deu o espírito de temor, mas de fortaleza, e de amor, e de moderação.", "coragem medo forca amor"),
        FallbackVerse("Salmos", "Salmos 127:3", "Eis que os filhos são herança do Senhor, e o fruto do ventre o seu galardão.", "filhos familia pais maes"),
        FallbackVerse("Provérbios", "Provérbios 22:6", "Ensina a criança no caminho em que deve andar, e, ainda quando for velho, não se desviará dele.", "filhos familia pais maes educacao"),
        FallbackVerse("Efésios", "Efésios 6:1", "Filhos, obedecei a vossos pais no Senhor, porque isto é justo.", "filhos familia respeito pais"),
        FallbackVerse("Tiago", "Tiago 1:5", "E, se algum de vós tem falta de sabedoria, peça-a a Deus, que a todos dá liberalmente, e o não lança em rosto, e ser-lhe-á dada.", "sabedoria decisao duvida"),
        FallbackVerse("Provérbios", "Provérbios 9:10", "O temor do Senhor é o princípio da sabedoria, e o conhecimento do Santo é entendimento.", "sabedoria fe"),
        FallbackVerse("Salmos", "Salmos 27:14", "Espera no Senhor, anima-te, e ele fortalecerá o teu coração; espera, pois, no Senhor.", "paciencia espera esperanca forca"),
        FallbackVerse("Romanos", "Romanos 12:12", "Alegres na esperança, fortes na tribulação, perseverantes na oração.", "paciencia perseveranca esperanca dific"),
        FallbackVerse("Salmos", "Salmos 34:18", "Perto está o Senhor dos que têm o coração quebrantado, e salva os contritos de espírito.", "triste tristeza dific luto saudade solidao"),
        FallbackVerse("Salmos", "Salmos 55:22", "Lança o teu cuidado sobre o Senhor, e ele te susterá; nunca permitirá que o justo seja abalado.", "ansiedade dific preocupacao confianca"),
        FallbackVerse("Mateus", "Mateus 28:20", "E eis que eu estou convosco todos os dias, até à consumação dos séculos.", "solidao saudade companhia fe"),
        FallbackVerse("Salmos", "Salmos 118:24", "Este é o dia que fez o Senhor; regozijemo-nos e alegremo-nos nele.", "alegria gratidao hoje"),
        FallbackVerse("Filipenses", "Filipenses 4:4", "Alegrai-vos sempre no Senhor; outra vez digo, alegrai-vos.", "alegria vida"),
        FallbackVerse("Colossenses", "Colossenses 3:23", "E tudo quanto fizerdes, fazei-o de coração, como ao Senhor, e não aos homens.", "trabalho dedicacao conquista"),
        FallbackVerse("Provérbios", "Provérbios 16:3", "Confia ao Senhor as tuas obras, e os teus pensamentos serão estabelecidos.", "trabalho conquista proposito confianca"),
        FallbackVerse("Tiago", "Tiago 4:10", "Humilhai-vos perante o Senhor, e ele vos exaltará.", "humildade"),
        FallbackVerse("Miqueias", "Miqueias 6:8", "Ele te declarou, ó homem, o que é bom; e que é o que o Senhor pede de ti, senão que pratiques a justiça, e ames a beneficência, e andes humildemente com o teu Deus?", "humildade justica respeito"),
        FallbackVerse("Salmos", "Salmos 91:11", "Porque aos seus anjos dará ordem a teu respeito, para te guardarem em todos os teus caminhos.", "protecao medo"),
        FallbackVerse("Hebreus", "Hebreus 11:1", "Ora, a fé é o firme fundamento das coisas que se esperam, e a prova das coisas que se não veem.", "fe confianca esperanca"),
        FallbackVerse("2 Coríntios", "2 Coríntios 5:17", "Assim que, se alguém está em Cristo, nova criatura é; as coisas velhas já passaram; eis que tudo se fez novo.", "recome mudanca renovo esperanca"),
        FallbackVerse("Isaías", "Isaías 43:19", "Eis que faço uma coisa nova, agora sairá à luz; porventura não a sabereis? Porei um caminho no deserto, e rios no ermo.", "recome esperanca mudanca"),
        FallbackVerse("Provérbios", "Provérbios 19:21", "Muitos propósitos há no coração do homem, mas o conselho do Senhor permanecerá.", "proposito planos confianca"),
        FallbackVerse("Eclesiastes", "Eclesiastes 4:9", "Melhor é serem dois do que um, porque têm melhor paga do seu trabalho.", "casamento amizade relacionamento uniao"),
        FallbackVerse("Provérbios", "Provérbios 17:17", "Em todo o tempo ama o amigo, e na angústia nasce o irmão.", "amizade amigo familia"),
        FallbackVerse("Romanos", "Romanos 12:10", "Amai-vos cordialmente uns aos outros com amor fraternal, preferindo-vos em honra uns aos outros.", "respeito amor amizade familia"),
        FallbackVerse("3 João", "3 João 1:2", "Amado, desejo que te vá bem em todas as coisas, e que tenhas saúde, assim como bem vai a tua alma.", "prosperidade saude"),
        FallbackVerse("Provérbios", "Provérbios 17:22", "O coração alegre é bom remédio, mas o espírito abatido seca os ossos.", "saude alegria")
    )

    private fun norm(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    private fun matches(tag: String, words: List<String>): Boolean =
        words.any { w -> w == tag || (tag.length >= 4 && w.startsWith(tag)) }

    /**
     * Escolhe um versículo de reserva que combine com o texto (tema, sentimento, mensagem),
     * evitando os recentes. Sem nenhuma combinação, usa o livro pedido ou qualquer um.
     */
    fun pick(text: String, seed: Long, recent: List<String>, bookPt: String = ""): FallbackVerse {
        val words = norm(text).split(Regex("[^a-z]+")).filter { it.isNotBlank() }
        val tagged = all.filter { v ->
            v.tags.split(" ").filter { it.isNotBlank() }.any { t -> matches(t, words) }
        }
        var pool = tagged
        if (pool.isEmpty() && bookPt.isNotBlank()) pool = all.filter { it.book == bookPt }
        if (pool.isEmpty()) pool = all
        val fresh = pool.filter { it.ref !in recent }
        val use = if (fresh.isNotEmpty()) fresh else pool
        return use[Random(seed).nextInt(use.size)]
    }
}