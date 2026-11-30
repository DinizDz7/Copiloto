package br.com.copiloto.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.copiloto.app.ui.TelaDirecao
import br.com.copiloto.app.ui.TelaInicio
import br.com.copiloto.app.ui.TelaRegras
import br.com.copiloto.app.ui.Abas
import br.com.copiloto.app.ui.TelaEstatisticas
import br.com.copiloto.app.ui.TemaCopiloto
import br.com.copiloto.core.Avaliacao
import br.com.copiloto.core.Decisao
import br.com.copiloto.core.DistanciaEstimada
import br.com.copiloto.core.EntregaFeita
import br.com.copiloto.core.Oferta
import br.com.copiloto.core.OrganizadorDeRota
import br.com.copiloto.core.Pedido
import br.com.copiloto.core.Ponto
import br.com.copiloto.core.RegistroDeOferta
import br.com.copiloto.core.RegrasDoDia
import br.com.copiloto.core.TipoPeriodo
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Gera PNGs das telas em app/build/telas/ (sem celular), para revisar o visual no GitHub Actions.
 * Rodar: ./gradlew :app:testDebugUnitTest
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-xxhdpi")
class FotosDasTelasTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val sbc = Ponto(-23.6914, -46.5646)
    private fun norte(km: Double) = Ponto(sbc.lat + km * 0.009, sbc.lng)

    private fun fotografar(nome: String) {
        compose.waitForIdle()
        // desenha a janela inteira numa imagem (captureToImage não funciona no Robolectric)
        val janela = compose.activity.window.decorView
        val bmp = Bitmap.createBitmap(janela.width, janela.height, Bitmap.Config.ARGB_8888)
        janela.draw(Canvas(bmp))
        val pasta = File("build/telas").apply { mkdirs() }
        File(pasta, "$nome.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val appsFalsos = listOf(
        AppDeEntrega("hk.easyvan.app.driver2", "Lalamove Driver", null),
        AppDeEntrega("br.com.ifood.entregador", "iFood para Entregadores", null),
        AppDeEntrega("com.ubercab.driver", "Uber Driver", null),
    )

    @Test
    fun inicio() {
        compose.setContent {
            TemaCopiloto {
                Abas(Tela.INICIO, irPara = {}) {
                    TelaInicio(versao = 0, irPara = {}, pedirPermissoes = {}, comecarTurno = { null }, carregarApps = { appsFalsos })
                }
            }
        }
        fotografar("1-inicio")
    }

    @Test
    fun direcaoComOfertaERota() {
        val agora = System.currentTimeMillis() / 1000
        val a = Pedido("A", "iFood", 14.0, sbc, norte(4.0), enderecoEntrega = "Rua Marechal Deodoro, 1200",
            coletado = true, coletadoEm = agora)
        val b = Pedido("B", "Lalamove", 18.0, norte(1.0), norte(5.5),
            enderecoColeta = "Av. Kennedy, 500", enderecoEntrega = "Rua Jurubatuba, 1350",
            localColeta = "Jardim do Mar, São Bernardo do Campo", localEntrega = "Centro, São Bernardo do Campo")
        val regras = RegrasDoDia()
        val rota = OrganizadorDeRota(DistanciaEstimada(), regras).melhorRota(sbc, agora, listOf(a, b))
        val oferta = Oferta(
            "99", 16.5, coleta = norte(2.0), entrega = norte(3.5),
            localColeta = "Rudge Ramos, São Bernardo do Campo", localEntrega = "Centro, Santo André",
        )
        Turno.definirEstadoParaTeste(
            EstadoTurno(
                online = true, posicao = sbc, pedidos = listOf(a, b), rota = rota,
                ultimaAvaliacao = Avaliacao(oferta, Decisao.SUGERIR, listOf("Encaixe de 92% na sua rota."),
                    nota = 81.0, kmExtras = 2.1, minutosExtras = 7.0, ganhoPorKm = 7.86),
                entregas = listOf(EntregaFeita(agora, "iFood", 12.0), EntregaFeita(agora, "Lalamove", 23.5)),
                kmRodados = 18.4, onlineDesde = agora - 3 * 3600,
            ),
        )
        compose.setContent { TemaCopiloto { TelaDirecao(encerrar = {}) } }
        fotografar("2-direcao")
    }

    @Test
    fun direcaoAguardando() {
        Turno.definirEstadoParaTeste(EstadoTurno(online = true, posicao = sbc))
        compose.setContent { TemaCopiloto { TelaDirecao(encerrar = {}) } }
        fotografar("3-direcao-aguardando")
    }

    @Test
    fun estatisticasDaSemana() {
        val fuso = ZoneId.systemDefault()
        val hoje = LocalDate.now()
        fun dia(n: Long, hora: Int = 14) = hoje.minusDays(n).atTime(hora, 0).atZone(fuso).toEpochSecond()
        val anteriores = (1L..6L).flatMap { n ->
            (0 until (2 + n.toInt() % 4)).map { k -> EntregaFeita(dia(n, 10 + k), listOf("iFood", "Lalamove", "99")[k % 3], 9.0 + k * 4.5 + n) }
        }
        val km = (1L..6L).associate { n -> hoje.minusDays(n).toString() to 15.0 + n * 3 }
        val seg = (1L..6L).associate { n -> hoje.minusDays(n).toString() to (3 + n % 3) * 3600L }
        Turno.definirEstadoParaTeste(
            EstadoTurno(
                entregas = listOf(EntregaFeita(dia(0), "iFood", 12.0), EntregaFeita(dia(0, 15), "Lalamove", 23.5)),
                ofertas = listOf(
                    RegistroDeOferta(dia(0), "Lalamove", 23.5, Decisao.SUGERIR, 5.2, 4.5, 20.8, "Encaixe de 88% na sua rota.", aceita = true),
                    RegistroDeOferta(dia(0, 13), "99", 7.0, Decisao.RECUSAR, 0.9, 7.8, -0.8, "Só 0,90 reais por quilômetro."),
                ),
                kmRodados = 12.0, segundosOnlineAntes = 2 * 3600,
                entregasAnteriores = anteriores, kmPorDia = km, segundosPorDia = seg,
            ),
        )
        compose.setContent {
            TemaCopiloto { Abas(Tela.ESTATISTICAS, irPara = {}) { TelaEstatisticas(versao = 0, tipoInicial = TipoPeriodo.SEMANA) } }
        }
        fotografar("4-estatisticas-semana")
    }

    @Test
    fun regras() {
        compose.setContent { TemaCopiloto { Abas(Tela.AJUSTES, irPara = {}) { TelaRegras(voltar = null) } } }
        fotografar("5-regras")
    }
}
