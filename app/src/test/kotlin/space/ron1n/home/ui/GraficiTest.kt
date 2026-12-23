package space.ron1n.home.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import space.ron1n.home.casa.Punto

class GraficiTest {
  @Test
  fun `la linea si interrompe dove mancano dati`() {
    val minuti = listOf(0L, 5, 10, 60, 65).map { Punto(it * 60_000, 1.0) }
    assertEquals(listOf(3, 2), tratti(minuti).map { it.size })
    assertEquals(emptyList<Any>(), tratti(emptyList()))
  }
}
