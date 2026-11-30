package br.com.copiloto.core

/** Um ponto no mapa (graus decimais). */
data class Ponto(val lat: Double, val lng: Double)

enum class TipoParada { COLETA, ENTREGA }

/**
 * Oferta lida da tela de um app de entrega.
 * Coordenadas podem faltar (endereço não geocodificado); nesse caso o motor
 * usa só os km informados pelo app ("modo simples").
 */
data class Oferta(
    val app: String,                 // nome ou pacote do app de origem
    val valor: Double,               // em reais
    val kmAteColeta: Double? = null, // como o app mostra
    val kmEntrega: Double? = null,   // como o app mostra
    val enderecoColeta: String? = null,
    val enderecoEntrega: String? = null,
    val coleta: Ponto? = null,
    val entrega: Ponto? = null,
    val comida: Boolean = false,
    val prazoEntrega: Long? = null,  // instante (epoch, segundos)
    val prontoEm: Long? = null,      // quando o pedido fica pronto na coleta
    val localColeta: String? = null, // "Bairro, Cidade" (do GPS/endereço)
    val localEntrega: String? = null,
) {
    /** Km que o app de entrega mostrou (até a coleta + entrega). */
    val kmDaTela: Double? get() =
        if (kmAteColeta == null && kmEntrega == null) null else (kmAteColeta ?: 0.0) + (kmEntrega ?: 0.0)

    val temCoordenadas: Boolean get() = coleta != null && entrega != null
}

/** Pedido já aceito pelo entregador. */
data class Pedido(
    val id: String,
    val app: String,
    val valor: Double,
    val coleta: Ponto,
    val entrega: Ponto,
    val enderecoColeta: String? = null,
    val enderecoEntrega: String? = null,
    val comida: Boolean = false,
    val prazoEntrega: Long? = null,
    val prontoEm: Long? = null,
    val coletado: Boolean = false,
    val coletadoEm: Long? = null,
    val localColeta: String? = null,
    val localEntrega: String? = null,
)

data class Parada(
    val pedidoId: String,
    val tipo: TipoParada,
    val ponto: Ponto,
    val app: String,
    val endereco: String? = null,
    val local: String? = null,      // "Bairro, Cidade"
)

data class Rota(
    val paradas: List<Parada>,
    val chegadas: List<Long>,     // instante previsto de chegada em cada parada
    val kmTotal: Double,
    val segundosTotal: Long,
    val atrasoSegundos: Long,     // soma dos atrasos em relação aos prazos
    val excessoComidaSegundos: Long,
    val custo: Double,            // em reais (tempo + km + penalidades)
) {
    val proximaParada: Parada? get() = paradas.firstOrNull()

    companion object {
        fun vazia() = Rota(emptyList(), emptyList(), 0.0, 0, 0, 0, 0.0)
    }
}

fun Oferta.comoPedido(id: String): Pedido? {
    val c = coleta ?: return null
    val e = entrega ?: return null
    return Pedido(
        id = id, app = app, valor = valor, coleta = c, entrega = e,
        enderecoColeta = enderecoColeta, enderecoEntrega = enderecoEntrega,
        comida = comida, prazoEntrega = prazoEntrega, prontoEm = prontoEm,
        localColeta = localColeta, localEntrega = localEntrega,
    )
}
