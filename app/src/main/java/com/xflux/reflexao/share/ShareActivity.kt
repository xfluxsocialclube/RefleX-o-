package com.xflux.reflexao.share

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.xflux.reflexao.content.MessageBuilder
import com.xflux.reflexao.image.ImageRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Activity invisível: monta a imagem do dia e abre o WhatsApp.
 * No WhatsApp, o usuário toca em "Meu status" e publica (modelo semi-automático).
 */
class ShareActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            val ok = try {
                prepareAndShare()
            } catch (e: Exception) {
                false
            }
            if (!ok) {
                Toast.makeText(
                    this@ShareActivity,
                    "Não consegui preparar a postagem. Abra o app Reflexão e tente de novo.",
                    Toast.LENGTH_LONG
                ).show()
            }
            finish()
        }
    }

    private suspend fun prepareAndShare(): Boolean {
        val today = LocalDate.now()
        val appContext = applicationContext
        val prepared = withContext(Dispatchers.IO) {
            val content = MessageBuilder.getOrCreate(appContext, today)
            val file = ImageRenderer.renderToFile(appContext, content, today)
            Pair(file, content)
        }
        val file = prepared.first
        val content = prepared.second

        val uri = FileProvider.getUriForFile(this, packageName + ".fileprovider", file)

        // Copia o texto também, como garantia (cole na legenda se ela não vier preenchida).
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText("Reflexão", content.caption))

        val base = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, content.caption)
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            try {
                startActivity(Intent(base).setPackage(pkg))
                Toast.makeText(
                    this,
                    "Escolha \"Meu status\" no WhatsApp. O texto foi copiado.",
                    Toast.LENGTH_LONG
                ).show()
                return true
            } catch (e: ActivityNotFoundException) {
                // tenta o próximo pacote
            }
        }

        startActivity(Intent.createChooser(base, "Compartilhar reflexão"))
        return true
    }
}