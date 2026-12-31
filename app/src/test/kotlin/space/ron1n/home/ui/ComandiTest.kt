package space.ron1n.home.ui

import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.ErroreCasa
import space.ron1n.home.casa.RIPRODUCI
import space.ron1n.home.casa.Tipo
import space.ron1n.home.nuvio.Titolo

/** Un titolo ripreso sulla TV (HOME-018). */
class ComandiTest {
  private val ambito = CoroutineScope(Dispatchers.Unconfined + Job())
  private val chiamate = mutableListOf<String>()
  private var errore: ErroreCasa? = null
  private val comandi = Comandi(ambito) { _, _, id, dati ->
    chiamate += "$id $dati"
    errore?.let { throw it }
  }
  private val titolo = Titolo("tt0903747", "Film", "mancano 10 min", null, 40)

  private fun tv(stato: String) {
    comandi.aggiorna(Casa(dispositivi = listOf(Dispositivo(TV, "TV", null, Tipo.TV, stato, null))))
    Snapshot.sendApplyNotifications()
  }

  @After fun chiudi() = ambito.cancel()

  @Test
  fun `a TV accesa si apre subito`() {
    tv("idle")
    comandi.riproduci(titolo, TV)
    assertEquals("Film: si apre sulla TV", comandi.avviso)
    assertNull(comandi.annuncio)
    assertFalse(comandi.inCorso(RIPRODUCI))
    assertEquals(listOf("""$RIPRODUCI {"variables":{"tv":"$TV","titolo":"tt0903747"}}"""), chiamate)
  }

  @Test
  fun `a TV spenta l'annuncio resta finché si accende, e un altro tocco non ricomincia`() {
    tv("unavailable")
    comandi.riproduci(titolo, TV)
    comandi.riproduci(titolo, TV)
    assertEquals(1, chiamate.size)
    assertEquals("Film: accendo la TV", comandi.annuncio)
    assertNull(comandi.avviso)
    tv("standby")
    assertEquals("Film: accendo la TV", comandi.annuncio)
    tv("idle")
    assertNull(comandi.annuncio)
    assertEquals("Film: si apre sulla TV", comandi.avviso)
    assertTrue(comandi.inCorso(RIPRODUCI))
  }

  @Test
  fun `se il comando non arriva lo dice e si può riprovare`() {
    tv("unavailable")
    errore = ErroreCasa("Nessuna risposta")
    comandi.riproduci(titolo, TV)
    assertNull(comandi.annuncio)
    assertEquals("Film: Nessuna risposta", comandi.avviso)
    assertFalse(comandi.inCorso(RIPRODUCI))
  }

  private companion object {
    const val TV = "media_player.tv"
  }
}
