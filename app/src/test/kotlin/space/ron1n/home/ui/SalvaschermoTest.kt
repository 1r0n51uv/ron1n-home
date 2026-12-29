package space.ron1n.home.ui

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import space.ron1n.home.casa.Sole

class SalvaschermoTest {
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
  fun `la data ha il mese minuscolo`() = assertEquals("Martedì 29 dicembre", alle(9).perEsteso())

  @Test
  fun `il cielo segue il sole vero in ogni tema, senza salti`() {
    for (tema in listOf(RON1N, VETRO_CHIARO, VETRO_SCURO)) {
      for (i in 0..200) {
        val cielo = tema.cieli.cielo(i / 100f)
        // Di giorno niente stelle piene, a metà notte tutte.
        if (i in 20..80) assertTrue(cielo.stelle < 0.1f)
        if (i == 150) assertEquals(1f, cielo.stelle, 0f)
      }
    }
    assertEquals(0.05f, RON1N.cieli.cielo(0.75f).stelle, 0.001f)
  }

  @Test
  fun `il paesaggio cambia ogni minuto e li mostra tutti`() {
    val giorno = (0..59).map { paesaggio(alle(12, it), Astro(true, 0.5f)) }
    val notte = (0..59).map { paesaggio(alle(22, it), Astro(false, 0.4f)) }
    for (fila in listOf(giorno, notte)) assertTrue(fila.zipWithNext().all { (a, b) -> a !== b })
    // Le lanterne e il bivacco solo di notte.
    assertEquals(PAESAGGI.toSet() - Lanterne - Bivacco, giorno.toSet())
    assertEquals(PAESAGGI.toSet(), notte.toSet())
  }

  @Test
  fun `le cose succedono ogni tanto e poi smettono`() {
    assertEquals(0f, evento(20f, ogni = 10f, dura = 2f)!!, 0f)
    assertEquals(0.5f, evento(21f, ogni = 10f, dura = 2f)!!, 0f)
    assertNull(evento(22f, ogni = 10f, dura = 2f))
    assertEquals(0.5f, evento(18f, ogni = 10f, dura = 2f, sfasa = 3f)!!, 0f)
    assertEquals(listOf(1, 2), listOf(volta(19f, 10f), volta(20f, 10f)))
  }

  @Test
  fun `compare e sparisce piano`() {
    assertEquals(listOf(0f, 1f, 0f), listOf(0f, 0.5f, 1f).map { sfuma(it) })
    assertEquals(listOf(0f, 0.5f, 1f, 1f), listOf(-1f, 0.5f, 1f, 3f).map(::dolce))
    // Stesso numero, stessa sorte: tra un fotogramma e l'altro niente trema.
    assertEquals(sorte(12, 3), sorte(12, 3), 0f)
    assertTrue((0..500).all { sorte(it) in 0f..1f })
  }
}
