package br.com.copiloto.app

import android.content.Context
import br.com.copiloto.core.Decisao
import br.com.copiloto.core.EntregaFeita
import br.com.copiloto.core.Pedido
import br.com.copiloto.core.Ponto
import br.com.copiloto.core.RegistroDeOferta
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * O que precisa sobreviver se o Android fechar o app: o dia de hoje e o histórico
 * dos dias anteriores (para as Estatísticas de semana e mês).
 */
data class TurnoSalvo(
    val dia: String,
    val pedidos: List<Pedido>,
    val entregas: List<EntregaFeita>,
    val ofertas: List<RegistroDeOferta>,
    val kmRodados: Double,
    val segundosOnline: Long,
    val entregasAnteriores: List<EntregaFeita> = emptyList(),
    val ofertasAnteriores: List<RegistroDeOferta> = emptyList(),
    val kmPorDia: Map<String, Double> = emptyMap(),        // dias anteriores
    val segundosPorDia: Map<String, Long> = emptyMap(),
)

/** Salva o turno em files/turno.json (só no celular). */
object PersistenciaDoTurno {
    private const val MAX_OFERTAS_HOJE = 500
    private const val MAX_OFERTAS_ANTERIORES = 5000
    private const val MAX_ENTREGAS_ANTERIORES = 20000

    fun hoje(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun arquivo(context: Context) = File(context.filesDir, "turno.json")

    fun salvar(context: Context, t: TurnoSalvo) {
        val json = JSONObject()
            .put("versao", 2)
            .put("dia", t.dia)
            .put("km", t.kmRodados)
            .put("segundosOnline", t.segundosOnline)
            .put("pedidos", JSONArray(t.pedidos.map(::pedidoParaJson)))
            .put("entregas", JSONArray(t.entregas.map(::entregaParaJson)))
            .put("ofertas", JSONArray(t.ofertas.takeLast(MAX_OFERTAS_HOJE).map(::ofertaParaJson)))
            .put("entregasAnteriores", JSONArray(t.entregasAnteriores.takeLast(MAX_ENTREGAS_ANTERIORES).map(::entregaParaJson)))
            .put("ofertasAnteriores", JSONArray(t.ofertasAnteriores.takeLast(MAX_OFERTAS_ANTERIORES).map(::ofertaParaJson)))
            .put("kmPorDia", JSONObject().apply { t.kmPorDia.forEach { (k, v) -> put(k, v) } })
            .put("segundosPorDia", JSONObject().apply { t.segundosPorDia.forEach { (k, v) -> put(k, v) } })
        // grava num temporário e renomeia: se o app morrer no meio, o arquivo antigo continua inteiro
        val tmp = File(context.filesDir, "turno.json.tmp")
        tmp.writeText(json.toString())
        tmp.renameTo(arquivo(context))
    }

    fun carregar(context: Context): TurnoSalvo? = try {
        val f = arquivo(context)
        if (!f.exists()) null else {
            val j = JSONObject(f.readText())
            TurnoSalvo(
                dia = j.getString("dia"),
                pedidos = j.getJSONArray("pedidos").objetos().map(::jsonParaPedido),
                entregas = j.getJSONArray("entregas").objetos().map(::jsonParaEntrega),
                ofertas = j.getJSONArray("ofertas").objetos().map(::jsonParaOferta),
                kmRodados = j.getDouble("km"),
                segundosOnline = j.getLong("segundosOnline"),
                // campos da versão 2 (arquivos antigos não têm: começam vazios)
                entregasAnteriores = j.optJSONArray("entregasAnteriores")?.objetos()?.map(::jsonParaEntrega) ?: emptyList(),
                ofertasAnteriores = j.optJSONArray("ofertasAnteriores")?.objetos()?.map(::jsonParaOferta) ?: emptyList(),
                kmPorDia = j.optJSONObject("kmPorDia")?.let { o -> o.keys().asSequence().associateWith { o.getDouble(it) } } ?: emptyMap(),
                segundosPorDia = j.optJSONObject("segundosPorDia")?.let { o -> o.keys().asSequence().associateWith { o.getLong(it) } } ?: emptyMap(),
            )
        }
    } catch (e: Exception) {
        null // arquivo corrompido: começa do zero
    }

    private fun JSONArray.objetos(): List<JSONObject> = List(length()) { getJSONObject(it) }

    private fun entregaParaJson(e: EntregaFeita) = JSONObject().put("quando", e.quando).put("app", e.app).put("valor", e.valor)
    private fun jsonParaEntrega(j: JSONObject) = EntregaFeita(j.getLong("quando"), j.getString("app"), j.getDouble("valor"))

    private fun ofertaParaJson(o: RegistroDeOferta) = JSONObject()
        .put("quando", o.quando).put("app", o.app).put("valor", o.valor)
        .put("decisao", o.decisao.name).put("ganhoPorKm", o.ganhoPorKm).put("kmExtras", o.kmExtras)
        .put("lucro", o.lucro).put("motivo", o.motivo).put("aceita", o.aceita)

    private fun jsonParaOferta(j: JSONObject) = RegistroDeOferta(
        quando = j.getLong("quando"), app = j.getString("app"), valor = j.getDouble("valor"),
        decisao = Decisao.valueOf(j.getString("decisao")), ganhoPorKm = j.getDouble("ganhoPorKm"),
        kmExtras = j.getDouble("kmExtras"), lucro = j.getDouble("lucro"),
        motivo = j.getString("motivo"), aceita = j.getBoolean("aceita"),
    )

    private fun pedidoParaJson(p: Pedido) = JSONObject()
        .put("id", p.id).put("app", p.app).put("valor", p.valor)
        .put("cLat", p.coleta.lat).put("cLng", p.coleta.lng)
        .put("eLat", p.entrega.lat).put("eLng", p.entrega.lng)
        .put("endColeta", p.enderecoColeta ?: JSONObject.NULL)
        .put("endEntrega", p.enderecoEntrega ?: JSONObject.NULL)
        .put("localColeta", p.localColeta ?: JSONObject.NULL)
        .put("localEntrega", p.localEntrega ?: JSONObject.NULL)
        .put("comida", p.comida)
        .put("prazo", p.prazoEntrega ?: JSONObject.NULL)
        .put("pronto", p.prontoEm ?: JSONObject.NULL)
        .put("coletado", p.coletado)
        .put("coletadoEm", p.coletadoEm ?: JSONObject.NULL)

    private fun jsonParaPedido(j: JSONObject) = Pedido(
        id = j.getString("id"), app = j.getString("app"), valor = j.getDouble("valor"),
        coleta = Ponto(j.getDouble("cLat"), j.getDouble("cLng")),
        entrega = Ponto(j.getDouble("eLat"), j.getDouble("eLng")),
        enderecoColeta = j.textoOuNull("endColeta"), enderecoEntrega = j.textoOuNull("endEntrega"),
        localColeta = j.textoOuNull("localColeta"), localEntrega = j.textoOuNull("localEntrega"),
        comida = j.getBoolean("comida"),
        prazoEntrega = j.longOuNull("prazo"), prontoEm = j.longOuNull("pronto"),
        coletado = j.getBoolean("coletado"), coletadoEm = j.longOuNull("coletadoEm"),
    )

    private fun JSONObject.textoOuNull(k: String): String? = if (!has(k) || isNull(k)) null else getString(k)
    private fun JSONObject.longOuNull(k: String): Long? = if (!has(k) || isNull(k)) null else getLong(k)
}
