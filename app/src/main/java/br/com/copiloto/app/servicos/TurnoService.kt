package br.com.copiloto.app.servicos

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import br.com.copiloto.app.Configuracao
import br.com.copiloto.app.Demonstracao
import br.com.copiloto.app.MainActivity
import br.com.copiloto.app.Turno
import br.com.copiloto.app.Voz
import br.com.copiloto.core.Ponto

/** Serviço em primeiro plano enquanto o entregador está online: GPS + voz. */
class TurnoService : Service(), LocationListener {
    private var voz: Voz? = null
    private var demonstracao = false

    companion object {
        private const val CANAL = "turno"
        private const val ID_NOTIFICACAO = 1

        fun iniciar(context: Context) =
            ContextCompat.startForegroundService(context, Intent(context, TurnoService::class.java))

        fun parar(context: Context) = context.stopService(Intent(context, TurnoService::class.java))
    }

    override fun onCreate() {
        super.onCreate()
        Turno.iniciar(this)
        criarCanal()
        // No Android 14+, declarar um tipo sem a permissão concedida derruba o app.
        if (!tem(Manifest.permission.ACCESS_FINE_LOCATION)) { stopSelf(); return }
        var tipos = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            tipos = ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            if (tem(Manifest.permission.RECORD_AUDIO)) tipos = tipos or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        }
        ServiceCompat.startForeground(this, ID_NOTIFICACAO, notificacao(), tipos)

        demonstracao = Configuracao(this).modoDemonstracao
        if (demonstracao) Turno.iniciarDemonstracao() else Turno.encerrarDemonstracao()

        voz = Voz(this) { texto -> Turno.comandoDeVoz(texto) }
        Turno.falar = { voz?.falar(it) }
        Turno.ouvirComando = { voz?.ouvir() }
        Turno.ficarOnline(true)
        if (demonstracao) {
            voz?.falar("Modo demonstração. As ofertas são falsas.")
            Demonstracao.iniciar(this, ultimaPosicaoConhecida())
        } else {
            iniciarGps()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY

    private fun tem(permissao: String) =
        ContextCompat.checkSelfPermission(this, permissao) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    private fun iniciarGps() {
        if (!tem(Manifest.permission.ACCESS_FINE_LOCATION)) { voz?.falar("Preciso da permissão de localização."); return }
        val lm = getSystemService(LOCATION_SERVICE) as LocationManager
        // a cada 5 s ou 20 m
        lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5_000L, 20f, this, Looper.getMainLooper())
        lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let { onLocationChanged(it) }
    }

    @SuppressLint("MissingPermission")
    private fun ultimaPosicaoConhecida(): Ponto? {
        if (!tem(Manifest.permission.ACCESS_FINE_LOCATION)) return null
        val lm = getSystemService(LOCATION_SERVICE) as LocationManager
        val l = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        return l?.let { Ponto(it.latitude, it.longitude) }
    }

    override fun onLocationChanged(location: Location) {
        Turno.atualizarPosicao(Ponto(location.latitude, location.longitude))
    }

    // Obrigatórios no Android 8 a 10 (lá a interface não tem implementação padrão)
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}
    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}

    override fun onDestroy() {
        (getSystemService(LOCATION_SERVICE) as LocationManager).removeUpdates(this)
        Demonstracao.parar()
        if (voz == null) { super.onDestroy(); return } // parou antes de começar (sem permissão)
        Turno.ficarOnline(false)
        Turno.falar = {}
        Turno.ouvirComando = {}
        voz?.encerrar()
        voz = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun criarCanal() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(CANAL, "Turno ativo", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        }
    }

    private fun notificacao(): Notification {
        val abrir = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CANAL)
            .setSmallIcon(br.com.copiloto.app.R.drawable.ic_notificacao)
            .setColor(0xFFFFB300.toInt())
            .setContentTitle("Copiloto online")
            .setContentText("Lendo ofertas e organizando sua rota")
            .setOngoing(true)
            .setContentIntent(abrir)
            .build()
    }
}
