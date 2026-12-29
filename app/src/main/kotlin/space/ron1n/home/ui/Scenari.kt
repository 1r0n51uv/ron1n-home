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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.sin

/** Tutti i paesaggi del salvaschermo, nell'ordine in cui girano. */
internal val PAESAGGI: List<Paesaggio> by lazy { listOf(Monte, Vicolo, Koi, Cervi, Citta, Drago, Pagoda, Ferrovia, Fondale, Susuki, Gufo, Mare, Ramen, Neve, Bivacco, Cascata, Tetti, Lanterne, Bambu, Faro) }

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

/** L'altezza del [terra] in [x]: per chi ci cammina. */
internal fun suTerra(x: Float): Float {
  val (q, y) = if (x < 800) (x / 800).coerceAtLeast(0f) to listOf(690f, 640f, 672f, 660f) else ((x - 800) / 480).coerceAtMost(1f) to listOf(660f, 650f, 640f, 668f)
  val r = 1 - q
  return r * r * r * y[0] + 3 * r * r * q * y[1] + 3 * r * q * q * y[2] + q * q * q * y[3]
}

/** Qualcuno attraversa la scena ogni [ogni] secondi, una volta per verso. */
internal fun Palco.passa(ogni: Float, sfasa: Float, s: Float, p: Persona, y: (Float) -> Float) {
  val strada = 1460f
  evento(t, ogni, strada / (58 * s), sfasa)?.let { q ->
    val destra = volta(t, ogni, sfasa) % 2 == 0
    val x = if (destra) -90 + q * strada else 1370 - q * strada
    persona(x, y(x), q * strada / s, destra, s, p)
  }
}

internal fun DrawScope.nebbia(c: Cielo, y: Float, forza: Float = 0.45f) =
  drawRect(Brush.verticalGradient(listOf(c.aria[2].copy(alpha = 0f), c.aria[2].copy(alpha = forza), c.aria[2].copy(alpha = 0f)), y - 50, y + 90), Offset(0f, y - 50), Size(LARGA, 140f))

/** Un tetto che si apre verso la gronda: [gronda] e [colmo] sono metà larghezza. Ha i coppi, il colmo e la luce sul bordo. */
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
  val luce = lerp(colore, Colori.stella, 0.13f)
  val file = (gronda / 9).toInt().coerceIn(4, 26)
  val spesso = (alto / 40).coerceIn(0.7f, 1.8f)
  clipPath(tetto) {
    for (i in -file..file) {
      val q = i / file.toFloat()
      drawPath(tratto(x + q * colmo, sotto - alto, x + q * (gronda + colmo) / 2 * 0.96f, sotto - piega - alto * 0.12f, x + q * gronda, sotto + 2), luce, style = Stroke(spesso))
    }
  }
  // La gronda, con le teste dei coppi, e il colmo che si alza ai lati.
  drawLine(luce, Offset(x - gronda + 2, sotto - 1), Offset(x + gronda - 2, sotto - 1), spesso * 1.6f, StrokeCap.Round)
  val su = alto * 0.09f
  drawPath(forma(x - colmo - su * 1.6f, sotto - alto - su * 1.9f, x - colmo, sotto - alto - su, x + colmo, sotto - alto - su, x + colmo + su * 1.6f, sotto - alto - su * 1.9f, x + colmo + su, sotto - alto + su, x + colmo + su, sotto - alto + su, x - colmo - su, sotto - alto + su, x - colmo - su, sotto - alto + su), lerp(colore, Colori.stella, 0.05f))
}

/** La casa, appoggiata in ([x], [y]): due piani di legno, la veranda e il camino. */
internal fun DrawScope.casa(colore: Color, x: Float, y: Float, s: Float = 1f) {
  val luce = lerp(colore, Colori.stella, 0.1f)
  fun barra(sinistra: Float, su: Float, larga: Float, alta: Float, tinta: Color = luce) = drawRect(tinta, Offset(x + sinistra * s, y - su * s), Size(larga * s, alta * s))
  barra(-190f, 84f, 380f, 90f, colore)
  // I pali, le travi e le assi del muro.
  for (i in 0..24) barra(-188f + i * 15.6f, 78f, 1f, 74f, lerp(colore, Colori.stella, 0.05f))
  for (p in listOf(-190f, -92f, 0f, 88f, 184f)) barra(p, 78f, 5f, 80f)
  barra(-190f, 70f, 380f, 3f)
  tetto(colore, x, y - 76 * s, 250f * s, 140f * s, 74f * s, 16f * s)
  barra(-100f, 190f, 200f, 50f, colore)
  for (p in listOf(-98f, -46f, 42f, 94f)) barra(p, 186f, 4f, 44f)
  tetto(colore, x, y - 182 * s, 140f * s, 60f * s, 50f * s, 16f * s)
  // La veranda, con la ringhiera bassa e i gradini.
  barra(-204f, 6f, 408f, 7f, luce)
  barra(-200f, 0f, 400f, 6f, colore)
  for (i in 0..1) barra(-24f - i * 6, 1f - i * 5, 48f + i * 12, 5f, lerp(colore, Colori.stella, 0.14f))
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
  // La luce sui pali e sul tetto, i piedi neri e la corda con i nastri di carta.
  val luce = lerp(c.tinta, Colori.stella, 0.2f)
  for (p in listOf(-62f, 71f)) drawRect(luce, Offset(x + p * s, base - 168 * s), Size(2.6f * s, 172f * s), alpha = 0.7f)
  for (p in listOf(-77f, 56f)) drawRect(c.terre[3], Offset(x + p * s, base - 18 * s), Size(21f * s, 24f * s))
  drawPath(tratto(x - 124 * s, base - 206 * s, x, base - 182 * s, x + 124 * s, base - 206 * s), lerp(c.terre[3], Colori.stella, 0.08f), style = Stroke(5f * s, cap = StrokeCap.Round))
  drawPath(tratto(x - 60 * s, base - 124 * s, x, base - 106 * s, x + 60 * s, base - 124 * s), lerp(c.neve, Colori.finestra, 0.35f), style = Stroke(5f * s, cap = StrokeCap.Round))
  for (k in -1..1) {
    val px = x + k * 30 * s
    val py = base - (106 + abs(k) * 5) * s
    drawPath(Path().apply { moveTo(px - 3 * s, py); lineTo(px + 4 * s, py); lineTo(px + 7 * s, py + 9 * s); lineTo(px + 2 * s, py + 9 * s); lineTo(px + 5 * s, py + 20 * s); lineTo(px - 4 * s, py + 11 * s); lineTo(px, py + 10 * s); close() }, c.neve)
  }
}

/** Un abete con i rami a frange; con [neve] sono bianchi sopra. Dalla parte della luce è un po' più chiaro. */
internal fun DrawScope.pino(x: Float, y: Float, alto: Float, colore: Color, neve: Color? = null) {
  val luce = lerp(colore, Colori.stella, 0.07f)
  val seme = x.toInt()
  drawPath(fusto(listOf(Offset(x, y + 2), Offset(x + alto * 0.006f, y - alto * 0.5f), Offset(x, y - alto)), alto * 0.026f, alto * 0.015f, alto * 0.003f), colore)
  for (i in 0..7) {
    val q = i / 7f
    val sotto = y - alto * (0.13f + q * 0.76f)
    val mezza = alto * (0.27f - q * 0.215f) * (0.9f + 0.2f * sorte(seme + i, 901))
    val cima = sotto - alto * (0.2f - q * 0.06f)
    // La frangia: ogni ramo finisce in una punta che pende.
    val punte = List(9) { k -> Offset(x + mezza * (1 - k / 4f), sotto - alto * 0.05f * (1 - abs(k / 4f - 1)) + (if (k % 2 == 0) alto * 0.02f else -alto * 0.012f)) }
    val ramo =
      Path().apply {
        moveTo(x, cima)
        quadraticTo(x + mezza * 0.32f, sotto - alto * 0.07f, punte[0].x, punte[0].y)
        for (p in punte.drop(1)) lineTo(p.x, p.y)
        quadraticTo(x - mezza * 0.32f, sotto - alto * 0.07f, x, cima)
        close()
      }
    drawPath(ramo, colore)
    if (neve == null) {
      drawPath(curva(listOf(Offset(x + mezza * 0.05f, cima + alto * 0.03f), Offset(x + mezza * 0.36f, sotto - alto * 0.06f), Offset(x + mezza * 0.9f, sotto + alto * 0.004f)), chiusa = false), luce, style = Stroke(alto * 0.011f, cap = StrokeCap.Round))
    } else {
      for (v in listOf(-1f, 1f)) drawPath(curva(listOf(Offset(x, cima), Offset(x + v * mezza * 0.32f, sotto - alto * 0.085f), Offset(x + v * mezza * 0.96f, sotto + alto * 0.004f), Offset(x + v * mezza * 0.96f, sotto + alto * 0.004f), Offset(x + v * mezza * 0.62f, sotto - alto * 0.022f), Offset(x + v * mezza * 0.36f, sotto - alto * 0.03f), Offset(x + v * mezza * 0.16f, sotto - alto * 0.05f))), if (v < 0) lerp(neve, colore, 0.22f) else neve)
    }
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

/** Solo dentro [r], come da una finestra. */
internal fun DrawScope.solo(r: Rect, disegna: () -> Unit) = clipRect(r.left, r.top, r.right, r.bottom) { disegna() }
