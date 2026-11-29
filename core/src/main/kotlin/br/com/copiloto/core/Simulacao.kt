package br.com.copiloto.core

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Gera ofertas falsas ao redor de um ponto, para testar o app sem estar trabalhando
 * (modo demonstração). Mistura ofertas boas e ruins de propósito.
 */
class GeradorDeOfertas(
    private val aleatorio: Random = Random.Default,
    private val apps: List<String> = listOf("Demo Lalamove", "Demo iFood", "Demo 99", "Demo Uber"),
    private val distancias: ProvedorDeDistancia = DistanciaEstimada(),
) {
    private var contador = 0

    fun proxima(perto: Ponto, agora: Long): Oferta {
        contador++
        val app = apps[aleatorio.nextInt(apps.size)]
        val coleta = deslocar(perto, kmMin = 0.3, kmMax = 3.0)
        val entrega = deslocar(coleta, kmMin = 1.5, kmMax = 8.0)
        val kmAteColeta = distancias.km(perto, coleta)
        val kmEntrega = distancias.km(coleta, entrega)
        // valor entre ~1 e ~4,5 reais por km da entrega, com mínimo de 7 reais
        val valor = max(7.0, kmEntrega * (1.0 + aleatorio.nextDouble() * 3.5)).let { Math.round(it * 2) / 2.0 }
        val comida = app.contains("iFood")
        return Oferta(
            app = app, valor = valor, kmAteColeta = kmAteColeta, kmEntrega = kmEntrega,
            enderecoColeta = "Coleta simulada $contador", enderecoEntrega = "Entrega simulada $contador",
            coleta = coleta, entrega = entrega, comida = comida,
            prazoEntrega = agora + ((kmAteColeta + kmEntrega) / 20.0 * 3600).toLong() + 25 * 60,
        )
    }

    private fun deslocar(origem: Ponto, kmMin: Double, kmMax: Double): Ponto {
        val km = kmMin + aleatorio.nextDouble() * (kmMax - kmMin)
        val angulo = aleatorio.nextDouble() * 2 * Math.PI
        return moverKm(origem, km, angulo)
    }
}

/** Move um ponto [km] na direção [angulo] (radianos, 0 = leste). */
fun moverKm(origem: Ponto, km: Double, angulo: Double): Ponto {
    val dLat = km * sin(angulo) / 111.32
    val dLng = km * cos(angulo) / (111.32 * cos(Math.toRadians(origem.lat)))
    return Ponto(origem.lat + dLat, origem.lng + dLng)
}

/** Um passo do carro simulado em direção ao destino. Chega exatamente no destino se estiver perto. */
fun passoEmDirecao(de: Ponto, para: Ponto, kmPorPasso: Double): Ponto {
    val falta = linhaRetaKm(de, para)
    if (falta <= kmPorPasso) return para
    val angulo = atan2(
        para.lat - de.lat,
        (para.lng - de.lng) * cos(Math.toRadians(de.lat)),
    )
    return moverKm(de, kmPorPasso, angulo)
}
