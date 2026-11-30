package br.com.copiloto.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.copiloto.app.ui.TelaDirecao
import br.com.copiloto.app.ui.TelaInicio
import br.com.copiloto.app.ui.TelaRegras
import br.com.copiloto.app.ui.TelaResumo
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
                TelaInicio(versao = 0, irPara = {}, pedirPermissoes = {}, comecarTurno = { null }, carregarApps = { appsFalsos })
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
            enderecoColeta = "Av. Kennedy, 500", enderecoEntrega = "Rua Jurubatuba, 1350")
        val regras = RegrasDoDia()
        val rota = OrganizadorDeRota(DistanciaEstimada(), regras).melhorRota(sbc, agora, listOf(a, b))
        val oferta = Oferta("99", 16.5, coleta = norte(2.0), entrega = norte(3.5))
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
    fun resumo() {
        val agora = System.currentTimeMillis() / 1000
        Turno.definirEstadoParaTeste(
            EstadoTurno(
                entregas = listOf(
                    EntregaFeita(agora, "iFood", 12.0), EntregaFeita(agora, "Lalamove", 23.5),
                    EntregaFeita(agora, "iFood", 9.5), EntregaFeita(agora, "99", 15.0),
                ),
                ofertas = listOf(
                    RegistroDeOferta(agora - 600, "Lalamove", 23.5, Decisao.SUGERIR, 5.2, 4.5, 20.8, "Encaixe de 88% na sua rota.", aceita = true),
                    RegistroDeOferta(agora - 400, "99", 7.0, Decisao.RECUSAR, 0.9, 7.8, -0.8, "Só 0,90 reais por quilômetro."),
                    RegistroDeOferta(agora - 200, "iFood", 9.5, Decisao.SUGERIR, 3.1, 3.0, 7.7, "Encaixe de 71% na sua rota.", aceita = true),
                ),
                kmRodados = 31.2, segundosOnlineAntes = 4 * 3600,
            ),
        )
        compose.setContent { TemaCopiloto { TelaResumo(voltar = {}) } }
        fotografar("4-resumo")
    }

    @Test
    fun regras() {
        compose.setContent { TemaCopiloto { TelaRegras(voltar = {}) } }
        fotografar("5-regras")
    }
}
