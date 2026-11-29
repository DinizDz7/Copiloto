package br.com.copiloto.app

import br.com.copiloto.core.Matriz
import br.com.copiloto.core.Ponto
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Distâncias e tempos por ruas reais (OpenRouteService, plano grátis com limite diário).
 * Crie uma chave grátis em openrouteservice.org e cole em Regras > Chave do OpenRouteService.
 * Obs.: o ORS usa tempos típicos das ruas, não o trânsito ao vivo.
 */
object OpenRouteService {
    private const val URL_MATRIZ = "https://api.openrouteservice.org/v2/matrix/driving-car"

    /** Uma chamada para todos os pares de pontos. Null se falhar (o app usa a estimativa). Fora da thread principal. */
    fun matriz(chave: String, pontos: List<Ponto>): Matriz? {
        if (chave.isBlank() || pontos.size < 2) return null
        return try {
            val corpo = JSONObject()
                .put("locations", JSONArray(pontos.map { JSONArray(listOf(it.lng, it.lat)) })) // ORS usa [lng, lat]
                .put("metrics", JSONArray(listOf("distance", "duration")))
                .put("units", "km")
            val conexao = (URL(URL_MATRIZ).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 4_000
                readTimeout = 6_000
                doOutput = true
                setRequestProperty("Authorization", chave)
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            conexao.outputStream.use { it.write(corpo.toString().toByteArray()) }
            if (conexao.responseCode != 200) { conexao.disconnect(); return null }
            val resposta = JSONObject(conexao.inputStream.bufferedReader().use { it.readText() })
            conexao.disconnect()

            val distancias = resposta.getJSONArray("distances")
            val duracoes = resposta.getJSONArray("durations")
            // célula null no JSON = sem rota entre os dois pontos → fica null e o app usa a estimativa
            fun celula(m: JSONArray, i: Int, j: Int): Double? =
                m.optJSONArray(i)?.let { linha -> if (linha.isNull(j)) null else linha.optDouble(j) }
            Matriz(
                pontos = pontos,
                km = List(pontos.size) { i -> List(pontos.size) { j -> celula(distancias, i, j) } },
                segundos = List(pontos.size) { i -> List(pontos.size) { j -> celula(duracoes, i, j)?.toLong() } },
            )
        } catch (e: Exception) {
            null
        }
    }
}
