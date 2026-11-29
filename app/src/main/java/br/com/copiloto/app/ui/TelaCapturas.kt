package br.com.copiloto.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.copiloto.app.Capturas
import br.com.copiloto.app.Configuracao
import br.com.copiloto.app.adaptadores.Adaptadores
import br.com.copiloto.core.LeitorDeTexto
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Uma tela gravada no modo captura. */
private data class Captura(val quando: Long, val pacote: String, val textos: List<String>, val bruto: String)

private fun lerCaptura(linha: String): Captura? = try {
    val j = JSONObject(linha)
    val arr = j.getJSONArray("textos")
    Captura(j.getLong("quando"), j.getString("pacote"), List(arr.length()) { arr.getString(it) }, linha)
} catch (e: Exception) {
    null
}

/**
 * Mostra as telas gravadas no modo captura. Toque numa tela para ver o que o leitor
 * entendeu dela — é assim que se ajusta o adaptador de cada app.
 */
@Composable
fun TelaCapturas(voltar: () -> Unit) {
    val context = LocalContext.current
    val config = remember { Configuracao(context) }
    var capturas by remember { mutableStateOf(Capturas.ultimas(context, 100).mapNotNull(::lerCaptura).reversed()) }
    var aviso by remember { mutableStateOf("") }
    var testando by remember { mutableStateOf<Captura?>(null) }
    val hora = remember { SimpleDateFormat("dd/MM HH:mm:ss", Locale("pt", "BR")) }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Capturas", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Últimas ${capturas.size} telas gravadas (ficam só no seu celular). Toque numa tela para testar o leitor.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("capturas", Capturas.tudo(context)))
                    aviso = "Copiado. Cole num arquivo .txt e envie para criar o adaptador."
                }) { Text("Copiar tudo") }
                OutlinedButton(onClick = { Capturas.apagar(context); capturas = emptyList() }) { Text("Apagar") }
                OutlinedButton(onClick = voltar) { Text("Voltar") }
            }
            if (aviso.isNotEmpty()) Text(aviso)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(capturas) { c ->
                    Card(Modifier.fillMaxWidth().clickable { testando = c }) {
                        Column(Modifier.padding(10.dp)) {
                            Text("${hora.format(Date(c.quando))} — ${config.nomeDoApp(c.pacote)}", fontWeight = FontWeight.Bold)
                            Text(c.textos.joinToString(" | ").take(220), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    testando?.let { c -> DialogoTesteDoLeitor(c, config.nomeDoApp(c.pacote)) { testando = null } }
}

@Composable
private fun DialogoTesteDoLeitor(c: Captura, nomeDoApp: String, fechar: () -> Unit) {
    val oferta = remember(c) { Adaptadores.para(c.pacote).lerOferta(nomeDoApp, c.textos) }
    val leitura = remember(c) { LeitorDeTexto.ler(c.textos) }
    AlertDialog(
        onDismissRequest = fechar,
        title = { Text(if (oferta != null) "O leitor achou uma oferta" else "O leitor NÃO viu oferta aqui") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (oferta != null) {
                    item { Text("Valor: R\$ %.2f".format(oferta.valor)) }
                    item { Text("Km até a coleta: ${oferta.kmAteColeta?.let { "%.1f".format(it) } ?: "—"}") }
                    item { Text("Km da entrega: ${oferta.kmEntrega?.let { "%.1f".format(it) } ?: "—"}") }
                    item { Text("Endereço de coleta: ${oferta.enderecoColeta ?: "—"}") }
                    item { Text("Endereço de entrega: ${oferta.enderecoEntrega ?: "—"}") }
                }
                item {
                    Text(
                        "\nO que foi encontrado nos textos:\n" +
                            "valores R\$: ${leitura.valores}\ndistâncias km: ${leitura.distanciasKm}\nendereços: ${leitura.enderecos}",
                        fontSize = 12.sp,
                    )
                }
                item { Text("\nTextos da tela (na ordem):", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                items(c.textos.withIndex().toList()) { (i, t) ->
                    Text("$i: $t", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
            }
        },
        confirmButton = { TextButton(onClick = fechar) { Text("Fechar") } },
    )
}
