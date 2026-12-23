package space.ron1n.home.casa

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assume.assumeNotNull
import org.junit.Test

/**
 * Contro un Home Assistant di prova con i dispositivi finti (`demo:`), mai
 * quello di casa. Gira solo se HA_PROVA contiene indirizzo, nome e password
 * separati da spazi.
 */
class HomeAssistantProva {
  private val dati: List<String>? = System.getenv("HA_PROVA")?.split(" ")

  @Test
  fun `entra, riceve lo stato e comanda una presa`() {
    assumeNotNull(dati)
    val (indirizzo, nome, password) = dati!!
    runBlocking {
      assertThrows(ErroreCasa::class.java) { runBlocking { entra(indirizzo, nome, "sbagliata") } }
      val ha = HomeAssistant(entra(indirizzo, nome, password))
      val lavoro = launch { ha.collega() }
      withTimeout(20_000) {
        ha.rete.first { it == Rete.COLLEGATO }
        val prima = ha.casa.first { it.dispositivi.isNotEmpty() }.dispositivi.first { it.id == "switch.ac" }
        val (dominio, servizio) = prima.comando()
        ha.chiama(dominio, servizio, prima.id)
        ha.casa.first { c -> c.dispositivi.first { it.id == prima.id }.acceso != prima.acceso }
        assertThrows(ErroreCasa::class.java) { runBlocking { ha.chiama("switch", "non_esiste", prima.id) } }
      }
      lavoro.cancel()
    }
  }

  @Test
  fun `un token revocato non si riprova all'infinito`() {
    assumeNotNull(dati)
    runBlocking {
      val ha = HomeAssistant(Accesso(normalizza(dati!![0])!!, "inventato"))
      withTimeout(10_000) { ha.collega() }
      assertEquals(Rete.REVOCATA, ha.rete.value)
      delay(1)
    }
  }
}
