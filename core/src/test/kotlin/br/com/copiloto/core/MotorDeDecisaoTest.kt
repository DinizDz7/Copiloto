package br.com.copiloto.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotorDeDecisaoTest {
    private val km = 0.009
    private val origem = Ponto(-23.70, -46.55)
    private fun norte(k: Double) = Ponto(origem.lat + k * km, origem.lng)
    private fun sul(k: Double) = Ponto(origem.lat - k * km, origem.lng)
    private val agora = 1_800_000_000L

    private val regras = RegrasDoDia(minimoPorKm = 2.0, custoPorKm = 0.60)
    private val motor = MotorDeDecisao(regras, DistanciaEstimada())

    // Entregador com pedido A no carro, indo entregar 4 km ao norte.
    private val pedidoA = Pedido("A", "iFood", 12.0, origem, norte(4.0), coletado = true, coletadoEm = agora)
    private val estado = EstadoAtual(origem, agora, listOf(pedidoA))

    @Test
    fun ofertaNoCaminhoESugerida() {
        val oferta = Oferta("Lalamove", 18.0, coleta = norte(1.0), entrega = norte(5.0))
        val a = motor.avaliar(oferta, estado)
        assertEquals(a.motivos.toString(), Decisao.SUGERIR, a.decisao)
        assertTrue("ganho/km = ${a.ganhoPorKm}", a.ganhoPorKm > 5.0)
        // a rota sugerida pega B antes de entregar A
        assertEquals("oferta", a.rotaComOferta!!.proximaParada!!.pedidoId)
    }

    @Test
    fun ofertaNoSentidoContrarioERecusada() {
        val oferta = Oferta("iFood", 12.0, coleta = sul(4.0), entrega = sul(6.0))
        val a = motor.avaliar(oferta, estado)
        assertEquals(Decisao.RECUSAR, a.decisao)
        assertTrue(a.motivos.toString(), a.motivos.any { it.contains("por quilômetro") || it.contains("Atrasaria") })
    }

    @Test
    fun entregaEmZonaProibidaERecusada() {
        val proibida = Regiao("Zona X", norte(5.0), 0.5)
        val m = MotorDeDecisao(regras.copy(zonasProibidas = listOf(proibida)), DistanciaEstimada())
        val a = m.avaliar(Oferta("99", 25.0, coleta = norte(1.0), entrega = norte(5.0)), estado)
        assertEquals(Decisao.RECUSAR, a.decisao)
        assertTrue(a.motivos.first().contains("zona proibida"))
    }

    @Test
    fun limiteDePedidosSimultaneos() {
        val cheio = estado.copy(pedidosAtivos = listOf(pedidoA, pedidoA.copy(id = "A2")))
        val a = motor.avaliar(Oferta("Lalamove", 18.0, coleta = norte(1.0), entrega = norte(5.0)), cheio)
        assertEquals(Decisao.RECUSAR, a.decisao)
    }

    @Test
    fun modoSimplesUsaOsKmDaTela() {
        val boa = motor.avaliar(Oferta("iFood", 15.0, kmAteColeta = 1.0, kmEntrega = 4.0), estado)
        assertEquals(Decisao.SUGERIR, boa.decisao)
        assertTrue(boa.modoSimples)
        val ruim = motor.avaliar(Oferta("iFood", 8.0, kmAteColeta = 3.0, kmEntrega = 5.0), estado)
        assertEquals(Decisao.RECUSAR, ruim.decisao)
    }

    @Test
    fun fraseParaVoz() {
        val a = motor.avaliar(Oferta("Lalamove", 18.0, coleta = norte(1.0), entrega = norte(5.0)), estado)
        assertTrue(a.frase(), a.frase().startsWith("Vale a pena. Lalamove, 18,00 reais"))
    }
}
