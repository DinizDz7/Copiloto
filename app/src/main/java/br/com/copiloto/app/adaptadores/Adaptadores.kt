package br.com.copiloto.app.adaptadores

import br.com.copiloto.core.LeitorDeTexto
import br.com.copiloto.core.Oferta

/**
 * Transforma os textos de UMA tela de um app de entrega em uma [Oferta].
 * Retorna null quando a tela não é uma oferta (mapa, menu, pedido em andamento...).
 */
interface AdaptadorDeApp {
    fun lerOferta(nomeDoApp: String, textos: List<String>): Oferta?
}

/**
 * Palpite genérico que funciona razoavelmente em muitas telas:
 * maior valor em R$ = valor; 1ª distância = até a coleta; 2ª = entrega.
 *
 * Exige uma palavra de "oferta" na tela para não confundir com outras telas.
 */
class AdaptadorGenerico(
    private val palavrasDeOferta: List<String> = listOf("aceitar", "aceite", "nova corrida", "novo pedido", "nova entrega"),
) : AdaptadorDeApp {
    override fun lerOferta(nomeDoApp: String, textos: List<String>): Oferta? {
        val pareceOferta = textos.any { t -> palavrasDeOferta.any { t.contains(it, ignoreCase = true) } }
        if (!pareceOferta) return null
        return LeitorDeTexto.ofertaGenerica(nomeDoApp, textos)
    }
}

/**
 * Registro de adaptadores por pacote. Depois de capturar as telas de um app,
 * crie um adaptador específico (ex.: AdaptadorLalamove) e registre aqui:
 *
 *     "pacote.do.app" to AdaptadorLalamove()
 */
object Adaptadores {
    private val especificos: Map<String, AdaptadorDeApp> = mapOf(
        // "pacote.do.app" to AdaptadorEspecifico(),
    )
    private val generico = AdaptadorGenerico()

    fun para(pacote: String): AdaptadorDeApp = especificos[pacote] ?: generico
}
