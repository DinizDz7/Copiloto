package br.com.copiloto.core

/**
 * Decide a ordem das paradas (coletas e entregas) que gasta menos tempo e km
 * sem estourar prazos.
 *
 * - Até [LIMITE_BUSCA_EXATA] paradas: testa todas as ordens válidas (coleta antes da
 *   entrega do mesmo pedido), cortando ramos que já ficaram mais caros que a melhor.
 *   Com 3 pedidos (6 paradas) são no máximo 90 ordens — milissegundos.
 * - Acima disso: insere cada pedido no melhor ponto da rota e depois tenta melhorias locais.
 */
class OrganizadorDeRota(
    private val distancias: ProvedorDeDistancia,
    private val regras: RegrasDoDia,
    private val penalidadePorMinutoDeAtraso: Double = 5.0,
) {
    companion object {
        const val LIMITE_BUSCA_EXATA = 8
    }

    fun melhorRota(origem: Ponto, agora: Long, pedidos: List<Pedido>): Rota {
        val paradas = paradasPendentes(pedidos)
        if (paradas.isEmpty()) return Rota.vazia()
        val porId = pedidos.associateBy { it.id }
        val ordem = if (paradas.size <= LIMITE_BUSCA_EXATA) {
            buscaExata(origem, agora, paradas, porId)
        } else {
            melhoriaLocal(origem, agora, insercao(origem, agora, pedidos, porId), porId)
        }
        return simular(origem, agora, ordem, porId)
    }

    /**
     * Só troca a próxima parada se a rota nova for pelo menos [ganhoMinimoSegundos] mais rápida
     * e o entregador ainda estiver longe (> [distanciaMinimaKm]) da parada atual.
     * Evita o app "mudar de ideia" toda hora.
     */
    fun deveTrocar(
        atual: Rota, nova: Rota, kmAteProximaAtual: Double,
        ganhoMinimoSegundos: Long = 180, distanciaMinimaKm: Double = 0.5,
    ): Boolean {
        if (atual.proximaParada == null) return true
        if (atual.proximaParada == nova.proximaParada) return true // só a ordem do resto mudou
        if (kmAteProximaAtual < distanciaMinimaKm) return false
        if (nova.atrasoSegundos < atual.atrasoSegundos) return true
        return atual.segundosTotal - nova.segundosTotal >= ganhoMinimoSegundos
    }

    // ---------------------------------------------------------------- simulação

    fun simular(origem: Ponto, agora: Long, ordem: List<Parada>, porId: Map<String, Pedido>): Rota {
        var t = agora
        var pos = origem
        var km = 0.0
        var atraso = 0L
        var excessoComida = 0L
        val chegadas = ArrayList<Long>(ordem.size)
        val coletadoEm = HashMap<String, Long>()
        porId.values.filter { it.coletado }.forEach { coletadoEm[it.id] = it.coletadoEm ?: agora }

        for (p in ordem) {
            km += distancias.km(pos, p.ponto)
            t += distancias.segundos(pos, p.ponto)
            chegadas += t
            val pedido = porId.getValue(p.pedidoId)
            when (p.tipo) {
                TipoParada.COLETA -> {
                    val pronto = pedido.prontoEm
                    if (pronto != null && pronto > t) t = pronto // espera o pedido ficar pronto
                    t += regras.tempoDeParadaSegundos
                    coletadoEm[p.pedidoId] = t
                }
                TipoParada.ENTREGA -> {
                    pedido.prazoEntrega?.let { prazo -> if (t > prazo) atraso += t - prazo }
                    if (pedido.comida) {
                        val noCarro = t - (coletadoEm[p.pedidoId] ?: agora)
                        if (noCarro > regras.tempoMaxComidaSegundos) {
                            excessoComida += noCarro - regras.tempoMaxComidaSegundos
                        }
                    }
                    t += regras.tempoDeParadaSegundos
                }
            }
            pos = p.ponto
        }
        val segundos = t - agora
        val custo = segundos / 60.0 * regras.valorDoMinuto +
            km * regras.custoPorKm +
            (atraso + excessoComida) / 60.0 * penalidadePorMinutoDeAtraso
        return Rota(ordem, chegadas, km, segundos, atraso, excessoComida, custo)
    }

    // ---------------------------------------------------------------- busca exata

    private fun buscaExata(
        origem: Ponto, agora: Long, paradas: List<Parada>, porId: Map<String, Pedido>,
    ): List<Parada> {
        var melhor: List<Parada> = emptyList()
        var melhorCusto = Double.MAX_VALUE
        val usada = BooleanArray(paradas.size)
        val atual = ArrayList<Parada>(paradas.size)
        val coletasFeitas = HashSet<String>()

        fun podeVisitar(p: Parada): Boolean =
            p.tipo == TipoParada.COLETA ||
                porId.getValue(p.pedidoId).coletado ||
                p.pedidoId in coletasFeitas

        fun dfs() {
            if (atual.size == paradas.size) {
                val c = simular(origem, agora, atual, porId).custo
                if (c < melhorCusto) { melhorCusto = c; melhor = atual.toList() }
                return
            }
            // poda: se o caminho parcial já custa mais que a melhor rota completa, desiste
            if (atual.isNotEmpty() && simular(origem, agora, atual, porId).custo >= melhorCusto) return
            for (i in paradas.indices) {
                if (usada[i] || !podeVisitar(paradas[i])) continue
                val p = paradas[i]
                usada[i] = true; atual += p
                if (p.tipo == TipoParada.COLETA) coletasFeitas += p.pedidoId
                dfs()
                if (p.tipo == TipoParada.COLETA) coletasFeitas -= p.pedidoId
                atual.removeAt(atual.lastIndex); usada[i] = false
            }
        }
        dfs()
        return melhor
    }

    // ---------------------------------------------------------------- heurística (muitos pedidos)

    private fun insercao(
        origem: Ponto, agora: Long, pedidos: List<Pedido>, porId: Map<String, Pedido>,
    ): List<Parada> {
        var rota = mutableListOf<Parada>()
        // primeiro as entregas do que já está no carro
        pedidos.filter { it.coletado }.forEach { ped ->
            val e = entregaDe(ped)
            rota = melhorInsercaoUnica(origem, agora, rota, e, porId)
        }
        // depois cada pedido novo como par (coleta, entrega)
        pedidos.filter { !it.coletado }.forEach { ped ->
            val c = coletaDe(ped)
            val e = entregaDe(ped)
            var melhor: MutableList<Parada> = rota
            var melhorCusto = Double.MAX_VALUE
            for (i in 0..rota.size) {
                for (j in i + 1..rota.size + 1) {
                    val tentativa = rota.toMutableList()
                    tentativa.add(i, c)
                    tentativa.add(j, e)
                    val custo = simular(origem, agora, tentativa, porId).custo
                    if (custo < melhorCusto) { melhorCusto = custo; melhor = tentativa }
                }
            }
            rota = melhor
        }
        return rota
    }

    private fun melhorInsercaoUnica(
        origem: Ponto, agora: Long, rota: MutableList<Parada>, p: Parada, porId: Map<String, Pedido>,
    ): MutableList<Parada> {
        var melhor = rota
        var melhorCusto = Double.MAX_VALUE
        for (i in 0..rota.size) {
            val tentativa = rota.toMutableList().also { it.add(i, p) }
            val custo = simular(origem, agora, tentativa, porId).custo
            if (custo < melhorCusto) { melhorCusto = custo; melhor = tentativa }
        }
        return melhor
    }

    /** Move uma parada de cada vez para outra posição enquanto isso melhorar o custo. */
    private fun melhoriaLocal(
        origem: Ponto, agora: Long, inicial: List<Parada>, porId: Map<String, Pedido>,
    ): List<Parada> {
        var rota = inicial
        var custo = simular(origem, agora, rota, porId).custo
        var melhorou = true
        while (melhorou) {
            melhorou = false
            for (i in rota.indices) for (j in rota.indices) {
                if (i == j) continue
                val tentativa = rota.toMutableList()
                val p = tentativa.removeAt(i)
                tentativa.add(j, p)
                if (!ordemValida(tentativa, porId)) continue
                val c = simular(origem, agora, tentativa, porId).custo
                if (c < custo - 1e-9) { rota = tentativa; custo = c; melhorou = true }
            }
        }
        return rota
    }

    fun ordemValida(ordem: List<Parada>, porId: Map<String, Pedido>): Boolean {
        val coletados = porId.values.filter { it.coletado }.map { it.id }.toMutableSet()
        for (p in ordem) {
            if (p.tipo == TipoParada.COLETA) coletados += p.pedidoId
            else if (p.pedidoId !in coletados) return false
        }
        return true
    }

    // ---------------------------------------------------------------- utilitários

    private fun coletaDe(p: Pedido) = Parada(p.id, TipoParada.COLETA, p.coleta, p.app, p.enderecoColeta, p.localColeta)
    private fun entregaDe(p: Pedido) = Parada(p.id, TipoParada.ENTREGA, p.entrega, p.app, p.enderecoEntrega, p.localEntrega)

    private fun paradasPendentes(pedidos: List<Pedido>): List<Parada> =
        pedidos.flatMap { p -> if (p.coletado) listOf(entregaDe(p)) else listOf(coletaDe(p), entregaDe(p)) }
}
