package br.com.copiloto.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogoDeAppsTest {
    private fun entra(p: String, n: String) = assertTrue("$n ($p) deveria aparecer", CatalogoDeApps.eAppDeEntrega(p, n))
    private fun sai(p: String, n: String) = assertTrue("$n ($p) NÃO deveria aparecer", !CatalogoDeApps.eAppDeEntrega(p, n))

    @Test
    fun appsDeEntregadorAparecem() {
        entra("hk.easyvan.app.driver2", "Lalamove Driver")
        entra("br.com.ifood.qualquer", "iFood para Entregadores")
        entra("com.ubercab.driver", "Uber Driver")
        entra("com.app99.driver", "99 Motorista")
        entra("com.loggi.x", "Loggi para entregador")
        entra("com.rappi.x", "Rappi Entregadores")
        entra("com.borzo.x", "Borzo Courier")
        entra("sinet.startup.inDriver", "inDrive")
        entra("com.keeta.x", "Keeta Rider")
    }

    @Test
    fun appsComunsEDeClienteNaoAparecem() {
        sai("br.com.brainweb.ifood", "iFood")
        sai("hk.easyvan.app.client", "Lalamove")
        sai("com.ubercab", "Uber")
        sai("com.ubercab.eats", "Uber Eats")
        sai("com.taxis99", "99")
        sai("com.whatsapp", "WhatsApp")
        sai("com.google.android.apps.docs", "Google Drive")
        sai("com.waze", "Waze")
        sai("com.spotify.music", "Spotify")
    }

    @Test
    fun nomeCurto() {
        assertEquals("iFood", CatalogoDeApps.nomeCurto("iFood para Entregadores"))
        assertEquals("Lalamove", CatalogoDeApps.nomeCurto("Lalamove Driver"))
        assertEquals("App Novo", CatalogoDeApps.nomeCurto("App Novo"))
    }
}
