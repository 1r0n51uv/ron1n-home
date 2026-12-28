package space.ron1n.home.casa

import java.time.Instant
import java.time.ZoneId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

class PrevisioniTest {
  private fun evento(testo: String) = Json.parseToJsonElement(testo).jsonObject

  @Test
  fun `le ore vanno di due in due, da adesso in poi`() {
    val voci = (12..23).joinToString(",") { """{"condition":"cloudy","datetime":"2026-12-25T$it:00:00+00:00","temperature":${it - 10}.4}""" }
    val meteo = Meteo("cloudy", 9).con(Previsioni().con(evento("""{"type":"hourly","forecast":[$voci]}""")))
    val adesso = Instant.parse("2026-12-25T14:20:00Z").atZone(ZoneId.of("Europe/Rome"))
    assertEquals(listOf(6, 8, 10, 12), meteo.prossime(adesso).map { it.gradi })
  }

  @Test
  fun `minima e massima sono quelle di oggi`() {
    val oggi = Instant.now()
    val giorni =
      evento(
        """{"type":"daily","forecast":[
        {"condition":"rainy","datetime":"${oggi.minusSeconds(86_400)}","temperature":1,"templow":0},
        {"condition":"rainy","datetime":"$oggi","temperature":13.5,"templow":3.4}]}""",
      )
    val meteo = Meteo("rainy", 9).con(Previsioni().con(giorni))
    assertEquals(3 to 14, meteo.minima to meteo.massima)
  }

  @Test
  fun `una fonte senza previsioni non rompe niente`() {
    assertEquals(Previsioni(), Previsioni().con(evento("""{"type":"hourly","forecast":null}""")))
  }
}
