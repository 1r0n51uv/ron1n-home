package space.ron1n.home.casa

import java.time.LocalDate
import java.time.LocalTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PastiTest {
  private val id = "11111111-2222-3333-4444-555555555555"
  private val foto = "/api/v1/nutrition/recipes/$id/photo?v=3"
  private val oggi = LocalDate.of(2026, 12, 30)

  private fun entita(testo: String) = Entita("ok", Json.parseToJsonElement(testo).jsonObject)

  private fun leggi(pasti: String, pronte: String = "[]") =
    pasti(mapOf("sensor.ron1nos_pasti" to entita(pasti), "sensor.ron1nos_foto" to entita("""{"pronte": $pronte}""")))

  private fun pranzo(immagine: String) =
    """{"date": "2026-12-30", "meals": [{"slot": "lunch", "time": "13:00", "state": "planned", "name": "Farro", "kcal": 540.4,
      "imageUrl": $immagine, "items": [{"name": "Farro", "grams": 80}], "steps": ["Cuoci."]}], "tasks": []}"""

  @Test
  fun `legge piatti e cose da preparare`() {
    val p =
      leggi(
        """{"date": "2026-12-30",
          "meals": [{"slot": "dinner", "time": "20:30", "state": "eaten", "name": "Zuppa", "kcal": 300, "imageUrl": "https://esempio.it/z.jpg", "items": [], "steps": []},
                    {"slot": "merenda", "name": "Boh"}],
          "tasks": [{"id": "a/b", "title": "Scongela il pesce", "dueDate": "2026-12-30", "dueTime": "21:00", "meal": {"date": "2026-12-31", "slot": "lunch", "name": "Merluzzo"}}]}"""
      )!!
    assertEquals(listOf(Piatto(Pasto.CENA, LocalTime.of(20, 30), "Zuppa", 300, fatto = true, immagine = "https://esempio.it/z.jpg")), p.piatti)
    assertEquals("Fatto · 300 kcal", p.piatti.single().descrizione())
    assertEquals(listOf(Avviso("a/b", "Scongela il pesce", oggi.atTime(21, 0), oggi.plusDays(1), Pasto.PRANZO, "Merluzzo")), p.avvisi)
    assertEquals("alle 21:00 · per domani a pranzo", p.avvisi.single().descrizione(oggi))
    assertEquals("ieri alle 21:00 · per oggi a pranzo", p.avvisi.single().descrizione(oggi.plusDays(1)))
  }

  @Test
  fun `una foto generata si chiede solo quando Home Assistant l'ha copiata`() {
    assertNull(leggi(pranzo("\"$foto\""))!!.piatti.single().immagine)
    val p = leggi(pranzo("\"$foto\""), "[\"$foto\"]")!!
    assertEquals("/local/ron1nos/$id.jpg#pasto · $id · 3", p.piatti.single().immagine)
    assertEquals(listOf(p.piatti.single().immagine), p.foto())
    assertEquals(listOf(Ingrediente("Farro", 80)), p.piatti.single().ingredienti)
    assertEquals("13:00 · 540 kcal", p.piatti.single().descrizione())
    assertNull(leggi(pranzo("null"))!!.piatti.single().immagine)
    assertNull(leggi(pranzo("\"/altro\""), "[\"/altro\"]")!!.piatti.single().immagine)
  }

  @Test
  fun `senza ron1nOS non ci sono pasti`() {
    assertNull(pasti(emptyMap()))
    assertNull(pasti(mapOf("sensor.ron1nos_pasti" to Entita("unavailable", emptyMap()))))
  }

  @Test
  fun `il prossimo piatto segue l'ora e quello che è già segnato`() {
    fun piatto(pasto: Pasto, ora: Int, fatto: Boolean = false) = Piatto(pasto, LocalTime.of(ora, 0), pasto.nome, 0, fatto)
    val p = Pasti(oggi, listOf(piatto(Pasto.COLAZIONE, 8, true), piatto(Pasto.PRANZO, 13), piatto(Pasto.CENA, 20)))
    fun alle(ore: Int, minuti: Int) = p.prossimo(oggi.atTime(ore, minuti))?.pasto
    assertEquals(Pasto.PRANZO, alle(7, 0))
    assertEquals(Pasto.PRANZO, alle(14, 30))
    assertEquals(Pasto.CENA, alle(14, 31))
    // Tardi resta l'ultimo da segnare.
    assertEquals(Pasto.CENA, alle(23, 0))
    assertNull(p.prossimo(oggi.plusDays(1).atTime(0, 0)))
    assertNull(Pasti(oggi, listOf(piatto(Pasto.CENA, 20, true))).prossimo(oggi.atTime(19, 0)))
  }

  @Test
  fun `i giorni si dicono a voce`() {
    assertEquals(listOf("ieri", "oggi", "domani", "venerdì", "mercoledì 6"), listOf(-1L, 0, 1, 2, 7).map { oggi.plusDays(it).aVoce(oggi) })
  }
}
