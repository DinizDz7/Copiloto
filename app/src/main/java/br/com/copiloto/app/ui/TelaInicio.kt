package br.com.copiloto.app.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.copiloto.app.Capturas
import br.com.copiloto.app.Configuracao
import br.com.copiloto.app.MainActivity
import br.com.copiloto.app.Tela

private data class AppInstalado(val pacote: String, val nome: String)

@Composable
fun TelaInicio(versao: Int, irPara: (Tela) -> Unit, pedirPermissoes: () -> Unit, comecarTurno: () -> String?) {
    val context = LocalContext.current
    val config = remember { Configuracao(context) }
    var selecionados by remember { mutableStateOf(config.pacotesMonitorados) }
    var captura by remember { mutableStateOf(config.modoCaptura) }
    var demo by remember { mutableStateOf(config.modoDemonstracao) }
    var erro by remember { mutableStateOf<String?>(null) }
    var mostrarAvisoAcessibilidade by remember { mutableStateOf(false) }
    val leitorAtivo = remember(versao) { MainActivity.leitorAtivo(context) }
    val totalCapturas = remember(versao) { Capturas.total(context) }

    val apps = remember {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .map { AppInstalado(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.pacote != context.packageName }
            .distinctBy { it.pacote }
            .sortedBy { it.nome.lowercase() }
    }

    Surface(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("Copiloto do Entregador", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("Modo assistido: o app avisa por voz; você aceita no app de entrega.",
                    style = MaterialTheme.typography.bodyMedium)
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("1. Preparar o celular", fontWeight = FontWeight.Bold)
                        Text(if (leitorAtivo) "Leitor de ofertas: ativado" else "Leitor de ofertas: DESATIVADO")
                        if (!leitorAtivo) Button(onClick = { mostrarAvisoAcessibilidade = true }) { Text("Ativar leitor de ofertas") }
                        OutlinedButton(onClick = pedirPermissoes) { Text("Dar permissões (GPS, microfone, notificações)") }
                    }
                }
            }
            item {
                Text("2. Apps em que você vai trabalhar hoje", fontWeight = FontWeight.Bold)
                Text("Marque os apps de entrega (ex.: Lalamove, iFood Entregador).", style = MaterialTheme.typography.bodySmall)
            }
            items(apps, key = { it.pacote }) { app ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = app.pacote in selecionados,
                        onCheckedChange = { marcado ->
                            selecionados = if (marcado) selecionados + app.pacote else selecionados - app.pacote
                            config.pacotesMonitorados = selecionados
                            config.salvarNomeDoApp(app.pacote, app.nome)
                        },
                    )
                    Text(app.nome)
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("3. Regras e capturas", fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { irPara(Tela.REGRAS) }) { Text("Regiões e preço mínimo por km") }
                        OutlinedButton(onClick = { irPara(Tela.RESUMO) }) { Text("Resumo do dia e histórico") }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = captura, onCheckedChange = { captura = it; config.modoCaptura = it })
                            Text("  Gravar telas para treinar os leitores")
                        }
                        OutlinedButton(onClick = { irPara(Tela.CAPTURAS) }) {
                            Text("Ver capturas ($totalCapturas)")
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = demo, onCheckedChange = { demo = it; config.modoDemonstracao = it })
                            Text("  Modo demonstração", fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Ofertas falsas e um carro simulado, para testar voz, rota e resumo sem estar " +
                                "trabalhando. Não mistura com os números reais do dia.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { erro = comecarTurno() },
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                ) { Text(if (demo) "COMEÇAR DEMONSTRAÇÃO" else "FICAR ONLINE", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                erro?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
            }
        }
    }

    // Aviso obrigatório (Google Play) antes de pedir o uso da Acessibilidade
    if (mostrarAvisoAcessibilidade) {
        AlertDialog(
            onDismissRequest = { mostrarAvisoAcessibilidade = false },
            title = { Text("Por que o Copiloto usa a Acessibilidade") },
            text = {
                Text(
                    "O Copiloto lê o texto das ofertas de corrida que aparecem nos apps que você marcou " +
                        "(valor, distância e endereços) para calcular se valem a pena e te avisar por voz, " +
                        "sem você precisar pegar o celular dirigindo.\n\n" +
                        "Ele NÃO toca, clica nem digita nada nesses apps, e não envia nome ou endereço de " +
                        "clientes para a internet. Na próxima tela, ative \"Copiloto — leitor de ofertas\"."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    mostrarAvisoAcessibilidade = false
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }) { Text("Concordo, abrir configurações") }
            },
            dismissButton = { TextButton(onClick = { mostrarAvisoAcessibilidade = false }) { Text("Agora não") } },
        )
    }
}
