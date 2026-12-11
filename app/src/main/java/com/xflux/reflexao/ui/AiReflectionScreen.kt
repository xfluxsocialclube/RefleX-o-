package com.xflux.reflexao.ui

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xflux.reflexao.ai.GeminiRefiner
import com.xflux.reflexao.data.Store
import com.xflux.reflexao.data.DayPlan
import com.xflux.reflexao.data.PostContent
import com.xflux.reflexao.content.VerseChooser
import com.xflux.reflexao.image.ImageRenderer
import com.xflux.reflexao.share.ShareActivity
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val reflectionThemes = listOf(
    "Alegria de viver", "Amor", "Amizade", "Casamento", "Conquistas",
    "Confiança em Deus", "Esperança", "Família", "Fé em Deus", "Filhos",
    "Força e coragem", "Gratidão", "Humildade", "Momentos difíceis",
    "Pais e mães", "Paciência", "Paz interior", "Perdão", "Proteção divina",
    "Prosperidade", "Propósito de vida", "Recomeços", "Relacionamentos",
    "Respeito", "Saúde", "Sabedoria", "Saudades", "Solidão", "Superação", "Trabalho"
)

@Composable
fun AiReflectionScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var feeling by remember { mutableStateOf("") }
    var theme by remember { mutableStateOf("Todos os temas") }
    var menuOpen by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }
    var options by remember { mutableStateOf<List<String>>(emptyList()) }
    var selected by remember { mutableStateOf("") }
    var building by remember { mutableStateOf(false) }
    var finalContent by remember { mutableStateOf(Store.getMessage(context, LocalDate.now())) }
    var preview by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    var chatInput by remember { mutableStateOf("") }
    var chatLoading by remember { mutableStateOf(false) }
    var pendingReflection by remember { mutableStateOf<String?>(null) }
    val chatMessages = remember { mutableStateListOf<Pair<Boolean, String>>() }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Reflexão com IA", style = MaterialTheme.typography.headlineMedium)
        Text("Conte como está se sentindo ou escolha um tema. A IA preparará três sugestões para você.")
        OutlinedTextField(
            value = feeling,
            onValueChange = { feeling = it },
            label = { Text("O que você está sentindo hoje?") },
            placeholder = { Text("Ex.: Hoje estou triste e preciso de conforto...") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Column {
            OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Tema: $theme")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(text = { Text("Todos os temas") }, onClick = {
                    theme = "Todos os temas"; menuOpen = false
                })
                reflectionThemes.forEach { item ->
                    DropdownMenuItem(text = { Text(item) }, onClick = {
                        theme = item; menuOpen = false
                    })
                }
            }
        }
        Button(
            onClick = {
                loading = true
                error = ""
                options = emptyList()
                selected = ""
                finalContent = null
                preview = null
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        GeminiRefiner.suggest(
                            Store.getSettings(context),
                            feeling.trim(),
                            if (theme == "Todos os temas") "" else theme
                        )
                    }
                    options = result ?: emptyList()
                    if (result == null) {
                        error = "Não foi possível consultar a IA. Confira a chave API, o modelo e a conexão com a internet em Ajustes."
                    }
                    loading = false
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Gerar 3 sugestões") }

        if (loading) CircularProgressIndicator()
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        if (notice.isNotBlank()) Text(notice, style = MaterialTheme.typography.bodySmall)
        options.forEachIndexed { index, option ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    selected = option
                    building = true
                    error = ""
                    finalContent = null
                    preview = null
                    scope.launch {
                        val settings = Store.getSettings(context)
                        val today = LocalDate.now()
                        val themeText = if (theme == "Todos os temas") "" else theme
                        val core = VerseChooser.choose(context, settings, option, feeling.trim(), themeText)
                        notice = core.offlineReason
                        val caption = GeminiRefiner.createReflection(settings, option, theme, core.text, core.reference)
                        if (caption == null) {
                            error = "Não consegui montar a reflexão completa. Confira a chave API e a internet e tente novamente."
                        } else {
                            val result = PostContent(core.text, core.reference, if (theme == "Todos os temas") "Reflexão" else theme, caption, true)
                            Store.saveMessage(context, today, result)
                            finalContent = result
                            preview = withContext(Dispatchers.Default) {
                                ImageRenderer.render(result, today).asImageBitmap()
                            }
                        }
                        building = false
                    }
                }
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Opção ${index + 1}", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary)
                    Text(option)
                    Text(if (selected == option) "Selecionada" else "Toque para escolher",
                        style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        if (building) {
            CircularProgressIndicator()
            Text("Preparando versículo, reflexão completa e arte para compartilhar…")
        }
        finalContent?.let { result ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Reflexão pronta", style = MaterialTheme.typography.titleLarge)
                    Text(
                        result.caption,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 16.sp,
                            lineHeight = 23.sp
                        )
                    )
                    preview?.let { Image(bitmap = it, contentDescription = "Arte da reflexão", modifier = Modifier.fillMaxWidth()) }
                    Button(
                        onClick = { context.startActivity(Intent(context, ShareActivity::class.java)) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Compartilhar no WhatsApp") }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Converse com a IA", style = MaterialTheme.typography.titleLarge)
                Text("Tire dúvidas, peça ideias ou solicite ajustes na sua reflexão.")
                chatMessages.forEach { (fromUser, message) ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = androidx.compose.material3.CardDefaults.cardColors(
                            containerColor = if (fromUser) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text(message, modifier = Modifier.padding(12.dp))
                    }
                }
                if (pendingReflection != null) {
                    Text("A IA preparou uma versão revisada. Confira antes de aplicar.")
                    Button(
                        onClick = {
                            val current = finalContent
                            val revised = pendingReflection
                            if (current != null && revised != null) {
                                val updated = current.copy(caption = revised, usedAi = true)
                                Store.saveMessage(context, LocalDate.now(), updated)
                                finalContent = updated
                                pendingReflection = null
                                scope.launch {
                                    preview = withContext(Dispatchers.Default) {
                                        ImageRenderer.render(updated, LocalDate.now()).asImageBitmap()
                                    }
                                }
                                chatMessages.add(false to "Reflexão atualizada e salva.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Aplicar à reflexão") }
                }
                OutlinedTextField(
                    value = chatInput,
                    onValueChange = { chatInput = it },
                    label = { Text("Escreva sua mensagem") },
                    placeholder = { Text("Ex.: deixe a reflexão mais curta e emocionante") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val question = chatInput.trim()
                        if (question.isNotBlank()) {
                            chatMessages.add(true to question)
                            chatInput = ""
                            chatLoading = true
                            pendingReflection = null
                            scope.launch {
                                val history = chatMessages.joinToString("\n") {
                                    (if (it.first) "Pessoa: " else "Assistente: ") + it.second
                                }
                                val answer = withContext(Dispatchers.IO) {
                                    GeminiRefiner.chat(
                                        Store.getSettings(context),
                                        history,
                                        finalContent?.caption.orEmpty()
                                    )
                                }
                                if (answer == null) {
                                    chatMessages.add(false to "Não consegui responder. Confira a chave da API, o modelo e a internet em Ajustes.")
                                } else if (answer.startsWith("[[REFLEXAO_ATUALIZADA]]")) {
                                    val revised = answer.removePrefix("[[REFLEXAO_ATUALIZADA]]").trim()
                                    if (finalContent != null && revised.isNotBlank()) {
                                        pendingReflection = revised
                                        chatMessages.add(false to "Preparei a alteração solicitada. Toque em Aplicar à reflexão para salvar.")
                                    } else {
                                        chatMessages.add(false to "Crie uma reflexão primeiro para que eu possa alterá-la.")
                                    }
                                } else {
                                    chatMessages.add(false to answer)
                                }
                                chatLoading = false
                            }
                        }
                    },
                    enabled = !chatLoading && chatInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (chatLoading) CircularProgressIndicator() else Text("Enviar")
                }
            }
        }
    }
}