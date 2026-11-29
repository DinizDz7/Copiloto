package br.com.copiloto.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LeitorDeTextoTest {
    @Test
    fun leValorDistanciasEEnderecos() {
        val textos = listOf(
            "Nova entrega", "R$ 14,50", "Coleta a 800 m", "Entrega: 3,2 km",
            "Rua Marechal Deodoro, 1200", "Av. Kennedy, 500", "Aceitar", "15 min",
        )
        val l = LeitorDeTexto.ler(textos)
        assertEquals(listOf(14.5), l.valores)
        assertEquals(listOf(0.8, 3.2), l.distanciasKm)
        assertEquals(listOf("Rua Marechal Deodoro, 1200", "Av. Kennedy, 500"), l.enderecos)
    }

    @Test
    fun ofertaGenerica() {
        val o = LeitorDeTexto.ofertaGenerica("iFood", listOf("R$ 1.234,56", "2 km", "5,5 km"))!!
        assertEquals(1234.56, o.valor, 0.001)
        assertEquals(2.0, o.kmAteColeta!!, 0.001)
        assertEquals(5.5, o.kmEntrega!!, 0.001)
    }

    @Test
    fun semValorNaoEOferta() {
        assertNull(LeitorDeTexto.ofertaGenerica("iFood", listOf("Você está online", "3 km")))
    }
}
