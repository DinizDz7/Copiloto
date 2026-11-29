package br.com.copiloto.app.servicos

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import br.com.copiloto.app.Capturas
import br.com.copiloto.app.Configuracao
import br.com.copiloto.app.Turno
import br.com.copiloto.app.adaptadores.Adaptadores

/**
 * Lê o texto da tela dos apps de entrega escolhidos. NÃO clica nem digita nada:
 * só lê, passa para o adaptador do app e entrega a oferta ao [Turno].
 */
class LeitorDeTelaService : AccessibilityService() {
    private lateinit var config: Configuracao
    private var ultimaAssinatura = 0
    private var ultimoEvento = 0L

    override fun onServiceConnected() {
        config = Configuracao(this)
        Turno.iniciar(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pacote = event?.packageName?.toString() ?: return
        if (pacote == packageName || pacote !in config.pacotesMonitorados) return

        // telas mudam muitas vezes por segundo; lê no máximo a cada 400 ms
        val agora = System.currentTimeMillis()
        if (agora - ultimoEvento < 400) return
        ultimoEvento = agora

        val raiz = rootInActiveWindow ?: return
        val textos = ArrayList<String>()
        val ids = ArrayList<String>()
        coletar(raiz, textos, ids, profundidade = 0)
        if (textos.isEmpty()) return

        // mesma tela de antes? ignora
        val assinatura = textos.hashCode()
        if (assinatura == ultimaAssinatura) return
        ultimaAssinatura = assinatura

        if (config.modoCaptura) Capturas.gravar(this, pacote, textos, ids)

        val nome = config.nomeDoApp(pacote)
        val oferta = Adaptadores.para(pacote).lerOferta(nome, textos) ?: return
        Turno.novaOferta(this, oferta)
    }

    private fun coletar(no: AccessibilityNodeInfo, textos: MutableList<String>, ids: MutableList<String>, profundidade: Int) {
        if (profundidade > 40) return
        no.text?.toString()?.takeIf { it.isNotBlank() }?.let {
            textos += it
            ids += no.viewIdResourceName ?: ""
        }
        if (no.text.isNullOrBlank()) {
            no.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let {
                textos += it
                ids += no.viewIdResourceName ?: ""
            }
        }
        for (i in 0 until no.childCount) {
            val filho = no.getChild(i) ?: continue
            coletar(filho, textos, ids, profundidade + 1)
        }
    }

    override fun onInterrupt() {}
}
