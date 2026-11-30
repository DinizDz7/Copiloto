package br.com.copiloto.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import br.com.copiloto.app.AppDeEntrega
import br.com.copiloto.app.Capturas
import br.com.copiloto.app.Configuracao
import br.com.copiloto.app.MainActivity
import br.com.copiloto.app.Tela
import br.com.copiloto.app.Turno
import br.com.copiloto.app.appsDeEntregaInstalados
import br.com.copiloto.core.CatalogoDeApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

@Composable
fun TelaInicio(
    versao: Int,
    irPara: (Tela) -> Unit,
    pedirPermissoes: () -> Unit,
    comecarTurno: () -> String?,
    carregarApps: (Context) -> List<AppDeEntrega> = ::appsDeEntregaInstalados,
) {
    val context = LocalContext.current
    val config = remember { Configuracao(context) }
    var selecionados by remember { mutableStateOf(config.pacotesMonitorados) }
    var captura by remember { mutableStateOf(config.modoCaptura) }
    var demo by remember { mutableStateOf(config.modoDemonstracao) }
    var erro by remember { mutableStateOf<String?>(null) }
    var avisoAcessibilidade by remember { mutableStateOf(false) }
    var ajudaRestrita by remember { mutableStateOf(false) }

    val leitorAtivo = remember(versao) { MainActivity.leitorAtivo(context) }
    val permissoesOk = remember(versao) {
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.RECORD_AUDIO).all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }
    val totalCapturas = remember(versao) { Capturas.total(context) }
    val resumo = remember(versao) { Turno.resumo() }
    val apps by produceState<List<AppDeEntrega>?>(initialValue = null, versao) {
        value = withContext(Dispatchers.Default) { carregarApps(context) }
    }
    val celularPronto = (leitorAtivo || demo) && permissoesOk
    val appsProntos = demo || selecionados.isNotEmpty()

    Scaffold(
        containerColor = Cores.Fundo,
        bottomBar = {
            Column(
                Modifier.fillMaxWidth().background(Cores.Fundo).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                erro?.let { Text(it, color = Cores.Vermelho, style = MaterialTheme.typography.bodyMedium) }
                BotaoPrincipal(
                    texto = if (demo) "COMEÇAR DEMONSTRAÇÃO" else "FICAR ONLINE",
                    aoTocar = { erro = comecarTurno() },
                    gradiente = if (demo) Brush.horizontalGradient(listOf(Cores.Ciano, Cores.Azul)) else Cores.GradienteMarca,
                )
            }
        },
    ) { margens ->
        LazyColumn(
            Modifier.statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = margens.calculateBottomPadding() + 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ---------------------------------------------------------------- cabeçalho
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Logo()
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Copiloto", style = MaterialTheme.typography.headlineMedium, color = Cores.Texto)
                        Text("do Entregador", style = MaterialTheme.typography.labelMedium, color = Cores.Ambar)
                    }
                    if (demo) Selo("DEMO", Cores.Ciano) else Selo("OFFLINE", Cores.TextoSuave)
                }
            }

            // ---------------------------------------------------------------- saudação + números do dia
            item {
                Cartao(fundo = Brush.linearGradient(listOf(Color(0xFF221A08), Cores.Superficie)), borda = Color(0xFF3A2E10)) {
                    Text(saudacao(), style = MaterialTheme.typography.titleLarge, color = Cores.Texto)
                    Text(
                        "Você dirige. O Copiloto avisa por voz as corridas que valem a pena e organiza a sua rota.",
                        style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSuave,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Metrica("Hoje", "R\$ %.0f".format(PT_BR, resumo.ganhoTotal), Modifier.weight(1f), Cores.Ambar)
                        Metrica("Entregas", "${resumo.entregas}", Modifier.weight(1f))
                        Metrica("Por km", if (resumo.ganhoPorKm > 0) "%.2f".format(PT_BR, resumo.ganhoPorKm) else "—", Modifier.weight(1f))
                    }
                }
            }

            // ---------------------------------------------------------------- 1. celular
            item {
                Cartao {
                    TituloDeEtapa(1, "Preparar o celular", celularPronto)
                    if (!demo) {
                        ItemDeChecklist(leitorAtivo, if (leitorAtivo) "Leitor de ofertas ativado" else "Ativar o leitor de ofertas", "Ativar") { avisoAcessibilidade = true }
                    }
                    ItemDeChecklist(
                        permissoesOk,
                        if (permissoesOk) "GPS e microfone liberados" else "Liberar GPS, microfone e notificações",
                        "Permitir", pedirPermissoes,
                    )
                    if (!leitorAtivo && !demo) {
                        Text(
                            "A opção do leitor está cinza? Toque aqui para liberar.",
                            color = Cores.Ambar, style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { ajudaRestrita = true }.padding(vertical = 4.dp),
                        )
                    }
                }
            }

            // ---------------------------------------------------------------- 2. apps
            item {
                Cartao {
                    TituloDeEtapa(
                        2, "Apps de hoje", appsProntos,
                        subtitulo = if (demo) "No modo demonstração as ofertas são simuladas" else "Toque nos apps em que você vai trabalhar",
                    )
                    val lista = apps
                    when {
                        lista == null -> Text("Procurando apps de entrega…", color = Cores.TextoSuave)
                        lista.isEmpty() -> SemAppsDeEntrega()
                        else -> lista.chunked(2).forEach { linha ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                linha.forEach { app ->
                                    CartaoDeApp(
                                        app = app,
                                        selecionado = app.pacote in selecionados,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        selecionados = if (app.pacote in selecionados) selecionados - app.pacote else selecionados + app.pacote
                                        config.pacotesMonitorados = selecionados
                                        config.salvarNomeDoApp(app.pacote, CatalogoDeApps.nomeCurto(app.nome))
                                    }
                                }
                                if (linha.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------------- 3. regras e atalhos
            item {
                Cartao {
                    TituloDeEtapa(3, "Suas regras", true, subtitulo = "Toque para ajustar")
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cores.SuperficieAlta)
                            .clickable { irPara(Tela.REGRAS) }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Mínimo de R\$ %.2f por km".format(PT_BR, config.minimoPorKm), color = Cores.Texto, fontWeight = FontWeight.Bold)
                            Text(
                                "Até ${config.maxPedidos} pedidos juntos · " +
                                    if (config.chaveOrs.isBlank()) "distâncias estimadas" else "rotas por ruas reais",
                                color = Cores.TextoSuave, style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Icon(Icons.Filled.KeyboardArrowRight, null, tint = Cores.TextoSuave)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Atalho("Resumo do dia", Icons.Filled.DateRange, Modifier.weight(1f)) { irPara(Tela.RESUMO) }
                        Atalho("Capturas ($totalCapturas)", Icons.Filled.List, Modifier.weight(1f)) { irPara(Tela.CAPTURAS) }
                    }
                    LinhaDeChave(
                        "Gravar telas para treinar os leitores", captura,
                    ) { captura = it; config.modoCaptura = it }
                }
            }

            // ---------------------------------------------------------------- demonstração
            item {
                Cartao(borda = if (demo) Cores.Ciano.copy(alpha = 0.5f) else Cores.Borda) {
                    LinhaDeChave("Modo demonstração", demo, destaque = true, corDestaque = Cores.Ciano) {
                        demo = it; config.modoDemonstracao = it; erro = null
                    }
                    Text(
                        "Ofertas falsas e um carro simulado para testar voz, rota e resumo sem estar trabalhando. " +
                            "Não mistura com os números reais do dia.",
                        style = MaterialTheme.typography.bodySmall, color = Cores.TextoSuave,
                    )
                }
            }
        }
    }

    if (avisoAcessibilidade) {
        AlertDialog(
            onDismissRequest = { avisoAcessibilidade = false },
            containerColor = Cores.SuperficieAlta,
            title = { Text("Por que o Copiloto usa a Acessibilidade") },
            text = {
                Text(
                    "O Copiloto lê o texto das ofertas que aparecem nos apps que você marcou (valor, distância " +
                        "e endereços) para calcular se valem a pena e te avisar por voz, sem você pegar o celular dirigindo.\n\n" +
                        "Ele NÃO toca, clica nem digita nada nesses apps e não envia dados de clientes para a internet.\n\n" +
                        "Na próxima tela, ative \"Copiloto — leitor de ofertas\".",
                    color = Cores.TextoSuave,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    avisoAcessibilidade = false
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }) { Text("Concordo, abrir", color = Cores.Ambar, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { avisoAcessibilidade = false }) { Text("Agora não", color = Cores.TextoSuave) } },
        )
    }

    if (ajudaRestrita) {
        AlertDialog(
            onDismissRequest = { ajudaRestrita = false },
            containerColor = Cores.SuperficieAlta,
            title = { Text("Liberar o leitor de ofertas") },
            text = {
                Text(
                    "O Android bloqueia a Acessibilidade de apps instalados fora da Play Store. Para liberar:\n\n" +
                        "1. Tente ativar o leitor uma vez (vai aparecer \"Configuração restrita\"). Toque em OK.\n" +
                        "2. Toque em \"Abrir página do app\" aqui embaixo.\n" +
                        "3. Toque nos três pontinhos ⋮ no canto de cima e em \"Permitir configurações restritas\".\n" +
                        "4. Volte e ative o leitor normalmente.",
                    color = Cores.TextoSuave,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    ajudaRestrita = false
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
                    )
                }) { Text("Abrir página do app", color = Cores.Ambar, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { ajudaRestrita = false }) { Text("Fechar", color = Cores.TextoSuave) } },
        )
    }
}

// -------------------------------------------------------------------- peças da tela

@Composable
fun Logo(tamanho: Int = 48) {
    Box(
        Modifier.size(tamanho.dp).clip(RoundedCornerShape((tamanho / 3.4).dp)).background(Cores.GradienteMarca),
        contentAlignment = Alignment.Center,
    ) {
        // seta de navegação estilizada (como a do GPS)
        Canvas(Modifier.size((tamanho * 0.5).dp)) {
            val w = size.width
            val h = size.height
            val seta = Path().apply {
                moveTo(w * 0.5f, 0f); lineTo(w, h); lineTo(w * 0.5f, h * 0.74f); lineTo(0f, h); close()
            }
            drawPath(seta, Cores.SobreAmbar)
        }
    }
}

@Composable
private fun CartaoDeApp(app: AppDeEntrega, selecionado: Boolean, modifier: Modifier, aoTocar: () -> Unit) {
    val forma = RoundedCornerShape(16.dp)
    Box(
        modifier
            .clip(forma)
            .background(if (selecionado) Cores.Ambar.copy(alpha = 0.10f) else Cores.SuperficieAlta)
            .border(if (selecionado) 2.dp else 1.dp, if (selecionado) Cores.Ambar else Cores.Borda, forma)
            .clickable(onClick = aoTocar)
            .padding(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            IconeDoApp(app.icone, CatalogoDeApps.nomeCurto(app.nome), 44.dp)
            Text(app.nome, color = Cores.Texto, fontWeight = FontWeight.Bold, maxLines = 2, style = MaterialTheme.typography.bodyMedium)
        }
        Box(
            Modifier.align(Alignment.TopEnd).size(24.dp).clip(CircleShape)
                .background(if (selecionado) Cores.Ambar else Color.Transparent)
                .border(2.dp, if (selecionado) Cores.Ambar else Cores.Borda, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selecionado) Icon(Icons.Filled.Check, null, tint = Cores.SobreAmbar, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SemAppsDeEntrega() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cores.SuperficieAlta).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Nenhum app de entrega encontrado", color = Cores.Texto, fontWeight = FontWeight.Bold)
        Text(
            "Instale o app de entregador da plataforma (ex.: Lalamove Driver, iFood para Entregadores, Uber Driver, " +
                "99 Motorista, Loggi para entregador) e volte aqui. Para testar agora, ligue o modo demonstração abaixo.",
            color = Cores.TextoSuave, style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun Atalho(texto: String, icone: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, aoTocar: () -> Unit) {
    Row(
        modifier.height(52.dp).clip(RoundedCornerShape(14.dp)).background(Cores.SuperficieAlta)
            .clickable(onClick = aoTocar).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, null, tint = Cores.Ambar, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(texto, color = Cores.Texto, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
private fun LinhaDeChave(
    texto: String, ligado: Boolean, destaque: Boolean = false, corDestaque: Color = Cores.Ambar,
    mudar: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            texto, modifier = Modifier.weight(1f),
            color = Cores.Texto,
            style = if (destaque) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
        )
        Switch(
            checked = ligado, onCheckedChange = mudar,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Cores.Fundo, checkedTrackColor = corDestaque,
                uncheckedThumbColor = Cores.TextoSuave, uncheckedTrackColor = Cores.SuperficieAlta,
                uncheckedBorderColor = Cores.Borda,
            ),
        )
    }
}

private fun saudacao(): String {
    val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (h) {
        in 5..11 -> "Bom dia! Pronto para rodar?"
        in 12..17 -> "Boa tarde! Bora faturar?"
        else -> "Boa noite! Vamos nessa?"
    }
}
