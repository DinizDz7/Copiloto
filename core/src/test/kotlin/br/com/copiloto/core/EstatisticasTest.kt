package br.com.copiloto.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class EstatisticasTest {
    private val fuso = ZoneId.of("America/Sao_Paulo")
    private val hoje = LocalDate.of(2026, 11, 29) // um domingo
    private fun epoch(d: LocalDate, hora: Int = 12) = d.atTime(hora, 0).atZone(fuso).toEpochSecond()

    @Test
    fun intervalos() {
        val dia = Estatisticas.intervalo(TipoPeriodo.DIA, 0, hoje)
        assertEquals("Hoje", dia.rotulo)
        assertEquals(1, dia.dias.size)
        assertEquals("Ontem", Estatisticas.intervalo(TipoPeriodo.DIA, -1, hoje).rotulo)

        val semana = Estatisticas.intervalo(TipoPeriodo.SEMANA, 0, hoje)
        assertEquals(LocalDate.of(2026, 11, 23), semana.inicio) // segunda
        assertEquals(7, semana.dias.size)
        assertEquals("Semana passada", Estatisticas.intervalo(TipoPeriodo.SEMANA, -1, hoje).rotulo)

        val mes = Estatisticas.intervalo(TipoPeriodo.MES, 0, hoje)
        assertEquals("Novembro de 2026", mes.rotulo)
        assertEquals(30, mes.dias.size)
        assertEquals("Outubro de 2026", Estatisticas.intervalo(TipoPeriodo.MES, -1, hoje).rotulo)
        assertEquals("Dezembro de 2025", Estatisticas.intervalo(TipoPeriodo.MES, -11, hoje).rotulo)
    }

    @Test
    fun somaSoOQueEstaNoPeriodo() {
        val entregas = listOf(
            EntregaFeita(epoch(hoje), "iFood", 10.0),
            EntregaFeita(epoch(hoje.minusDays(1)), "99", 20.0),            // sábado, mesma semana
            EntregaFeita(epoch(hoje.minusDays(1), 23), "Lalamove", 30.0),  // 23h de sábado: ainda sábado
            EntregaFeita(epoch(hoje.minusDays(7)), "iFood", 99.0),         // semana passada
        )
        val km = mapOf("2026-11-29" to 10.0, "2026-11-28" to 20.0, "2026-11-22" to 50.0)
        val seg = mapOf("2026-11-29" to 3600L, "2026-11-28" to 7200L)

        val semana = Estatisticas.calcular(Estatisticas.intervalo(TipoPeriodo.SEMANA, 0, hoje), entregas, emptyList(), km, seg, 0.5, fuso)
        assertEquals(60.0, semana.resumo.ganhoTotal, 0.001)
        assertEquals(3, semana.resumo.entregas)
        assertEquals(30.0, semana.resumo.kmRodados, 0.001)
        assertEquals(3.0, semana.resumo.horasOnline, 0.001)
        assertEquals(2, semana.diasTrabalhados)
        assertEquals(LocalDate.of(2026, 11, 28), semana.melhorDia!!.data)
        assertEquals(50.0, semana.melhorDia!!.ganho, 0.001)
        assertEquals(7, semana.porDia.size)

        val dia = Estatisticas.calcular(Estatisticas.intervalo(TipoPeriodo.DIA, 0, hoje), entregas, emptyList(), km, seg, 0.5, fuso)
        assertEquals(10.0, dia.resumo.ganhoTotal, 0.001)

        val mes = Estatisticas.calcular(Estatisticas.intervalo(TipoPeriodo.MES, 0, hoje), entregas, emptyList(), km, seg, 0.5, fuso)
        assertEquals(159.0, mes.resumo.ganhoTotal, 0.001)
        assertTrue(mes.resumo.lucroEstimado < mes.resumo.ganhoTotal)
    }

    @Test
    fun fraseComBairros() {
        val av = Avaliacao(
            Oferta("iFood", 14.0, localColeta = "Rudge Ramos, São Bernardo do Campo", localEntrega = "Centro, Santo André"),
            Decisao.SUGERIR, emptyList(), kmExtras = 5.0, ganhoPorKm = 2.8,
        )
        assertTrue(av.frase(), av.frase().endsWith("Coleta em Rudge Ramos, entrega em Centro."))
    }
}
