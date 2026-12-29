package space.ron1n.home.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import space.ron1n.home.casa.Punto

/** Oltre questo intervallo senza dati la linea si interrompe. */
private const val BUCO_MS = 15 * 60_000L

/** Una linea nel tempo tra [inizio] e [fine], da 0 a [massimo]; [scelto] è il punto sotto il dito. */
@Composable
fun Linea(punti: List<Punto>, inizio: Long, fine: Long, massimo: Double, scelto: Punto?, modifier: Modifier = Modifier) {
  Canvas(modifier) {
    griglia()
    fun x(p: Punto) = (p.inizio - inizio).toFloat() / (fine - inizio) * size.width
    fun y(p: Punto) = size.height * (1 - (p.valore / massimo).toFloat().coerceIn(0f, 1f))
    for (tratto in tratti(punti)) {
      val linea = Path().apply { tratto.forEachIndexed { i, p -> if (i == 0) moveTo(x(p), y(p)) else lineTo(x(p), y(p)) } }
      val area =
        Path().apply {
          addPath(linea)
          lineTo(x(tratto.last()), size.height)
          lineTo(x(tratto.first()), size.height)
          close()
        }
      drawPath(area, Colori.vetro)
      drawPath(linea, Colori.testo, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    if (scelto != null) {
      drawLine(Colori.tenue, Offset(x(scelto), 0f), Offset(x(scelto), size.height), 1.dp.toPx())
      drawCircle(Colori.testo, 5.dp.toPx(), Offset(x(scelto), y(scelto)))
    }
  }
}

/** Il punto più vicino a [istante], se lì ci sono dati. */
internal fun vicino(punti: List<Punto>, istante: Long): Punto? =
  punti.minByOrNull { abs(it.inizio - istante) }?.takeIf { abs(it.inizio - istante) <= BUCO_MS }

internal fun tratti(punti: List<Punto>): List<List<Punto>> {
  val tratti = mutableListOf<MutableList<Punto>>()
  for (p in punti) {
    val ultimo = tratti.lastOrNull()
    if (ultimo == null || p.inizio - ultimo.last().inizio > BUCO_MS) tratti += mutableListOf(p) else ultimo += p
  }
  return tratti
}

/** Una barra per valore, da 0 a [massimo]; quella [scelta] è piena, le altre più tenui. [colore] serve dove il fondo è già pieno. */
@Composable
fun Barre(valori: List<Double>, massimo: Double, scelta: Int, modifier: Modifier = Modifier, colore: Color? = null) {
  Canvas(modifier) {
    griglia()
    val posto = size.width / valori.size
    val larga = minOf(posto - 2.dp.toPx(), 40.dp.toPx())
    val angolo = 4.dp.toPx()
    valori.forEachIndexed { i, v ->
      val alta = size.height * (v / massimo).toFloat().coerceIn(0f, 1f)
      if (alta <= 0f) return@forEachIndexed
      val sinistra = posto * i + (posto - larga) / 2
      // Tonda solo in cima: la base poggia sull'asse.
      val barra =
        Path().apply {
          val r = CornerRadius(minOf(angolo, alta))
          addRoundRect(
            RoundRect(
              Rect(Offset(sinistra, size.height - alta), Size(larga, alta)),
              topLeft = r,
              topRight = r,
            ),
          )
        }
      drawPath(barra, if (colore != null) colore.copy(alpha = if (i == scelta) 1f else 0.4f) else if (i == scelta) Colori.barraScelta else Colori.barra)
    }
  }
}

private fun DrawScope.griglia() {
  for (y in listOf(0f, size.height / 2, size.height)) drawLine(Colori.linea, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
}

/**
 * Il dito sul grafico ne legge un punto: vibra al tocco (HOME-013) e passa la
 * posizione da 0 a 1, null quando si alza. Non consuma, così la pagina scorre.
 */
fun Modifier.siLegge(onPosizione: (Float?) -> Unit): Modifier = composed {
  val vista = LocalView.current
  val posizione by rememberUpdatedState(onPosizione)
  pointerInput(Unit) {
    awaitEachGesture {
      val giu = awaitFirstDown()
      vista.vibra()
      try {
        posizione((giu.position.x / size.width).coerceIn(0f, 1f))
        while (true) {
          val dito = awaitPointerEvent().changes.first()
          if (!dito.pressed || dito.isConsumed) break
          posizione((dito.position.x / size.width).coerceIn(0f, 1f))
        }
      } finally {
        posizione(null)
      }
    }
  }
}
