package space.ron1n.home.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val RIDUZIONE = 8
private const val RAGGIO = 4
private const val OGNI_MS = 1_000L

/**
 * Il [contenuto], sfocato quando è [attiva]: si aggiorna ogni secondo, non si
 * tocca e non si legge. Android 10 non sa sfocare dal vivo: si disegna
 * rimpicciolito, si sfoca quella copia e la si ingrandisce. Senza [legge]
 * nemmeno TalkBack arriva ai comandi.
 */
@Composable
fun Sfocata(attiva: Boolean, legge: Boolean, contenuto: @Composable () -> Unit) {
  val livello = rememberGraphicsLayer()
  var copia by remember { mutableStateOf<ImageBitmap?>(null) }

  LaunchedEffect(livello, attiva) {
    copia = null
    while (attiva) {
      withFrameNanos {}
      if (livello.size != IntSize.Zero) {
        val piccola = livello.toImageBitmap().asAndroidBitmap()
        copia = withContext(Dispatchers.Default) { sfoca(piccola).asImageBitmap() }
        delay(OGNI_MS)
      }
    }
  }

  val sfocatura =
    Modifier.drawWithContent {
        val misura = IntSize(size.width.toInt(), size.height.toInt())
        livello.record(size = misura / RIDUZIONE) {
          scale(1f / RIDUZIONE, pivot = Offset.Zero) { this@drawWithContent.drawContent() }
        }
        drawRect(Colori.fondo)
        copia?.let { drawImage(it, dstSize = misura, filterQuality = FilterQuality.Medium) }
        drawRect(Colori.veloBlocco)
      }
      .pointerInput(Unit) {
        awaitPointerEventScope {
          while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
      }

  Box(
    Modifier.fillMaxSize()
      .then(if (attiva) sfocatura else Modifier)
      .then(if (legge) Modifier else Modifier.clearAndSetSemantics {}),
  ) {
    contenuto()
  }
}

internal fun sfoca(immagine: Bitmap, raggio: Int = RAGGIO): Bitmap {
  // Dal livello può arrivare una copia che sta solo nella memoria grafica.
  val leggibile = immagine.copy(Bitmap.Config.ARGB_8888, false)
  val (largo, alto) = leggibile.width to leggibile.height
  val punti = IntArray(largo * alto)
  leggibile.getPixels(punti, 0, largo, 0, 0, largo, alto)
  return Bitmap.createBitmap(sfoca(punti, largo, alto, raggio), largo, alto, Bitmap.Config.ARGB_8888)
}

/** Tre medie di fila, in orizzontale e in verticale: quasi una gaussiana. I punti sono opachi. */
internal fun sfoca(punti: IntArray, largo: Int, alto: Int, raggio: Int): IntArray {
  var da = punti.copyOf()
  var a = IntArray(punti.size)
  repeat(3) {
    media(da, a, righe = alto, lunghezza = largo, passo = 1, salto = largo, raggio)
    media(a, da, righe = largo, lunghezza = alto, passo = largo, salto = 1, raggio)
  }
  return da
}

private fun media(da: IntArray, a: IntArray, righe: Int, lunghezza: Int, passo: Int, salto: Int, raggio: Int) {
  val quanti = raggio * 2 + 1
  for (riga in 0 until righe) {
    val inizio = riga * salto
    fun punto(i: Int) = da[inizio + i.coerceIn(0, lunghezza - 1) * passo]
    var r = 0
    var g = 0
    var b = 0
    for (i in -raggio..raggio) {
      val p = punto(i)
      r += p shr 16 and 0xFF
      g += p shr 8 and 0xFF
      b += p and 0xFF
    }
    for (i in 0 until lunghezza) {
      a[inizio + i * passo] = (0xFF shl 24) or (r / quanti shl 16) or (g / quanti shl 8) or (b / quanti)
      val entra = punto(i + raggio + 1)
      val esce = punto(i - raggio)
      r += (entra shr 16 and 0xFF) - (esce shr 16 and 0xFF)
      g += (entra shr 8 and 0xFF) - (esce shr 8 and 0xFF)
      b += (entra and 0xFF) - (esce and 0xFF)
    }
  }
}
