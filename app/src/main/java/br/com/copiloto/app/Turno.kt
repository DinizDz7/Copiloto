package br.com.copiloto.app

import android.content.Context
import br.com.copiloto.core.Avaliacao
import br.com.copiloto.core.Decisao
import br.com.copiloto.core.DistanciaEstimada
import br.com.copiloto.core.DistanciaPorMatriz
import br.com.copiloto.core.EntregaFeita
import br.com.copiloto.core.EstadoAtual
import br.com.copiloto.core.Estatisticas
import br.com.copiloto.core.EstatisticasDoPeriodo
import br.com.copiloto.core.TipoPeriodo
import br.com.copiloto.core.Historico
import br.com.copiloto.core.Hodometro
import br.com.copiloto.core.MotorDeDecisao
import br.com.copiloto.core.Oferta
import br.com.copiloto.core.OrganizadorDeRota
import br.com.copiloto.core.Parada
import br.com.copiloto.core.Pedido
import br.com.copiloto.core.Ponto
import br.com.copiloto.core.RegistroDeOferta
import br.com.copiloto.core.ResumoDoDia
import br.com.copiloto.core.Rota
import br.com.copiloto.core.TipoParada
import br.com.copiloto.core.comoPedido
import br.com.copiloto.core.linhaRetaKm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

data class EstadoTurno(
    val online: Boolean = false,
    val posicao: Ponto? = null,
    val pedidos: List<Pedido> = emptyList(),
    val rota: Rota = Rota.vazia(),
    val ultimaAvaliacao: Avaliacao? = null,
    val entregas: List<EntregaFeita> = emptyList(),
    val ofertas: List<RegistroDeOferta> = emptyList(),
    val kmRodados: Double = 0.0,
    val segundosOnlineAntes: Long = 0,   // turnos anteriores de hoje
    val onlineDesde: Long? = null,       // epoch, segundos
    val pausadoAte: Long? = null,        // epoch, segundos
    val avisoDeChegada: Parada? = null,
    val demonstracao: Boolean = false,  // turno de teste: nada é salvo
    // histórico dos dias anteriores (para as Estatísticas)
    val entregasAnteriores: List<EntregaFeita> = emptyList(),
    val ofertasAnteriores: List<RegistroDeOferta> = emptyList(),
    val kmPorDia: Map<String, Double> = emptyMap(),
    val segundosPorDia: Map<String, Long> = emptyMap(),
) {
    val ganhoDoDia: Double get() = entregas.sumOf { it.valor }
    val entregasFeitas: Int get() = entregas.size
    fun segundosOnline(agora: Long) = segundosOnlineAntes + (onlineDesde?.let { agora - it } ?: 0)
    fun pausado(agora: Long) = pausadoAte?.let { agora < it } ?: false
}

/**
 * Cérebro do turno: recebe ofertas do leitor de tela, avalia, guarda os pedidos aceitos,
 * mantém a rota organizada, registra o histórico e decide o que falar. Um só por processo.
 *
 * Todo trabalho pesado (geocodificação, API de rotas, organizador) roda em [escopo], que executa
 * uma tarefa por vez — assim nunca há duas reorganizações brigando pelo mesmo estado.
 */
@OptIn(ExperimentalCoroutinesApi::class)
object Turno {
    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val _estado = MutableStateFlow(EstadoTurno())
    val estado: StateFlow<EstadoTurno> = _estado

    private lateinit var appContext: Context
    private lateinit var config: Configuracao
    private lateinit var geocodificador: Geocodificador
    private lateinit var distancias: DistanciaPorMatriz
    private val hodometro = Hodometro()
    private var carregado = false

    /** Quem fala e ouve (o TurnoService liga isso quando o turno começa). */
    var falar: (String) -> Unit = {}
    var ouvirComando: () -> Unit = {}

    private var ultimaOfertaFalada: String? = null
    private var ultimaChegadaAvisada: Parada? = null
    private var ultimaReorganizacao = 0L

    private const val MINUTOS_DE_PAUSA = 40
    private val PT_BR = java.util.Locale("pt", "BR")

    @Synchronized
    fun iniciar(context: Context) {
        if (carregado) return
        appContext = context.applicationContext
        config = Configuracao(appContext)
        geocodificador = Geocodificador(appContext)
        distancias = DistanciaPorMatriz(
            buscar = { pontos -> OpenRouteService.matriz(config.chaveOrs, pontos) },
            reserva = DistanciaEstimada(),
        )
        PersistenciaDoTurno.carregar(appContext)?.let { s ->
            _estado.value = estadoDoArquivo(s)
            hodometro.restaurar(_estado.value.kmRodados)
        }
        carregado = true
        if (_estado.value.pedidos.isNotEmpty()) reorganizar(forcar = true, falarProxima = false)
    }

    private fun agora() = System.currentTimeMillis() / 1000
    private fun regras() = config.regras()

    /** Monta o estado a partir do arquivo. Se o arquivo é de outro dia, o dia salvo vira histórico. */
    private fun estadoDoArquivo(s: TurnoSalvo): EstadoTurno {
        val base = EstadoTurno(
            pedidos = s.pedidos, // pedidos em andamento sobrevivem à virada do dia
            entregasAnteriores = s.entregasAnteriores,
            ofertasAnteriores = s.ofertasAnteriores,
            kmPorDia = s.kmPorDia,
            segundosPorDia = s.segundosPorDia,
        )
        return if (s.dia == PersistenciaDoTurno.hoje()) {
            base.copy(entregas = s.entregas, ofertas = s.ofertas, kmRodados = s.kmRodados, segundosOnlineAntes = s.segundosOnline)
        } else {
            base.copy(
                entregasAnteriores = s.entregasAnteriores + s.entregas,
                ofertasAnteriores = s.ofertasAnteriores + s.ofertas,
                kmPorDia = s.kmPorDia + (s.dia to s.kmRodados),
                segundosPorDia = s.segundosPorDia + (s.dia to s.segundosOnline),
            )
        }
    }

    fun ficarOnline(online: Boolean) {
        val t = agora()
        _estado.update { e ->
            if (online) e.copy(online = true, onlineDesde = t, pausadoAte = null, ultimaAvaliacao = null)
            else e.copy(online = false, onlineDesde = null, segundosOnlineAntes = e.segundosOnline(t))
        }
        salvar()
        if (online) {
            if (::distancias.isInitialized) distancias.limpar() // cache novo a cada turno
            falar("Copiloto ligado. Bom trabalho.")
            if (_estado.value.pedidos.isNotEmpty()) anunciarProxima()
        }
    }

    // ------------------------------------------------------------ ofertas

    /** Chamado pelo leitor de tela quando uma tela parece uma oferta. */
    fun novaOferta(context: Context, oferta: Oferta) {
        iniciar(context)
        val e = _estado.value
        if (!e.online || e.pausado(agora())) return
        // a mesma tela gera vários eventos; só avalia uma vez
        val chave = "${oferta.app}|${oferta.valor}|${oferta.kmAteColeta}|${oferta.kmEntrega}"
        if (chave == ultimaOfertaFalada) return
        ultimaOfertaFalada = chave

        escopo.launch {
            val pos = _estado.value.posicao
            val comCoordenadas = oferta.copy(
                coleta = oferta.coleta ?: oferta.enderecoColeta?.let { geocodificador.localizar(it, pos) },
                entrega = oferta.entrega ?: oferta.enderecoEntrega?.let { geocodificador.localizar(it, pos) },
            )
                .let { o ->
                    o.copy(
                        localColeta = o.localColeta ?: o.coleta?.let { geocodificador.bairroECidade(it) },
                        localEntrega = o.localEntrega ?: o.entrega?.let { geocodificador.bairroECidade(it) },
                    )
                }
            val pedidos = _estado.value.pedidos
            prepararDistancias(pos, pedidos, listOfNotNull(comCoordenadas.coleta, comCoordenadas.entrega))

            val avaliacao = MotorDeDecisao(regras(), distancias).avaliar(
                comCoordenadas,
                EstadoAtual(pos ?: comCoordenadas.coleta ?: Ponto(0.0, 0.0), agora(), pedidos),
            )
            val registro = RegistroDeOferta(
                quando = agora(), app = oferta.app, valor = oferta.valor, decisao = avaliacao.decisao,
                ganhoPorKm = avaliacao.ganhoPorKm, kmExtras = avaliacao.kmExtras, lucro = avaliacao.lucro,
                motivo = avaliacao.motivos.firstOrNull() ?: "",
            )
            _estado.update { it.copy(ultimaAvaliacao = avaliacao, ofertas = it.ofertas + registro) }
            salvar()
            falar(avaliacao.frase())
            if (avaliacao.decisao == Decisao.SUGERIR) {
                falar("Se aceitar no app, diga: aceitei.")
                ouvirComando()
            }
        }
    }

    /** O entregador aceitou a última oferta no app de entrega (disse "aceitei" ou tocou no botão). */
    fun registrarAceite() {
        val av = _estado.value.ultimaAvaliacao ?: return falar("Não tenho oferta para registrar.")
        val pedido = av.oferta.comoPedido(UUID.randomUUID().toString())
        _estado.update { e ->
            // marca a oferta mais recente desse app/valor como aceita no histórico
            val i = e.ofertas.indexOfLast { it.app == av.oferta.app && it.valor == av.oferta.valor }
            val ofertas = if (i >= 0) e.ofertas.toMutableList().also { it[i] = it[i].copy(aceita = true) } else e.ofertas
            if (pedido == null) {
                // sem coordenadas: não entra na rota, mas o ganho conta
                e.copy(ultimaAvaliacao = null, ofertas = ofertas,
                    entregas = e.entregas + EntregaFeita(agora(), av.oferta.app, av.oferta.valor))
            } else {
                e.copy(pedidos = e.pedidos + pedido, ultimaAvaliacao = null, ofertas = ofertas)
            }
        }
        salvar()
        if (pedido == null) {
            falar("Registrado. Não consegui localizar os endereços, então siga a rota do próprio app.")
        } else {
            reorganizar(forcar = true)
        }
    }

    // ------------------------------------------------------------ paradas

    /**
     * Coletou ou entregou a próxima parada. Se [esperado] for informado (comando de voz),
     * só confirma se bater com o tipo da parada — "entregue" nunca confirma uma coleta.
     */
    fun confirmarParada(esperado: TipoParada? = null) {
        val proxima = _estado.value.rota.proximaParada ?: return falar("Você não tem paradas.")
        if (esperado != null && esperado != proxima.tipo) {
            return falar(
                if (proxima.tipo == TipoParada.COLETA) "A próxima parada é a coleta ${proxima.app}. Quando pegar, diga: coletado."
                else "A próxima parada é a entrega ${proxima.app}. Quando entregar, diga: entregue."
            )
        }
        _estado.update { e ->
            when (proxima.tipo) {
                TipoParada.COLETA -> e.copy(
                    pedidos = e.pedidos.map {
                        if (it.id == proxima.pedidoId) it.copy(coletado = true, coletadoEm = agora()) else it
                    },
                    avisoDeChegada = null,
                )
                TipoParada.ENTREGA -> {
                    val pedido = e.pedidos.firstOrNull { it.id == proxima.pedidoId } ?: return@update e
                    e.copy(
                        pedidos = e.pedidos - pedido,
                        entregas = e.entregas + EntregaFeita(agora(), pedido.app, pedido.valor),
                        avisoDeChegada = null,
                    )
                }
            }
        }
        salvar()
        falar(if (proxima.tipo == TipoParada.COLETA) "Coleta confirmada." else "Entrega confirmada.")
        reorganizar(forcar = true)
    }

    /** Recalcula a melhor ordem das paradas (em segundo plano) e fala a próxima se ela mudou. */
    fun reorganizar(forcar: Boolean = false, falarProxima: Boolean = true) {
        escopo.launch {
            val e = _estado.value
            if (e.pedidos.isEmpty()) {
                _estado.update { it.copy(rota = Rota.vazia()) }
                if (forcar && falarProxima) anunciarProxima(Rota.vazia())
                return@launch
            }
            val pos = e.posicao ?: e.pedidos.first().coleta
            prepararDistancias(pos, e.pedidos)
            val org = OrganizadorDeRota(distancias, regras())
            val nova = org.melhorRota(pos, agora(), e.pedidos)
            val atual = e.rota
            val kmAteProxima = atual.proximaParada?.let { linhaRetaKm(pos, it.ponto) } ?: 0.0
            if (!forcar && !org.deveTrocar(atual, nova, kmAteProxima)) return@launch
            val mudou = nova.proximaParada != atual.proximaParada
            _estado.update { it.copy(rota = nova) }
            if (falarProxima && (mudou || forcar)) anunciarProxima(nova)
        }
    }

    /** Uma chamada à API de rotas com todos os pontos que importam agora (se houver chave). */
    private fun prepararDistancias(pos: Ponto?, pedidos: List<Pedido>, extras: List<Ponto> = emptyList()) {
        if (config.chaveOrs.isBlank()) return
        val pontos = listOfNotNull(pos) + pedidos.flatMap { listOf(it.coleta, it.entrega) } + extras
        distancias.preparar(pontos)
    }

    fun anunciarProxima(rota: Rota = _estado.value.rota) {
        val p = rota.proximaParada ?: return falar("Sem paradas. Aguardando ofertas.")
        val tipo = if (p.tipo == TipoParada.COLETA) "coleta" else "entrega"
        val distancia = _estado.value.posicao?.let { linhaRetaKm(it, p.ponto) }
        val dist = distancia?.let { if (it < 1) "${(it * 1000).toInt()} metros" else "%.1f quilômetros".format(PT_BR, it) } ?: ""
        val depois = rota.paradas.getOrNull(1)?.let {
            " Depois, ${if (it.tipo == TipoParada.COLETA) "coleta" else "entrega"} ${it.app}."
        } ?: ""
        falar("Próxima parada: $tipo ${p.app}, $dist.$depois")
    }

    // ------------------------------------------------------------ GPS

    fun atualizarPosicao(p: Ponto) {
        hodometro.registrar(p, agora())
        _estado.update { it.copy(posicao = p, kmRodados = hodometro.km) }
        val proxima = _estado.value.rota.proximaParada
        // chegou? (cerca virtual de ~60 m)
        if (proxima != null && linhaRetaKm(p, proxima.ponto) < 0.06 && ultimaChegadaAvisada != proxima) {
            ultimaChegadaAvisada = proxima
            _estado.update { it.copy(avisoDeChegada = proxima) }
            val pergunta = if (proxima.tipo == TipoParada.COLETA) "coletado" else "entregue"
            falar("Chegou na ${if (proxima.tipo == TipoParada.COLETA) "coleta" else "entrega"} ${proxima.app}. Quando terminar, diga: $pergunta.")
            ouvirComando()
        }
        // a cada 2 minutos: confere se ainda é a melhor ordem e salva os km
        if (agora() - ultimaReorganizacao > 120) {
            ultimaReorganizacao = agora()
            if (proxima != null) reorganizar(forcar = false)
            salvar()
        }
    }

    // ------------------------------------------------------------ demonstração

    private var estadoReal: EstadoTurno? = null

    /** Começa um turno de teste do zero, guardando o dia real para voltar depois. */
    @Synchronized
    fun iniciarDemonstracao() {
        if (_estado.value.demonstracao) {
            _estado.value = EstadoTurno(demonstracao = true) // nova demonstração do zero
            return
        }
        estadoReal = _estado.value
        _estado.value = EstadoTurno(demonstracao = true)
        hodometro.restaurar(0.0)
    }

    /** Volta para o dia real (chamado ao começar um turno de verdade). */
    @Synchronized
    fun encerrarDemonstracao() {
        if (!_estado.value.demonstracao) return
        val real = estadoReal ?: PersistenciaDoTurno.carregar(appContext)?.let { estadoDoArquivo(it) } ?: EstadoTurno()
        _estado.value = real.copy(online = false, onlineDesde = null, posicao = null)
        hodometro.restaurar(real.kmRodados)
        estadoReal = null
    }

    // ------------------------------------------------------------ pausa e resumo

    fun pausar() {
        _estado.update { it.copy(pausadoAte = agora() + MINUTOS_DE_PAUSA * 60) }
        falar("Pausado por $MINUTOS_DE_PAUSA minutos. Não vou avisar ofertas. Lembre de ficar offline nos apps de entrega. Diga voltei para continuar.")
    }

    fun retomar() {
        _estado.update { it.copy(pausadoAte = null) }
        falar("De volta. Avisando ofertas de novo.")
    }

    /** Estatísticas de um período (dia/semana/mês), juntando o histórico com o dia de hoje. */
    fun estatisticas(tipo: TipoPeriodo, deslocamento: Int): EstatisticasDoPeriodo {
        val e = _estado.value
        val hoje = PersistenciaDoTurno.hoje()
        val custoKm = if (::config.isInitialized) config.custoPorKm else 0.6
        return Estatisticas.calcular(
            intervalo = Estatisticas.intervalo(tipo, deslocamento, LocalDate.now()),
            entregas = e.entregasAnteriores + e.entregas,
            ofertas = e.ofertasAnteriores + e.ofertas,
            kmPorDia = e.kmPorDia + (hoje to e.kmRodados),
            segundosPorDia = e.segundosPorDia + (hoje to e.segundosOnline(agora())),
            custoPorKm = custoKm,
        )
    }

    fun resumo(): ResumoDoDia {
        val e = _estado.value
        val custoKm = if (::config.isInitialized) config.custoPorKm else 0.6
        return Historico.resumir(e.entregas, e.ofertas, e.kmRodados, e.segundosOnline(agora()), custoKm)
    }

    // ------------------------------------------------------------ voz

    /** Interpreta o que o entregador falou. */
    fun comandoDeVoz(texto: String) {
        val t = texto.lowercase()
        when {
            listOf("aceitei", "aceito", "peguei a corrida", "peguei").any { t.contains(it) } -> registrarAceite()
            listOf("coletado", "coletei").any { t.contains(it) } -> confirmarParada(TipoParada.COLETA)
            listOf("entregue", "entreguei").any { t.contains(it) } -> confirmarParada(TipoParada.ENTREGA)
            listOf("almoç", "almoc", "pausa", "pausar", "intervalo").any { t.contains(it) } -> pausar()
            listOf("voltei", "continuar", "retomar").any { t.contains(it) } -> retomar()
            listOf("próxima", "proxima", "pra onde", "para onde").any { t.contains(it) } -> anunciarProxima()
            listOf("quanto", "ganhei", "fiz hoje", "resumo").any { t.contains(it) } -> falar(Historico.frase(resumo()))
            else -> falar("Não entendi. Diga aceitei, coletado, entregue, próxima, pausa, voltei ou quanto fiz.")
        }
    }

    /** Só para os testes de captura de tela (mostrar a tela de direção com uma rota pronta). */
    internal fun definirEstadoParaTeste(e: EstadoTurno) { _estado.value = e }

    // ------------------------------------------------------------ salvar

    private fun salvar() {
        if (!::appContext.isInitialized || _estado.value.demonstracao) return
        val e = _estado.value
        val copia = TurnoSalvo(
            dia = PersistenciaDoTurno.hoje(), pedidos = e.pedidos, entregas = e.entregas,
            ofertas = e.ofertas, kmRodados = e.kmRodados, segundosOnline = e.segundosOnline(agora()),
            entregasAnteriores = e.entregasAnteriores, ofertasAnteriores = e.ofertasAnteriores,
            kmPorDia = e.kmPorDia, segundosPorDia = e.segundosPorDia,
        )
        escopo.launch { PersistenciaDoTurno.salvar(appContext, copia) }
    }
}
