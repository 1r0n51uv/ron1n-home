package space.ron1n.home.casa

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutomazioniTest {
  private val zona = ZoneId.of("Europe/Rome")
  // Un venerdì.
  private val adesso: ZonedDateTime = ZonedDateTime.of(2026, 12, 25, 12, 0, 0, 0, zona)
  private val sole = Sole(true, Instant.parse("2026-12-26T06:40:00Z"), Instant.parse("2026-12-25T15:39:00Z"))

  private fun automazione(configurazione: String, attiva: Boolean = true) =
    Automazione("automation.a", "A", attiva, true).con(Json.parseToJsonElement(configurazione).jsonObject)

  private fun quando(configurazione: String) = automazione(configurazione).descrizione(sole, adesso)

  @Test
  fun `a un'ora fissa, oggi o domani`() {
    assertEquals("Oggi 18:30", quando("""{"triggers":[{"trigger":"time","at":"18:30:00"}]}"""))
    assertEquals("Domani 10:00", quando("""{"trigger":{"platform":"time","at":"10:00"}}"""))
    assertEquals("Oggi 13:00", quando("""{"triggers":[{"trigger":"time","at":["18:30:00","13:00:00"]}]}"""))
  }

  @Test
  fun `solo nei giorni scelti, nell'innesco o nelle condizioni`() {
    assertEquals("Lunedì 18:30", quando("""{"triggers":[{"trigger":"time","at":"18:30:00","weekday":["mon"]}]}"""))
    assertEquals(
      "Domani 18:30",
      quando("""{"triggers":[{"trigger":"time","at":"18:30:00"}],"conditions":[{"condition":"time","weekday":["sat","sun"]}]}"""),
    )
  }

  @Test
  fun `con il sole, anche in anticipo`() {
    assertEquals("Oggi 16:39", quando("""{"triggers":[{"trigger":"sun","event":"sunset"}]}"""))
    assertEquals("Oggi 16:09", quando("""{"triggers":[{"trigger":"sun","event":"sunset","offset":"-00:30:00"}]}"""))
    assertEquals("Domani 07:40", quando("""{"triggers":[{"trigger":"sun","event":"sunrise"}]}"""))
    // L'anticipo di oggi è già passato: vale quello di domani.
    assertEquals("Domani 11:39", quando("""{"triggers":[{"trigger":"sun","event":"sunset","offset":"-05:00:00"}]}"""))
  }

  @Test
  fun `se l'orario non si può leggere resta l'ultima volta`() {
    fun ultima(quando: String) = Automazione("automation.a", "A", true, true, ultima = Instant.parse(quando)).descrizione(sole, adesso)
    assertEquals("Ultima volta oggi 07:30", ultima("2026-12-25T06:30:00Z"))
    assertEquals("Ultima volta ieri 16:39", ultima("2026-12-24T15:39:00Z"))
    assertEquals("Ultima volta 2 dicembre", ultima("2026-12-02T15:39:00Z"))
  }

  @Test
  fun `senza un orario non se ne inventa uno`() {
    assertEquals("Attiva", quando("""{"triggers":[{"trigger":"state","entity_id":"light.a"}]}"""))
    assertEquals("Attiva", quando("""{"triggers":[{"trigger":"time","at":"input_datetime.sveglia"}]}"""))
    assertEquals("Attiva", quando("""{"triggers":[{"trigger":"time","at":"18:00:00","enabled":false}]}"""))
    val sospesa = automazione("""{"triggers":[{"trigger":"time","at":"18:30:00"}]}""", attiva = false)
    assertNull(sospesa.prossima(sole, adesso))
    assertEquals("Sospesa", sospesa.descrizione(sole, adesso))
  }
}
