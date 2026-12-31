package space.ron1n.home.ui

import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.scale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import space.ron1n.home.casa.nomeImmagine

/** Quanto è largo o alto lo sfondo, in punti: è sfocato, di più non si vedrebbe. */
private const val LATO = 48

/** Lo sfondo [nitido][sfondoDi]: il disegno si riconosce, ma resta più morbido della copertina. */
private const val LATO_NITIDO = 240
private const val RAGGIO_NITIDO = 1
private const val COMPARE_MS = 600

/** Il velo più leggero: sotto, il disegno ruba l'occhio alle scritte. */
private const val VELO_MINIMO = 0.35f

/** Il contrasto chiesto alle scritte piccole. */
private const val CONTRASTO = 4.5f

/** Un'immagine già sfocata, con il suo punto più scuro e il più chiaro. */
class Sfocatura(val immagine: ImageBitmap, val scuro: Color, val chiaro: Color)

private val sfocature = LruCache<String, Sfocatura>(24)

/** L'immagine sfocata dietro una carta: una nuova compare sopra quella di prima. */
class Sfondo(private val prima: Sfocatura?, private val ora: Sfocatura, private val tinta: Color, testo: Color, private val quanto: () -> Float) {
  private val veloPrima = prima?.let { velo(it.scuro, it.chiaro, tinta, testo) } ?: 0f
  private val veloOra = velo(ora.scuro, ora.chiaro, tinta, testo)

  fun DrawScope.disegna() {
    val alpha = quanto()
    if (prima != null && alpha < 1f) riempi(prima, veloPrima, 1f)
    riempi(ora, veloOra, alpha)
  }

  private fun DrawScope.riempi(s: Sfocatura, velo: Float, alpha: Float) {
    val (largo, alto) = ritaglio(s.immagine.width, s.immagine.height, size.width / size.height)
    drawImage(
      s.immagine,
      srcOffset = IntOffset((s.immagine.width - largo) / 2, (s.immagine.height - alto) / 2),
      srcSize = IntSize(largo, alto),
      dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
      alpha = alpha,
      filterQuality = FilterQuality.Medium,
    )
    drawRect(tinta, alpha = alpha * velo)
  }
}

/** Lo sfondo di una carta dall'immagine del suo contenuto; null finché non c'è. [nitido] lo sfoca appena. */
@Composable
fun sfondoDi(percorso: String?, immagine: suspend (String) -> ByteArray?, nitido: Boolean = false): Sfondo? {
  val nome = percorso?.let { (nomeImmagine(it) ?: it) + if (nitido) " nitido" else "" }
  var ora by remember { mutableStateOf(nome?.let { sfocature[it] }) }
  var prima by remember { mutableStateOf<Sfocatura?>(null) }
  val quanto = remember { Animatable(if (ora != null) 1f else 0f) }
  // L'indirizzo può cambiare da solo: se il primo tentativo non è riuscito, si riprova.
  LaunchedEffect(percorso) {
    val nuova = if (percorso == null || nome == null) null else sfocature[nome] ?: caricaSfocata(percorso, immagine, nitido)?.also { sfocature.put(nome, it) }
    if (nuova === ora) return@LaunchedEffect
    quanto.snapTo(0f)
    prima = ora
    ora = nuova
    quanto.animateTo(1f, tween(COMPARE_MS))
    prima = null
  }
  val questa = ora ?: return null
  val tema = Colori.tema
  return remember(prima, questa, tema) { Sfondo(prima, questa, tema.veloBlocco.copy(alpha = 1f), Colori.tenue) { quanto.value } }
}

private suspend fun caricaSfocata(percorso: String, immagine: suspend (String) -> ByteArray?, nitido: Boolean): Sfocatura? {
  val lato = if (nitido) LATO_NITIDO else LATO
  val byte = immagine(percorso) ?: return null
  return withContext(Dispatchers.Default) {
    val letta = rimpicciolita(byte, lato) ?: return@withContext null
    val scala = lato.toFloat() / minOf(letta.width, letta.height)
    val piccola = letta.scale((letta.width * scala).roundToInt().coerceAtLeast(1), (letta.height * scala).roundToInt().coerceAtLeast(1))
    val sfocata = if (nitido) sfoca(piccola, RAGGIO_NITIDO) else sfoca(piccola)
    val punti = IntArray(sfocata.width * sfocata.height)
    sfocata.getPixels(punti, 0, sfocata.width, 0, 0, sfocata.width, sfocata.height)
    val (scuro, chiaro) = estremi(punti, if (nitido) PUNTI_ISOLATI else 0f)
    Sfocatura(sfocata.asImageBitmap(), scuro, chiaro)
  }
}

/** In un disegno nitido pochi punti di luce lo coprirebbero tutto: questa parte, da ogni lato, non conta. */
private const val PUNTI_ISOLATI = 0.03f

/** Il punto più scuro e il più chiaro, senza la [parte] più estrema da ogni lato. */
internal fun estremi(punti: IntArray, parte: Float): Pair<Color, Color> {
  val colori = punti.map { Color(it) }.sortedBy { it.luminance() }
  val salta = (colori.lastIndex * parte).toInt()
  return colori[salta] to colori[colori.lastIndex - salta]
}

/** La parte di un'immagine [largo] × [alto] che riempie un riquadro di quelle [proporzioni]. */
internal fun ritaglio(largo: Int, alto: Int, proporzioni: Float): Pair<Int, Int> =
  if (largo > alto * proporzioni) (alto * proporzioni).roundToInt().coerceAtLeast(1) to alto
  else largo to (largo / proporzioni).roundToInt().coerceIn(1, alto)

/** Quanto coprire l'immagine con la [tinta] perché il [testo] si legga anche nel suo punto peggiore. */
internal fun velo(scuro: Color, chiaro: Color, tinta: Color, testo: Color): Float {
  // Sotto un testo chiaro il punto peggiore è il più chiaro, e viceversa.
  val peggiore = if (tinta.luminance() < 0.5f) chiaro else scuro
  return generateSequence(VELO_MINIMO) { it + 0.05f }.takeWhile { it < 0.9f }.firstOrNull { alpha ->
    val sotto = tinta.copy(alpha = alpha).compositeOver(peggiore)
    val (a, b) = listOf(testo.compositeOver(sotto).luminance(), sotto.luminance()).sortedDescending()
    (a + 0.05f) / (b + 0.05f) >= CONTRASTO
  } ?: 0.9f
}
