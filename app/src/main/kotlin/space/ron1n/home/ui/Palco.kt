package space.ron1n.home.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/** I paesaggi si disegnano su queste misure, quelle del tablet, e si adattano al resto. */
internal const val LARGA = 1280f
internal const val ALTA = 800f

/** Numeri che sembrano a caso ma sono sempre gli stessi, in fila. */
internal class Caso(private var seme: Long = 7) {
  fun prossimo(): Float {
    seme = seme * 16807 % 2147483647
    return seme / 2147483647f
  }
}

/** Lo stesso, per la cosa numero [i]: sempre uguale a ogni fotogramma. */
internal fun sorte(i: Int, j: Int = 0): Float = (sin(i * 12.9898 + j * 78.233) * 43758.5453).let { (it - floor(it)).toFloat() }

/** A che punto è, da 0 a 1, qualcosa che succede ogni [ogni] secondi e dura [dura]; null quando non succede. */
internal fun evento(t: Float, ogni: Float, dura: Float, sfasa: Float = 0f): Float? = ((t + sfasa).mod(ogni) / dura).takeIf { it < 1f }

/** Quante volte è già successo: serve a cambiare qualcosa ogni volta. */
internal fun volta(t: Float, ogni: Float, sfasa: Float = 0f): Int = floor((t + sfasa) / ogni).toInt()

/** Parte e si ferma piano. */
internal fun dolce(x: Float): Float = x.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

/** Sale da 0 a 1 all'inizio e torna a 0 alla fine, in [bordo] di strada. */
internal fun sfuma(p: Float, bordo: Float = 0.15f): Float = (minOf(p, 1 - p) / bordo).coerceIn(0f, 1f)

/** La luce di un paesaggio mentre lo si guarda: ora del giorno, tempo e stanze accese. */
internal class Momento(val tema: Tavolozza, val astro: Astro, val tempo: String? = null, val accese: List<Boolean> = emptyList()) {
  val c = tema.cieli.cielo(astro.quando)
  val notte = c.stelle > 0.5f

  /** Il rosso delle cose che si muovono: quando la tinta è quasi nera, contro il cielo rosso, prende quello del sole. */
  val viva = if (c.tinta.luminance() < 0.03f) c.astro else c.tinta
  val piove = tempo in PIOGGIA
  val nevica = tempo in NEVE

  /** Sorge a metà schermo e tramonta a destra, senza passare sull'ora. */
  val centro = Offset(640 + astro.strada * 580, 430 - sin(astro.strada * PI.toFloat()) * 270)
}

private val PIOGGIA = setOf("rainy", "pouring", "lightning-rainy")
private val NEVE = setOf("snowy", "snowy-rainy", "hail")
private val COPERTO = PIOGGIA + NEVE + setOf("lightning", "cloudy", "windy-variant")

/** Un pezzo che si muove tutto insieme: si disegna una volta e poi si sposta, che al tablet costa poco. Se si mostra ingrandito, [fitta] lo tiene nitido. */
internal class Sagoma(val larga: Int, val alta: Int, val fitta: Float = 1f, val disegna: DrawScope.(Momento) -> Unit)

/** Un paesaggio: [fondo] e [davanti] stanno fermi, in mezzo e sopra succedono le cose. */
internal abstract class Paesaggio(val finestre: List<Rect> = emptyList(), val giorno: Boolean = true, val notte: Boolean = true) {
  open val sagome: Map<String, Sagoma> = emptyMap()

  /** Sotto le scritte è scuro anche di giorno. */
  open val scuro = false

  /** Le finestre stanno dietro a quello che passa in mezzo. */
  open val finestreDietro = false

  abstract fun DrawScope.fondo(m: Momento)

  open fun DrawScope.davanti(m: Momento) {}

  open fun Palco.vivo() {}

  open fun Palco.vivoDavanti() {}
}

/** Dove si disegna un fotogramma: [t] sono i secondi. */
internal class Palco(scope: DrawScope, private val a: Allestito, val t: Float) : DrawScope by scope {
  val m = a.momento

  /** Cambia le nuvole da un paesaggio all'altro. */
  val seme = PAESAGGI.indexOf(a.paesaggio) * 7
  val c = m.c

  /** Mette una sagoma con l'angolo in alto a sinistra in ([x], [y]); gira e si specchia attorno a [perno]. */
  fun sagoma(nome: String, x: Float, y: Float, giro: Float = 0f, perno: Offset = Offset.Zero, scala: Float = 1f, specchia: Boolean = false, alpha: Float = 1f) {
    val s = if (nome == SBUFFO) SAGOMA_SBUFFO else a.paesaggio.sagome.getValue(nome)
    val immagine = a.sagome.getValue(nome)
    withTransform({
      translate(x, y)
      if (giro != 0f) rotate(giro, perno)
      if (scala != 1f || specchia) scale(if (specchia) -scala else scala, scala, perno)
    }) {
      drawImage(immagine, dstOffset = IntOffset.Zero, dstSize = IntSize(s.larga, s.alta), alpha = alpha.coerceIn(0f, 1f))
    }
  }
}

/** Un paesaggio pronto da mostrare, con le parti ferme già disegnate alla misura dello schermo. */
internal class Allestito(val paesaggio: Paesaggio, val momento: Momento, val fondo: ImageBitmap, val davanti: ImageBitmap, val sagome: Map<String, ImageBitmap>) {
  val tutti
    get() = sagome.values + fondo + davanti
}

internal fun Paesaggio.allestisci(m: Momento, misura: IntSize): Allestito {
  val sx = misura.width / LARGA
  val sy = misura.height / ALTA
  fun tela(larga: Int, alta: Int, opaca: Boolean, fitta: Float = 1f, disegna: DrawScope.() -> Unit) =
    ImageBitmap(larga, alta, hasAlpha = !opaca).also {
      CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(it), Size(larga.toFloat(), alta.toFloat())) { scale(sx * fitta, sy * fitta, Offset.Zero) { disegna() } }
    }
  fun DrawScope.luci() = finestre.zip(m.accese).forEach { (f, accesa) -> finestra(f, accesa, m.c) }
  return Allestito(
    this,
    m,
    tela(misura.width, misura.height, opaca = true) {
      fondo(m)
      if (finestreDietro) luci()
    },
    tela(misura.width, misura.height, opaca = false) {
      davanti(m)
      if (!finestreDietro) luci()
    },
    (sagome + (SBUFFO to SAGOMA_SBUFFO)).mapValues { (_, s) -> tela((s.larga * sx * s.fitta).roundToInt(), (s.alta * sy * s.fitta).roundToInt(), opaca = false, s.fitta) { s.disegna(this, m) } },
  )
}

/** Un fotogramma a [t] secondi. */
internal fun DrawScope.fotogramma(a: Allestito, t: Float) {
  val schermo = IntSize(size.width.roundToInt(), size.height.roundToInt())
  drawImage(a.fondo, dstSize = schermo)
  scale(size.width / LARGA, size.height / ALTA, Offset.Zero) { with(a.paesaggio) { Palco(this@scale, a, t).vivo() } }
  drawImage(a.davanti, dstSize = schermo)
  scale(size.width / LARGA, size.height / ALTA, Offset.Zero) {
    val palco = Palco(this, a, t)
    with(a.paesaggio) { palco.vivoDavanti() }
    palco.tempo()
  }
}

// Cielo

internal val TUTTO = Size(LARGA, ALTA)

/** Aria, stelle ferme e il sole o la luna. */
internal fun DrawScope.cielo(m: Momento) {
  val c = m.c
  val caso = Caso()
  drawRect(Brush.verticalGradient(c.aria, 0f, 620f), size = TUTTO)
  repeat(130) {
    val dove = Offset(caso.prossimo() * LARGA, caso.prossimo() * 440)
    drawCircle(Colori.stella, caso.prossimo() * 1.3f + 0.4f, dove, alpha = (caso.prossimo() * 0.7f + 0.1f) * c.stelle)
  }
  drawRect(Brush.radialGradient(0.18f to c.alone, 1f to c.alone.copy(alpha = 0f), center = m.centro, radius = 320f), size = TUTTO)
  if (m.astro.sole) {
    drawCircle(c.astro, 88f, m.centro)
  } else {
    // Una falce: il disco meno un altro disco spostato.
    val disco = Path().apply { addOval(Rect(m.centro, 52f)) }
    val ombra = Path().apply { addOval(Rect(m.centro + Offset(22f, -12f), 48f)) }
    drawPath(Path.combine(PathOperation.Difference, disco, ombra), c.astro)
  }
}

/** Nuvole che passano, stelle che brillano, qualche stella cadente e gli uccelli. */
internal fun Palco.cieloVivo(uccelli: Boolean = true) {
  if (c.stelle > 0.3f) {
    for (i in 0 until 22) {
      val luce = (0.5f + 0.5f * sin(t * (0.7f + sorte(i, 3)) + i * 2.1f)).let { it * it }
      drawCircle(Colori.stella, 1.3f + sorte(i, 2) * 1.3f, Offset(sorte(i) * LARGA, sorte(i, 1) * 380), alpha = luce * c.stelle)
    }
    evento(t, 11f, 0.9f)?.let { p ->
      val n = volta(t, 11f)
      val testa = Offset(560 + sorte(n, 5) * 640 - p * 260, 50 + sorte(n, 6) * 130 + p * 104)
      val coda = testa + Offset(130f, -52f)
      drawLine(Brush.linearGradient(listOf(Colori.stella, Colori.stella.copy(alpha = 0f)), testa, coda), testa, coda, 2.5f, StrokeCap.Round, alpha = sfuma(p, 0.3f))
    }
  }
  val coperto = m.tempo in COPERTO
  val colore = lerp(c.aria[1], c.neve, (if (coperto) 0.42f else 0.3f) * (1 - 0.6f * c.stelle))
  for (i in 0 until if (coperto) 7 else 3) {
    val scala = 0.7f + sorte(i + seme, 11) * 0.7f
    nuvola((sorte(i + seme, 12) * 1700 + t * (5 + 7 * scala)).mod(1700f) - 340, 70 + sorte(i + seme, 13) * 260, scala, colore, i)
  }
  if (uccelli && m.astro.sole && !m.piove && !m.nevica) evento(t, 26f, 17f)?.let { p -> stormo(p, volta(t, 26f)) }
}

/** Le nuvole delle stampe: strisce tonde una sull'altra. */
private fun DrawScope.nuvola(x: Float, y: Float, s: Float, colore: Color, i: Int) {
  val strisce = if (i % 2 == 0) listOf(70f to 90f, 20f to 190f, 60f to 230f, 0f to 150f) else listOf(40f to 110f, 0f to 240f, 90f to 130f)
  strisce.forEachIndexed { n, (da, lunga) -> drawRoundRect(colore, Offset(x + da * s, y + n * 15 * s), Size(lunga * s, 16 * s), CornerRadius(8 * s)) }
}

private fun Palco.stormo(p: Float, n: Int) {
  val verso = if (n % 2 == 0) 1 else -1
  val capo = Offset(if (verso > 0) -120 + p * 1520 else 1400 - p * 1520, 330 - sorte(n, 20) * 120 + sin(p * 9) * 18)
  for (i in 0 until 7) {
    val fila = (i + 1) / 2
    ala(capo + Offset(-verso * fila * 34f, (if (i % 2 == 0) 1 else -1) * fila * 15f), 11f, sin(t * 7 - i * 0.7f), c.terre[3])
  }
}

/** Un uccello lontano: [colpo] da -1 a 1 è dove sono le ali. */
internal fun DrawScope.ala(dove: Offset, larga: Float, colpo: Float, colore: Color, alpha: Float = 0.8f) {
  val volo =
    Path().apply {
      moveTo(dove.x - larga, dove.y - larga * 0.55f * colpo)
      quadraticTo(dove.x - larga * 0.4f, dove.y - larga * (0.25f + 0.4f * colpo), dove.x, dove.y)
      quadraticTo(dove.x + larga * 0.4f, dove.y - larga * (0.25f + 0.4f * colpo), dove.x + larga, dove.y - larga * 0.55f * colpo)
    }
  drawPath(volo, colore, alpha, Stroke(larga * 0.22f, cap = StrokeCap.Round))
}

/** Pioggia, neve e lampi veri, sopra a tutto. */
private fun Palco.tempo() {
  if (m.piove) {
    val quante = if (m.tempo == "rainy") 90 else 170
    val gocce = ArrayList<Offset>(quante * 2)
    for (i in 0 until quante) {
      val veloce = 620 + sorte(i, 31) * 320
      val y = (sorte(i, 32) * 860 + t * veloce).mod(860f) - 40
      val x = (sorte(i, 33) * 1340 - y * 0.22f).mod(1340f) - 30
      gocce += Offset(x, y)
      gocce += Offset(x - 6, y + 26)
    }
    drawPoints(gocce, PointMode.Lines, Colori.stella, 1.6f, StrokeCap.Round, alpha = 0.32f)
  }
  if (m.nevica) fiocchi(110)
  if (m.tempo == "lightning" || m.tempo == "lightning-rainy") {
    evento(t, 9f, 0.5f)?.let { p -> drawRect(Colori.stella, size = TUTTO, alpha = 0.3f * (1 - p) * abs(cos(p * 9))) }
  }
}

internal fun Palco.fiocchi(quanti: Int) {
  // Tre grandezze, ognuna in un colpo solo.
  for (k in 0..2) {
    val fila = ArrayList<Offset>(quanti / 3)
    for (i in k until quanti step 3) {
      val y = (sorte(i, 41) * 840 + t * (26 + 17 * k + sorte(i, 42) * 14)).mod(840f) - 20
      fila += Offset((sorte(i, 43) * 1320 + sin(t * 0.7f + i) * (12 + 8 * k)).mod(1320f) - 20, y)
    }
    drawPoints(fila, PointMode.Points, Colori.stella, 3f + k * 2, StrokeCap.Round, alpha = 0.5f + 0.15f * k)
  }
}

private const val SBUFFO = "sbuffo"
private val SAGOMA_SBUFFO = Sagoma(80, 80) { m -> drawCircle(Brush.radialGradient(0.2f to m.c.neve, 1f to m.c.neve.copy(alpha = 0f), center = Offset(40f, 40f), radius = 40f), 40f, Offset(40f, 40f)) }

/** Una nuvoletta morbida. */
internal fun Palco.sbuffo(dove: Offset, raggio: Float, alpha: Float) = sagoma(SBUFFO, dove.x - raggio, dove.y - raggio, scala = raggio / 40, alpha = alpha)

/** Sbuffi che salgono e si allargano, da un camino o dall'acqua calda. */
internal fun Palco.fumo(da: Offset, quanti: Int = 8, alto: Float = 130f, largo: Float = 26f, forza: Float = 0.5f) {
  for (i in 0 until quanti) {
    val p = (t / 7f + i / quanti.toFloat()).mod(1f)
    sbuffo(da + Offset(p * p * alto * 0.4f + sin(p * 7 + i) * 6, -p * alto), largo * (0.35f + p), forza * sfuma(p, 0.25f) * (1 - p * 0.6f))
  }
}

/** Uno scoppio di fuochi, da 0 a 1. */
internal fun Palco.fuochi(p: Float, dove: Offset, raggio: Float, colore: Color) {
  val largo = raggio * (1 - (1 - p) * (1 - p) * (1 - p))
  val giu = 70 * p * p
  val luce = (1 - p) * (1 - p)
  drawCircle(Brush.radialGradient(listOf(colore.copy(alpha = 0.35f * luce), colore.copy(alpha = 0f)), dove, raggio * 1.3f), raggio * 1.3f, dove)
  for (giro in 1..3) {
    val punti = List(giro * 10) { i -> (i / (giro * 10f) * 2 * PI).toFloat().let { dove + Offset(cos(it) * largo * giro / 3, sin(it) * largo * giro / 3 + giu) } }
    drawPoints(punti, PointMode.Points, if (giro == 2) Colori.stella else colore, 5f - p * 2.5f, StrokeCap.Round, alpha = (luce * 1.6f).coerceAtMost(1f))
  }
}

/** Un fuoco che sale e scoppia ogni [ogni] secondi, ogni volta in un punto nuovo. */
internal fun Palco.fuochiOgni(ogni: Float, sfasa: Float, x: ClosedFloatingPointRange<Float>, y: ClosedFloatingPointRange<Float>, da: Float) {
  val n = volta(t, ogni, sfasa)
  val dove = Offset(x.start + sorte(n, 51) * (x.endInclusive - x.start), y.start + sorte(n, 52) * (y.endInclusive - y.start))
  val colore = listOf(c.tinta, Colori.finestra, c.neve)[n.mod(3)].let { if (it == c.tinta) lerp(it, Colori.stella, 0.25f) else it }
  evento(t, ogni, 1f, sfasa)?.let { p -> drawCircle(colore, 2.5f, Offset(dove.x, da + (dove.y - da) * (1 - (1 - p) * (1 - p))), alpha = 1 - p * 0.5f) }
  evento(t, ogni, 2.4f, sfasa - 1f)?.let { p -> fuochi(p, dove, 80 + sorte(n, 53) * 70, colore) }
}

/** Trattini di luce sull'acqua, che vanno e vengono. */
internal fun Palco.increspature(y: ClosedFloatingPointRange<Float>, x: ClosedFloatingPointRange<Float> = 0f..LARGA, quante: Int = 54, colore: Color = c.neve) {
  for (k in 0..2) {
    val fila = ArrayList<Offset>()
    for (i in k until quante step 3) {
      val su = sorte(i, 61)
      val yy = y.start + su * su * (y.endInclusive - y.start) + sin(t * 0.8f + i) * 1.5f
      val xx = x.start + sorte(i, 62) * (x.endInclusive - x.start) + sin(t * 0.35f + i * 1.7f) * 22
      val lunga = (10 + su * 44) * (0.7f + 0.3f * sin(t * 0.9f + i * 2.3f))
      fila += Offset(xx - lunga / 2, yy)
      fila += Offset(xx + lunga / 2, yy)
    }
    drawPoints(fila, PointMode.Lines, colore, 2f, StrokeCap.Round, alpha = 0.14f + 0.12f * (0.5f + 0.5f * sin(t * 0.7f + k * 2.1f)))
  }
}

/** La scia del sole o della luna, che si allarga verso chi guarda e luccica. */
internal fun Palco.scia(orizzonte: Float, righe: Int = 22) {
  for (i in 0 until righe) {
    val mezza = (20 + i * 5 + sorte(i, 71) * 34) * (0.72f + 0.28f * sin(t * (1.1f + sorte(i, 72)) + i * 1.9f))
    val centro = Offset(m.centro.x + (sorte(i, 73) - 0.5f) * 22 + sin(t * 0.6f + i) * 5, orizzonte + 8 + i * 9f)
    drawLine(c.astro, centro - Offset(mezza, 0f), centro + Offset(mezza, 0f), 3f, StrokeCap.Round, alpha = (if (m.astro.sole) 0.75f else 0.4f) * (1 - i / (righe + 2f)))
  }
}
