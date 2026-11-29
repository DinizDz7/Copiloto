package br.com.copiloto.core

/** Área circular no mapa (MVP). Polígonos desenhados no mapa ficam para a Fase 2. */
data class Regiao(val nome: String, val centro: Ponto, val raioKm: Double) {
    fun contem(p: Ponto) = linhaRetaKm(centro, p) <= raioKm
}

/** Tudo que o entregador configura no início do dia. */
data class RegrasDoDia(
    val appsAtivos: Set<String> = emptySet(),        // vazio = todos
    val regiaoColeta: Regiao? = null,                // null = qualquer lugar
    val regiaoEntrega: Regiao? = null,
    val zonasProibidas: List<Regiao> = emptyList(),
    val zonasBoas: List<Regiao> = emptyList(),       // onde costuma ter muita oferta
    val minimoPorKm: Double = 2.0,                   // R$ por km efetivo
    val minimoPorCorrida: Double = 0.0,
    val minimoPorHora: Double = 0.0,                 // 0 = não usar
    val custoPorKm: Double = 0.60,                   // combustível + manutenção
    val valorDoMinuto: Double = 0.25,                // quanto vale 1 min do entregador
    val maxPedidosSimultaneos: Int = 2,
    val toleranciaAtrasoSegundos: Long = 5 * 60,
    val tempoMaxComidaSegundos: Long = 30 * 60,
    val tempoDeParadaSegundos: Long = 3 * 60,        // estacionar + pegar/entregar
    val fimDoTurno: Long? = null,                    // instante (epoch, segundos)
    val notaMinima: Double = 50.0,
    val confiabilidadePorApp: Map<String, Double> = emptyMap(), // 0..1
    val pesos: Pesos = Pesos(),
)

data class Pesos(
    val lucroPorHora: Double = 40.0,
    val encaixe: Double = 30.0,
    val zonaBoa: Double = 20.0,
    val confiabilidade: Double = 10.0,
)
