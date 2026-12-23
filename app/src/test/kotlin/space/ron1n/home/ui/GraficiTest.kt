package space.ron1n.home.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import space.ron1n.home.casa.Punto

class GraficiTest {
  @Test
  fun `dove non ci sono dati il dito non legge il punto più vicino`() {
    val punti = listOf(Punto(0, 1.0), Punto(300_000, 2.0))
    assertEquals(2.0, vicino(punti, 400_000)!!.valore, 0.0)
    assertEquals(null, vicino(punti, 3_600_000))
  }

  @Test
  fun `la linea si interrompe dove mancano dati`() {
    val minuti = listOf(0L, 5, 10, 60, 65).map { Punto(it * 60_000, 1.0) }
    assertEquals(listOf(3, 2), tratti(minuti).map { it.size })
    assertEquals(emptyList<Any>(), tratti(emptyList()))
  }
}
