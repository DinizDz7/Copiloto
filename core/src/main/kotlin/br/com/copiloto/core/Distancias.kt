package br.com.copiloto.core

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Fonte de distâncias e tempos entre dois pontos. Troque por uma API de rotas com trânsito. */
interface ProvedorDeDistancia {
    fun km(a: Ponto, b: Ponto): Double
    fun segundos(a: Ponto, b: Ponto): Long
}

/**
 * Estimativa sem internet: linha reta × fator viário, a uma velocidade média urbana.
 * Serve para o MVP e para testes; em produção use OpenRouteService ou Google Routes.
 */
class DistanciaEstimada(
    private val fatorViario: Double = 1.35,
    private val velocidadeMediaKmh: Double = 22.0,
) : ProvedorDeDistancia {
    override fun km(a: Ponto, b: Ponto): Double = linhaRetaKm(a, b) * fatorViario
    override fun segundos(a: Ponto, b: Ponto): Long =
        (km(a, b) / velocidadeMediaKmh * 3600.0).toLong()
}

fun linhaRetaKm(a: Ponto, b: Ponto): Double {
    val r = 6371.0
    val dLat = Math.toRadians(b.lat - a.lat)
    val dLng = Math.toRadians(b.lng - a.lng)
    val h = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLng / 2).pow(2)
    return 2 * r * asin(sqrt(h))
}

/** Resposta de uma API de matriz: km[i][j] e segundos[i][j] entre os pontos i e j (null = sem rota). */
class Matriz(val pontos: List<Ponto>, val km: List<List<Double?>>, val segundos: List<List<Long?>>)

/**
 * Distâncias por ruas reais vindas de uma API de matriz (ex.: OpenRouteService).
 *
 * Antes de organizar a rota, chame [preparar] com todos os pontos envolvidos: isso faz
 * UMA chamada à API para todos os pares. Pares que a API não trouxe (sem internet, limite
 * do plano grátis estourado) caem na [reserva], então o app nunca para de funcionar.
 *
 * [buscar] faz a chamada de rede (fica no app Android); retorna null se falhar.
 */
class DistanciaPorMatriz(
    private val buscar: (List<Ponto>) -> Matriz?,
    private val reserva: ProvedorDeDistancia = DistanciaEstimada(),
    private val maxPontosPorChamada: Int = 25,
) : ProvedorDeDistancia {
    private val km = HashMap<Pair<Ponto, Ponto>, Double>()
    private val seg = HashMap<Pair<Ponto, Ponto>, Long>()

    var chamadasFeitas = 0
        private set

    /** Busca os pares que ainda não estão em cache. Chamar fora da thread principal. */
    @Synchronized
    fun preparar(pontos: Collection<Ponto>) {
        val unicos = pontos.distinct().take(maxPontosPorChamada)
        if (unicos.size < 2) return
        val faltando = unicos.any { a -> unicos.any { b -> a != b && (a to b) !in km } }
        if (!faltando) return
        chamadasFeitas++
        val m = buscar(unicos) ?: return
        for (i in m.pontos.indices) for (j in m.pontos.indices) {
            if (i == j) continue
            val par = m.pontos[i] to m.pontos[j]
            m.km.getOrNull(i)?.getOrNull(j)?.let { km[par] = it }
            m.segundos.getOrNull(i)?.getOrNull(j)?.let { seg[par] = it }
        }
    }

    override fun km(a: Ponto, b: Ponto): Double =
        if (a == b) 0.0 else synchronized(this) { km[a to b] } ?: reserva.km(a, b)

    override fun segundos(a: Ponto, b: Ponto): Long =
        if (a == b) 0 else synchronized(this) { seg[a to b] } ?: reserva.segundos(a, b)

    /** Esvazia o cache (ex.: no começo de cada turno, para não crescer sem limite). */
    @Synchronized
    fun limpar() { km.clear(); seg.clear() }
}

/** Guarda em memória as distâncias já calculadas (útil quando o provedor é uma API paga). */
class DistanciaComCache(private val base: ProvedorDeDistancia) : ProvedorDeDistancia {
    private val cacheKm = HashMap<Pair<Ponto, Ponto>, Double>()
    private val cacheSeg = HashMap<Pair<Ponto, Ponto>, Long>()
    override fun km(a: Ponto, b: Ponto) = cacheKm.getOrPut(a to b) { base.km(a, b) }
    override fun segundos(a: Ponto, b: Ponto) = cacheSeg.getOrPut(a to b) { base.segundos(a, b) }
}
