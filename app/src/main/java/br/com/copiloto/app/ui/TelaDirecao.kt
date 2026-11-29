package br.com.copiloto.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.copiloto.app.Turno
import br.com.copiloto.core.Decisao
import br.com.copiloto.core.TipoParada
import br.com.copiloto.core.linhaRetaKm

private val Verde = Color(0xFF2E7D32)
private val Vermelho = Color(0xFFC62828)
private val Azul = Color(0xFF1565C0)
private val Cinza = Color(0xFF263238)

/** Tela para usar dirigindo: letras grandes, poucos botões grandes, tudo também por voz. */
@Composable
fun TelaDirecao(encerrar: () -> Unit) {
    val e by Turno.estado.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val proxima = e.rota.proximaParada

    Column(
        Modifier.fillMaxSize().background(Color.Black).padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row {
            Text("R\$ %.2f".format(e.ganhoDoDia), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("${e.entregasFeitas} entregas", color = Color.LightGray, fontSize = 20.sp)
        }

        if (e.demonstracao) {
            Text("DEMONSTRAÇÃO — ofertas falsas", color = Color.Cyan, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        val pausado = e.pausado(System.currentTimeMillis() / 1000)
        if (pausado) {
            Text("PAUSADO — não estou avisando ofertas", color = Color.Yellow, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        // ---- próxima parada
        Column(
            Modifier.fillMaxWidth().background(if (proxima == null) Cinza else Azul, RoundedCornerShape(16.dp)).padding(20.dp),
        ) {
            if (proxima == null) {
                Text("Sem paradas", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text("Aguardando ofertas que valham a pena", color = Color.White, fontSize = 18.sp)
            } else {
                Text(if (proxima.tipo == TipoParada.COLETA) "COLETA" else "ENTREGA",
                    color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black)
                Text(proxima.app, color = Color.White, fontSize = 24.sp)
                proxima.endereco?.let { Text(it, color = Color.White, fontSize = 20.sp) }
                e.posicao?.let { p ->
                    val km = linhaRetaKm(p, proxima.ponto)
                    Text(if (km < 1) "${(km * 1000).toInt()} m" else "%.1f km".format(km), color = Color.White, fontSize = 22.sp)
                }
            }
        }

        // ---- paradas seguintes
        e.rota.paradas.drop(1).forEachIndexed { i, p ->
            Text("${i + 2}. ${if (p.tipo == TipoParada.COLETA) "Coleta" else "Entrega"} ${p.app}${p.endereco?.let { " — $it" } ?: ""}",
                color = Color.LightGray, fontSize = 18.sp)
        }

        // ---- última oferta avaliada
        e.ultimaAvaliacao?.let { av ->
            val boa = av.decisao == Decisao.SUGERIR
            Column(
                Modifier.fillMaxWidth().background(if (boa) Verde else Vermelho, RoundedCornerShape(16.dp)).padding(16.dp),
            ) {
                Text(if (boa) "VALE A PENA" else "NÃO VALE", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
                Text("${av.oferta.app} — R\$ %.2f — R\$ %.2f/km".format(av.oferta.valor, av.ganhoPorKm),
                    color = Color.White, fontSize = 20.sp)
                av.motivos.firstOrNull()?.let { Text(it, color = Color.White, fontSize = 16.sp) }
            }
            if (boa) BotaoGrande("ACEITEI NO APP", Verde) { Turno.registrarAceite() }
        }

        // ---- ações
        if (proxima != null) {
            BotaoGrande(if (proxima.tipo == TipoParada.COLETA) "COLETADO" else "ENTREGUE", Azul) { Turno.confirmarParada() }
            BotaoGrande("NAVEGAR", Cinza) {
                val uri = Uri.parse("google.navigation:q=${proxima.ponto.lat},${proxima.ponto.lng}&mode=d")
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            }
        }
        BotaoGrande("FALAR COMANDO", Cinza) { Turno.ouvirComando() }
        BotaoGrande(if (pausado) "VOLTEI" else "PAUSA (40 MIN)", Cinza) { if (pausado) Turno.retomar() else Turno.pausar() }
        Spacer(Modifier.height(24.dp))
        BotaoGrande("FICAR OFFLINE", Vermelho, encerrar)
    }
}

@Composable
private fun BotaoGrande(texto: String, cor: Color, aoTocar: () -> Unit) {
    Button(
        onClick = aoTocar,
        colors = ButtonDefaults.buttonColors(containerColor = cor),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(72.dp),
    ) { Text(texto, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White) }
}
