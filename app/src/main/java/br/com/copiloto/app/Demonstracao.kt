package br.com.copiloto.app

import android.content.Context
import br.com.copiloto.core.GeradorDeOfertas
import br.com.copiloto.core.Ponto
import br.com.copiloto.core.passoEmDirecao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Modo demonstração: um "carro" simulado anda até a próxima parada (50 m a cada 2 s)
 * e uma oferta falsa chega a cada ~40 s. Tudo passa pelo fluxo real do [Turno]:
 * voz, "aceitei", organizador de rota, chegada, "coletado"/"entregue" e resumo.
 */
object Demonstracao {
    /** Centro de São Bernardo do Campo, usado se o GPS ainda não tiver posição. */
    val ORIGEM_PADRAO = Ponto(-23.6914, -46.5646)

    private const val PASSO_MS = 2_000L
    private const val KM_POR_PASSO = 0.05
    private const val SEGUNDOS_ENTRE_OFERTAS = 40

    private var job: Job? = null

    fun iniciar(context: Context, inicio: Ponto?) {
        parar()
        val app = context.applicationContext
        val gerador = GeradorDeOfertas()
        job = CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            var pos = inicio ?: ORIGEM_PADRAO
            Turno.atualizarPosicao(pos)
            var proximaOferta = agora() + 12 // primeira oferta logo no começo
            while (isActive) {
                delay(PASSO_MS)
                val e = Turno.estado.value
                // anda até a próxima parada; espera parado enquanto o entregador não confirma
                val alvo = e.rota.proximaParada?.ponto
                if (alvo != null && e.avisoDeChegada == null) {
                    pos = passoEmDirecao(pos, alvo, KM_POR_PASSO)
                    Turno.atualizarPosicao(pos)
                }
                if (agora() >= proximaOferta) {
                    proximaOferta = agora() + SEGUNDOS_ENTRE_OFERTAS
                    Turno.novaOferta(app, gerador.proxima(pos, agora()))
                }
            }
        }
    }

    fun parar() {
        job?.cancel()
        job = null
    }

    private fun agora() = System.currentTimeMillis() / 1000
}
