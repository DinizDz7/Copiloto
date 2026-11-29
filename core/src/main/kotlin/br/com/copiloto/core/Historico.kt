package br.com.copiloto.core

/** Uma oferta que apareceu e o que o Copiloto achou dela. */
data class RegistroDeOferta(
    val quando: Long,          // epoch, segundos
    val app: String,
    val valor: Double,
    val decisao: Decisao,
    val ganhoPorKm: Double,
    val kmExtras: Double,
    val lucro: Double,         // valor − custo do km rodado a mais
    val motivo: String,
    val aceita: Boolean = false,
)

/** Uma entrega concluída. */
data class EntregaFeita(val quando: Long, val app: String, val valor: Double)

data class ResumoDoDia(
    val ganhoTotal: Double,
    val ganhoPorApp: Map<String, Double>,
    val entregasPorApp: Map<String, Int>,
    val entregas: Int,
    val kmRodados: Double,
    val horasOnline: Double,
    val ganhoPorKm: Double,        // 0 se ainda não rodou
    val ganhoPorHora: Double,      // 0 se ainda não ficou online
    val custoDoKmRodado: Double,
    val lucroEstimado: Double,     // ganho − custo do km rodado
    val ofertasVistas: Int,
    val ofertasSugeridas: Int,
    val ofertasAceitas: Int,
    val recusadasComPrejuizo: Int, // ofertas recusadas que dariam lucro negativo
)

object Historico {
    fun resumir(
        entregas: List<EntregaFeita>,
        ofertas: List<RegistroDeOferta>,
        kmRodados: Double,
        segundosOnline: Long,
        custoPorKm: Double,
    ): ResumoDoDia {
        val ganho = entregas.sumOf { it.valor }
        val horas = segundosOnline / 3600.0
        val custo = kmRodados * custoPorKm
        return ResumoDoDia(
            ganhoTotal = ganho,
            ganhoPorApp = entregas.groupBy { it.app }.mapValues { (_, l) -> l.sumOf { it.valor } },
            entregasPorApp = entregas.groupingBy { it.app }.eachCount(),
            entregas = entregas.size,
            kmRodados = kmRodados,
            horasOnline = horas,
            ganhoPorKm = if (kmRodados > 0.1) ganho / kmRodados else 0.0,
            ganhoPorHora = if (horas > 0.01) ganho / horas else 0.0,
            custoDoKmRodado = custo,
            lucroEstimado = ganho - custo,
            ofertasVistas = ofertas.size,
            ofertasSugeridas = ofertas.count { it.decisao == Decisao.SUGERIR },
            ofertasAceitas = ofertas.count { it.aceita },
            recusadasComPrejuizo = ofertas.count { it.decisao == Decisao.RECUSAR && it.lucro < 0 },
        )
    }

    /** Frase curta para a voz ("quanto fiz hoje?"). */
    fun frase(r: ResumoDoDia): String {
        val base = "Hoje: %.2f reais em %d entregas".format(java.util.Locale("pt", "BR"), r.ganhoTotal, r.entregas)
        val porKm = if (r.ganhoPorKm > 0) ", %.2f reais por quilômetro".format(java.util.Locale("pt", "BR"), r.ganhoPorKm) else ""
        val porHora = if (r.ganhoPorHora > 0) ", %.0f reais por hora".format(java.util.Locale("pt", "BR"), r.ganhoPorHora) else ""
        return "$base$porKm$porHora."
    }
}

/**
 * Soma os km rodados a partir das leituras do GPS, ignorando saltos impossíveis
 * (GPS "pulando" de lugar) e tremidas com o carro parado.
 */
class Hodometro(
    private val minimoKm: Double = 0.015,      // < 15 m = tremida do GPS
    private val velocidadeMaxKmh: Double = 130.0,
) {
    var km: Double = 0.0
        private set
    private var ultimo: Ponto? = null
    private var ultimoQuando: Long = 0

    /** [quando] em segundos. */
    fun registrar(p: Ponto, quando: Long) {
        val anterior = ultimo
        if (anterior == null) { ultimo = p; ultimoQuando = quando; return }
        val d = linhaRetaKm(anterior, p)
        if (d < minimoKm) return
        val horas = (quando - ultimoQuando).coerceAtLeast(1) / 3600.0
        if (d / horas <= velocidadeMaxKmh) km += d
        ultimo = p
        ultimoQuando = quando
    }

    fun restaurar(kmSalvo: Double) { km = kmSalvo }
}
