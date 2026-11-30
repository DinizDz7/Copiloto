package br.com.copiloto.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.copiloto.app.EstadoTurno
import br.com.copiloto.app.Turno
import br.com.copiloto.core.Avaliacao
import br.com.copiloto.core.Decisao
import br.com.copiloto.core.Parada
import br.com.copiloto.core.TipoParada
import br.com.copiloto.core.linhaRetaKm
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Tela para usar dirigindo: letras grandes, poucos botões grandes, tudo também por voz. */
@Composable
fun TelaDirecao(encerrar: () -> Unit) {
    val e by Turno.estado.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val proxima = e.rota.proximaParada
    val pausado = e.pausado(System.currentTimeMillis() / 1000)

    Column(
        Modifier
            .fillMaxSize()
            .background(Cores.Fundo)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ---------------------------------------------------------------- topo
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(36)
            Spacer(Modifier.width(10.dp))
            when {
                pausado -> Selo("PAUSADO", Cores.Ambar, preenchido = true)
                e.demonstracao -> Selo("DEMONSTRAÇÃO", Cores.Ciano, preenchido = true)
                else -> Selo("● ONLINE", Cores.Verde, preenchido = true)
            }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text("HOJE", style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave)
                Text("R\$ %.2f".format(PT_BR, e.ganhoDoDia), fontSize = 26.sp, fontWeight = FontWeight.Black, color = Cores.Ambar)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metrica("Entregas", "${e.entregasFeitas}", Modifier.weight(1f))
            Metrica("Km rodados", "%.1f".format(PT_BR, e.kmRodados), Modifier.weight(1f))
            Metrica("Na rota", "${e.pedidos.size}", Modifier.weight(1f))
        }

        // ---------------------------------------------------------------- oferta
        e.ultimaAvaliacao?.let { CartaoDeOferta(it) }

        // ---------------------------------------------------------------- próxima parada
        if (proxima == null) {
            AguardandoOfertas(pausado)
        } else {
            CartaoProximaParada(e, proxima) {
                val uri = Uri.parse("google.navigation:q=${proxima.ponto.lat},${proxima.ponto.lng}&mode=d")
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            }
            if (e.rota.paradas.size > 1) LinhaDoTempo(e.rota.paradas.drop(1))
        }

        // ---------------------------------------------------------------- ações gerais
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BotaoContorno("FALAR COMANDO", { Turno.ouvirComando() }, Modifier.weight(1f), altura = 60.dp)
            BotaoContorno(
                if (pausado) "VOLTEI" else "PAUSA",
                { if (pausado) Turno.retomar() else Turno.pausar() },
                Modifier.weight(1f), altura = 60.dp, cor = Cores.Ambar,
            )
        }
        BotaoContorno("FICAR OFFLINE", encerrar, cor = Cores.Vermelho, altura = 56.dp)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun CartaoDeOferta(av: Avaliacao) {
    val boa = av.decisao == Decisao.SUGERIR
    Cartao(
        fundo = if (boa) Cores.GradienteVerde else Cores.GradienteVermelho,
        borda = Color.Transparent,
        preenchimento = 20.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (boa) "VALE A PENA" else "NÃO VALE",
                fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color.White, letterSpacing = 1.5.sp,
                modifier = Modifier.weight(1f),
            )
            Selo(av.oferta.app.uppercase(), Color.White, preenchido = true)
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text("R\$ %.2f".format(PT_BR, av.oferta.valor), fontSize = 40.sp, fontWeight = FontWeight.Black, color = Color.White)
            Spacer(Modifier.width(12.dp))
            Text(
                "R\$ %.2f/km".format(PT_BR, av.ganhoPorKm), fontSize = 18.sp, fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.85f), modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        val detalhes = buildList {
            if (av.kmExtras > 0) add("+%.1f km".format(PT_BR, av.kmExtras))
            if (av.minutosExtras > 0) add("+%.0f min".format(PT_BR, av.minutosExtras))
            if (av.nota > 0) add("nota ${av.nota.toInt()}")
        }.joinToString("  ·  ")
        if (detalhes.isNotEmpty()) Text(detalhes, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.SemiBold)
        av.motivos.firstOrNull()?.let { Text(it, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium) }
        if (boa) {
            BotaoPrincipal(
                "ACEITEI NO APP", { Turno.registrarAceite() },
                gradiente = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color.White, Color(0xFFE8FFF0))),
                corDoTexto = Cores.VerdeEscuro, altura = 58.dp,
            )
        }
    }
}

@Composable
private fun CartaoProximaParada(e: EstadoTurno, p: Parada, navegar: () -> Unit) {
    val coleta = p.tipo == TipoParada.COLETA
    val cor = if (coleta) Cores.Ambar else Cores.Verde
    val distancia = e.posicao?.let { linhaRetaKm(it, p.ponto) }
    val chegada = e.rota.chegadas.firstOrNull()?.let {
        SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date(it * 1000))
    }
    Cartao(
        fundo = if (coleta) Cores.GradienteColeta else Cores.GradienteEntrega,
        borda = cor.copy(alpha = 0.45f),
        preenchimento = 20.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("PRÓXIMA PARADA", style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave, modifier = Modifier.weight(1f))
            chegada?.let { Text("chegada ~$it", style = MaterialTheme.typography.labelMedium, color = Cores.TextoSuave) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconeDoApp(null, p.app, 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Selo(if (coleta) "COLETA" else "ENTREGA", cor, preenchido = true)
                Spacer(Modifier.height(6.dp))
                Text(p.app, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Cores.Texto, maxLines = 1)
            }
            distancia?.let {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (it < 1) "${(it * 1000).toInt()}" else "%.1f".format(PT_BR, it),
                        fontSize = 34.sp, fontWeight = FontWeight.Black, color = cor,
                    )
                    Text(if (it < 1) "metros" else "km", style = MaterialTheme.typography.labelMedium, color = Cores.TextoSuave)
                }
            }
        }
        p.endereco?.let {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Place, null, tint = Cores.TextoSuave, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(it, color = Cores.Texto, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        BotaoPrincipal(
            if (coleta) "COLETADO" else "ENTREGUE", { Turno.confirmarParada() },
            gradiente = if (coleta) Cores.GradienteMarca else Cores.GradienteVerde,
            corDoTexto = if (coleta) Cores.SobreAmbar else Color.White,
        )
        BotaoContorno("NAVEGAR ATÉ AQUI", navegar, icone = Icons.Filled.LocationOn)
    }
}

@Composable
private fun LinhaDoTempo(paradas: List<Parada>) {
    Cartao(preenchimento = 16.dp) {
        Text("DEPOIS", style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave)
        paradas.forEachIndexed { i, p ->
            val coleta = p.tipo == TipoParada.COLETA
            val cor = if (coleta) Cores.Ambar else Cores.Verde
            Row(verticalAlignment = Alignment.Top) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(28.dp)) {
                    Box(
                        Modifier.size(24.dp).clip(CircleShape).background(cor.copy(alpha = 0.18f)).border(2.dp, cor, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Text("${i + 2}", color = cor, fontSize = 11.sp, fontWeight = FontWeight.Black) }
                    if (i < paradas.lastIndex) Box(Modifier.width(2.dp).height(26.dp).background(Cores.Borda))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f).padding(top = 2.dp)) {
                    Text(
                        "${if (coleta) "Coleta" else "Entrega"} · ${p.app}",
                        color = Cores.Texto, fontWeight = FontWeight.Bold,
                    )
                    p.endereco?.let { Text(it, color = Cores.TextoSuave, style = MaterialTheme.typography.bodySmall, maxLines = 1) }
                }
            }
        }
    }
}

@Composable
private fun AguardandoOfertas(pausado: Boolean) {
    Cartao(preenchimento = 28.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(84.dp).clip(CircleShape).background(Cores.Ambar.copy(alpha = 0.12f))
                    .border(2.dp, Cores.Ambar.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Logo(44) }
            Text(
                if (pausado) "Em pausa" else "Aguardando ofertas",
                style = MaterialTheme.typography.headlineSmall, color = Cores.Texto,
            )
            Text(
                if (pausado) "Diga \"voltei\" quando quiser receber avisos de novo."
                else "Pode dirigir. Eu aviso por voz quando aparecer uma corrida que vale a pena.",
                color = Cores.TextoSuave, style = MaterialTheme.typography.bodyMedium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
