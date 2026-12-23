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
import space.ron1n.home.casa.Tinta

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
  /** Le barre di un grafico non in evidenza. */
  val barra = Color.White.copy(alpha = 0.45f)
  val bordo = Color.White.copy(alpha = 0.12f)
  /** Il pannello sopra le schermate: pieno, qui la sfocatura non c'è. */
  val sopra = Color(0xFF1B1616)
  val velo = Color.Black.copy(alpha = 0.6f)
  /** Sulla home sfocata, perché ora e pulsanti si leggano anche sopra i riquadri chiari. */
  val veloBlocco = Color.Black.copy(alpha = 0.5f)
  val luce = Color(0xFFFFC27A)
  val bagliore = Color(0xFF8A1414)
}

/** Il colore del pulsante: più chiaro di quello mandato alla luce, come appare acceso. */
val Tinta.campione: Color
  get() =
    when (this) {
      Tinta.CALDO -> Colori.luce
      Tinta.NEUTRO -> Color(0xFFFFE3B8)
      Tinta.FREDDO -> Color(0xFFF4F6FF)
      Tinta.AZZURRO -> Color(0xFF8FC0FF)
      Tinta.VIOLA -> Color(0xFFB79CFF)
      Tinta.ROSA -> Color(0xFFFF9CC8)
      Tinta.VERDE -> Color(0xFF7FE3B0)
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
