package space.ron1n.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.ron1n.home.R

/** Lo sfondo del tema, uguale in tutte le schermate: tinta, bagliori e, in ron1n, i kanji appena visibili. */
@Composable
fun Fondo(contenuto: @Composable BoxScope.() -> Unit) {
  val tema = Colori.tema
  val kanji = painterResource(R.drawable.kanji)
  Box(
    // Disegnato una volta sola a metà misura: ricalcolare i bagliori a ogni fotogramma pesa sul tablet.
    Modifier.fillMaxSize().drawWithCache {
      val copia = ImageBitmap((size.width / 2).toInt().coerceAtLeast(1), (size.height / 2).toInt().coerceAtLeast(1))
      val meta = Size(copia.width.toFloat(), copia.height.toFloat())
      CanvasDrawScope().draw(this, layoutDirection, Canvas(copia), meta) {
        drawRect(tema.fondo)
        for (b in tema.bagliori) bagliore(b)
        if (tema.kanji) with(kanji) { draw(meta, alpha = 0.022f) }
      }
      onDrawBehind { drawImage(copia, dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.Low) }
    },
    content = contenuto,
  )
}

private fun DrawScope.bagliore(b: Bagliore) {
  val forza = b.colore.alpha
  drawRect(
    Brush.radialGradient(
      0f to b.colore,
      0.45f to b.colore.copy(alpha = forza * 0.42f),
      0.75f to b.colore.copy(alpha = forza * 0.1f),
      1f to b.colore.copy(alpha = 0f),
      center = Offset(size.width * b.x, size.height * b.y),
      radius = size.width * b.raggio,
    ),
  )
}

@Composable
fun Sigillo(lato: Dp, modifier: Modifier = Modifier) {
  val tinte = Colori.tema.sigillo
  Image(
    painterResource(R.drawable.sigillo),
    contentDescription = "ron1n",
    modifier.size(lato),
    colorFilter = remember(tinte) { tinte?.let { (fondo, segno) -> ColorFilter.colorMatrix(neutro(fondo, segno)) } },
  )
}

/** Il rosso del sigillo diventa [fondo] e il nero [segno]: il canale rosso, da 10 a 255, dice quanto c'è dell'uno e dell'altro. */
private fun neutro(fondo: Color, segno: Color): ColorMatrix {
  fun riga(verso: Float, da: Float) = ((verso - da) * 255f / 245f).let { listOf(it, 0f, 0f, 0f, da * 255f - it * 10f) }
  return ColorMatrix(
    (riga(fondo.red, segno.red) + riga(fondo.green, segno.green) + riga(fondo.blue, segno.blue) + listOf(0f, 0f, 0f, 1f, 0f))
      .toFloatArray(),
  )
}

/** Con uno [sfondo] sotto il riflesso c'è l'immagine sfocata invece del vetro. */
fun Modifier.vetro(raggio: Dp = 28.dp, fondo: Color = Colori.vetro, sfondo: Sfondo? = null): Modifier {
  val forma = RoundedCornerShape(raggio)
  val tema = Colori.tema
  // Sulle superfici piene il riflesso non si vedrebbe.
  val riflesso = if (tema.riflesso.alpha > 0f && fondo.alpha < 0.9f) Modifier.background(Brush.verticalGradient(0f to tema.riflesso, 0.5f to tema.riflesso.copy(alpha = 0f))) else Modifier
  return clip(forma).background(fondo).then(if (sfondo != null) Modifier.drawBehind { with(sfondo) { disegna() } } else Modifier).then(riflesso).border(1.dp, Brush.linearGradient(tema.bordo), forma)
}

@Composable
fun Pulsante(etichetta: String, onClick: () -> Unit, modifier: Modifier = Modifier, primario: Boolean = false) {
  Box(
    modifier
      .toccabile(onClick = onClick)
      .vetro(28.dp, if (primario) Colori.rosso else Colori.vetroForte)
      .heightIn(min = 64.dp)
      .padding(horizontal = 32.dp),
    contentAlignment = Alignment.Center,
  ) {
    BasicText(
      etichetta,
      style = testo(20.sp, if (primario) Colori.suRosso else Colori.testo, FontWeight.SemiBold),
    )
  }
}
