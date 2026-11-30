package br.com.copiloto.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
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

    Column(
        Modifier.fillMaxSize().background(Cores.Fundo).statusBarsPadding().navigationBarsPadding().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BarraComVoltar("Capturas", voltar)
        Text(
            "${capturas.size} telas gravadas, só no seu celular. Toque numa tela para ver o que o leitor entendeu.",
            color = Cores.TextoSuave, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 4.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BotaoContorno("Copiar tudo", {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("capturas", Capturas.tudo(context)))
                aviso = "Copiado. Cole num arquivo .txt e envie para criar o leitor do app."
            }, Modifier.weight(1f), cor = Cores.Ambar)
            BotaoContorno("Apagar", { Capturas.apagar(context); capturas = emptyList() }, Modifier.weight(1f), cor = Cores.Vermelho)
        }
        if (aviso.isNotEmpty()) Text(aviso, color = Cores.Verde, style = MaterialTheme.typography.bodySmall)
        if (capturas.isEmpty()) {
            Cartao { Text("Nenhuma tela gravada ainda.", color = Cores.TextoSuave) }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(capturas) { c ->
                Cartao(preenchimento = 14.dp, aoTocar = { testando = c }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconeDoApp(null, config.nomeDoApp(c.pacote), 32.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(config.nomeDoApp(c.pacote), color = Cores.Texto, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(hora.format(Date(c.quando)), color = Cores.TextoApagado, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(c.textos.joinToString("  |  ").take(200), fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Cores.TextoSuave)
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
        containerColor = Cores.SuperficieAlta,
        title = { Text(if (oferta != null) "O leitor achou uma oferta" else "O leitor NÃO viu oferta aqui") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (oferta != null) {
                    item { Text("Valor: R\$ %.2f".format(PT_BR, oferta.valor)) }
                    item { Text("Km até a coleta: ${oferta.kmAteColeta?.let { "%.1f".format(PT_BR, it) } ?: "—"}") }
                    item { Text("Km da entrega: ${oferta.kmEntrega?.let { "%.1f".format(PT_BR, it) } ?: "—"}") }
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
        confirmButton = { TextButton(onClick = fechar) { Text("Fechar", color = Cores.Ambar) } },
    )
}
