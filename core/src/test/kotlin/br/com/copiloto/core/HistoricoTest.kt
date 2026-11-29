package br.com.copiloto.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoricoTest {
    @Test
    fun resumoDoDia() {
        val entregas = listOf(
            EntregaFeita(1, "iFood", 12.0), EntregaFeita(2, "Lalamove", 18.0), EntregaFeita(3, "iFood", 10.0),
        )
        val ofertas = listOf(
            RegistroDeOferta(1, "iFood", 12.0, Decisao.SUGERIR, 4.0, 3.0, 10.2, "", aceita = true),
            RegistroDeOferta(2, "99", 6.0, Decisao.RECUSAR, 0.5, 12.0, -1.2, "Só 0,50 reais por quilômetro."),
            RegistroDeOferta(3, "99", 9.0, Decisao.RECUSAR, 1.8, 5.0, 6.0, "Só 1,80 reais por quilômetro."),
        )
        val r = Historico.resumir(entregas, ofertas, kmRodados = 20.0, segundosOnline = 2 * 3600, custoPorKm = 0.6)
        assertEquals(40.0, r.ganhoTotal, 0.001)
        assertEquals(22.0, r.ganhoPorApp.getValue("iFood"), 0.001)
        assertEquals(2, r.entregasPorApp.getValue("iFood"))
        assertEquals(2.0, r.ganhoPorKm, 0.001)
        assertEquals(20.0, r.ganhoPorHora, 0.001)
        assertEquals(28.0, r.lucroEstimado, 0.001)
        assertEquals(3, r.ofertasVistas)
        assertEquals(1, r.ofertasAceitas)
        assertEquals(1, r.recusadasComPrejuizo)
        assertTrue(Historico.frase(r), Historico.frase(r).startsWith("Hoje: 40,00 reais em 3 entregas"))
    }

    @Test
    fun hodometroIgnoraTremidaESaltoDeGps() {
        val h = Hodometro()
        val o = Ponto(-23.70, -46.55)
        h.registrar(o, 0)
        h.registrar(Ponto(o.lat + 0.00005, o.lng), 5)        // ~5 m: tremida, ignora
        h.registrar(Ponto(o.lat + 0.009, o.lng), 120)        // 1 km em 2 min: conta
        h.registrar(Ponto(o.lat + 0.5, o.lng), 125)          // 54 km em 5 s: salto, ignora
        h.registrar(Ponto(o.lat + 0.018, o.lng), 240)        // longe do ponto do salto: ignora também e se recupera no próximo
        assertTrue("km = ${h.km}", h.km in 0.95..1.05)
    }
}

class DistanciaPorMatrizTest {
    private val a = Ponto(-23.70, -46.55)
    private val b = Ponto(-23.71, -46.56)
    private val c = Ponto(-23.72, -46.57)

    @Test
    fun usaAMatrizEUmaChamadaSoParaTodosOsPares() {
        var chamadas = 0
        val d = DistanciaPorMatriz(buscar = { pts ->
            chamadas++
            Matriz(pts, pts.map { p -> pts.map { q -> if (p == q) 0.0 else 9.9 } }, pts.map { p -> pts.map { q -> if (p == q) 0L else 600L } })
        })
        d.preparar(listOf(a, b, c))
        d.preparar(listOf(c, b, a)) // tudo em cache: não chama de novo
        assertEquals(1, chamadas)
        assertEquals(9.9, d.km(a, c), 0.001)
        assertEquals(600L, d.segundos(c, b))
    }

    @Test
    fun semInternetCaiNaEstimativa() {
        val d = DistanciaPorMatriz(buscar = { null })
        d.preparar(listOf(a, b))
        assertEquals(DistanciaEstimada().km(a, b), d.km(a, b), 0.0001)
    }
}
