package space.ron1n.home.ui

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.Sole
import space.ron1n.home.casa.Tipo

class HomeTest {
  private fun alle(ore: Int, minuti: Int = 0) = ZonedDateTime.of(2026, 12, 29, ore, minuti, 0, 0, ZoneId.of("Europe/Rome"))

  private fun istante(giorno: Int, ore: Int): Instant = alle(ore).withDayOfMonth(giorno).toInstant()

  @Test
  fun `a metà del giorno il sole è in cima, a metà della notte la luna`() {
    val giorno = astro(alle(12), Sole(true, alba = istante(30, 8), tramonto = istante(29, 16)))
    assertTrue(giorno.sole)
    assertEquals(0.5f, giorno.strada, 0.001f)
    // Dopo mezzanotte alba e tramonto prossimi sono tutti e due di oggi.
    val notte = astro(alle(0), Sole(false, alba = istante(29, 8), tramonto = istante(29, 16)))
    assertFalse(notte.sole)
    assertEquals(0.5f, notte.strada, 0.001f)
  }

  @Test
  fun `senza notizie del sole il cielo segue l'orologio`() {
    assertEquals(Astro(true, 0.5f), astro(alle(13), null))
    assertEquals(Astro(false, 0.5f), astro(alle(1), null))
    assertEquals(Astro(false, 0f), astro(alle(19), null))
  }

  @Test
  fun `poche stanze prendono più finestre, troppe ne lasciano fuori qualcuna`() {
    assertEquals(listOf(null, null), finestre(emptyList<String>(), 2))
    assertEquals(listOf("a", "a", "a", "b", "b"), finestre(listOf("a", "b"), 5))
    assertEquals(listOf("a", "b"), finestre(listOf("a", "b", "c"), 2))
  }

  @Test
  fun `gli stati stanno sulle palette`() {
    fun d(tipo: Tipo, stato: String, percento: Int? = null, watt: Int? = null) = Dispositivo("x", "X", "Studio", tipo, stato, percento, watt = watt).inPalette()
    assertEquals("60%", d(Tipo.LUCE, "on", 60))
    assertEquals("82 W", d(Tipo.PRESA, "on", watt = 82))
    assertEquals("SPENTA", d(Tipo.PRESA, "off", watt = 0))
    assertEquals("NON RISPONDE", d(Tipo.PRESA, "unavailable"))
    assertEquals("SPENTA", d(Tipo.TV, "unavailable"))
    for (s in listOf("cleaning", "docked", "returning", "paused", "idle", "error", "unavailable")) assertTrue(s, d(Tipo.ROBOT, s, 100).length <= 12)
  }

  @Test
  fun `le palette partono dalla lettera vecchia e finiscono su quella nuova`() {
    assertEquals('A' to 1f, paletta('A', 'B', 3, 12, 0f))
    assertEquals('B' to 1f, paletta('A', 'B', 3, 12, 1f))
    // Quelle uguali non girano.
    assertEquals('A' to 1f, paletta('A', 'A', 3, 12, 0.5f))
    // Nemmeno l'ultima resta a metà.
    assertEquals('B', paletta('A', 'B', 11, 12, 0.999f).first)
  }

  @Test
  fun `la giornata si chiude a mezzanotte`() {
    assertEquals(0f, parteDelGiorno(alle(0)), 0f)
    assertEquals(0.75f, parteDelGiorno(alle(18)), 0f)
  }
}
