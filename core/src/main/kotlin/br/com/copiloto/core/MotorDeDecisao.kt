package br.com.copiloto.core

import kotlin.math.max
import kotlin.math.min

enum class Decisao { SUGERIR, RECUSAR }

data class Avaliacao(
    val oferta: Oferta,
    val decisao: Decisao,
    val motivos: List<String>,       // por que recusou (ou por que é boa)
    val nota: Double = 0.0,          // 0..100
    val kmExtras: Double = 0.0,
    val minutosExtras: Double = 0.0,
    val ganhoPorKm: Double = 0.0,
    val lucro: Double = 0.0,
    val lucroPorHora: Double = 0.0,
    val rotaComOferta: Rota? = null, // como ficaria a rota se aceitar
    val modoSimples: Boolean = false,// sem coordenadas: só os km informados pelo app
) {
    /** Frase curta para falar no fone. */
    fun frase(): String {
        val valor = reais(oferta.valor)
        val locais = listOfNotNull(
            oferta.localColeta?.let { "Coleta em ${it.substringBefore(",")}" },
            oferta.localEntrega?.let { "entrega em ${it.substringBefore(",")}" },
        ).joinToString(", ").let { if (it.isEmpty()) "" else " $it." }
        return if (decisao == Decisao.SUGERIR) {
            val rodar = if (kmExtras > 0) ", ${km(kmExtras)}" else ""
            "Vale a pena. ${oferta.app}, $valor$rodar, ${reais(ganhoPorKm)} por quilômetro.$locais"
        } else {
            "Não vale. ${oferta.app}, $valor. ${motivos.firstOrNull() ?: ""}"
        }
    }
}

/** O que está acontecendo agora com o entregador. */
data class EstadoAtual(
    val posicao: Ponto,
    val agora: Long,                         // epoch, segundos
    val pedidosAtivos: List<Pedido> = emptyList(),
)

/**
 * Decide se uma oferta deve ser sugerida. Só regras fixas definidas pelo entregador
 * (nada de decisão autônoma por IA), o que mantém o app dentro das regras da Google Play.
 */
class MotorDeDecisao(
    private val regras: RegrasDoDia,
    private val distancias: ProvedorDeDistancia,
    private val organizador: OrganizadorDeRota = OrganizadorDeRota(distancias, regras),
) {
    fun avaliar(oferta: Oferta, estado: EstadoAtual): Avaliacao {
        // ---------- Etapa 1: filtros eliminatórios
        val recusas = mutableListOf<String>()
        if (regras.appsAtivos.isNotEmpty() && oferta.app !in regras.appsAtivos) {
            recusas += "App fora da lista de hoje."
        }
        if (estado.pedidosAtivos.size >= regras.maxPedidosSimultaneos) {
            recusas += "Você já está com ${estado.pedidosAtivos.size} pedidos."
        }
        if (oferta.valor < regras.minimoPorCorrida) {
            recusas += "Abaixo do mínimo por corrida."
        }
        oferta.coleta?.let { c ->
            if (regras.regiaoColeta != null && !regras.regiaoColeta.contem(c)) recusas += "Coleta fora da sua região."
        }
        oferta.entrega?.let { e ->
            if (regras.regiaoEntrega != null && !regras.regiaoEntrega.contem(e)) recusas += "Entrega fora da sua região."
            regras.zonasProibidas.firstOrNull { it.contem(e) }?.let { recusas += "Entrega em zona proibida: ${it.nome}." }
        }
        if (recusas.isNotEmpty()) return Avaliacao(oferta, Decisao.RECUSAR, recusas)

        return if (oferta.temCoordenadas) avaliarComRota(oferta, estado) else avaliarSimples(oferta)
    }

    // ---------- Etapa 2 e 3 com coordenadas: usa o organizador para medir o desvio real
    private fun avaliarComRota(oferta: Oferta, estado: EstadoAtual): Avaliacao {
        val novo = oferta.comoPedido("oferta")!!
        val rotaAtual = organizador.melhorRota(estado.posicao, estado.agora, estado.pedidosAtivos)
        val rotaNova = organizador.melhorRota(estado.posicao, estado.agora, estado.pedidosAtivos + novo)

        val kmExtras = max(rotaNova.kmTotal - rotaAtual.kmTotal, 0.1)
        val minExtras = max((rotaNova.segundosTotal - rotaAtual.segundosTotal) / 60.0, 1.0)
        val ganhoPorKm = oferta.valor / kmExtras
        val lucro = oferta.valor - regras.custoPorKm * kmExtras
        val lucroPorHora = lucro / (minExtras / 60.0)

        val recusas = mutableListOf<String>()
        val atrasoNovo = rotaNova.atrasoSegundos + rotaNova.excessoComidaSegundos
        val atrasoAntes = rotaAtual.atrasoSegundos + rotaAtual.excessoComidaSegundos
        if (atrasoNovo - atrasoAntes > regras.toleranciaAtrasoSegundos) {
            recusas += "Atrasaria suas entregas em ${(atrasoNovo - atrasoAntes) / 60} minutos."
        }
        if (ganhoPorKm < regras.minimoPorKm) {
            recusas += "Só ${reais(ganhoPorKm)} por quilômetro."
        }
        if (regras.minimoPorHora > 0 && lucroPorHora < regras.minimoPorHora) {
            recusas += "Só ${reais(lucroPorHora)} por hora."
        }
        regras.fimDoTurno?.let { fim ->
            if (estado.agora + rotaNova.segundosTotal > fim) recusas += "Terminaria depois do fim do turno."
        }

        val kmDireto = distancias.km(novo.coleta, novo.entrega)
        val encaixe = (kmDireto / kmExtras).coerceIn(0.0, 1.0) // 1 = sem km vazio
        val zonaBoa = when {
            regras.zonasBoas.isEmpty() -> 0.5
            regras.zonasBoas.any { it.contem(novo.entrega) } -> 1.0
            else -> 0.0
        }
        val nota = nota(lucroPorHora, encaixe, zonaBoa, oferta.app)

        if (recusas.isEmpty() && nota < regras.notaMinima) recusas += "Nota baixa (${nota.toInt()})."

        return Avaliacao(
            oferta = oferta,
            decisao = if (recusas.isEmpty()) Decisao.SUGERIR else Decisao.RECUSAR,
            motivos = recusas.ifEmpty { listOf("Encaixe de ${(encaixe * 100).toInt()}% na sua rota.") },
            nota = nota, kmExtras = kmExtras, minutosExtras = minExtras,
            ganhoPorKm = ganhoPorKm, lucro = lucro, lucroPorHora = lucroPorHora,
            rotaComOferta = rotaNova,
        )
    }

    // ---------- Sem coordenadas: só o que o app mostrou na tela
    private fun avaliarSimples(oferta: Oferta): Avaliacao {
        val kmTotal = (oferta.kmAteColeta ?: 0.0) + (oferta.kmEntrega ?: 0.0)
        if (kmTotal <= 0.0) {
            return Avaliacao(oferta, Decisao.RECUSAR, listOf("Não consegui ler a distância."), modoSimples = true)
        }
        val ganhoPorKm = oferta.valor / kmTotal
        val lucro = oferta.valor - regras.custoPorKm * kmTotal
        val recusas = mutableListOf<String>()
        if (ganhoPorKm < regras.minimoPorKm) recusas += "Só ${reais(ganhoPorKm)} por quilômetro."
        return Avaliacao(
            oferta = oferta,
            decisao = if (recusas.isEmpty()) Decisao.SUGERIR else Decisao.RECUSAR,
            motivos = recusas.ifEmpty { listOf("Calculado só com os km da tela.") },
            kmExtras = kmTotal, ganhoPorKm = ganhoPorKm, lucro = lucro,
            nota = if (recusas.isEmpty()) 60.0 else 0.0, modoSimples = true,
        )
    }

    private fun nota(lucroPorHora: Double, encaixe: Double, zonaBoa: Double, app: String): Double {
        // lucro por hora vira 0..1: o dobro do mínimo (ou R$ 60/h se não houver mínimo) = 1
        val referencia = if (regras.minimoPorHora > 0) regras.minimoPorHora * 2 else 60.0
        val fatorLucro = min(max(lucroPorHora / referencia, 0.0), 1.0)
        val confiavel = regras.confiabilidadePorApp[app] ?: 0.8
        val p = regras.pesos
        return p.lucroPorHora * fatorLucro + p.encaixe * encaixe + p.zonaBoa * zonaBoa + p.confiabilidade * confiavel
    }
}

internal fun reais(v: Double): String = "%.2f reais".format(java.util.Locale("pt", "BR"), v)
internal fun km(v: Double): String = "%.1f quilômetros".format(java.util.Locale("pt", "BR"), v)
