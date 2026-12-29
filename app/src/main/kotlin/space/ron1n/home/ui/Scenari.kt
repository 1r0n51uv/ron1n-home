package space.ron1n.home.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Tutti i paesaggi del salvaschermo, nell'ordine in cui girano. */
internal val PAESAGGI: List<Paesaggio> by lazy { listOf(Monte, Citta, Koi, Pagoda, Ferrovia, Mare, Susuki, Neve, Tetti, Cascata, Lanterne, Bambu, Faro) }

/** Uno al minuto, tra quelli adatti all'ora. */
internal fun paesaggio(ora: ZonedDateTime, astro: Astro): Paesaggio {
  val adatti = PAESAGGI.filter { if (astro.sole) it.giorno else it.notte }
  return adatti[(ora.toEpochSecond() / 60).mod(adatti.size)]
}

// Quello che hanno in comune

internal fun DrawScope.cresta(colore: Color, base: Float, alta: Float, onda: Float, inizio: Float) {
  val profilo =
    Path().apply {
      moveTo(0f, ALTA)
      for (x in 0..LARGA.toInt() step 8) lineTo(x.toFloat(), quota(x.toFloat(), base, alta, onda, inizio))
      lineTo(LARGA, ALTA)
      close()
    }
  drawPath(profilo, colore)
}

/** L'altezza di una cresta in [x]. */
internal fun quota(x: Float, base: Float, alta: Float, onda: Float, inizio: Float) =
  base - alta * (0.5f + 0.5f * sin(x * onda + inizio)) - alta * 0.35f * sin(x * onda * 2.7f + inizio * 2) - alta * 0.12f * sin(x * onda * 7 + inizio)

/** Il terreno in primo piano. */
internal fun DrawScope.terra(colore: Color, giu: Float = 0f) {
  val terra =
    Path().apply {
      moveTo(0f, ALTA)
      lineTo(0f, 690f + giu)
      cubicTo(300f, 640f + giu, 560f, 672f + giu, 800f, 660f + giu)
      cubicTo(1000f, 650f + giu, 1150f, 640f + giu, LARGA, 668f + giu)
      lineTo(LARGA, ALTA)
      close()
    }
  drawPath(terra, colore)
}

internal fun DrawScope.nebbia(c: Cielo, y: Float, forza: Float = 0.45f) =
  drawRect(Brush.verticalGradient(listOf(c.aria[2].copy(alpha = 0f), c.aria[2].copy(alpha = forza), c.aria[2].copy(alpha = 0f)), y - 50, y + 90), Offset(0f, y - 50), Size(LARGA, 140f))

/** Un tetto che si apre verso la gronda: [gronda] e [colmo] sono metà larghezza. */
internal fun DrawScope.tetto(colore: Color, x: Float, sotto: Float, gronda: Float, colmo: Float, alto: Float, piega: Float = 16f) {
  val tetto =
    Path().apply {
      moveTo(x - gronda, sotto)
      quadraticTo(x - (gronda + colmo) / 2 + 5, sotto - piega, x - colmo, sotto - alto)
      lineTo(x + colmo, sotto - alto)
      quadraticTo(x + (gronda + colmo) / 2 - 5, sotto - piega, x + gronda, sotto)
      close()
    }
  drawPath(tetto, colore)
}

/** La casa, appoggiata in ([x], [y]). */
internal fun DrawScope.casa(colore: Color, x: Float, y: Float, s: Float = 1f) {
  drawRect(colore, Offset(x - 190 * s, y - 84 * s), Size(380f * s, 90f * s))
  tetto(colore, x, y - 76 * s, 250f * s, 140f * s, 74f * s, 16f * s)
  drawRect(colore, Offset(x - 100 * s, y - 190 * s), Size(200f * s, 50f * s))
  tetto(colore, x, y - 182 * s, 140f * s, 60f * s, 50f * s, 16f * s)
}

/** Quattro finestre sotto e una sopra. */
internal fun finestreCasa(x: Float, y: Float, s: Float = 1f): List<Rect> =
  listOf(-170f, -82f, 10f, 98f).map { Rect(Offset(x + it * s, y - 64 * s), Size(72f * s, 54f * s)) } + Rect(Offset(x - 36 * s, y - 180 * s), Size(72f * s, 30f * s))

internal fun DrawScope.finestra(f: Rect, accesa: Boolean, c: Cielo) {
  if (accesa) {
    val luce = Colori.finestra
    val raggio = maxOf(f.width, f.height) * 1.25f
    drawCircle(Brush.radialGradient(listOf(luce.copy(alpha = 0.55f), luce.copy(alpha = 0f)), f.center, raggio), raggio, f.center)
    drawRect(luce, f.topLeft, f.size)
  } else {
    drawRect(Colori.stella, f.topLeft, f.size, alpha = 0.13f)
  }
  val riga = (f.width / 30).coerceIn(1f, 2.5f)
  for (i in 1..3) (f.left + f.width * i / 4).let { drawLine(c.terre[3], Offset(it, f.top), Offset(it, f.bottom), riga) }
  drawLine(c.terre[3], f.centerLeft, f.centerRight, riga)
}

internal fun DrawScope.torii(c: Cielo, x: Float, base: Float, s: Float) {
  fun trave(sinistra: Float, su: Float, larga: Float, alta: Float) = drawRect(c.tinta, Offset(x + sinistra * s, base - su * s), Size(larga * s, alta * s))
  trave(-74f, 170f, 15f, 176f)
  trave(59f, 170f, 15f, 176f)
  trave(-92f, 138f, 184f, 13f)
  trave(-8f, 172f, 16f, 36f)
  val cima =
    Path().apply {
      moveTo(x - 126 * s, base - 206 * s)
      quadraticTo(x, base - 180 * s, x + 126 * s, base - 206 * s)
      lineTo(x + 116 * s, base - 178 * s)
      quadraticTo(x, base - 160 * s, x - 116 * s, base - 178 * s)
      close()
    }
  drawPath(cima, c.tinta)
}

/** Un pino a palchi; con [neve] i rami sono bianchi sopra. */
internal fun DrawScope.pino(x: Float, y: Float, alto: Float, colore: Color, neve: Color? = null) {
  drawRect(colore, Offset(x - alto * 0.03f, y - alto * 0.2f), Size(alto * 0.06f, alto * 0.22f))
  for (i in 0..3) {
    val sotto = y - alto * (0.12f + i * 0.2f)
    val mezza = alto * (0.27f - i * 0.055f)
    val cima = sotto - alto * 0.3f
    drawPath(triangolo(Offset(x, cima), Offset(x - mezza, sotto), Offset(x + mezza, sotto)), colore)
    if (neve != null) drawPath(triangolo(Offset(x, cima), Offset(x - mezza * 0.62f, sotto - alto * 0.1f), Offset(x + mezza * 0.4f, sotto - alto * 0.16f)), neve)
  }
}

internal fun triangolo(a: Offset, b: Offset, c: Offset) =
  Path().apply {
    moveTo(a.x, a.y)
    lineTo(b.x, b.y)
    lineTo(c.x, c.y)
    close()
  }

/** Una curva chiusa che passa morbida vicino ai [punti]: per sagome di animali e nuvole. */
internal fun morbida(punti: List<Offset>) =
  Path().apply {
    val inizio = (punti.last() + punti.first()) / 2f
    moveTo(inizio.x, inizio.y)
    for (i in punti.indices) {
      val dopo = (punti[i] + punti[(i + 1) % punti.size]) / 2f
      quadraticTo(punti[i].x, punti[i].y, dopo.x, dopo.y)
    }
    close()
  }

internal fun morbida(vararg xy: Float) = morbida(List(xy.size / 2) { Offset(xy[it * 2], xy[it * 2 + 1]) })

// Il ronin: cappello di paglia, mantello e katana

internal const val RONIN = "ronin"

/** Guarda a destra; i piedi stanno sotto, a [PASSO_RONIN] dal bordo alto. */
internal val SAGOMA_RONIN =
  Sagoma(120, 120) { m ->
    val nero = m.c.terre[3]
    // La katana, dietro.
    drawLine(nero, Offset(18f, 88f), Offset(82f, 62f), 4.5f, StrokeCap.Round)
    drawLine(m.c.tinta, Offset(68f, 67.5f), Offset(84f, 61f), 5f, StrokeCap.Round)
    drawPath(morbida(52f, 34f, 70f, 34f, 78f, 52f, 78f, 78f, 86f, 108f, 60f, 112f, 34f, 110f, 42f, 80f, 42f, 54f), nero)
    // Un lembo del mantello, mosso dal vento.
    drawPath(morbida(44f, 56f, 40f, 84f, 16f, 104f, 24f, 90f, 34f, 70f), nero)
    drawCircle(nero, 10f, Offset(62f, 32f))
    val cappello =
      Path().apply {
        moveTo(26f, 34f)
        quadraticTo(50f, 22f, 62f, 8f)
        quadraticTo(74f, 22f, 98f, 34f)
        quadraticTo(62f, 40f, 26f, 34f)
        close()
      }
    drawPath(cappello, nero)
    drawPath(cappello, m.c.tinta, alpha = 0.35f)
    drawLine(m.c.tinta, Offset(56f, 44f), Offset(72f, 52f), 4f, StrokeCap.Round)
  }

/** Con i piedi in ([x], [y]); [passo] è il cammino fatto, fermo se non cambia. */
internal fun Palco.ronin(x: Float, y: Float, passo: Float, versoDestra: Boolean, s: Float = 1f, alpha: Float = 1f) {
  val verso = if (versoDestra) 1 else -1
  val su = abs(sin(passo)) * 2.5f * s
  for (gamba in 0..1) {
    val f = passo + gamba * PI.toFloat()
    val anca = Offset(x + (gamba * 8 - 4) * s, y - 26 * s)
    val piede = Offset(x + verso * cos(f) * 13 * s, y - maxOf(0f, -sin(f)) * 7 * s)
    drawLine(c.terre[3], anca, piede, 8f * s, StrokeCap.Round, alpha = alpha)
  }
  val pancia = Offset(60f, 112f)
  sagoma(RONIN, x - pancia.x, y - 14 * s - su - pancia.y, giro = sin(passo) * 1.5f, perno = pancia, scala = s, specchia = !versoDestra, alpha = alpha)
}

/** Una barca a vela, vista da lontano: l'acqua è a 100. */
internal val SAGOMA_VELA =
  Sagoma(120, 120) { m ->
    drawLine(m.c.terre[3], Offset(56f, 14f), Offset(56f, 90f), 3f, StrokeCap.Round)
    val vela =
      Path().apply {
        moveTo(59f, 16f)
        quadraticTo(104f, 48f, 92f, 82f)
        lineTo(59f, 84f)
        close()
      }
    drawPath(vela, m.c.neve)
    for (y in listOf(36f, 54f, 70f)) drawLine(m.c.tinta, Offset(59f, y), Offset(80f + (y - 36) * 0.4f, y), 1.6f, alpha = 0.6f)
    drawPath(morbida(8f, 84f, 40f, 92f, 86f, 90f, 114f, 76f, 100f, 102f, 60f, 106f, 24f, 104f), m.c.terre[3])
  }

/** Disegna con l'origine in ([x], [y]). */
internal fun DrawScope.a(x: Float, y: Float, s: Float = 1f, giro: Float = 0f, disegna: () -> Unit) =
  withTransform({
    translate(x, y)
    rotate(giro, Offset.Zero)
    scale(s, s, Offset.Zero)
  }) {
    disegna()
  }

internal fun DrawScope.linea(colore: Color, largo: Float, vararg xy: Float) {
  val p =
    Path().apply {
      moveTo(xy[0], xy[1])
      for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1])
    }
  drawPath(p, colore, style = Stroke(largo, cap = StrokeCap.Round))
}

/** Solo quello che sta sopra a [y], come chi esce dall'acqua. */
internal fun DrawScope.sopraA(y: Float, disegna: () -> Unit) = clipRect(0f, 0f, LARGA, y) { disegna() }
