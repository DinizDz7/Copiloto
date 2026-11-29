package br.com.copiloto.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SimulacaoTest {
    private val sbc = Ponto(-23.6914, -46.5646)

    @Test
    fun ofertasGeradasFicamPertoETemCoordenadas() {
        val g = GeradorDeOfertas(Random(42))
        repeat(50) {
            val o = g.proxima(sbc, 0)
            assertTrue(o.temCoordenadas)
            assertTrue("coleta a ${linhaRetaKm(sbc, o.coleta!!)} km", linhaRetaKm(sbc, o.coleta!!) in 0.29..3.01)
            assertTrue(o.valor >= 7.0)
        }
    }

    @Test
    fun geraOfertasBoasERuins() {
        val g = GeradorDeOfertas(Random(7))
        val motor = MotorDeDecisao(RegrasDoDia(minimoPorKm = 2.0), DistanciaEstimada())
        val decisoes = (1..40).map { motor.avaliar(g.proxima(sbc, 0), EstadoAtual(sbc, 0)).decisao }
        assertTrue(decisoes.contains(Decisao.SUGERIR))
        assertTrue(decisoes.contains(Decisao.RECUSAR))
    }

    @Test
    fun carroSimuladoChegaNoDestino() {
        val destino = moverKm(sbc, 2.0, 1.0)
        var p = sbc
        var passos = 0
        while (p != destino && passos < 1000) { p = passoEmDirecao(p, destino, 0.05); passos++ }
        assertEquals(destino, p)
        assertTrue("passos = $passos", passos in 39..42) // 2 km / 50 m
    }
}
