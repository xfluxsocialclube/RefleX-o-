package com.xflux.reflexao.ui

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
import androidx.compose.ui.unit.dp
import com.xflux.reflexao.ai.GeminiRefiner
import com.xflux.reflexao.data.Store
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
    var options by remember { mutableStateOf<List<String>>(emptyList()) }
    var selected by remember { mutableStateOf("") }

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
        options.forEachIndexed { index, option ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                onClick = { selected = option }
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
        if (selected.isNotBlank()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sua escolha", style = MaterialTheme.typography.titleMedium)
                    Text(selected)
                    Text("Esta sugestão foi gerada pela IA. A criação da reflexão completa, versículo e imagem personalizada será uma etapa seguinte.")
                }
            }
        }
    }
}
