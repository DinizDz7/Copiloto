package br.com.copiloto.app

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import br.com.copiloto.app.servicos.LeitorDeTelaService
import br.com.copiloto.app.servicos.TurnoService
import br.com.copiloto.app.ui.TelaCapturas
import br.com.copiloto.app.ui.TelaDirecao
import br.com.copiloto.app.ui.TelaInicio
import br.com.copiloto.app.ui.TelaRegras
import br.com.copiloto.app.ui.Abas
import br.com.copiloto.app.ui.TelaEstatisticas
import br.com.copiloto.app.ui.TemaCopiloto

enum class Tela { INICIO, ESTATISTICAS, AJUSTES, CAPTURAS, DIRECAO }

class MainActivity : ComponentActivity() {
    private var tela by mutableStateOf(Tela.INICIO)
    private var versao by mutableStateOf(0) // muda ao voltar das configurações, para a tela reler o status

    private val pedirPermissoes =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        Turno.iniciar(this)
        if (Turno.estado.value.online) tela = Tela.DIRECAO

        setContent {
            TemaCopiloto {
                when (tela) {
                    // telas cheias (sem a barra de abas)
                    Tela.DIRECAO -> TelaDirecao(encerrar = ::encerrarTurno)
                    Tela.CAPTURAS -> TelaCapturas(voltar = { tela = Tela.INICIO })
                    // abas
                    else -> Abas(tela, irPara = { tela = it }) {
                        when (tela) {
                            Tela.ESTATISTICAS -> TelaEstatisticas(versao = versao)
                            Tela.AJUSTES -> TelaRegras(voltar = null)
                            else -> TelaInicio(
                                versao = versao,
                                irPara = { tela = it },
                                pedirPermissoes = { pedirPermissoes.launch(permissoesNecessarias()) },
                                comecarTurno = ::comecarTurno,
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        versao++
    }

    /** Retorna o que falta para começar, ou null se está tudo pronto. */
    private fun comecarTurno(): String? {
        val demo = Configuracao(this).modoDemonstracao
        if (!demo && !leitorAtivo(this)) return "Ative o leitor de ofertas nas configurações de Acessibilidade."
        if (!tem(Manifest.permission.ACCESS_FINE_LOCATION)) return "Falta a permissão de localização."
        if (!tem(Manifest.permission.RECORD_AUDIO)) return "Falta a permissão do microfone (para os comandos de voz)."
        if (!demo && Configuracao(this).pacotesMonitorados.isEmpty()) return "Escolha pelo menos um app de entrega."
        TurnoService.iniciar(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        tela = Tela.DIRECAO
        return null
    }

    private fun encerrarTurno() {
        TurnoService.parar(this)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        versao++
        tela = Tela.ESTATISTICAS // fim do turno: mostra como foi o dia
    }

    private fun tem(p: String) = ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED

    private fun permissoesNecessarias(): Array<String> {
        val lista = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.RECORD_AUDIO,
        )
        if (Build.VERSION.SDK_INT >= 33) lista += Manifest.permission.POST_NOTIFICATIONS
        return lista.toTypedArray()
    }

    companion object {
        fun leitorAtivo(context: Context): Boolean {
            val ativos = Settings.Secure.getString(
                context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            val nosso = ComponentName(context, LeitorDeTelaService::class.java).flattenToString()
            return ativos.split(':').any { it.equals(nosso, ignoreCase = true) }
        }
    }
}
