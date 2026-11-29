package br.com.copiloto.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.copiloto.app.Configuracao
import br.com.copiloto.app.Turno

@Composable
fun TelaRegras(voltar: () -> Unit) {
    val context = LocalContext.current
    val c = remember { Configuracao(context) }

    var minKm by remember { mutableStateOf(br(c.minimoPorKm)) }
    var minCorrida by remember { mutableStateOf(br(c.minimoPorCorrida)) }
    var minHora by remember { mutableStateOf(br(c.minimoPorHora)) }
    var custoKm by remember { mutableStateOf(br(c.custoPorKm)) }
    var maxPedidos by remember { mutableStateOf(c.maxPedidos.toString()) }
    var maxComida by remember { mutableStateOf(c.tempoMaxComidaMin.toString()) }
    var raioColeta by remember { mutableStateOf(br(c.raioColetaKm)) }
    var raioEntrega by remember { mutableStateOf(br(c.raioEntregaKm)) }
    var base by remember { mutableStateOf(textoBase(c)) }
    var chaveOrs by remember { mutableStateOf(c.chaveOrs) }

    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Regras do dia", fontSize = 24.sp, fontWeight = FontWeight.Bold)

            Text("Dinheiro", fontWeight = FontWeight.Bold)
            Campo("Mínimo por km (R\$)", minKm) { minKm = it }
            Campo("Mínimo por corrida (R\$, 0 = sem mínimo)", minCorrida) { minCorrida = it }
            Campo("Mínimo por hora (R\$, 0 = não usar)", minHora) { minHora = it }
            Campo("Custo do seu veículo por km (R\$)", custoKm) { custoKm = it }

            Text("Capacidade", fontWeight = FontWeight.Bold)
            Campo("Máximo de pedidos ao mesmo tempo", maxPedidos) { maxPedidos = it }
            Campo("Tempo máximo de comida no carro (min)", maxComida) { maxComida = it }

            Text("Regiões", fontWeight = FontWeight.Bold)
            Text(base, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = {
                Turno.estado.value.posicao?.let { p ->
                    c.baseLat = p.lat; c.baseLng = p.lng; base = textoBase(c)
                } ?: run { base = "Sem GPS ainda. Fique online um instante e volte aqui." }
            }) { Text("Usar minha posição atual como base") }
            Campo("Raio de coleta a partir da base (km, 0 = qualquer)", raioColeta) { raioColeta = it }
            Campo("Raio de entrega a partir da base (km, 0 = qualquer)", raioEntrega) { raioEntrega = it }

            Text("Rotas por ruas reais (opcional)", fontWeight = FontWeight.Bold)
            Text(
                "Crie uma chave grátis em openrouteservice.org e cole aqui. Sem chave, o app estima " +
                    "as distâncias em linha reta.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(
                value = chaveOrs, onValueChange = { chaveOrs = it }, label = { Text("Chave do OpenRouteService") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    c.chaveOrs = chaveOrs
                    c.minimoPorKm = num(minKm, c.minimoPorKm)
                    c.minimoPorCorrida = num(minCorrida, c.minimoPorCorrida)
                    c.minimoPorHora = num(minHora, c.minimoPorHora)
                    c.custoPorKm = num(custoKm, c.custoPorKm)
                    c.maxPedidos = maxPedidos.toIntOrNull()?.coerceIn(1, 6) ?: c.maxPedidos
                    c.tempoMaxComidaMin = maxComida.toIntOrNull()?.coerceIn(5, 120) ?: c.tempoMaxComidaMin
                    c.raioColetaKm = num(raioColeta, c.raioColetaKm)
                    c.raioEntregaKm = num(raioEntrega, c.raioEntregaKm)
                    voltar()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Salvar") }
        }
    }
}

@Composable
private fun Campo(rotulo: String, valor: String, mudar: (String) -> Unit) {
    OutlinedTextField(
        value = valor, onValueChange = mudar, label = { Text(rotulo) },
        singleLine = true, modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

private fun br(v: Double) = v.toString().replace('.', ',')
private fun num(s: String, padrao: Double) = s.replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0 } ?: padrao
private fun textoBase(c: Configuracao) =
    if (c.baseLat == 0.0 && c.baseLng == 0.0) "Base ainda não definida (regiões desligadas)."
    else "Base: %.5f, %.5f".format(c.baseLat, c.baseLng)
