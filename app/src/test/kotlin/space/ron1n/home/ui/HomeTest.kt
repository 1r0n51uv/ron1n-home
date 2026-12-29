package space.ron1n.home.ui

import androidx.compose.ui.geometry.Offset
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import space.ron1n.home.casa.Punto
import space.ron1n.home.casa.Sole
import space.ron1n.home.casa.Storico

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
  fun `Vetro chiaro resta di giorno e Vetro scuro di notte, ron1n segue il sole`() {
    val giorno = Astro(true, 0.3f)
    val notte = Astro(false, 0.3f)
    assertEquals(giorno, VETRO_CHIARO.vede(notte))
    assertEquals(notte, VETRO_SCURO.vede(giorno))
    assertEquals(listOf(giorno, notte), listOf(giorno, notte).map(RON1N::vede))
  }

  @Test
  fun `il cielo passa da un'ora all'altra senza salti`() {
    for (tema in listOf(RON1N, VETRO_CHIARO, VETRO_SCURO)) {
      for ((quando, cielo) in tema.cieli) assertEquals(cielo.aria, tema.cieli.cielo(quando).aria)
      val fine = if (tema === VETRO_CHIARO) 1f else 2f
      assertEquals(tema.cieli.last().second.aria, tema.cieli.cielo(fine).aria)
    }
    assertEquals(0.05f, RON1N.cieli.cielo(0.75f).stelle, 0.001f)
  }

  @Test
  fun `lo scenario cambia ogni minuto e dipende dall'ora`() {
    val giorno = (0..3).map { scenario(alle(12, it), Astro(true, 0.5f)) }
    assertEquals(4, giorno.toSet().size)
    assertFalse(Scenario.CITTA in giorno)
    assertTrue(Scenario.CITTA in (0..4).map { scenario(alle(22, it), Astro(false, 0.4f)) })
    // All'alba non si resta tra le canne.
    assertFalse(Scenario.BAMBU in (0..4).map { scenario(alle(8, it), Astro(true, 0.05f)) })
  }

  @Test
  fun `l'onda va da ieri ad adesso, rispetto al massimo`() {
    val adesso = alle(12).toInstant()
    fun punto(minutiFa: Long, watt: Double) = Punto(adesso.minusSeconds(minutiFa * 60).toEpochMilli(), watt)
    val prese = listOf(Storico(watt = listOf(punto(10, 100.0), punto(20, 300.0), punto(3000, 900.0))), Storico(watt = listOf(punto(10, 200.0))))
    val onde = onde(prese, 100.0, adesso)
    assertEquals(49, onde.size)
    // Media di ogni presa nella mezz'ora, poi la somma: 200 e 200.
    assertEquals(1f, onde[47], 0.001f)
    assertEquals(0.25f, onde[48], 0.001f)
    assertEquals(0.05f, onde[0], 0.001f)
    assertTrue(onde(emptyList(), 0.0, adesso).all { it == 0.05f })
  }

  @Test
  fun `l'onda è piana sulle cime e segue la salita`() {
    val punti = listOf(0f, 1f, 2f, 3f, 3f, 0f).mapIndexed { i, y -> Offset(i.toFloat(), y) }
    assertEquals(listOf(0f, 1f, 1f, 0f, 0f, 0f), pendenze(punti))
  }

  @Test
  fun `la data ha il mese minuscolo`() = assertEquals("Martedì 29 dicembre", alle(9).perEsteso())

  @Test
  fun `la giornata si chiude a mezzanotte`() {
    assertEquals(0f, parteDelGiorno(alle(0)), 0f)
    assertEquals(0.75f, parteDelGiorno(alle(18)), 0f)
  }
}
