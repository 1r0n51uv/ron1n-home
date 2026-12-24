package space.ron1n.home.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SfocataTest {
  private val nero = 0xFF000000.toInt()
  private val bianco = 0xFFFFFFFF.toInt()

  @Test
  fun `una tinta unita resta uguale, anche ai bordi`() {
    val tinta = 0xFF336699.toInt()
    assertTrue(sfoca(IntArray(12 * 7) { tinta }, 12, 7, 4).all { it == tinta })
  }

  @Test
  fun `righe sottili come quelle di un testo si perdono nel fondo`() {
    val righe = IntArray(40 * 40) { if (it % 40 % 2 == 0) bianco else nero }
    val grigi = sfoca(righe, 40, 40, 4).map { it and 0xFF }
    // Lontano dai bordi non resta quasi differenza tra riga e spazio.
    val centro = (15 until 25).map { grigi[20 * 40 + it] }
    assertTrue(centro.max() - centro.min() <= 2)
  }

  @Test
  fun `un punto si allarga allo stesso modo nelle due direzioni`() {
    val punti = IntArray(31 * 31) { nero }.also { it[15 * 31 + 15] = bianco }
    val esito = sfoca(punti, 31, 31, 1)
    assertEquals(esito[15 * 31 + 17], esito[17 * 31 + 15])
    assertTrue(esito[15 * 31 + 15] and 0xFF in 1..60)
  }
}
