package br.com.copiloto.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.copiloto.app.Configuracao
import br.com.copiloto.app.Turno
import kotlin.math.roundToInt

@Composable
fun TelaRegras(voltar: (() -> Unit)?) {
    val context = LocalContext.current
    val c = remember { Configuracao(context) }

    var minKm by remember { mutableFloatStateOf(c.minimoPorKm.toFloat()) }
    var minCorrida by remember { mutableFloatStateOf(c.minimoPorCorrida.toFloat()) }
    var minHora by remember { mutableFloatStateOf(c.minimoPorHora.toFloat()) }
    var custoKm by remember { mutableFloatStateOf(c.custoPorKm.toFloat()) }
    var maxPedidos by remember { mutableFloatStateOf(c.maxPedidos.toFloat()) }
    var maxComida by remember { mutableFloatStateOf(c.tempoMaxComidaMin.toFloat()) }
    var raioColeta by remember { mutableFloatStateOf(c.raioColetaKm.toFloat()) }
    var raioEntrega by remember { mutableFloatStateOf(c.raioEntregaKm.toFloat()) }
    var base by remember { mutableStateOf(textoBase(c)) }
    var chaveOrs by remember { mutableStateOf(c.chaveOrs) }
    var salvo by remember { mutableStateOf(false) }

    fun salvarEVoltar() {
        c.minimoPorKm = arred(minKm, 0.1)
        c.minimoPorCorrida = arred(minCorrida, 0.5)
        c.minimoPorHora = arred(minHora, 1.0)
        c.custoPorKm = arred(custoKm, 0.05)
        c.maxPedidos = maxPedidos.roundToInt()
        c.tempoMaxComidaMin = maxComida.roundToInt()
        c.raioColetaKm = arred(raioColeta, 0.5)
        c.raioEntregaKm = arred(raioEntrega, 0.5)
        c.chaveOrs = chaveOrs
        if (voltar != null) voltar() else salvo = true
    }

    Column(Modifier.fillMaxSize().background(Cores.Fundo).statusBarsPadding()) {
        if (voltar != null) {
            Box(Modifier.padding(horizontal = 8.dp)) { BarraComVoltar("Ajustes", voltar) }
        } else {
            Text(
                "Ajustes", style = MaterialTheme.typography.headlineMedium, color = Cores.Texto,
                modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 8.dp),
            )
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Cartao {
                Text("DINHEIRO", style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave)
                Deslizante("Mínimo por km", "R\$ %.2f".format(PT_BR, minKm), minKm, 0.5f..6f, 54) { minKm = it; salvo = false }
                Deslizante("Mínimo por corrida", if (minCorrida < 0.5f) "sem mínimo" else "R\$ %.0f".format(PT_BR, minCorrida), minCorrida, 0f..40f, 79) { minCorrida = it }
                Deslizante("Mínimo por hora", if (minHora < 1f) "não usar" else "R\$ %.0f".format(PT_BR, minHora), minHora, 0f..80f, 79) { minHora = it }
                Deslizante("Custo do seu veículo por km", "R\$ %.2f".format(PT_BR, custoKm), custoKm, 0.1f..2f, 37) { custoKm = it }
                Text(
                    "Combustível + manutenção. Moto costuma ficar entre R\$ 0,25 e 0,45; carro entre R\$ 0,60 e 1,00.",
                    style = MaterialTheme.typography.bodySmall, color = Cores.TextoApagado,
                )
            }
            Cartao {
                Text("CAPACIDADE", style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave)
                Deslizante("Pedidos ao mesmo tempo", "${maxPedidos.roundToInt()}", maxPedidos, 1f..4f, 2) { maxPedidos = it }
                Deslizante("Comida no carro, no máximo", "${maxComida.roundToInt()} min", maxComida, 10f..60f, 9) { maxComida = it }
            }
            Cartao {
                Text("REGIÕES", style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave)
                Text(base, color = Cores.Texto, style = MaterialTheme.typography.bodyMedium)
                BotaoContorno("Usar minha posição atual como base", {
                    Turno.estado.value.posicao?.let { p ->
                        c.baseLat = p.lat; c.baseLng = p.lng; base = textoBase(c)
                    } ?: run { base = "Sem GPS ainda. Fique online um instante e volte aqui." }
                }, icone = Icons.Filled.LocationOn, cor = Cores.Ambar)
                Deslizante("Raio de coleta", if (raioColeta < 0.5f) "qualquer lugar" else "%.1f km".format(PT_BR, raioColeta), raioColeta, 0f..30f, 59) { raioColeta = it }
                Deslizante("Raio de entrega", if (raioEntrega < 0.5f) "qualquer lugar" else "%.1f km".format(PT_BR, raioEntrega), raioEntrega, 0f..40f, 79) { raioEntrega = it }
            }
            Cartao {
                Text("ROTAS POR RUAS REAIS (OPCIONAL)", style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave)
                Text(
                    "Crie uma chave grátis em openrouteservice.org e cole aqui. Sem chave, as distâncias são estimadas em linha reta.",
                    style = MaterialTheme.typography.bodySmall, color = Cores.TextoSuave,
                )
                OutlinedTextField(
                    value = chaveOrs, onValueChange = { chaveOrs = it },
                    label = { Text("Chave do OpenRouteService") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Cores.Ambar, unfocusedBorderColor = Cores.Borda,
                        focusedLabelColor = Cores.Ambar, cursorColor = Cores.Ambar,
                    ),
                )
            }
            Spacer(Modifier.height(4.dp))
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (salvo) Text("✓ Ajustes salvos", color = Cores.Verde, fontWeight = FontWeight.Bold)
            BotaoPrincipal("SALVAR", ::salvarEVoltar)
        }
    }
}

@Composable
private fun Deslizante(
    rotulo: String, valorTexto: String, valor: Float, faixa: ClosedFloatingPointRange<Float>, passos: Int,
    mudar: (Float) -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(rotulo, color = Cores.Texto, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(valorTexto, color = Cores.Ambar, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        }
        Slider(
            value = valor.coerceIn(faixa.start, faixa.endInclusive), onValueChange = mudar, valueRange = faixa, steps = passos,
            colors = SliderDefaults.colors(
                thumbColor = Cores.Ambar, activeTrackColor = Cores.Ambar, inactiveTrackColor = Cores.SuperficieAlta,
                activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent,
            ),
        )
    }
}

private fun arred(v: Float, passo: Double): Double = (Math.round(v / passo) * passo).let { Math.round(it * 100) / 100.0 }

private fun textoBase(c: Configuracao) =
    if (c.baseLat == 0.0 && c.baseLng == 0.0) "Base ainda não definida: as regiões estão desligadas."
    else "Base: %.5f, %.5f".format(PT_BR, c.baseLat, c.baseLng)
