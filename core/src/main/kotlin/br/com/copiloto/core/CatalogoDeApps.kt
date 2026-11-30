package br.com.copiloto.core

/**
 * Decide quais apps instalados são apps de ENTREGADOR (os que o Copiloto deve oferecer),
 * deixando de fora apps de cliente/passageiro da mesma marca (ex.: iFood de pedir comida).
 */
object CatalogoDeApps {
    /** Apps de entregador/motorista com identificador conhecido. */
    private val pacotesDeEntregador = setOf(
        "hk.easyvan.app.driver2",           // Lalamove Driver
        "com.lalamove.global.driver.sea",   // Lalamove Driver (outras regiões)
        "com.ubercab.driver",               // Uber Driver (corridas e entregas)
        "com.app99.driver",                 // 99 Motorista / Entregador
    )

    /** Apps de CLIENTE ou passageiro: nunca aparecem, mesmo sendo da mesma marca. */
    private val pacotesDeCliente = setOf(
        "hk.easyvan.app.client",            // Lalamove (para quem envia)
        "br.com.brainweb.ifood",            // iFood (pedir comida)
        "com.ubercab",                      // Uber (passageiro)
        "com.ubercab.eats",                 // Uber Eats (pedir comida)
        "com.taxis99",                      // 99 (passageiro)
    )

    /** Palavras que indicam app de quem faz a entrega. Comparadas como palavra inteira. */
    private val palavrasDeEntregador = listOf(
        "entregador", "entregadores", "entregadora", "motorista", "motoristas",
        "driver", "drivers", "courier", "rider", "motoboy", "parceiro de entrega",
    )

    /** Marcas cujo app de entregador não tem essas palavras no nome. */
    private val marcasSoDeEntregador = listOf("indrive", "indriver", "amazon flex")

    fun eAppDeEntrega(pacote: String, nome: String): Boolean {
        if (pacote in pacotesDeCliente) return false
        if (pacote in pacotesDeEntregador) return true
        val n = normalizar(nome)
        if (marcasSoDeEntregador.any { n.contains(it) }) return true
        val palavras = n.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }.toSet()
        return palavrasDeEntregador.any { p ->
            if (' ' in p) n.contains(p) else p in palavras
        }
    }

    /** Nome curto para falar e mostrar: "iFood para Entregadores" → "iFood". */
    fun nomeCurto(nome: String): String {
        val marcas = listOf(
            "Lalamove", "iFood", "Uber", "99", "Loggi", "Rappi", "Borzo", "inDrive", "Keeta",
            "James", "Zé Delivery", "Shopee", "Mercado Livre", "Amazon Flex", "aiqfome",
        )
        return marcas.firstOrNull { nome.contains(it, ignoreCase = true) } ?: nome
    }

    private fun normalizar(s: String): String = java.text.Normalizer
        .normalize(s.lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
}
