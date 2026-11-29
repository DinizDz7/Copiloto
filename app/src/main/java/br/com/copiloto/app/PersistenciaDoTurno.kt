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

/** O que precisa sobreviver se o Android fechar o app no meio do turno. */
data class TurnoSalvo(
    val dia: String,
    val pedidos: List<Pedido>,
    val entregas: List<EntregaFeita>,
    val ofertas: List<RegistroDeOferta>,
    val kmRodados: Double,
    val segundosOnline: Long,
)

/** Salva o turno em files/turno.json (só no celular). */
object PersistenciaDoTurno {
    private const val MAX_OFERTAS = 300

    fun hoje(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun arquivo(context: Context) = File(context.filesDir, "turno.json")

    fun salvar(context: Context, t: TurnoSalvo) {
        val json = JSONObject()
            .put("dia", t.dia)
            .put("km", t.kmRodados)
            .put("segundosOnline", t.segundosOnline)
            .put("pedidos", JSONArray(t.pedidos.map(::pedidoParaJson)))
            .put("entregas", JSONArray(t.entregas.map {
                JSONObject().put("quando", it.quando).put("app", it.app).put("valor", it.valor)
            }))
            .put("ofertas", JSONArray(t.ofertas.takeLast(MAX_OFERTAS).map {
                JSONObject().put("quando", it.quando).put("app", it.app).put("valor", it.valor)
                    .put("decisao", it.decisao.name).put("ganhoPorKm", it.ganhoPorKm).put("kmExtras", it.kmExtras)
                    .put("lucro", it.lucro).put("motivo", it.motivo).put("aceita", it.aceita)
            }))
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
                entregas = j.getJSONArray("entregas").objetos().map {
                    EntregaFeita(it.getLong("quando"), it.getString("app"), it.getDouble("valor"))
                },
                ofertas = j.getJSONArray("ofertas").objetos().map {
                    RegistroDeOferta(
                        quando = it.getLong("quando"), app = it.getString("app"), valor = it.getDouble("valor"),
                        decisao = Decisao.valueOf(it.getString("decisao")), ganhoPorKm = it.getDouble("ganhoPorKm"),
                        kmExtras = it.getDouble("kmExtras"), lucro = it.getDouble("lucro"),
                        motivo = it.getString("motivo"), aceita = it.getBoolean("aceita"),
                    )
                },
                kmRodados = j.getDouble("km"),
                segundosOnline = j.getLong("segundosOnline"),
            )
        }
    } catch (e: Exception) {
        null // arquivo corrompido ou de versão antiga: começa do zero
    }

    private fun JSONArray.objetos(): List<JSONObject> = List(length()) { getJSONObject(it) }

    private fun pedidoParaJson(p: Pedido) = JSONObject()
        .put("id", p.id).put("app", p.app).put("valor", p.valor)
        .put("cLat", p.coleta.lat).put("cLng", p.coleta.lng)
        .put("eLat", p.entrega.lat).put("eLng", p.entrega.lng)
        .put("endColeta", p.enderecoColeta ?: JSONObject.NULL)
        .put("endEntrega", p.enderecoEntrega ?: JSONObject.NULL)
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
        comida = j.getBoolean("comida"),
        prazoEntrega = j.longOuNull("prazo"), prontoEm = j.longOuNull("pronto"),
        coletado = j.getBoolean("coletado"), coletadoEm = j.longOuNull("coletadoEm"),
    )

    private fun JSONObject.textoOuNull(k: String): String? = if (isNull(k)) null else getString(k)
    private fun JSONObject.longOuNull(k: String): Long? = if (isNull(k)) null else getLong(k)
}
