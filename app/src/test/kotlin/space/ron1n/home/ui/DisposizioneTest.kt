package space.ron1n.home.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.Tipo

class DisposizioneTest {
  private val casa =
    Casa(
      dispositivi =
        listOf(
          Dispositivo("light.a", "A", "Cucina", Tipo.LUCE, "on"),
          Dispositivo("switch.b", "B", "Cucina", Tipo.PRESA, "off"),
          Dispositivo("vacuum.r", "R", null, Tipo.ROBOT, "docked"),
        ),
    )
  private val griglia = predefinita(casa)
  private val ora = TipoWidget.ORA.let { "$it " }

  private fun senzaSovrapposizioni(posti: List<Posto>) =
    posti.indices.all { i -> posti.indices.all { j -> i == j || !posti[i].tocca(posti[j]) } } && posti.all { it.x >= 0 && it.x + it.larga <= COLONNE }

  @Test
  fun `quella iniziale non si sovrappone`() {
    assertTrue(senzaSovrapposizioni(griglia))
  }

  @Test
  fun `chi c'era sotto scende`() {
    val dopo = griglia.sposta(ora, 2, 0)
    assertEquals(2 to 0, dopo.first { it.chiave == ora }.let { it.x to it.y })
    assertEquals(2, dopo.first { it.tipo == TipoWidget.METEO }.y)
    assertTrue(senzaSovrapposizioni(dopo))
    assertEquals(griglia.map { it.chiave }, dopo.map { it.chiave })
  }

  @Test
  fun `non esce dai bordi`() {
    assertEquals(COLONNE - 2 to 0, griglia.sposta(ora, 20, -3).first { it.chiave == ora }.let { it.x to it.y })
  }

  @Test
  fun `si ridimensiona tra il minimo e il bordo`() {
    val grande = griglia.ridimensiona(ora, 20, 3)
    assertEquals(COLONNE to 3, grande.first { it.chiave == ora }.let { it.larga to it.alta })
    assertTrue(senzaSovrapposizioni(grande))
    assertEquals(2 to 2, griglia.ridimensiona(ora, 0, 0).first { it.chiave == ora }.let { it.larga to it.alta })
  }

  @Test
  fun `si toglie e si rimette nel primo spazio libero`() {
    val senza = griglia.togli(ora)
    assertFalse(senza.any { it.chiave == ora })
    assertEquals(0 to 0, senza.aggiungi(TipoWidget.ORA).first { it.chiave == ora }.let { it.x to it.y })
    assertEquals(griglia, griglia.aggiungi(TipoWidget.ORA))
  }

  @Test
  fun `si salva e si rilegge uguale`() {
    assertEquals(griglia, leggiGriglia(griglia.scrivi()))
    assertEquals(emptyList<Posto>(), leggiGriglia("VUOTA\nNUOVO 0 0 1 1\nORA 5 0 2 2\nORA a b"))
  }
}
