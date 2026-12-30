package space.ron1n.home.casa

import java.time.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

class RifiutiTest {
  private fun leggi(giorni: String) = rifiuti(mapOf("sensor.rifiuti" to Entita("2026-12-30", Json.parseToJsonElement("""{"giorni": $giorni}""").jsonObject)))

  @Test
  fun `le sere arrivano da Home Assistant, in ordine`() {
    val sere =
      leggi("""[{"data": "2026-12-31", "tipi": ["umido", "plastica"]}, {"data": "2026-12-30", "tipi": []}, {"data": "2027-01-01", "tipi": ["indifferenziato"]}]""")
    assertEquals(
      listOf(
        Ritiro(LocalDate.of(2026, 12, 30), emptyList()),
        Ritiro(LocalDate.of(2026, 12, 31), listOf(Rifiuto.PLASTICA, Rifiuto.UMIDO)),
        Ritiro(LocalDate.of(2027, 1, 1), listOf(Rifiuto.INDIFFERENZIATO)),
      ),
      sere,
    )
    assertEquals(listOf(Rifiuto.INDIFFERENZIATO), sere.dopo(LocalDate.of(2026, 12, 31)).single().tipi)
    assertEquals(2, sere.dopo(LocalDate.of(2026, 12, 29)).size)
  }

  @Test
  fun `quello che non si capisce si salta`() {
    assertEquals(listOf(Ritiro(LocalDate.of(2026, 12, 30), listOf(Rifiuto.VETRO))), leggi("""[{"data": "boh", "tipi": ["carta"]}, 3, {"data": "2026-12-30", "tipi": ["vetro", "altro"]}]"""))
    assertEquals(emptyList<Ritiro>(), rifiuti(emptyMap()))
    assertEquals(emptyList<Ritiro>(), rifiuti(mapOf("sensor.rifiuti" to Entita("unavailable", emptyMap()))))
  }

  @Test
  fun `si leggono come una frase`() {
    assertEquals("Plastica e umido", listOf(Rifiuto.PLASTICA, Rifiuto.UMIDO).inParole())
    assertEquals("Vetro", listOf(Rifiuto.VETRO).inParole())
    assertEquals("", emptyList<Rifiuto>().inParole())
  }
}
