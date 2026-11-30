package br.com.copiloto.app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import br.com.copiloto.core.CatalogoDeApps

/** Um app de entrega instalado no celular. */
data class AppDeEntrega(val pacote: String, val nome: String, val icone: ImageBitmap?)

/** Lista SÓ os apps de entregador instalados (ver [CatalogoDeApps]). Pode demorar um pouco: chame fora da composição. */
fun appsDeEntregaInstalados(context: Context): List<AppDeEntrega> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    @Suppress("DEPRECATION")
    val atividades = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
    return atividades
        .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
        .filter { (pacote, nome) -> pacote != context.packageName && CatalogoDeApps.eAppDeEntrega(pacote, nome) }
        .distinctBy { it.first }
        .map { (pacote, nome) ->
            val icone = runCatching { pm.getApplicationIcon(pacote).toBitmap(128, 128).asImageBitmap() }.getOrNull()
            AppDeEntrega(pacote, nome, icone)
        }
        .sortedBy { it.nome.lowercase() }
}
