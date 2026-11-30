package br.com.copiloto.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Cartão padrão do app: fundo grafite, borda sutil, cantos de 20 dp. */
@Composable
fun Cartao(
    modifier: Modifier = Modifier,
    fundo: Brush? = null,
    borda: Color = Cores.Borda,
    preenchimento: Dp = 18.dp,
    aoTocar: (() -> Unit)? = null,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val forma = RoundedCornerShape(20.dp)
    var m = modifier.fillMaxWidth().clip(forma)
    m = if (fundo != null) m.background(fundo) else m.background(Cores.Superficie)
    m = m.border(BorderStroke(1.dp, borda), forma)
    if (aoTocar != null) m = m.clickable(onClick = aoTocar)
    Column(m.padding(preenchimento), verticalArrangement = Arrangement.spacedBy(10.dp), content = conteudo)
}

/** Cabeçalho de seção numerada: o número vira um check verde quando a etapa está pronta. */
@Composable
fun TituloDeEtapa(numero: Int, titulo: String, pronto: Boolean, subtitulo: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(30.dp).clip(CircleShape).background(if (pronto) Cores.Verde else Cores.Ambar),
            contentAlignment = Alignment.Center,
        ) {
            if (pronto) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
            else Text("$numero", color = Cores.SobreAmbar, fontWeight = FontWeight.Black, fontSize = 15.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(titulo, style = MaterialTheme.typography.titleLarge, color = Cores.Texto)
            subtitulo?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Cores.TextoSuave) }
        }
    }
}

/** Botão principal com gradiente âmbar (ou outro gradiente). */
@Composable
fun BotaoPrincipal(
    texto: String,
    aoTocar: () -> Unit,
    modifier: Modifier = Modifier,
    gradiente: Brush = Cores.GradienteMarca,
    corDoTexto: Color = Cores.SobreAmbar,
    altura: Dp = 64.dp,
    habilitado: Boolean = true,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(altura)
            .clip(RoundedCornerShape(18.dp))
            .background(if (habilitado) gradiente else Brush.linearGradient(listOf(Cores.SuperficieAlta, Cores.SuperficieAlta)))
            .clickable(enabled = habilitado, onClick = aoTocar),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            texto, color = if (habilitado) corDoTexto else Cores.TextoApagado,
            fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp,
        )
    }
}

/** Botão de contorno, discreto. */
@Composable
fun BotaoContorno(
    texto: String,
    aoTocar: () -> Unit,
    modifier: Modifier = Modifier,
    icone: ImageVector? = null,
    cor: Color = Cores.Texto,
    altura: Dp = 52.dp,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(altura)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Cores.Borda, RoundedCornerShape(14.dp))
            .background(Cores.SuperficieAlta)
            .clickable(onClick = aoTocar)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        icone?.let { Icon(it, null, tint = cor, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)) }
        Text(texto, color = cor, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Pílula pequena de status ("ONLINE", "COLETA", "DEMO"). */
@Composable
fun Selo(texto: String, cor: Color, modifier: Modifier = Modifier, preenchido: Boolean = false) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (preenchido) cor else cor.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            texto, color = if (preenchido) Cores.Fundo else cor,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

/** Ladrilho de número grande + rótulo, para métricas. */
@Composable
fun Metrica(rotulo: String, valor: String, modifier: Modifier = Modifier, cor: Color = Cores.Texto) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Cores.SuperficieAlta)
            .padding(14.dp),
    ) {
        Text(rotulo.uppercase(), style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave, maxLines = 1)
        Spacer(Modifier.height(6.dp))
        Text(valor, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = cor, maxLines = 1)
    }
}

/** Ícone real do app (quando disponível) ou um círculo com a inicial, na cor da marca. */
@Composable
fun IconeDoApp(icone: ImageBitmap?, nome: String, tamanho: Dp = 44.dp) {
    if (icone != null) {
        Image(icone, contentDescription = nome, modifier = Modifier.size(tamanho).clip(RoundedCornerShape(12.dp)))
    } else {
        Box(
            Modifier.size(tamanho).clip(RoundedCornerShape(12.dp)).background(corDaMarca(nome)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                nome.trim().take(2).replaceFirstChar { it.uppercase() },
                color = Color.White, fontWeight = FontWeight.Black, fontSize = (tamanho.value * 0.36f).sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Cor aproximada de cada marca, usada quando não há ícone. */
fun corDaMarca(nome: String): Color {
    val n = nome.lowercase()
    return when {
        "ifood" in n -> Color(0xFFEA1D2C)
        "lalamove" in n -> Color(0xFFF16622)
        "uber" in n -> Color(0xFF222222)
        "99" in n -> Color(0xFFFFC700)
        "loggi" in n -> Color(0xFF00A0E3)
        "rappi" in n -> Color(0xFFFF441F)
        else -> Color(0xFF475569)
    }
}

/** Linha de checklist: ícone verde (ok) ou âmbar (pendente) + texto + ação opcional. */
@Composable
fun ItemDeChecklist(ok: Boolean, texto: String, acao: String? = null, aoTocarAcao: () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(
            if (ok) Icons.Filled.CheckCircle else Icons.Filled.Warning, null,
            tint = if (ok) Cores.Verde else Cores.Ambar, modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(texto, color = if (ok) Cores.TextoSuave else Cores.Texto, style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f))
        if (!ok && acao != null) {
            Text(
                acao, color = Cores.Ambar, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = aoTocarAcao).padding(8.dp),
            )
        }
    }
}

/** Barra superior simples com botão de voltar. */
@Composable
fun BarraComVoltar(titulo: String, voltar: () -> Unit, acaoDireita: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = voltar) {
            @Suppress("DEPRECATION")
            Icon(Icons.Filled.ArrowBack, "Voltar", tint = Cores.Texto)
        }
        Text(titulo, style = MaterialTheme.typography.headlineSmall, color = Cores.Texto, modifier = Modifier.weight(1f))
        acaoDireita?.invoke()
    }
}

/** Fundo da tela inteira. */
@Composable
fun FundoDeTela(conteudo: @Composable () -> Unit) {
    Surface(color = Cores.Fundo, contentColor = Cores.Texto, modifier = Modifier.fillMaxSize(), content = conteudo)
}
