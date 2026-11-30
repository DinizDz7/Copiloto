package br.com.copiloto.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.copiloto.app.Turno
import br.com.copiloto.core.Decisao
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Resumo do dia + histórico de decisões (por que cada oferta foi sugerida ou recusada). */
@Composable
fun TelaResumo(voltar: () -> Unit) {
    val e by Turno.estado.collectAsStateWithLifecycle()
    val r = remember(e.entregas, e.ofertas, e.kmRodados) { Turno.resumo() }
    val hora = remember { SimpleDateFormat("HH:mm", Locale("pt", "BR")) }

    Column(Modifier.fillMaxSize().background(Cores.Fundo).statusBarsPadding().navigationBarsPadding()) {
        Box(Modifier.padding(horizontal = 8.dp)) {
            BarraComVoltar(if (e.demonstracao) "Resumo da demonstração" else "Resumo do dia", voltar)
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ---------------------------------------------------------------- herói
            item {
                Cartao(fundo = Brush.linearGradient(listOf(Color(0xFF2A1F05), Cores.Superficie)), borda = Color(0xFF3A2E10), preenchimento = 22.dp) {
                    Text("VOCÊ FEZ", style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave)
                    Text("R\$ %.2f".format(PT_BR, r.ganhoTotal), style = MaterialTheme.typography.displaySmall, color = Cores.Ambar)
                    Text(
                        "${r.entregas} ${if (r.entregas == 1) "entrega" else "entregas"} em %.1f h online".format(PT_BR, r.horasOnline),
                        color = Cores.TextoSuave,
                    )
                }
            }
            // ---------------------------------------------------------------- métricas
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Metrica("Por km", "R\$ %.2f".format(PT_BR, r.ganhoPorKm), Modifier.weight(1f))
                        Metrica("Por hora", "R\$ %.0f".format(PT_BR, r.ganhoPorHora), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Metrica("Km rodados", "%.1f".format(PT_BR, r.kmRodados), Modifier.weight(1f))
                        Metrica("Lucro estimado", "R\$ %.0f".format(PT_BR, r.lucroEstimado), Modifier.weight(1f), Cores.Verde)
                    }
                }
            }
            // ---------------------------------------------------------------- por app (barras)
            if (r.ganhoPorApp.isNotEmpty()) {
                item {
                    Cartao {
                        Text("POR APP", style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave)
                        val maximo = r.ganhoPorApp.values.maxOrNull() ?: 1.0
                        r.ganhoPorApp.entries.sortedByDescending { it.value }.forEach { (app, valor) ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row {
                                    Text(app, color = Cores.Texto, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Text("R\$ %.2f · ${r.entregasPorApp[app] ?: 0}x".format(PT_BR, valor), color = Cores.TextoSuave)
                                }
                                Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(Cores.SuperficieAlta)) {
                                    Box(
                                        Modifier.fillMaxWidth((valor / maximo).toFloat().coerceIn(0.04f, 1f)).fillMaxHeight()
                                            .clip(RoundedCornerShape(5.dp)).background(corDaMarca(app).let { if (it == Color(0xFF475569)) Cores.Ambar else it }),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            // ---------------------------------------------------------------- funil de ofertas
            item {
                Cartao {
                    Text("OFERTAS", style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Numero("${r.ofertasVistas}", "vistas", Cores.Texto, Modifier.weight(1f))
                        Numero("${r.ofertasSugeridas}", "valiam", Cores.Verde, Modifier.weight(1f))
                        Numero("${r.ofertasAceitas}", "aceitas", Cores.Ambar, Modifier.weight(1f))
                        Numero("${r.recusadasComPrejuizo}", "prejuízo\nevitado", Cores.Vermelho, Modifier.weight(1f))
                    }
                }
            }
            // ---------------------------------------------------------------- histórico
            item {
                Text("HISTÓRICO DE DECISÕES", style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave,
                    modifier = Modifier.padding(top = 4.dp))
                if (e.ofertas.isEmpty()) {
                    Text("Nenhuma oferta lida ainda.", color = Cores.TextoApagado, modifier = Modifier.padding(top = 8.dp))
                }
            }
            items(e.ofertas.reversed().take(100)) { o ->
                val boa = o.decisao == Decisao.SUGERIR
                val cor = if (boa) Cores.Verde else Cores.Vermelho
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cores.Superficie),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(5.dp).height(64.dp).background(cor))
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(o.app, color = Cores.Texto, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(hora.format(Date(o.quando * 1000)), color = Cores.TextoApagado, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            "R\$ %.2f · R\$ %.2f/km · %s".format(PT_BR, o.valor, o.ganhoPorKm, o.motivo),
                            color = Cores.TextoSuave, style = MaterialTheme.typography.bodySmall, maxLines = 2,
                        )
                    }
                    Column(Modifier.padding(end = 12.dp), horizontalAlignment = Alignment.End) {
                        Selo(if (boa) "VALIA" else "NÃO", cor)
                        if (o.aceita) { Spacer(Modifier.height(4.dp)); Selo("ACEITA", Cores.Ambar) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Numero(valor: String, rotulo: String, cor: Color, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(Cores.SuperficieAlta).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(valor, fontSize = 24.sp, fontWeight = FontWeight.Black, color = cor)
        Text(rotulo, style = MaterialTheme.typography.bodySmall, color = Cores.TextoSuave, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}
