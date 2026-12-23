@file:OptIn(ExperimentalTextApi::class)

package space.ron1n.home.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import space.ron1n.home.R

/** Token del tema ron1n, gli stessi di ron1nOS (HOME-009). */
object Colori {
  val fondo = Color(0xFF070707)
  val chiaro = Color(0xFFF2F2F2)
  val tenue = chiaro.copy(alpha = 0.75f)
  val rosso = Color(0xFFFF2A2A)
  val rossoTesto = Color(0xFFFF8A8A)
  val suRosso = Color(0xFF0A0A0A)
  val vetro = Color.White.copy(alpha = 0.09f)
  val vetroForte = Color.White.copy(alpha = 0.14f)
  val vetroAttivo = Color.White.copy(alpha = 0.24f)
  val bordo = Color.White.copy(alpha = 0.12f)
  val bagliore = Color(0xFF8A1414)
}

private fun variabile(id: Int, peso: FontWeight) =
  Font(id, peso, variationSettings = FontVariation.Settings(FontVariation.weight(peso.weight)))

object Caratteri {
  val titoli =
    FontFamily(Font(R.font.chakra_petch_semibold, FontWeight.SemiBold), Font(R.font.chakra_petch_bold, FontWeight.Bold))
  val testi =
    FontFamily(
      variabile(R.font.ibm_plex_sans, FontWeight.Medium),
      variabile(R.font.ibm_plex_sans, FontWeight.SemiBold),
    )
  val numeri =
    FontFamily(
      variabile(R.font.jetbrains_mono, FontWeight.Medium),
      variabile(R.font.jetbrains_mono, FontWeight.SemiBold),
    )
}

fun titolo(misura: TextUnit) =
  TextStyle(fontFamily = Caratteri.titoli, fontWeight = FontWeight.Bold, fontSize = misura, color = Colori.chiaro)

fun testo(misura: TextUnit, colore: Color = Colori.chiaro, peso: FontWeight = FontWeight.Medium) =
  TextStyle(fontFamily = Caratteri.testi, fontWeight = peso, fontSize = misura, color = colore)

fun numeri(misura: TextUnit) =
  TextStyle(fontFamily = Caratteri.numeri, fontWeight = FontWeight.SemiBold, fontSize = misura, color = Colori.chiaro)
