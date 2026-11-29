package br.com.copiloto.app

import android.content.Context
import android.content.SharedPreferences
import br.com.copiloto.core.Ponto
import br.com.copiloto.core.Regiao
import br.com.copiloto.core.RegrasDoDia

/** Tudo que o entregador configura, salvo no celular (SharedPreferences). */
class Configuracao(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("copiloto", Context.MODE_PRIVATE)

    /** Pacotes (ex.: com.exemplo.app) dos apps de entrega que o leitor deve observar. */
    var pacotesMonitorados: Set<String>
        get() = prefs.getStringSet("pacotes", emptySet()) ?: emptySet()
        set(v) = prefs.edit().putStringSet("pacotes", v).apply()

    /** Grava o texto das telas desses apps para criar os adaptadores (ver README). */
    var modoCaptura: Boolean
        get() = prefs.getBoolean("captura", true)
        set(v) = prefs.edit().putBoolean("captura", v).apply()

    /** Chave grátis do OpenRouteService (ruas reais). Vazia = estimativa em linha reta. */
    var chaveOrs: String
        get() = prefs.getString("chaveOrs", "") ?: ""
        set(v) = prefs.edit().putString("chaveOrs", v.trim()).apply()

    /** Ofertas falsas e carro simulado, para testar o app sem estar trabalhando. */
    var modoDemonstracao: Boolean
        get() = prefs.getBoolean("demo", false)
        set(v) = prefs.edit().putBoolean("demo", v).apply()

    var minimoPorKm by decimal("minKm", 2.0)
    var minimoPorCorrida by decimal("minCorrida", 0.0)
    var minimoPorHora by decimal("minHora", 0.0)
    var custoPorKm by decimal("custoKm", 0.60)
    var maxPedidos by inteiro("maxPedidos", 2)
    var tempoMaxComidaMin by inteiro("maxComida", 30)

    // Base de trabalho (centro das regiões). 0,0 = ainda não definida.
    var baseLat by decimal("baseLat", 0.0)
    var baseLng by decimal("baseLng", 0.0)
    var raioColetaKm by decimal("raioColeta", 0.0)   // 0 = sem limite
    var raioEntregaKm by decimal("raioEntrega", 0.0) // 0 = sem limite

    /** Nome amigável de cada pacote, para falar "iFood" em vez de "br.com...". */
    fun nomeDoApp(pacote: String): String = prefs.getString("nome:$pacote", null) ?: pacote
    fun salvarNomeDoApp(pacote: String, nome: String) = prefs.edit().putString("nome:$pacote", nome).apply()

    fun regras(): RegrasDoDia {
        val base = if (baseLat != 0.0 || baseLng != 0.0) Ponto(baseLat, baseLng) else null
        return RegrasDoDia(
            appsAtivos = emptySet(), // o filtro por app já é feito pelo leitor
            regiaoColeta = if (base != null && raioColetaKm > 0) Regiao("Coleta", base, raioColetaKm) else null,
            regiaoEntrega = if (base != null && raioEntregaKm > 0) Regiao("Entrega", base, raioEntregaKm) else null,
            minimoPorKm = minimoPorKm,
            minimoPorCorrida = minimoPorCorrida,
            minimoPorHora = minimoPorHora,
            custoPorKm = custoPorKm,
            maxPedidosSimultaneos = maxPedidos,
            tempoMaxComidaSegundos = tempoMaxComidaMin * 60L,
        )
    }

    // --- delegados simples para números
    private fun decimal(chave: String, padrao: Double) = object : kotlin.properties.ReadWriteProperty<Any?, Double> {
        override fun getValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>) =
            prefs.getString(chave, null)?.toDoubleOrNull() ?: padrao
        override fun setValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>, value: Double) =
            prefs.edit().putString(chave, value.toString()).apply()
    }

    private fun inteiro(chave: String, padrao: Int) = object : kotlin.properties.ReadWriteProperty<Any?, Int> {
        override fun getValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>) = prefs.getInt(chave, padrao)
        override fun setValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>, value: Int) =
            prefs.edit().putInt(chave, value).apply()
    }
}
