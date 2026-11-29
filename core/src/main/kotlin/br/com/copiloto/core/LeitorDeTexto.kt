package br.com.copiloto.core

/**
 * Extrai valor, distâncias e endereços dos textos que o serviço de Acessibilidade leu da tela.
 *
 * Cada app mostra a oferta de um jeito. Este leitor genérico é o ponto de partida: depois de
 * capturar ~20 telas reais de um app (modo captura), crie um adaptador específico para ele.
 */
object LeitorDeTexto {
    private val regexValor = Regex("""R\$\s*(\d{1,3}(?:\.\d{3})*,\d{2}|\d+(?:[.,]\d{1,2})?)""")
    private val regexKm = Regex("""(\d+(?:[.,]\d+)?)\s*km\b""", RegexOption.IGNORE_CASE)
    private val regexMetros = Regex("""(\d+)\s*m\b""")
    private val prefixosEndereco = listOf(
        "rua ", "r. ", "av ", "av. ", "avenida ", "estrada ", "alameda ", "al. ", "praça ",
        "travessa ", "rodovia ", "rod. ", "largo ", "viela ",
    )

    data class Leitura(
        val valores: List<Double>,
        val distanciasKm: List<Double>,
        val enderecos: List<String>,
    )

    fun ler(textos: List<String>): Leitura {
        val valores = mutableListOf<Double>()
        val kms = mutableListOf<Double>()
        val enderecos = mutableListOf<String>()
        for (bruto in textos) {
            val t = bruto.trim()
            if (t.isEmpty()) continue
            regexValor.findAll(t).forEach { valores += numero(it.groupValues[1]) }
            regexKm.findAll(t).forEach { kms += numero(it.groupValues[1]) }
            if (!t.contains("km", ignoreCase = true)) {
                regexMetros.findAll(t).forEach { kms += it.groupValues[1].toDouble() / 1000.0 }
            }
            val minusculo = t.lowercase()
            if (prefixosEndereco.any { minusculo.startsWith(it) }) enderecos += t
        }
        return Leitura(valores, kms, enderecos)
    }

    /** "1.234,56" → 1234.56 ; "14,5" → 14.5 ; "14.5" → 14.5 */
    fun numero(s: String): Double {
        val limpo = if (s.contains(',')) s.replace(".", "").replace(',', '.') else s
        return limpo.toDouble()
    }

    /**
     * Palpite genérico: maior valor em R$ = valor da corrida; se houver 2 distâncias,
     * a primeira é até a coleta e a segunda é a entrega.
     */
    fun ofertaGenerica(app: String, textos: List<String>): Oferta? {
        val l = ler(textos)
        val valor = l.valores.maxOrNull() ?: return null
        if (l.distanciasKm.isEmpty()) return null
        val (ateColeta, entrega) = when (l.distanciasKm.size) {
            1 -> null to l.distanciasKm[0]
            else -> l.distanciasKm[0] to l.distanciasKm[1]
        }
        return Oferta(
            app = app, valor = valor, kmAteColeta = ateColeta, kmEntrega = entrega,
            enderecoColeta = l.enderecos.getOrNull(0), enderecoEntrega = l.enderecos.getOrNull(1),
        )
    }
}
