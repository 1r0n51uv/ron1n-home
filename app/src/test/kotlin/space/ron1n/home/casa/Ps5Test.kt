package space.ron1n.home.casa

import java.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Ps5Test {
  private fun oggetto(testo: String) = Json.parseToJsonElement(testo).jsonObject

  private val accesa =
    applica(
      emptyMap(),
      oggetto(
        """{"a":{"binary_sensor.ps5_ps5_exporter":{"s":"on","a":{}},
        "sensor.ps5_game":{"s":"unknown","a":{}},"sensor.ps5_game_title_id":{"s":"unknown","a":{},"lc":1000.5},
        "sensor.ps5_temperature":{"s":"58","a":{}},"sensor.ps5_power":{"s":"74.4","a":{}},"sensor.ps5_fan":{"s":"32","a":{}},
        "sensor.ps5_frame_rate":{"s":"60","a":{}},"sensor.ps5_free_space":{"s":"412.3","a":{}},
        "event.ps5_trophy":{"s":"2026-12-30T10:00:00+00:00","a":{"event_type":"silver","trophy":"Primo passo"}},
        "select.ps5_game_to_start":{"s":"unknown","a":{"options":["Zeta (PPSA00002)","Alfa (Remake) (PPSA00001)"]}},
        "button.ps5_start_game":{"s":"unknown","a":{}},"button.ps5_rest_mode":{"s":"unknown","a":{}},"button.stanza_ps5_power_off":{"s":"unknown","a":{}},
        "select.ps5_light_colour":{"s":"Blue","a":{"options":["System","Blue","Verde"]}}}}""",
      ),
    )

  private fun con(evento: String) = casa(applica(accesa, oggetto(evento)), Registro()).console!!

  @Test
  fun `misure e comandi della console accesa`() {
    val c = con("{}")
    val ps5 = c.ps5!!
    assertEquals(listOf("Temperatura" to "58°", "Consumo" to "74 W", "Ventola" to "32%", "Spazio libero" to "412 GB"), ps5.misure())
    assertEquals(Trofeo("Primo passo", "argento"), ps5.trofeo)
    assertEquals(listOf(GiocoPs5("Alfa (Remake)", "Alfa (Remake) (PPSA00001)"), GiocoPs5("Zeta", "Zeta (PPSA00002)")), ps5.giochi)
    assertEquals(listOf(LucePs5.SISTEMA, LucePs5.BLU), ps5.luci)
    assertEquals(LucePs5.BLU, ps5.luce)
    assertTrue(ps5.puoAvviare && ps5.riposo)
    assertEquals(mapOf(ComandoPs5.RIPOSO to "button.ps5_rest_mode", ComandoPs5.SPEGNI to "button.stanza_ps5_power_off"), ps5.comandi)
    assertEquals("Accesa", c.descrizione(Instant.ofEpochSecond(9000)))
  }

  @Test
  fun `con un gioco in corso si vede da quanto, e non se ne avvia un altro`() {
    val c = con("""{"c":{"sensor.ps5_game":{"+":{"s":"Zeta"}},"sensor.ps5_game_title_id":{"+":{"s":"PPSA00002","lc":2000.7}}}}""")
    assertEquals("In gioco da 1,5 h", c.descrizione(Instant.ofEpochSecond(2000 + 5400)))
    assertEquals("In gioco", c.descrizione(Instant.ofEpochSecond(2030)))
    assertTrue("Fotogrammi" to "60 fps" in c.ps5!!.misure())
    assertFalse(c.ps5.puoAvviare)
    // Se come titolo dà il codice, il nome è nell'elenco dei giochi.
    assertEquals("Zeta", con("""{"c":{"sensor.ps5_game":{"+":{"s":"PPSA00002"}},"sensor.ps5_game_title_id":{"+":{"s":"PPSA00002"}}}}""").gioco)
  }

  @Test
  fun `un gioco di prima si riavvia per codice o per nome, se la console lo permette`() {
    val ps5 = con("{}").ps5!!
    assertEquals("Zeta (PPSA00002)", ps5.riprende(UltimoGioco("Altro nome", null, codice = "PPSA00002"))?.opzione)
    assertEquals("Alfa (Remake) (PPSA00001)", ps5.riprende(UltimoGioco("Alfa (Remake)", null))?.opzione)
    assertNull(ps5.riprende(UltimoGioco("Mai visto", null)))
    assertNull(ps5.copy(codice = "PPSA00001").riprende(UltimoGioco("Zeta", null)))
  }

  @Test
  fun `quello che manca non si propone`() {
    // Senza ps5-signal la luce non risponde; senza `power_actions` il pulsante non c'è.
    val c = con("""{"r":["button.ps5_rest_mode"],"c":{"select.ps5_light_colour":{"+":{"s":"unavailable"}},"button.ps5_start_game":{"+":{"s":"unavailable"}}}}""")
    assertFalse(c.ps5!!.riposo || c.ps5.puoAvviare || c.ps5.luci.isNotEmpty())
    // A riposo non risponde più niente.
    val sola = applica(accesa, oggetto("""{"c":{"binary_sensor.ps5_ps5_exporter":{"+":{"s":"unavailable"}}}}"""))
    assertNull(casa(sola, Registro()).console?.ps5)
  }
}
