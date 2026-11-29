package br.com.copiloto.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * Fala (TextToSpeech) e ouve comandos curtos (SpeechRecognizer), tudo em português.
 * Ouvir só começa depois que a fala termina, para o app não escutar a si mesmo.
 */
class Voz(private val context: Context, private val aoOuvir: (String) -> Unit) {
    private val principal = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var pronto = false
    private val pendentes = mutableListOf<String>()
    private val contador = AtomicInteger()
    @Volatile private var ouvirDepoisDeFalar = false
    @Volatile private var falando = 0
    private var reconhecedor: SpeechRecognizer? = null

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.setLanguage(Locale("pt", "BR"))
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) = terminouUmaFala()
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) = terminouUmaFala()
                })
                pronto = true
                synchronized(pendentes) { pendentes.forEach { falarAgora(it) }; pendentes.clear() }
            }
        }
    }

    fun falar(texto: String) {
        if (!pronto) { synchronized(pendentes) { pendentes += texto }; return }
        falarAgora(texto)
    }

    private fun falarAgora(texto: String) {
        synchronized(this) { falando++ }
        tts?.speak(texto, TextToSpeech.QUEUE_ADD, null, "fala-${contador.incrementAndGet()}")
    }

    private fun terminouUmaFala() {
        val acabou = synchronized(this) { falando = maxOf(0, falando - 1); falando == 0 }
        if (acabou && ouvirDepoisDeFalar) {
            ouvirDepoisDeFalar = false
            principal.post { ouvirAgora() }
        }
    }

    /** Escuta um comando curto (~5 s). Se ainda estiver falando, espera terminar. */
    fun ouvir() {
        val ocupado = synchronized(this) { falando > 0 }
        if (ocupado) ouvirDepoisDeFalar = true else principal.post { ouvirAgora() }
    }

    private fun ouvirAgora() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) return
        if (reconhecedor == null) {
            reconhecedor = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onResults(results: Bundle?) {
                        val frases = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        frases?.firstOrNull()?.let(aoOuvir)
                    }
                    override fun onError(error: Int) {} // silêncio ou ruído: ignora
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        reconhecedor?.cancel()
        reconhecedor?.startListening(intent)
    }

    fun encerrar() {
        principal.post { reconhecedor?.destroy(); reconhecedor = null }
        tts?.stop(); tts?.shutdown(); tts = null
    }
}
