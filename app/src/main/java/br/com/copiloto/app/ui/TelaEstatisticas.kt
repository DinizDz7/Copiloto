package br.com.copiloto.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.copiloto.app.Turno
import br.com.copiloto.core.Decisao
import br.com.copiloto.core.Dia
import br.com.copiloto.core.EstatisticasDoPeriodo
import br.com.copiloto.core.TipoPeriodo
import java.text.SimpleDateFormat
import java.time.format.TextStyle
import java.util.Date

/** Ganhos e lucro por dia, semana ou mês, com navegação para períodos anteriores. */
@Composable
fun TelaEstatisticas(versao: Int, tipoInicial: TipoPeriodo = TipoPeriodo.DIA) {
    val e by Turno.estado.collectAsStateWithLifecycle()
    var tipo by remember { mutableStateOf(tipoInicial) }
    var deslocamento by remember { mutableIntStateOf(0) }
    val st = remember(tipo, deslocamento, e.entregas, e.ofertas, e.kmRodados, e.entregasAnteriores, versao) {
        Turno.estatisticas(tipo, deslocamento)
    }
    val r = st.resumo
    val hora = remember { SimpleDateFormat("dd/MM HH:mm", PT_BR) }

    LazyColumn(
        Modifier.fillMaxSize().background(Cores.Fundo).statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                if (e.demonstracao) "Estatísticas (demonstração)" else "Estatísticas",
                style = MaterialTheme.typography.headlineMedium, color = Cores.Texto,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        // ---------------------------------------------------------------- seletor de período
        item {
            SeletorDePeriodo(tipo) { tipo = it; deslocamento = 0 }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { deslocamento-- }) {
                    @Suppress("DEPRECATION") Icon(Icons.Filled.KeyboardArrowLeft, "Período anterior", tint = Cores.Texto)
                }
                Text(
                    st.intervalo.rotulo, style = MaterialTheme.typography.titleLarge, color = Cores.Texto,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { if (deslocamento < 0) deslocamento++ }, enabled = deslocamento < 0) {
                    @Suppress("DEPRECATION")
                    Icon(Icons.Filled.KeyboardArrowRight, "Próximo período", tint = if (deslocamento < 0) Cores.Texto else Cores.TextoApagado)
                }
            }
        }
        // ---------------------------------------------------------------- herói
        item {
            Cartao(fundo = Brush.linearGradient(listOf(Color(0xFF2A1F05), Cores.Superficie)), borda = Color(0xFF3A2E10), preenchimento = 22.dp) {
                Text("VOCÊ GANHOU", style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave)
                Text("R\$ %.2f".format(PT_BR, r.ganhoTotal), style = MaterialTheme.typography.displaySmall, color = Cores.Ambar)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Lucro estimado ", color = Cores.TextoSuave)
                    Text("R\$ %.2f".format(PT_BR, r.lucroEstimado), color = Cores.Verde, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Descontando R\$ %.2f de combustível e manutenção (%.1f km rodados).".format(PT_BR, r.custoDoKmRodado, r.kmRodados),
                    color = Cores.TextoApagado, style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        // ---------------------------------------------------------------- métricas
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Metrica("Entregas", "${r.entregas}", Modifier.weight(1f))
                    Metrica("Horas online", "%.1f h".format(PT_BR, r.horasOnline), Modifier.weight(1f))
                    Metrica(
                        "Por entrega",
                        if (r.entregas > 0) "R\$ %.0f".format(PT_BR, r.ganhoTotal / r.entregas) else "—",
                        Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Metrica("Por km", if (r.ganhoPorKm > 0) "R\$ %.2f".format(PT_BR, r.ganhoPorKm) else "—", Modifier.weight(1f))
                    Metrica("Por hora", if (r.ganhoPorHora > 0) "R\$ %.0f".format(PT_BR, r.ganhoPorHora) else "—", Modifier.weight(1f))
                    Metrica(
                        if (tipo == TipoPeriodo.DIA) "Km rodados" else "Dias rodados",
                        if (tipo == TipoPeriodo.DIA) "%.1f".format(PT_BR, r.kmRodados) else "${st.diasTrabalhados}",
                        Modifier.weight(1f),
                    )
                }
            }
        }
        // ---------------------------------------------------------------- gráfico por dia
        if (tipo != TipoPeriodo.DIA) {
            item { GraficoPorDia(st, tipo) }
        }
        // ---------------------------------------------------------------- por app
        item {
            Cartao {
                Text("GANHO POR APP", style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave)
                if (r.ganhoPorApp.isEmpty()) {
                    Text("Sem entregas neste período.", color = Cores.TextoApagado)
                }
                val maximo = r.ganhoPorApp.values.maxOrNull() ?: 1.0
                r.ganhoPorApp.entries.sortedByDescending { it.value }.forEach { (app, valor) ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row {
                            Text(app, color = Cores.Texto, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text("R\$ %.2f · %dx".format(PT_BR, valor, r.entregasPorApp[app] ?: 0), color = Cores.TextoSuave)
                        }
                        Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(Cores.SuperficieAlta)) {
                            Box(
                                Modifier.fillMaxWidth((valor / maximo).toFloat().coerceIn(0.04f, 1f)).fillMaxHeight()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(corDaMarca(app).let { if (it == Color(0xFF475569)) Cores.Ambar else it }),
                            )
                        }
                    }
                }
            }
        }
        // ---------------------------------------------------------------- ofertas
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
        if (st.ofertas.isNotEmpty()) {
            item {
                Text("HISTÓRICO DE DECISÕES", style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp))
            }
            items(st.ofertas.reversed().take(60)) { o ->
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
private fun SeletorDePeriodo(atual: TipoPeriodo, mudar: (TipoPeriodo) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cores.Superficie).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(TipoPeriodo.DIA to "Dia", TipoPeriodo.SEMANA to "Semana", TipoPeriodo.MES to "Mês").forEach { (t, rotulo) ->
            val sel = t == atual
            Box(
                Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(11.dp))
                    .background(if (sel) Cores.Ambar else Color.Transparent)
                    .clickable { mudar(t) },
                contentAlignment = Alignment.Center,
            ) {
                Text(rotulo, color = if (sel) Cores.SobreAmbar else Cores.TextoSuave, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GraficoPorDia(st: EstatisticasDoPeriodo, tipo: TipoPeriodo) {
    val maximo = (st.porDia.maxOfOrNull { it.ganho } ?: 0.0).coerceAtLeast(1.0)
    val melhor = st.melhorDia
    Cartao {
        Text("GANHO POR DIA", style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave)
        Row(Modifier.fillMaxWidth().height(140.dp), verticalAlignment = Alignment.Bottom) {
            st.porDia.forEach { d ->
                val destaque = melhor != null && d.data == melhor.data
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier.fillMaxWidth(if (tipo == TipoPeriodo.SEMANA) 0.62f else 0.7f)
                            .fillMaxHeight((d.ganho / maximo).toFloat().coerceIn(0.015f, 1f))
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(
                                when {
                                    d.ganho <= 0 -> Cores.SuperficieAlta
                                    destaque -> Cores.Ambar
                                    else -> Cores.Ambar.copy(alpha = 0.45f)
                                },
                            ),
                    )
                }
            }
        }
        // rótulos do eixo
        Row(Modifier.fillMaxWidth()) {
            st.porDia.forEachIndexed { i, d ->
                val mostrar = tipo == TipoPeriodo.SEMANA || i == 0 || (i + 1) % 5 == 0
                Text(
                    if (!mostrar) "" else if (tipo == TipoPeriodo.SEMANA) diaDaSemana(d) else "${d.data.dayOfMonth}",
                    modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                    color = Cores.TextoSuave, fontSize = 11.sp, maxLines = 1,
                )
            }
        }
        if (melhor != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(Cores.Ambar))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Melhor dia: ${diaDaSemana(melhor)} ${melhor.data.dayOfMonth}/${melhor.data.monthValue} — " +
                        "R\$ %.2f em %d entregas".format(PT_BR, melhor.ganho, melhor.entregas),
                    color = Cores.Texto, style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

private fun diaDaSemana(d: Dia) =
    d.data.dayOfWeek.getDisplayName(TextStyle.SHORT, PT_BR).replace(".", "").replaceFirstChar { it.uppercase() }

@Composable
private fun Numero(valor: String, rotulo: String, cor: Color, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(Cores.SuperficieAlta).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(valor, fontSize = 24.sp, fontWeight = FontWeight.Black, color = cor)
        Text(rotulo, style = MaterialTheme.typography.bodySmall, color = Cores.TextoSuave, textAlign = TextAlign.Center)
    }
}
