package br.com.copiloto.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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

    Surface(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(if (e.demonstracao) "Resumo da demonstração" else "Resumo do dia", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("R\$ %.2f".format(r.ganhoTotal), fontSize = 34.sp, fontWeight = FontWeight.Black)
                        Text("${r.entregas} entregas em %.1f h online".format(r.horasOnline))
                        Linha("Km rodados (GPS)", "%.1f km".format(r.kmRodados))
                        Linha("Ganho por km", "R\$ %.2f".format(r.ganhoPorKm))
                        Linha("Ganho por hora", "R\$ %.2f".format(r.ganhoPorHora))
                        Linha("Custo do km rodado", "R\$ %.2f".format(r.custoDoKmRodado))
                        Linha("Lucro estimado", "R\$ %.2f".format(r.lucroEstimado))
                    }
                }
            }
            if (r.ganhoPorApp.isNotEmpty()) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Por app", fontWeight = FontWeight.Bold)
                            r.ganhoPorApp.entries.sortedByDescending { it.value }.forEach { (app, valor) ->
                                Linha("$app (${r.entregasPorApp[app] ?: 0})", "R\$ %.2f".format(valor))
                            }
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Ofertas", fontWeight = FontWeight.Bold)
                        Linha("Vistas", r.ofertasVistas.toString())
                        Linha("Valiam a pena", r.ofertasSugeridas.toString())
                        Linha("Você aceitou", r.ofertasAceitas.toString())
                        Linha("Recusadas que dariam prejuízo", r.recusadasComPrejuizo.toString())
                    }
                }
            }
            item {
                Text("Histórico de decisões", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                if (e.ofertas.isEmpty()) Text("Nenhuma oferta lida ainda.", style = MaterialTheme.typography.bodySmall)
            }
            items(e.ofertas.reversed().take(100)) { o ->
                val boa = o.decisao == Decisao.SUGERIR
                Column {
                    Text(
                        "${hora.format(Date(o.quando * 1000))}  ${o.app}  R\$ %.2f  •  ".format(o.valor) +
                            (if (boa) "vale" else "não vale") + (if (o.aceita) "  •  aceita" else ""),
                        fontWeight = FontWeight.Bold,
                        color = if (boa) Color(0xFF66BB6A) else Color(0xFFEF5350),
                    )
                    Text("R\$ %.2f/km, %.1f km a mais. ".format(o.ganhoPorKm, o.kmExtras) + o.motivo,
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            item {
                Button(onClick = voltar, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Voltar") }
            }
        }
    }
}

@Composable
private fun Linha(rotulo: String, valor: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(rotulo, modifier = Modifier.weight(1f))
        Text(valor, fontWeight = FontWeight.Bold)
    }
}
