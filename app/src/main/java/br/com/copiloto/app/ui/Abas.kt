package br.com.copiloto.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.copiloto.app.Tela

/** Barra de abas de baixo: Início, Estatísticas e Ajustes. */
@Composable
fun Abas(atual: Tela, irPara: (Tela) -> Unit, conteudo: @Composable () -> Unit) {
    Scaffold(
        containerColor = Cores.Fundo,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Column {
                Box(Modifier.fillMaxWidth().height(1.dp).background(Cores.Borda))
                NavigationBar(containerColor = Cores.Superficie, tonalElevation = 0.dp) {
                    Item(atual == Tela.INICIO, "Início", Icons.Filled.Home) { irPara(Tela.INICIO) }
                    Item(atual == Tela.ESTATISTICAS, "Estatísticas", Icons.Filled.DateRange) { irPara(Tela.ESTATISTICAS) }
                    Item(atual == Tela.AJUSTES, "Ajustes", Icons.Filled.Settings) { irPara(Tela.AJUSTES) }
                }
            }
        },
    ) { margens ->
        Box(Modifier.fillMaxSize().padding(bottom = margens.calculateBottomPadding())) { conteudo() }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Item(
    selecionado: Boolean, rotulo: String, icone: ImageVector, aoTocar: () -> Unit,
) {
    NavigationBarItem(
        selected = selecionado,
        onClick = aoTocar,
        icon = { Icon(icone, contentDescription = rotulo) },
        label = { Text(rotulo, fontWeight = if (selecionado) FontWeight.Bold else FontWeight.Normal) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = Cores.SobreAmbar,
            selectedTextColor = Cores.Ambar,
            indicatorColor = Cores.Ambar,
            unselectedIconColor = Cores.TextoSuave,
            unselectedTextColor = Cores.TextoSuave,
        ),
    )
}
