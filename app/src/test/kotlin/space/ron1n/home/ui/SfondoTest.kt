package space.ron1n.home.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SfondoTest {
  private fun contrasto(sotto: Color, testo: Color): Float {
    val (a, b) = listOf(testo.compositeOver(sotto).luminance(), sotto.luminance()).sortedDescending()
    return (a + 0.05f) / (b + 0.05f)
  }

  @Test
  fun `le scritte si leggono in ogni tema anche sull'immagine peggiore`() {
    for (tema in listOf(RON1N, VETRO_CHIARO, VETRO_SCURO)) {
      val tinta = tema.veloBlocco.copy(alpha = 1f)
      val testo = tema.testo.copy(alpha = 0.75f)
      val alpha = velo(Color.Black, Color.White, tinta, testo)
      for (punto in listOf(Color.Black, Color.White, Color.Red)) assertTrue(contrasto(tinta.copy(alpha = alpha).compositeOver(punto), testo) >= 4.5f)
      assertTrue(alpha < 0.75f)
    }
  }

  @Test
  fun `un'immagine già adatta si copre poco`() {
    assertEquals(0.35f, velo(Color.Black, Color(0xFF303030), Color.Black, Color.White), 0.001f)
    assertEquals(0.35f, velo(Color(0xFFE0E0E0), Color.White, Color.White, Color.Black), 0.001f)
  }

  @Test
  fun `pochi punti di luce non contano in uno sfondo nitido`() {
    val punti = IntArray(100) { if (it == 7) 0xFFFFFFFF.toInt() else 0xFF303030.toInt() }
    assertEquals(Color.White, estremi(punti, 0f).second)
    assertEquals(Color(0xFF303030), estremi(punti, 0.03f).second)
  }

  @Test
  fun `una locandina riempie una carta larga e una alta senza deformarsi`() {
    assertEquals(48 to 24, ritaglio(48, 72, 2f))
    assertEquals(36 to 72, ritaglio(48, 72, 0.5f))
    assertEquals(48 to 1, ritaglio(48, 72, 100f))
  }
}
