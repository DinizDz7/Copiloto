package br.com.copiloto.core

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class TipoPeriodo { DIA, SEMANA, MES }

/** Um intervalo de datas [inicio, fimExclusivo) com um nome para mostrar ("Hoje", "Semana passada", "Novembro de 2026"). */
data class Intervalo(val inicio: LocalDate, val fimExclusivo: LocalDate, val rotulo: String) {
    fun contem(d: LocalDate) = !d.isBefore(inicio) && d.isBefore(fimExclusivo)
    val dias: List<LocalDate> get() = generateSequence(inicio) { it.plusDays(1) }.takeWhile { it.isBefore(fimExclusivo) }.toList()
}

/** Um dia no gráfico: data, ganho e número de entregas. */
data class Dia(val data: LocalDate, val ganho: Double, val entregas: Int)

data class EstatisticasDoPeriodo(
    val intervalo: Intervalo,
    val resumo: ResumoDoDia,
    val porDia: List<Dia>,            // um item por dia do intervalo (para o gráfico)
    val melhorDia: Dia?,
    val diasTrabalhados: Int,
    val ofertas: List<RegistroDeOferta>,
)

object Estatisticas {
    private val PT_BR = Locale("pt", "BR")

    /**
     * [deslocamento] 0 = período atual, -1 = o anterior, -2 = o de antes...
     * Semana vai de segunda a domingo.
     */
    fun intervalo(tipo: TipoPeriodo, deslocamento: Int, hoje: LocalDate): Intervalo = when (tipo) {
        TipoPeriodo.DIA -> {
            val d = hoje.plusDays(deslocamento.toLong())
            val rotulo = when (deslocamento) {
                0 -> "Hoje"
                -1 -> "Ontem"
                else -> "${d.dayOfWeek.getDisplayName(TextStyle.FULL, PT_BR).replaceFirstChar { it.uppercase() }}, " +
                    "${d.dayOfMonth} de ${mes(d)}"
            }
            Intervalo(d, d.plusDays(1), rotulo)
        }
        TipoPeriodo.SEMANA -> {
            val segunda = hoje.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(deslocamento.toLong())
            val domingo = segunda.plusDays(6)
            val rotulo = when (deslocamento) {
                0 -> "Esta semana"
                -1 -> "Semana passada"
                else -> "${segunda.dayOfMonth}/${segunda.monthValue} a ${domingo.dayOfMonth}/${domingo.monthValue}"
            }
            Intervalo(segunda, segunda.plusDays(7), rotulo)
        }
        TipoPeriodo.MES -> {
            val primeiro = hoje.withDayOfMonth(1).plusMonths(deslocamento.toLong())
            val rotulo = "${mes(primeiro).replaceFirstChar { it.uppercase() }} de ${primeiro.year}"
            Intervalo(primeiro, primeiro.plusMonths(1), rotulo)
        }
    }

    /**
     * Junta o histórico de todos os dias num período.
     * [kmPorDia] e [segundosPorDia] usam a data "AAAA-MM-DD" como chave.
     */
    fun calcular(
        intervalo: Intervalo,
        entregas: List<EntregaFeita>,
        ofertas: List<RegistroDeOferta>,
        kmPorDia: Map<String, Double>,
        segundosPorDia: Map<String, Long>,
        custoPorKm: Double,
        fuso: ZoneId = ZoneId.systemDefault(),
    ): EstatisticasDoPeriodo {
        fun dia(epochSeg: Long) = Instant.ofEpochSecond(epochSeg).atZone(fuso).toLocalDate()
        val entregasNoPeriodo = entregas.filter { intervalo.contem(dia(it.quando)) }
        val ofertasNoPeriodo = ofertas.filter { intervalo.contem(dia(it.quando)) }
        val km = kmPorDia.filterKeys { k -> runCatching { intervalo.contem(LocalDate.parse(k)) }.getOrDefault(false) }.values.sum()
        val segundos = segundosPorDia.filterKeys { k -> runCatching { intervalo.contem(LocalDate.parse(k)) }.getOrDefault(false) }.values.sum()

        val porData = entregasNoPeriodo.groupBy { dia(it.quando) }
        val porDia = intervalo.dias.map { d ->
            val l = porData[d].orEmpty()
            Dia(d, l.sumOf { it.valor }, l.size)
        }
        return EstatisticasDoPeriodo(
            intervalo = intervalo,
            resumo = Historico.resumir(entregasNoPeriodo, ofertasNoPeriodo, km, segundos, custoPorKm),
            porDia = porDia,
            melhorDia = porDia.filter { it.ganho > 0 }.maxByOrNull { it.ganho },
            diasTrabalhados = porDia.count { it.entregas > 0 },
            ofertas = ofertasNoPeriodo,
        )
    }

    private fun mes(d: LocalDate) = d.month.getDisplayName(TextStyle.FULL, PT_BR)
}
