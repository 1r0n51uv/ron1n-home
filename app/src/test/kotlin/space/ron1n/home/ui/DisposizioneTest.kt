package space.ron1n.home.ui

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import space.ron1n.home.casa.Automazione
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Console
import space.ron1n.home.casa.Consumo
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.Pasti
import space.ron1n.home.casa.Ritiro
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
  fun `quella iniziale segue la casa e sta in una schermata`() {
    val piena =
      casa.copy(
        console = Console("PlayStation", "off", null, null, 1, 0, emptyList()),
        consumi = listOf(Consumo("B", "Cucina", "sensor.b", null, 5.0)),
        automazioni = listOf(Automazione("automation.a", "A", attiva = true, raggiungibile = true)),
      )
    val sua = predefinita(piena, conNuvio = true)
    assertTrue(senzaSovrapposizioni(sua))
    assertTrue(sua.righe <= 7)
    assertTrue(sua.map { it.tipo }.containsAll(listOf(TipoWidget.CONSUMI, TipoWidget.CONSOLE, TipoWidget.NUVIO, TipoWidget.AUTOMAZIONI)))
    assertFalse(griglia.any { it.tipo in setOf(TipoWidget.CONSUMI, TipoWidget.CONSOLE, TipoWidget.NUVIO) })
  }

  @Test
  fun `chi c'era sotto scende`() {
    val dopo = griglia.sposta(ora, 2, 0)
    assertEquals(2 to 0, dopo.first { it.chiave == ora }.let { it.x to it.y })
    assertEquals(2, dopo.first { it.chiave == "DISPOSITIVO light.a" }.y)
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
    assertEquals(1 to 1, griglia.ridimensiona(ora, 0, 0).first { it.chiave == ora }.let { it.larga to it.alta })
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

  @Test
  fun `da aggiungere c'è solo quello che manca, per sezione`() {
    val carte = daAggiungere(griglia, casa, conNuvio = false)
    // Ora, meteo, scene, robot e dispositivi ci sono già; console, PC, Nuvio e ron1nOS non esistono.
    assertEquals(
      mapOf(
        Categoria.INFORMAZIONI to listOf(TipoWidget.CONSUMI),
        Categoria.CASA to listOf(TipoWidget.STANZE, TipoWidget.ACCESI, TipoWidget.AUTOMAZIONI),
        Categoria.MULTIMEDIA to listOf(TipoWidget.LETTORE),
      ),
      carte.mapValues { (_, sue) -> sue.map { it.tipo } },
    )
    assertEquals(TipoWidget.NUVIO, daAggiungere(griglia, casa, conNuvio = true).getValue(Categoria.MULTIMEDIA).last().tipo)
  }

  @Test
  fun `da aggiungere i dispositivi sono uno per carta e le sezioni in ordine`() {
    val carte = daAggiungere(emptyList(), casa, conNuvio = false)
    assertEquals(Categoria.entries, carte.keys.toList())
    assertEquals(listOf("light.a", "switch.b", "vacuum.r"), carte.getValue(Categoria.DISPOSITIVI).map { it.cosa })
    val tutte = carte.values.flatten().fold(emptyList<Posto>()) { g, p -> g.aggiungi(p.tipo, p.cosa) }
    assertTrue(senzaSovrapposizioni(tutte))
    assertTrue(daAggiungere(tutte, casa, conNuvio = false).isEmpty())
  }

  @Test
  fun `rifiuti e pasti ci sono solo se arrivano i dati`() {
    val tipi = setOf(TipoWidget.RIFIUTI, TipoWidget.PASTI)
    val oggi = LocalDate.of(2026, 12, 30)
    val conDati = casa.copy(rifiuti = listOf(Ritiro(oggi, emptyList())), pasti = Pasti(oggi, emptyList()))
    assertTrue(predefinita(conDati).map { it.tipo }.containsAll(tipi))
    assertTrue(senzaSovrapposizioni(predefinita(conDati)))
    assertFalse(griglia.any { it.tipo in tipi })
    assertEquals(tipi, daAggiungere(griglia, conDati, conNuvio = false).getValue(Categoria.INFORMAZIONI).map { it.tipo }.toSet() - TipoWidget.CONSUMI)
  }
}
