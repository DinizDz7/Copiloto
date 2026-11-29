package br.com.copiloto.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Modo captura: grava o texto de cada tela dos apps monitorados em
 * files/capturas/AAAA-MM-DD.jsonl (uma tela por linha). Fica só no celular.
 * Com ~20 telas de oferta de um app dá para escrever o adaptador específico dele.
 */
object Capturas {
    private fun pasta(context: Context) = File(context.filesDir, "capturas").apply { mkdirs() }

    fun gravar(context: Context, pacote: String, textos: List<String>, idsDosElementos: List<String>) {
        val dia = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val linha = JSONObject()
            .put("quando", System.currentTimeMillis())
            .put("pacote", pacote)
            .put("textos", JSONArray(textos))
            .put("ids", JSONArray(idsDosElementos))
        File(pasta(context), "$dia.jsonl").appendText(linha.toString() + "\n")
    }

    fun ultimas(context: Context, quantidade: Int = 30): List<String> =
        pasta(context).listFiles()?.sortedBy { it.name }?.flatMap { it.readLines() }?.takeLast(quantidade)
            ?: emptyList()

    fun total(context: Context): Int =
        pasta(context).listFiles()?.sumOf { f -> f.useLines { it.count() } } ?: 0

    fun tudo(context: Context): String =
        pasta(context).listFiles()?.sortedBy { it.name }?.joinToString("") { it.readText() } ?: ""

    fun apagar(context: Context) {
        pasta(context).listFiles()?.forEach { it.delete() }
    }
}
