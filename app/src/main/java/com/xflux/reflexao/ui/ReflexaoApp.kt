package com.xflux.reflexao.ui

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xflux.reflexao.ai.GeminiRefiner
import com.xflux.reflexao.content.MessageBuilder
import com.xflux.reflexao.data.AppSettings
import com.xflux.reflexao.data.BibleBooks
import com.xflux.reflexao.data.DayPlan
import com.xflux.reflexao.data.PostContent
import com.xflux.reflexao.data.Store
import com.xflux.reflexao.image.ImageRenderer
import com.xflux.reflexao.notify.Notifier
import com.xflux.reflexao.notify.Scheduler
import com.xflux.reflexao.share.ShareActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

private val weekNames = listOf("segunda", "terça", "quarta", "quinta", "sexta", "sábado", "domingo")
private val monthNames = listOf(
    "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
    "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
)

private fun dateLabel(d: LocalDate): String =
    weekNames[d.dayOfWeek.value - 1] + ", " + d.dayOfMonth + " de " +
        monthNames[d.monthValue - 1].lowercase()

@Composable
fun ReflexaoApp() {
    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF2C5364))) {
        var tab by remember { mutableIntStateOf(0) }
        val titles = listOf("Hoje", "IA", "Programar", "Ajustes")
        val icons = listOf("☀️", "✨", "🗓️", "⚙️")

        Scaffold(
            bottomBar = {
                NavigationBar {
                    titles.forEachIndexed { i, t ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Text(icons[i]) },
                            label = { Text(t) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                when (tab) {
                    0 -> TodayScreen()
                    1 -> AiReflectionScreen()
                    2 -> PlannerScreen()
                    else -> SettingsScreen()
                }
            }
        }
    }
}

// ------------------------------------------------------------------ HOJE

@Composable
fun TodayScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    var content by remember { mutableStateOf<PostContent?>(null) }
    var preview by remember { mutableStateOf<ImageBitmap?>(null) }
    var loading by remember { mutableStateOf(true) }
    var reload by remember { mutableIntStateOf(0) }
    var selectedBook by remember {
        mutableStateOf(Store.getPlan(ctx, today).book.ifBlank { Store.getSettings(ctx).defaultBook })
    }

    LaunchedEffect(reload) {
        loading = true
        val result = withContext(Dispatchers.IO) {
            val c = MessageBuilder.getOrCreate(ctx, today)
            val bmp = ImageRenderer.render(c, today)
            Pair(c, bmp.asImageBitmap())
        }
        content = result.first
        preview = result.second
        loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Reflexão", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(dateLabel(today))

        Text("Escolha o livro bíblico para a mensagem de hoje", fontWeight = FontWeight.SemiBold)
        BookDropdown(selectedBook) { book ->
            selectedBook = book
            val plans = Store.getPlans(ctx)
            val current = plans[today.toString()] ?: DayPlan()
            plans[today.toString()] = current.copy(book = book)
            Store.savePlans(ctx, plans)
            Store.clearMessage(ctx, today)
            Store.setVariant(ctx, today, 0)
            reload++
        }

        if (loading) CircularProgressIndicator()

        preview?.let { bmp ->
            Image(
                bitmap = bmp,
                contentDescription = "Imagem do dia",
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .aspectRatio(1080f / 1920f)
            )
        }

        content?.let { c ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    c.caption,
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp, lineHeight = 23.sp)
                )
            }
            if (c.usedAi) Text("Mensagem refinada pela IA hoje.")
        }

        Button(
            onClick = { ctx.startActivity(Intent(ctx, ShareActivity::class.java)) },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Postar no status do WhatsApp") }

        OutlinedButton(
            onClick = {
                scope.launch(Dispatchers.IO) {
                    Store.clearMessage(ctx, today)
                    Store.setVariant(ctx, today, Store.getVariant(ctx, today) + 1)
                    withContext(Dispatchers.Main) { reload++ }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Outro versículo") }

        OutlinedButton(
            onClick = { content?.let { Notifier.show(ctx, it) } },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Testar notificação agora") }
    }
}

// ------------------------------------------------------------------ PROGRAMAR

@Composable
fun BookDropdown(selected: String, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }) { Text("Livro: " + selected) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            BibleBooks.all.forEach { b ->
                DropdownMenuItem(
                    text = { Text(b.pt) },
                    onClick = {
                        onSelect(b.pt)
                        open = false
                    }
                )
            }
        }
    }
}

@Composable
fun PlannerScreen() {
    val ctx = LocalContext.current
    val today = remember { LocalDate.now() }
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    val plans = remember {
        mutableStateMapOf<String, DayPlan>().apply { putAll(Store.getPlans(ctx)) }
    }
    var defBook by remember { mutableStateOf(Store.getSettings(ctx).defaultBook) }
    var defTheme by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<LocalDate?>(null) }
    val days = (1..month.lengthOfMonth()).map { month.atDay(it) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Programar o mês", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(onClick = { month = month.minusMonths(1) }) { Text("◀") }
                        Text(
                            monthNames[month.monthValue - 1] + " " + month.year,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(onClick = { month = month.plusMonths(1) }) { Text("▶") }
                    }
                    Text("Preencher o mês inteiro (a partir de hoje):")
                    BookDropdown(defBook) { defBook = it }
                    OutlinedTextField(
                        value = defTheme,
                        onValueChange = { defTheme = it },
                        label = { Text("Tema (ex.: reflexão)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            for (d in days) {
                                if (!d.isBefore(today)) {
                                    val old = plans[d.toString()] ?: DayPlan()
                                    plans[d.toString()] =
                                        old.copy(book = defBook, theme = defTheme.trim())
                                    Store.clearMessage(ctx, d)
                                }
                            }
                            Store.savePlans(ctx, plans)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Aplicar ao mês") }
                    Text("Ou toque num dia para ajustar livro, tema ou texto próprio:")
                }
            }
            items(days) { d ->
                val p = plans[d.toString()]
                val summary = if (p == null) {
                    "sem programação (usa " + defBook + ")"
                } else {
                    buildString {
                        if (p.customText.isNotBlank()) {
                            append("Texto próprio")
                        } else {
                            append(p.book.ifBlank { defBook })
                        }
                        if (p.theme.isNotBlank()) append(" · ").append(p.theme)
                    }
                }
                Card(modifier = Modifier.fillMaxWidth().clickable { editing = d }) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(dateLabel(d), fontWeight = FontWeight.Bold)
                        Text(summary)
                    }
                }
            }
        }

        editing?.let { d ->
            EditDayDialog(
                date = d,
                plan = plans[d.toString()] ?: DayPlan(),
                defaultBook = defBook,
                onSave = { p ->
                    plans[d.toString()] = p
                    Store.savePlans(ctx, plans)
                    Store.clearMessage(ctx, d)
                    editing = null
                },
                onClear = {
                    plans.remove(d.toString())
                    Store.savePlans(ctx, plans)
                    Store.clearMessage(ctx, d)
                    editing = null
                },
                onDismiss = { editing = null }
            )
        }
    }
}

@Composable
fun EditDayDialog(
    date: LocalDate,
    plan: DayPlan,
    defaultBook: String,
    onSave: (DayPlan) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    var book by remember { mutableStateOf(plan.book.ifBlank { defaultBook }) }
    var theme by remember { mutableStateOf(plan.theme) }
    var custom by remember { mutableStateOf(plan.customText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dateLabel(date)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BookDropdown(book) { book = it }
                OutlinedTextField(
                    value = theme,
                    onValueChange = { theme = it },
                    label = { Text("Tema do dia") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = custom,
                    onValueChange = { custom = it },
                    label = { Text("Texto próprio (opcional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Se preencher o texto próprio, ele é usado no lugar do versículo.")
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(DayPlan("bible", book, theme.trim(), custom.trim()))
            }) { Text("Salvar") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onClear) { Text("Limpar") }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        }
    )
}

// ------------------------------------------------------------------ AJUSTES

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    val initial = remember { Store.getSettings(ctx) }
    var hour by remember { mutableIntStateOf(initial.hour) }
    var minute by remember { mutableIntStateOf(initial.minute) }
    var aiOn by remember { mutableStateOf(initial.aiEnabled) }
    var apiKey by remember { mutableStateOf(initial.apiKey) }
    var model by remember { mutableStateOf(initial.model) }
    var book by remember { mutableStateOf(initial.defaultBook) }
    var saved by remember { mutableStateOf(false) }
    var saveStatus by remember { mutableStateOf("") }
    var statusIsError by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Ajustes", fontSize = 24.sp, fontWeight = FontWeight.Bold)

        Text("Horário da notificação", fontWeight = FontWeight.Bold)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { hour = (hour + 23) % 24 }) { Text("−") }
            Text("%02d".format(hour), fontSize = 22.sp)
            OutlinedButton(onClick = { hour = (hour + 1) % 24 }) { Text("+") }
            Text(":", fontSize = 22.sp)
            OutlinedButton(onClick = { minute = (minute + 55) % 60 }) { Text("−") }
            Text("%02d".format(minute), fontSize = 22.sp)
            OutlinedButton(onClick = { minute = (minute + 5) % 60 }) { Text("+") }
        }

        Text("Livro padrão", fontWeight = FontWeight.Bold)
        BookDropdown(book) { book = it }

        Text("IA gratuita (Gemini) — opcional", fontWeight = FontWeight.Bold)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Switch(checked = aiOn, onCheckedChange = { aiOn = it })
            Text("Refinar a mensagem (no máximo 1 vez por dia)")
        }
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text("Chave da API do Gemini") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = model,
            onValueChange = { model = it },
            label = { Text("Modelo do Gemini") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text("Chave grátis em aistudio.google.com/apikey. Sem chave, ou se a IA falhar, o app usa a mensagem normal.")

        Button(
            onClick = {
                val settings = AppSettings(
                    hour = hour,
                    minute = minute,
                    aiEnabled = aiOn,
                    apiKey = apiKey.trim(),
                    model = model.trim().ifBlank { "gemini-3.5-flash-lite" },
                    defaultBook = book
                )
                val ok = Store.saveSettings(ctx, settings)
                if (ok) {
                    Scheduler.schedule(ctx, Scheduler.Mode.REPLACE)
                    saved = true
                    statusIsError = false
                    saveStatus = "Configurações salvas e verificadas neste aparelho."
                } else {
                    saved = false
                    statusIsError = true
                    saveStatus = "Não foi possível confirmar a gravação. Tente novamente."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Salvar") }

        Button(
            onClick = {
                testing = true
                saveStatus = ""
                val settings = AppSettings(
                    hour = hour,
                    minute = minute,
                    aiEnabled = aiOn,
                    apiKey = apiKey.trim(),
                    model = model.trim().ifBlank { "gemini-3.5-flash-lite" },
                    defaultBook = book
                )
                scope.launch {
                    val problem = GeminiRefiner.testConnection(settings)
                    testing = false
                    statusIsError = problem != null
                    saveStatus = problem ?: "Gemini conectada! A chave e o modelo responderam corretamente."
                }
            },
            enabled = !testing,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (testing) "Testando conexão..." else "Testar conexão com Gemini") }

        if (saveStatus.isNotBlank()) {
            Text(
                saveStatus,
                color = if (statusIsError) MaterialTheme.colorScheme.error else Color(0xFF187A43),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}