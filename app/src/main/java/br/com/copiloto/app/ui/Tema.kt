package br.com.copiloto.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

/**
 * Paleta "sinalização de trânsito": fundo grafite quase preto (não cansa a vista à noite)
 * e âmbar de placa de estrada como cor da marca — alto contraste para ler dirigindo, até no sol.
 * Verde = vale a pena / entrega; vermelho = não vale; âmbar = coleta / ação principal.
 */
/** Números no formato brasileiro (vírgula decimal) em todas as telas. */
val PT_BR: java.util.Locale = java.util.Locale("pt", "BR")

object Cores {
    val Fundo = Color(0xFF0B0F14)
    val Superficie = Color(0xFF141A22)
    val SuperficieAlta = Color(0xFF1C2430)
    val Borda = Color(0xFF263041)

    val Ambar = Color(0xFFFFB300)
    val AmbarEscuro = Color(0xFFFF8A00)
    val SobreAmbar = Color(0xFF1A1200)

    val Verde = Color(0xFF22C55E)
    val VerdeEscuro = Color(0xFF15803D)
    val Vermelho = Color(0xFFEF4444)
    val VermelhoEscuro = Color(0xFFB91C1C)
    val Azul = Color(0xFF3B82F6)
    val Ciano = Color(0xFF22D3EE)

    val Texto = Color(0xFFF2F5F9)
    val TextoSuave = Color(0xFF93A1B3)
    val TextoApagado = Color(0xFF5B6778)

    val GradienteMarca = Brush.horizontalGradient(listOf(Ambar, AmbarEscuro))
    val GradienteVerde = Brush.linearGradient(listOf(Color(0xFF16A34A), Color(0xFF0E7A39)))
    val GradienteVermelho = Brush.linearGradient(listOf(Color(0xFFDC2626), Color(0xFF991B1B)))
    val GradienteColeta = Brush.linearGradient(listOf(Color(0xFF3A2A06), Color(0xFF1C1607)))
    val GradienteEntrega = Brush.linearGradient(listOf(Color(0xFF0B3A22), Color(0xFF0A1F16)))
}

private val esquema = darkColorScheme(
    primary = Cores.Ambar,
    onPrimary = Cores.SobreAmbar,
    secondary = Cores.Azul,
    onSecondary = Color.White,
    tertiary = Cores.Verde,
    background = Cores.Fundo,
    onBackground = Cores.Texto,
    surface = Cores.Superficie,
    onSurface = Cores.Texto,
    surfaceVariant = Cores.SuperficieAlta,
    onSurfaceVariant = Cores.TextoSuave,
    surfaceContainerLowest = Cores.Fundo,
    surfaceContainerLow = Cores.Superficie,
    surfaceContainer = Cores.Superficie,
    surfaceContainerHigh = Cores.SuperficieAlta,
    surfaceContainerHighest = Cores.SuperficieAlta,
    outline = Cores.Borda,
    outlineVariant = Cores.Borda,
    error = Cores.Vermelho,
)

private val tipografia = Typography(
    displaySmall = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
)

private val formas = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun TemaCopiloto(conteudo: @Composable () -> Unit) {
    MaterialTheme(colorScheme = esquema, typography = tipografia, shapes = formas, content = conteudo)
}
