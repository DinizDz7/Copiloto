package br.com.copiloto.app

import android.content.Context
import android.location.Geocoder
import br.com.copiloto.core.Ponto
import java.util.Locale

/**
 * Converte endereço em coordenadas usando o Geocoder do próprio Android (grátis).
 * Procura perto de onde o entregador está, para "Rua XV" não cair em outra cidade.
 */
class Geocodificador(context: Context) {
    private val geocoder = Geocoder(context, Locale("pt", "BR"))

    /** Chamar fora da thread principal. */
    @Suppress("DEPRECATION")
    fun localizar(endereco: String, perto: Ponto?): Ponto? {
        if (!Geocoder.isPresent()) return null
        return try {
            val resultados = if (perto != null) {
                val d = 0.3 // ~33 km para cada lado
                geocoder.getFromLocationName(endereco, 1, perto.lat - d, perto.lng - d, perto.lat + d, perto.lng + d)
            } else {
                geocoder.getFromLocationName(endereco, 1)
            }
            resultados?.firstOrNull()?.let { Ponto(it.latitude, it.longitude) }
        } catch (e: Exception) {
            null
        }
    }

    /** "Bairro, Cidade" de um ponto (geocodificação reversa). Chamar fora da thread principal. */
    @Suppress("DEPRECATION")
    fun bairroECidade(p: Ponto): String? {
        if (!Geocoder.isPresent()) return null
        return try {
            val a = geocoder.getFromLocation(p.lat, p.lng, 1)?.firstOrNull() ?: return null
            val bairro = a.subLocality ?: a.thoroughfare
            val cidade = a.locality ?: a.subAdminArea
            listOfNotNull(bairro, cidade).distinct().joinToString(", ").ifEmpty { null }
        } catch (e: Exception) {
            null
        }
    }
}
