package br.com.copiloto.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1 km ao norte ≈ 0,009 grau de latitude. Pontos em linha reta para o resultado ser óbvio. */
private const val KM = 0.009
private val ORIGEM = Ponto(-23.70, -46.55)
private fun norte(km: Double) = Ponto(ORIGEM.lat + km * KM, ORIGEM.lng)

class OrganizadorDeRotaTest {
    private val agora = 1_800_000_000L
    private val regras = RegrasDoDia()
    private val organizador = OrganizadorDeRota(DistanciaEstimada(), regras)

    @Test
    fun coletaNoCaminhoVemAntesDaEntregaAtual() {
        // A já está no carro, entrega a 4 km. B: coleta a 1 km, entrega a 7 km (mesmo sentido).
        val a = Pedido("A", "iFood", 12.0, coleta = ORIGEM, entrega = norte(4.0), coletado = true, coletadoEm = agora)
        val b = Pedido("B", "Lalamove", 18.0, coleta = norte(1.0), entrega = norte(7.0))
        val rota = organizador.melhorRota(ORIGEM, agora, listOf(a, b))
        assertEquals(
            listOf("B" to TipoParada.COLETA, "A" to TipoParada.ENTREGA, "B" to TipoParada.ENTREGA),
            rota.paradas.map { it.pedidoId to it.tipo },
        )
    }

    @Test
    fun seAColetaNaoEstaProntaEntregaAComidaAntes() {
        // B só fica pronto em 15 min; esperar lá deixaria a comida de A tempo demais no carro.
        val a = Pedido(
            "A", "iFood", 12.0, coleta = ORIGEM, entrega = norte(4.0), comida = true,
            coletado = true, coletadoEm = agora - 10 * 60,
        )
        val b = Pedido("B", "Lalamove", 18.0, coleta = norte(1.0), entrega = norte(7.0), prontoEm = agora + 15 * 60)
        val rota = organizador.melhorRota(ORIGEM, agora, listOf(a, b))
        assertEquals("A", rota.proximaParada!!.pedidoId)
        assertEquals(TipoParada.ENTREGA, rota.proximaParada!!.tipo)
    }

    @Test
    fun coletaSempreAntesDaEntrega() {
        val pedidos = listOf(
            Pedido("A", "iFood", 10.0, norte(3.0), norte(0.5)),
            Pedido("B", "99", 10.0, norte(2.0), norte(5.0)),
            Pedido("C", "Uber", 10.0, norte(6.0), norte(1.0)),
        )
        val rota = organizador.melhorRota(ORIGEM, agora, pedidos)
        assertEquals(6, rota.paradas.size)
        assertTrue(organizador.ordemValida(rota.paradas, pedidos.associateBy { it.id }))
    }

    @Test
    fun heuristicaComMuitosPedidosGeraOrdemValidaEProxima() {
        val pedidos = (1..5).map { i ->
            Pedido("P$i", "iFood", 10.0, norte(i * 1.0), norte(i * 1.0 + 0.5))
        }
        val rota = organizador.melhorRota(ORIGEM, agora, pedidos) // 10 paradas: usa heurística
        assertEquals(10, rota.paradas.size)
        assertTrue(organizador.ordemValida(rota.paradas, pedidos.associateBy { it.id }))
        // tudo em linha: a ordem boa anda só para frente, ~5,5 km em linha reta × 1,35
        assertTrue("km total = ${rota.kmTotal}", rota.kmTotal < 5.5 * 1.35 + 0.5)
    }

    @Test
    fun naoTrocaAProximaParadaPorGanhoPequeno() {
        val a = Pedido("A", "iFood", 10.0, norte(1.0), norte(2.0))
        val b = Pedido("B", "iFood", 10.0, norte(1.1), norte(2.1))
        val atual = organizador.simular(ORIGEM, agora, listOf(
            Parada("A", TipoParada.COLETA, a.coleta, "iFood"), Parada("A", TipoParada.ENTREGA, a.entrega, "iFood"),
        ), mapOf("A" to a))
        val nova = organizador.melhorRota(ORIGEM, agora, listOf(b))
        // longe da parada atual, mas o ganho é pequeno → mantém
        assertTrue(!organizador.deveTrocar(atual, nova.copy(segundosTotal = atual.segundosTotal - 60), kmAteProximaAtual = 2.0))
        // ganho grande → troca
        assertTrue(organizador.deveTrocar(atual, nova.copy(segundosTotal = atual.segundosTotal - 600), kmAteProximaAtual = 2.0))
        // ganho grande, mas já está chegando → mantém
        assertTrue(!organizador.deveTrocar(atual, nova.copy(segundosTotal = atual.segundosTotal - 600), kmAteProximaAtual = 0.2))
    }
}
