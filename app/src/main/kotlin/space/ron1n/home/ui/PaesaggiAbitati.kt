package space.ron1n.home.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Una finestrella di un palazzo lontano. */
private class Luce(val dove: Offset, val forza: Float)

/** Due file di palazzi: le stesse per chi le disegna e per chi ne accende le finestre. */
private class Fila(seme: Long, val base: Float, minima: Float, massima: Float, quante: Float) {
  val palazzi = mutableListOf<Rect>()
  val antenne = mutableListOf<Offset>()
  val luci = mutableListOf<Luce>()

  init {
    val caso = Caso(seme)
    var x = -10f
    while (x < LARGA) {
      val larga = 46 + caso.prossimo() * 58
      val alta = minima + caso.prossimo() * (massima - minima)
      palazzi += Rect(Offset(x, base - alta), Size(larga, ALTA - base + alta))
      if (caso.prossimo() > 0.6f) antenne += Offset(x + larga / 2, base - alta)
      var y = base - alta + 14
      while (y < base - 6) {
        var f = x + 9
        while (f < x + larga - 12) {
          if (caso.prossimo() < quante) luci += Luce(Offset(f + 3, y + 4), 0.35f + caso.prossimo() * 0.5f)
          f += 14
        }
        y += 18
      }
      x += larga + 3
    }
  }
}

private fun DrawScope.fila(f: Fila, colore: Color, stelle: Float) {
  for (p in f.palazzi) drawRect(colore, p.topLeft, p.size)
  for (a in f.antenne) drawRect(colore, a - Offset(1.5f, 26f), Size(3f, 28f))
  // Una su cinque la accende e la spegne [luciVive].
  f.luci.forEachIndexed { i, l -> if (i % 5 != 0) drawRect(Colori.finestra, l.dove - Offset(3f, 4f), Size(6f, 8f), alpha = l.forza * stelle) }
}

private fun Palco.luciVive(f: Fila, da: Int) {
  if (c.stelle < 0.1f) return
  val accese = f.luci.filterIndexed { i, _ -> i % 5 == 0 }.mapIndexedNotNull { i, l -> l.dove.takeIf { sorte(volta(t, 5 + sorte(i, da) * 9, i * 1f) + i * 31, da) > 0.45f } }
  drawPoints(accese, PointMode.Points, Colori.finestra, 7f, StrokeCap.Butt, alpha = 0.75f * c.stelle)
}

/** La città: finestre che si accendono, il treno sopraelevato, un dirigibile di giorno e i fuochi di notte. */
internal object Citta : Paesaggio(finestreCasa(960f, 672f)) {
  private const val BINARI = 610f
  private val LONTANI = Fila(7, 600f, 80f, 230f, 0.24f)
  private val VICINI = Fila(19, 660f, 40f, 130f, 0.36f)

  override val sagome =
    mapOf(
      "treno" to
        Sagoma(430, 28) { m ->
          for (i in 0..4) {
            val x = i * 86f
            drawRoundRect(lerp(m.c.neve, m.c.terre[1], 0.25f), Offset(x + 1, 2f), Size(83f, 23f), CornerRadius(4f))
            drawRect(m.viva, Offset(x + 1, 17f), Size(83f, 3.5f))
            for (k in 0..4) drawRect(if (m.notte) Colori.finestra else m.c.terre[2], Offset(x + 8 + k * 15, 6f), Size(10f, 8f))
          }
        },
      "dirigibile" to
        Sagoma(190, 90) { m ->
          drawPath(morbida(184f, 34f, 20f, 44f, 6f, 16f, 34f, 26f, 6f, 60f), m.c.terre[1])
          drawOval(m.c.neve, Offset(14f, 8f), Size(170f, 56f))
          drawOval(m.viva, Offset(24f, 28f), Size(150f, 15f))
          drawRoundRect(m.c.terre[2], Offset(76f, 63f), Size(46f, 13f), CornerRadius(5f))
          for (k in 0..3) drawRect(Colori.finestra, Offset(82f + k * 9, 66f), Size(5f, 5f))
        },
    )

  override fun DrawScope.fondo(m: Momento) {
    cielo(m)
    fila(LONTANI, m.c.terre[0], m.c.stelle)
    torre(m.c)
    nebbia(m.c, 560f)
  }

  private fun DrawScope.torre(c: Cielo) {
    val x = 590f
    val base = 620f
    val fusto =
      Path().apply {
        moveTo(x - 62, base)
        quadraticTo(x - 16, base - 130, x - 5, base - 290)
        lineTo(x + 5, base - 290)
        quadraticTo(x + 16, base - 130, x + 62, base)
        lineTo(x + 44, base)
        quadraticTo(x, base - 110, x - 44, base)
        close()
      }
    drawPath(fusto, c.tinta)
    drawLine(c.tinta, Offset(x, base - 288), Offset(x, base - 340), 3f)
    drawRect(c.tinta, Offset(x - 28, base - 132), Size(56f, 16f))
    drawRect(c.tinta, Offset(x - 14, base - 232), Size(28f, 11f))
    drawRect(Colori.finestra, Offset(x - 24, base - 127), Size(48f, 5f), alpha = 0.25f + 0.75f * c.stelle)
  }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    fila(VICINI, c.terre[1], c.stelle)
    drawRect(c.terre[2], Offset(0f, BINARI), Size(LARGA, 7f))
    for (x in 40..LARGA.toInt() step 120) drawPath(morbida(x - 9f, BINARI, x + 9f, BINARI, x + 5f, 700f, x - 5f, 700f), c.terre[2])
    cresta(c.terre[2], 676f, 26f, 0.0045f, 3.2f)
    terra(c.terre[3], 8f)
    casa(c.terre[3], 960f, 672f)
  }

  override fun Palco.vivo() {
    cieloVivo(uccelli = false)
    luciVive(LONTANI, 301)
    // La luce rossa in cima alla torre.
    if (c.stelle > 0.1f) drawCircle(Colori.finestra, 4f, Offset(590f, 278f), alpha = (0.5f + 0.5f * sin(t * 2.4f)) * c.stelle)
    if (m.notte) {
      fuochiOgni(5.5f, 0f, 700f..1180f, 130f..290f, 560f)
      fuochiOgni(7.3f, 3f, 660f..1220f, 110f..260f, 560f)
      val p = (t / 34f).mod(1f)
      val aereo = Offset(1400 - p * 1500, 60 + p * 50)
      drawCircle(Colori.stella, 2f, aereo)
      if (t.mod(1.2f) < 0.15f) drawCircle(c.tinta, 6f, aereo + Offset(5f, 1f))
    } else {
      val p = (t / 90f + 0.3f).mod(1f)
      // Scende prima di arrivare sotto le scritte.
      sagoma("dirigibile", 1300 - p * 1560, 240 + 130 * dolce(((p - 0.2f) / 0.3f).coerceIn(0f, 1f)) + sin(t * 0.4f) * 10, specchia = true, perno = Offset(95f, 45f))
    }
  }

  override fun Palco.vivoDavanti() {
    luciVive(VICINI, 302)
    evento(t, 16f, 7f, 13f)?.let { p -> sagoma("treno", -450 + p * (LARGA + 470), BINARI - 25) }
    evento(t, 21f, 8f, 4f)?.let { p -> sagoma("treno", LARGA + 20 - p * (LARGA + 470), BINARI - 25) }
  }
}

/** Il giardino della pagoda: un ronin attraversa il ponte, le foglie cadono e i pesci affiorano. */
internal object Pagoda : Paesaggio(List(5) { i -> Rect(Offset(960f - 38 + i * 4, 664f - 51 - i * 84), Size(76f - i * 8, 34f)) }) {
  override val sagome =
    mapOf(
      RONIN to SAGOMA_RONIN,
      "chioma" to
        Sagoma(300, 240) { m ->
          val caso = Caso(5)
          repeat(150) {
            val x = 150 + (caso.prossimo() - caso.prossimo()) * 122
            val y = 100 + (caso.prossimo() - caso.prossimo()) * 80 + abs(x - 150) * 0.25f
            drawCircle(lerp(m.viva, m.c.astro, caso.prossimo() * 0.3f), 9 + caso.prossimo() * 15, Offset(x, y), alpha = 0.55f + caso.prossimo() * 0.45f)
          }
        },
    )

  override fun DrawScope.fondo(m: Momento) {
    val c = m.c
    cielo(m)
    cresta(c.terre[0], 570f, 80f, 0.0042f, 5.2f)
    nebbia(c, 540f)
    cresta(c.terre[1], 630f, 44f, 0.0055f, 0.8f)
    terra(c.terre[3])
    // Il laghetto, con il cielo dentro.
    drawOval(Brush.verticalGradient(listOf(c.aria[2], c.aria[1]), 672f, 736f), Offset(270f, 668f), Size(510f, 62f), alpha = 0.8f)
    drawPath(arco(0f), c.tinta, style = Stroke(13f))
  }

  private fun arco(su: Float) =
    Path().apply {
      moveTo(350f, 686f - su)
      quadraticTo(525f, 584f - su, 700f, 686f - su)
    }

  private fun suPonte(x: Float) = ((x - 350) / 350f).coerceIn(0f, 1f).let { 680 - 2 * it * (1 - it) * 102 }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    drawPath(arco(30f), c.tinta, style = Stroke(5f))
    for (i in 0..8) (350 + 350 * i / 8f).let { drawLine(c.tinta, Offset(it, suPonte(it) + 6), Offset(it, suPonte(it) - 32), 5f) }
    // Ogni piano più stretto di quello sotto.
    for (i in 0..4) {
      val base = 670 - i * 84f
      val muro = 78f - i * 9
      drawRect(c.terre[3], Offset(960 - muro, base - 84), Size(muro * 2, 84f))
      tetto(c.terre[3], 960f, base - 56, muro + 62, muro - 8, 32f, piega = 8f)
    }
    drawRect(c.terre[3], Offset(957.5f, 182f), Size(5f, 70f))
    for (i in 0..3) drawRect(c.terre[3], Offset(949f + i * 2, 232f - i * 11), Size(22f - i * 4, 4f))
    val tronco =
      Path().apply {
        moveTo(1206f, 690f)
        quadraticTo(1216f, 560f, 1166f, 470f)
        lineTo(1176f, 466f)
        quadraticTo(1210f, 520f, 1220f, 560f)
        quadraticTo(1232f, 500f, 1260f, 470f)
        lineTo(1262f, 690f)
        close()
      }
    drawPath(tronco, c.terre[3])
    // Una lanterna di pietra vicino all'acqua.
    a(790f, 700f) {
      drawRect(c.terre[3], Offset(-7f, -46f), Size(14f, 48f))
      drawRect(c.terre[3], Offset(-18f, -74f), Size(36f, 30f))
      drawPath(triangolo(Offset(0f, -100f), Offset(-30f, -72f), Offset(30f, -72f)), c.terre[3])
      drawRect(Colori.finestra, Offset(-10f, -68f), Size(20f, 18f), alpha = 0.2f + 0.8f * c.stelle)
    }
  }

  override fun Palco.vivo() {
    cieloVivo()
    increspature(684f..724f, 330f..720f, 14)
    for (i in 0..2) evento(t, 6f + i, 3f, i * 2.4f)?.let { p ->
      val dove = Offset(340 + sorte(volta(t, 6f + i, i * 2.4f), 311 + i) * 380, 704f)
      for (k in 0..1) drawOval(c.neve, dove - Offset(60 * p + k * 14, 7 * p + k * 2), Size(120 * p + k * 28, 14 * p + k * 4), alpha = 0.7f * (1 - p), style = Stroke(1.8f))
      if (p < 0.12f) drawLine(c.tinta, dove, dove + Offset(12f, -10f * sfuma(p / 0.12f, 0.5f)), 5f, StrokeCap.Round)
    }
    evento(t, 30f, 21f, 22f)?.let { p ->
      val destra = volta(t, 30f, 22f) % 2 == 0
      val x = if (destra) 40 + p * 860 else 900 - p * 860
      ronin(x, if (x in 350f..700f) suPonte(x) else 682f, x / 8.5f, destra, 0.8f)
    }
  }

  override fun Palco.vivoDavanti() {
    sagoma("chioma", 1064f, 340f, giro = sin(t * 0.7f) * 1.6f, perno = Offset(150f, 220f))
    for (i in 0 until 26) {
      val p = (t / (7 + sorte(i, 321) * 7) + sorte(i, 322)).mod(1f)
      val dove = Offset(1300 - sorte(i, 323) * 260 - p * (260 + sorte(i, 324) * 520) + sin(p * 12 + i) * 24, 430 + sorte(i, 325) * 80 + p * 290)
      a(dove.x, dove.y, giro = t * 60 + i * 50) { drawOval(c.tinta, Offset(-5f, -2.8f), Size(10f, 5.6f), alpha = 0.9f * sfuma(p, 0.08f)) }
    }
  }
}

/** Un villaggio sotto la neve: i camini fumano, una volpe attraversa e di notte c'è l'aurora. */
internal object Neve : Paesaggio(casolare(980f, 676f, 1f) + casolare(700f, 640f, 0.72f).take(1) + casolare(1190f, 636f, 0.6f).take(1)) {
  override val sagome =
    mapOf(
      "volpe" to
        Sagoma(130, 70) { m ->
          val pelo = lerp(m.viva, m.c.astro, 0.25f)
          drawPath(morbida(40f, 34f, 66f, 28f, 92f, 30f, 98f, 46f, 70f, 52f, 44f, 50f), pelo)
          // La testa bassa, con le orecchie.
          drawPath(morbida(88f, 26f, 104f, 20f, 112f, 28f, 128f, 38f, 108f, 44f, 92f, 42f), pelo)
          drawPath(triangolo(Offset(100f, 8f), Offset(94f, 26f), Offset(107f, 24f)), pelo)
          drawPath(triangolo(Offset(109f, 10f), Offset(102f, 25f), Offset(114f, 27f)), pelo)
          drawPath(morbida(104f, 36f, 128f, 38f, 108f, 45f, 94f, 46f), m.c.neve)
          drawCircle(m.c.terre[3], 1.8f, Offset(111f, 31f))
          drawCircle(m.c.terre[3], 2f, Offset(124f, 37.5f))
        },
      "coda" to
        Sagoma(64, 40) { m ->
          drawPath(morbida(62f, 18f, 40f, 4f, 12f, 8f, 2f, 22f, 22f, 32f, 46f, 28f), lerp(m.viva, m.c.astro, 0.25f))
          drawPath(morbida(16f, 9f, 2f, 20f, 6f, 26f, 20f, 28f, 14f, 18f), m.c.neve)
        },
      "aurora" to
        Sagoma(1500, 330) { m ->
          for (x in 0 until 1500 step 6) {
            val cima = 60 + 50 * sin(x * 0.006f) + 22 * sin(x * 0.021f + 1)
            val lunga = 170 + 50 * sin(x * 0.011f + 2) + 30 * sorte(x, 331)
            val luce = 0.34f + 0.3f * sin(x * 0.017f) * sin(x * 0.0043f + 1)
            drawRect(
              Brush.verticalGradient(0f to m.tema.aurora.copy(alpha = 0f), 0.75f to m.tema.aurora.copy(alpha = luce.coerceIn(0f, 1f)), 1f to m.tema.aurora.copy(alpha = 0f), startY = cima, endY = cima + lunga),
              Offset(x.toFloat(), cima),
              Size(6.5f, lunga),
            )
          }
        },
    )

  override fun DrawScope.fondo(m: Momento) {
    cielo(m)
    cresta(m.c.terre[0], 560f, 150f, 0.0052f, 1.6f)
    // La neve sulle cime: la stessa cresta, più su, tagliata a zig zag.
    val cime =
      Path().apply {
        for (x in 0..LARGA.toInt() step 8) quota(x.toFloat(), 560f, 150f, 0.0052f, 1.6f).let { if (x == 0) moveTo(0f, it) else lineTo(x.toFloat(), it) }
        for (x in LARGA.toInt() downTo 0 step 16) {
          val y = quota(x.toFloat(), 560f, 150f, 0.0052f, 1.6f)
          lineTo(x.toFloat(), y + ((500 - y) * 0.42f).coerceAtLeast(0f) * (0.6f + 0.6f * sorte(x, 332)))
        }
        close()
      }
    drawPath(cime, lerp(m.c.neve, m.c.terre[0], 0.2f))
    nebbia(m.c, 540f)
  }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    fun manto(quanto: Float) = lerp(c.neve, c.terre[1], quanto)
    cresta(manto(0.55f), 632f, 30f, 0.004f, 0.4f)
    for (i in 0 until 16) (sorte(i, 333) * LARGA).let { pino(it, quota(it, 632f, 30f, 0.004f, 0.4f) + 14, 60 + sorte(i, 334) * 60, c.terre[2], manto(0.3f)) }
    casolare(c, 1190f, 636f, 0.6f, manto(0.18f))
    casolare(c, 700f, 640f, 0.72f, manto(0.14f))
    terra(manto(0.34f), 6f)
    casolare(c, 980f, 676f, 1f, manto(0.04f))
    for ((x, y, h) in listOf(Triple(560f, 700f, 190f), Triple(1232f, 712f, 230f), Triple(60f, 716f, 210f))) pino(x, y, h, c.terre[3], manto(0.08f))
    cresta(manto(0.12f), 752f, 22f, 0.005f, 2.2f)
  }

  private fun DrawScope.casolare(c: Cielo, x: Float, y: Float, s: Float, neve: Color) {
    drawRect(c.terre[3], Offset(x - 112 * s, y - 70 * s), Size(224 * s, 76 * s))
    drawPath(triangolo(Offset(x, y - 226 * s), Offset(x - 128 * s, y - 44 * s), Offset(x + 128 * s, y - 44 * s)), c.terre[3])
    // La neve spessa sul tetto.
    val coltre =
      Path().apply {
        moveTo(x, y - 246 * s)
        lineTo(x + 146 * s, y - 40 * s)
        quadraticTo(x + 128 * s, y - 28 * s, x + 114 * s, y - 42 * s)
        lineTo(x, y - 200 * s)
        lineTo(x - 114 * s, y - 42 * s)
        quadraticTo(x - 128 * s, y - 28 * s, x - 146 * s, y - 40 * s)
        close()
      }
    drawPath(coltre, neve)
  }

  override fun Palco.vivo() {
    cieloVivo(uccelli = false)
    if (c.stelle > 0.3f) {
      sagoma("aurora", -110 + sin(t * 0.13f) * 100, 60f + sin(t * 0.2f) * 14, alpha = c.stelle * (0.7f + 0.3f * sin(t * 0.5f)))
      sagoma("aurora", -110 - sin(t * 0.17f) * 100, 110f, specchia = true, perno = Offset(750f, 0f), alpha = c.stelle * (0.45f + 0.3f * sin(t * 0.37f + 2)))
    }
  }

  override fun Palco.vivoDavanti() {
    fumo(Offset(1030f, 470f))
    fumo(Offset(728f, 500f), 7, 95f, 19f)
    evento(t, 25f, 9f, 18f)?.let { p -> volpe(p, volta(t, 25f, 18f) % 2 == 0) }
    if (!m.nevica) fiocchi(66)
  }

  private fun Palco.volpe(p: Float, destra: Boolean) {
    // A metà si ferma ad ascoltare.
    val strada = if (p < 0.4f) p / 0.8f else if (p < 0.6f) 0.5f else (p - 0.2f) / 0.8f
    val x = if (destra) -160 + strada * 1600 else 1440 - strada * 1600
    val corre = p !in 0.4f..0.6f
    val y = 712f - if (corre) abs(sin(strada * 60)) * 12 else 0f
    val verso = if (destra) 1 else -1
    for (i in 0..3) {
      val da = Offset(x + verso * (if (i < 2) 26f else -16f), y + 14)
      val passo = if (corre) sin(strada * 60 + i * 1.5f) * 17 else (i % 2) * 6f
      drawLine(lerp(m.viva, c.terre[3], 0.55f), da, da + Offset(verso * passo, 24f), 5.5f, StrokeCap.Round)
    }
    sagoma("coda", x - 64 - if (destra) 24 else -24, y - 18, giro = sin(t * 5) * 9 * verso, perno = Offset(64f, 20f), specchia = !destra)
    sagoma("volpe", x - 65, y - 34, specchia = !destra, perno = Offset(65f, 35f))
  }
}

private fun casolare(x: Float, y: Float, s: Float): List<Rect> =
  listOf(Rect(Offset(x - 84 * s, y - 50 * s), Size(66 * s, 42 * s)), Rect(Offset(x + 18 * s, y - 50 * s), Size(66 * s, 42 * s)), Rect(Offset(x - 28 * s, y - 126 * s), Size(56 * s, 36 * s)))

/** Una ferrovia di campagna: il passaggio a livello lampeggia, passa il treno e i passeri scappano dai fili. */
internal object Ferrovia : Paesaggio(finestreCasa(1010f, 640f, 0.72f)) {
  private const val BINARI = 704f
  private const val OGNI = 26f
  private const val PASSA = 6.5f
  private const val SFASA = 15f
  override val finestreDietro = true
  private val PALI = listOf(-60f, 330f, 720f, 1110f, 1500f)

  override val sagome =
    mapOf(
      "treno" to
        Sagoma(870, 112) { m ->
          for (i in 0..2) {
            val x = 4f + i * 290
            drawRoundRect(m.viva, Offset(x, 8f), Size(280f, 82f), CornerRadius(9f))
            drawRect(lerp(m.c.neve, Colori.stella, 0.3f), Offset(x, 22f), Size(280f, 34f))
            for (k in 0..4) drawRect(if (m.astro.sole) m.c.terre[1] else Colori.finestra, Offset(x + 34 + k * 44, 27f), Size(36f, 24f))
            for (k in listOf(8f, 252f)) drawRect(m.c.terre[2], Offset(x + k, 26f), Size(20f, 62f))
            drawRect(m.c.terre[3], Offset(x + 20, 2f), Size(240f, 7f))
            for (k in listOf(44f, 74f, 206f, 236f)) drawCircle(m.c.terre[3], 11f, Offset(x + k, 96f))
          }
        },
    )

  override fun DrawScope.fondo(m: Momento) {
    val c = m.c
    cielo(m)
    cresta(c.terre[0], 540f, 110f, 0.0048f, 2.9f)
    nebbia(c, 520f)
    cresta(c.terre[1], 600f, 40f, 0.005f, 5f)
    // Le risaie allagate riflettono il cielo.
    drawRect(c.terre[2], Offset(0f, 606f), Size(LARGA, 200f))
    for (i in 0..3) for (k in 0..5) {
      val y = 612 + i * 22f
      val x = k * 250f - i * 40
      drawRect(c.aria[2], Offset(x, y), Size(232f, 15f), alpha = 0.55f - i * 0.05f)
    }
    casa(c.terre[3], 1010f, 640f, 0.72f)
    for ((x, h) in listOf(800f to 100f, 840f to 130f, 1196f to 140f, 1236f to 110f)) pino(x, 646f, h, c.terre[3])
    // Pali e fili.
    for (x in PALI) {
      drawRect(c.terre[3], Offset(x - 4, 370f), Size(8f, 340f))
      for (y in listOf(386f, 412f)) drawRect(c.terre[3], Offset(x - 34, y), Size(68f, 5f))
    }
    for ((da, a) in PALI.zipWithNext()) for (y in listOf(384f, 410f)) {
      val filo =
        Path().apply {
          moveTo(da, y)
          quadraticTo((da + a) / 2, y + 60, a, y)
        }
      drawPath(filo, c.terre[3], style = Stroke(1.8f))
    }
    // La massicciata.
    drawRect(c.terre[3], Offset(0f, BINARI), Size(LARGA, 100f))
  }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    drawRect(lerp(c.terre[1], c.neve, 0.35f), Offset(0f, BINARI + 2), Size(LARGA, 3.5f))
    for (x in 0..LARGA.toInt() step 26) drawRect(c.terre[2], Offset(x.toFloat(), BINARI + 8), Size(14f, 6f))
    // Il segnale del passaggio a livello.
    a(560f, 790f) {
      drawRect(c.terre[3], Offset(-5f, -250f), Size(10f, 250f))
      for (g in listOf(-32f, 32f)) a(0f, -226f, giro = g) {
        drawRect(lerp(c.neve, Colori.stella, 0.3f), Offset(-46f, -6f), Size(92f, 12f))
        for (k in 0..2) drawRect(c.terre[3], Offset(-38f + k * 30, -6f), Size(14f, 12f))
      }
      drawRoundRect(c.terre[3], Offset(-44f, -186f), Size(88f, 34f), CornerRadius(17f))
      for (x in listOf(-24f, 24f)) drawCircle(lerp(c.terre[3], c.tinta, 0.35f), 11f, Offset(x, -169f))
    }
    for (i in 0 until 90) {
      val x = sorte(i, 341) * LARGA
      linea(lerp(c.terre[3], c.terre[2], sorte(i, 342)), 3f, x, 806f, x + (sorte(i, 343) - 0.5f) * 26, 756 + sorte(i, 344) * 30)
    }
  }

  override fun Palco.vivo() {
    cieloVivo()
    val treno = evento(t, OGNI, PASSA, SFASA)
    passeri()
    if (treno != null) sagoma("treno", LARGA + 40 - treno * (LARGA + 960), BINARI - 104 + sin(t * 23) * 0.8f)
  }

  /** Stanno sul filo e volano via quando arriva il treno, poi tornano. */
  private fun Palco.passeri() {
    val g = (t + SFASA).mod(OGNI)
    for (i in 0..5) {
      val q = 0.3f + i * 0.07f + sorte(i, 351) * 0.03f
      val filo = Offset(720 + 390 * q, 384 + 120 * q * (1 - q))
      val via = ((g - 0.4f - i * 0.12f) / 2.6f)
      val torna = ((g - 13 - i * 0.5f) / 3f)
      val lontano = if (torna > 0) 1 - dolce(torna) else if (via > 0) dolce(via) else 0f
      if (lontano <= 0f) {
        val su = if (evento(t, 4f + i, 0.3f, i * 1.7f) != null) 4f else 0f
        drawOval(c.terre[3], Offset(filo.x - 8, filo.y - 13 - su), Size(17f, 12f))
        drawCircle(c.terre[3], 5f, Offset(filo.x + 6, filo.y - 14 - su))
        drawLine(c.terre[3], Offset(filo.x - 7, filo.y - 6 - su), Offset(filo.x - 16, filo.y - 1 - su), 3f)
      } else {
        ala(filo + Offset(-(300 + i * 60f) * lontano, -(260 + i * 34f) * lontano - 8), 12f, sin(t * 15 + i), c.terre[3], 1 - lontano * lontano)
      }
    }
  }

  override fun Palco.vivoDavanti() {
    // Lampeggia da poco prima a poco dopo.
    if ((t + SFASA + 2.5f).mod(OGNI) < PASSA + 3f) {
      val x = if (t.mod(1f) < 0.5f) 536f else 584f
      val rosso = lerp(m.viva, Colori.stella, 0.15f)
      drawCircle(Brush.radialGradient(listOf(rosso.copy(alpha = 0.7f), rosso.copy(alpha = 0f)), Offset(x, 621f), 46f), 46f, Offset(x, 621f))
      drawCircle(rosso, 11f, Offset(x, 621f))
    }
  }
}

/** La sera delle lanterne: scendono sul fiume e salgono in cielo, con i fuochi lontani. */
internal object Lanterne : Paesaggio(List(5) { Rect(Offset(842f + it * 88, 556f), Size(62f, 46f)) }, giorno = false) {
  private const val ORIZZONTE = 540f

  override val sagome =
    mapOf(
      "bagliore" to Sagoma(120, 120) { drawCircle(Brush.radialGradient(listOf(Colori.finestra.copy(alpha = 0.5f), Colori.finestra.copy(alpha = 0f)), Offset(60f, 60f), 60f), 60f, Offset(60f, 60f)) },
      "carta" to
        Sagoma(44, 54) { m ->
          drawRoundRect(Brush.verticalGradient(listOf(lerp(Colori.finestra, m.viva, 0.45f), Colori.finestra), 2f, 46f), Offset(5f, 2f), Size(34f, 44f), CornerRadius(5f))
          for (x in listOf(16f, 28f)) drawLine(m.viva, Offset(x, 4f), Offset(x, 44f), 1.2f, alpha = 0.5f)
          drawRect(m.c.terre[3], Offset(1f, 45f), Size(42f, 6f))
        },
      "cielo" to
        Sagoma(40, 50) { m ->
          drawPath(morbida(4f, 14f, 8f, 1f, 32f, 1f, 36f, 14f, 30f, 48f, 10f, 48f), Brush.verticalGradient(listOf(lerp(Colori.finestra, m.viva, 0.55f), Colori.finestra), 0f, 48f))
        },
      "barca" to
        Sagoma(230, 130) { m ->
          val nero = m.c.terre[3]
          drawPath(morbida(2f, 88f, 60f, 106f, 160f, 106f, 228f, 82f, 196f, 122f, 120f, 128f, 40f, 124f), nero)
          // Il barcaiolo con la pertica.
          drawLine(nero, Offset(60f, 8f), Offset(24f, 126f), 3.5f, StrokeCap.Round)
          drawPath(morbida(62f, 46f, 80f, 46f, 90f, 104f, 54f, 104f), nero)
          drawLine(nero, Offset(68f, 56f), Offset(48f, 52f), 6f, StrokeCap.Round)
          drawCircle(nero, 8f, Offset(70f, 38f))
          drawPath(triangolo(Offset(70f, 18f), Offset(48f, 38f), Offset(92f, 38f)), nero)
          // Chi guarda i fuochi.
          for (x in listOf(120f, 150f)) {
            drawPath(morbida(x - 11, 78f, x + 11, 78f, x + 16, 108f, x - 16, 108f), nero)
            drawCircle(nero, 8.5f, Offset(x, 70f))
          }
          drawRect(Colori.finestra, Offset(190f, 66f), Size(13f, 18f))
          drawLine(nero, Offset(196f, 66f), Offset(196f, 100f), 2.5f)
        },
    )

  override fun DrawScope.fondo(m: Momento) {
    val c = m.c
    cielo(m)
    cresta(c.terre[0], ORIZZONTE + 10, 90f, 0.0046f, 1.2f)
    cresta(c.terre[1], ORIZZONTE + 14, 30f, 0.007f, 3f)
    acqua(c, ORIZZONTE)
    // Il ponte lontano, con le sue luci.
    for (i in 0..2) drawArc(c.terre[2], 180f, 180f, false, Offset(60f + i * 170, 506f), Size(170f, 90f), style = Stroke(9f))
    drawRect(c.terre[2], Offset(40f, 500f), Size(550f, 9f))
    for (i in 0..9) drawCircle(Colori.finestra, 3f, Offset(60f + i * 57, 492f))
  }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    // Le case da tè sulla riva.
    drawPath(morbida(760f, 640f, 800f, 616f, 1300f, 606f, 1400f, 700f, 1300f, 690f, 900f, 668f), c.terre[3])
    drawRect(c.terre[3], Offset(826f, 530f), Size(460f, 100f))
    for (i in 0..1) tetto(c.terre[3], 940f + i * 250, 540f, 140f, 84f, 50f, 10f)
    drawRect(c.terre[3], Offset(1060f, 420f), Size(150f, 80f))
    tetto(c.terre[3], 1135f, 432f, 104f, 50f, 40f, 9f)
    for (k in 0..2) drawRect(Colori.finestra, Offset(1078f + k * 42, 444f), Size(28f, 24f), alpha = 0.75f)
  }

  override fun Palco.vivo() {
    cieloVivo(uccelli = false)
    fuochiOgni(6.5f, 0f, 620f..900f, 130f..260f, ORIZZONTE)
    fuochiOgni(8.3f, 4f, 700f..1160f, 110f..240f, ORIZZONTE)
    // Il lampo dei fuochi sull'acqua.
    evento(t, 6.5f, 1.6f, -1f)?.let { p -> drawRect(Colori.finestra, Offset(0f, ORIZZONTE), Size(LARGA, 260f), alpha = 0.12f * (1 - p)) }
    scia(ORIZZONTE, 14)
    increspature(ORIZZONTE + 12..ALTA - 8, quante = 60)
    for (i in 0 until 15) {
      val p = (t / (34 + sorte(i, 361) * 26) + sorte(i, 362)).mod(1f)
      val s = (0.95f - p * 0.65f) * (0.7f + sorte(i, 363) * 0.5f)
      val x = 620 + sorte(i, 364) * 640 - p * 190 + sin(t * 0.3f + i) * 14
      val y = 560 - p * 560
      sagoma("bagliore", x - 60 * s, y - 56 * s, scala = s, alpha = sfuma(p, 0.12f) * 0.8f)
      sagoma("cielo", x - 20 * s, y - 25 * s, scala = s, alpha = sfuma(p, 0.12f), giro = sin(t * 0.6f + i) * 5)
    }
  }

  override fun Palco.vivoDavanti() {
    for (i in 0 until 5) drawCircle(c.tinta, 9f, Offset(868f + i * 88 + sin(t * 1.2f + i) * 2, 622f))
    // Prima quelle lontane: più piccole e più lente.
    for (i in 0 until 17) {
      val vicino = i / 16f
      val y = 640 + vicino * 130
      val s = 0.45f + vicino * 0.65f
      val x = 1380 - (sorte(i, 371) * 1500 + t * (9 + 13 * vicino)).mod(1500f)
      val su = sin(t * 1.1f + i * 2) * 2.5f
      sagoma("bagliore", x - 60 * s, y - 56 * s + su, scala = s)
      sagoma("carta", x - 22 * s, y - 27 * s + su, scala = s, giro = sin(t * 0.9f + i) * 3)
      for (k in 0..3) {
        val mezza = (15 - k * 3) * s * (0.8f + 0.3f * sin(t * 2 + i + k))
        drawLine(Colori.finestra, Offset(x - mezza, y + (32 + k * 8) * s), Offset(x + mezza, y + (32 + k * 8) * s), 2.5f, StrokeCap.Round, alpha = 0.5f - k * 0.1f)
      }
    }
    val p = (t / 95f + 0.45f).mod(1f)
    sagoma("barca", -240 + p * 1560, 598f + sin(t) * 2, giro = sin(t * 0.7f) * 1.2f, perno = Offset(115f, 110f))
  }
}

/** Il faro sulla scogliera: il fascio gira, le onde rompono e una nave passa al largo. */
internal object Faro : Paesaggio(finestreCasa(1140f, 588f, 0.5f)) {
  private const val ORIZZONTE = 560f
  private val LAMPADA = Offset(960f, 294f)

  override val sagome =
    mapOf(
      "nave" to
        Sagoma(210, 70) { m ->
          drawPath(morbida(2f, 38f, 30f, 42f, 180f, 42f, 208f, 34f, 194f, 66f, 100f, 68f, 16f, 66f), m.c.terre[3])
          for ((i, x) in listOf(56f, 84f, 112f, 140f).withIndex()) drawRect(if (i % 2 == 0) m.viva else m.c.terre[1], Offset(x, 24f), Size(26f, 18f))
          drawRect(m.c.neve, Offset(26f, 12f), Size(24f, 30f))
          for (k in 0..1) drawRect(if (m.notte) Colori.finestra else m.c.terre[2], Offset(30f + k * 9, 17f), Size(6f, 6f))
        }
    )

  override fun DrawScope.fondo(m: Momento) {
    cielo(m)
    cresta(m.c.terre[0], ORIZZONTE + 12, 26f, 0.0038f, 4f)
    acqua(m.c, ORIZZONTE)
  }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    val scoglio =
      Path().apply {
        moveTo(700f, ALTA)
        for ((x, y) in listOf(724f to 742f, 768f to 726f, 782f to 678f, 822f to 662f, 836f to 612f, 884f to 596f, 1000f to 584f, 1160f to 580f, LARGA to 560f)) lineTo(x, y)
        lineTo(LARGA, ALTA)
        close()
      }
    drawPath(scoglio, c.terre[3])
    for ((x, y, w) in listOf(Triple(800f, 690f, 60f), Triple(860f, 630f, 80f), Triple(900f, 700f, 120f), Triple(1050f, 660f, 100f), Triple(1130f, 730f, 90f))) linea(c.terre[2], 3f, x, y, x + w * 0.4f, y + 14, x + w, y + 8)
    casa(c.terre[3], 1140f, 588f, 0.5f)
    // La torre a fasce.
    fun mezza(y: Float) = 22 + (y - 320) * 0.062f
    val torre = lerp(c.neve, c.terre[1], 0.12f)
    for (i in 0..5) {
      val (su, giu) = 320 + i * 46f to 320 + (i + 1) * 46f
      val fascia =
        Path().apply {
          moveTo(960 - mezza(su), su)
          lineTo(960 + mezza(su), su)
          lineTo(960 + mezza(giu), giu)
          lineTo(960 - mezza(giu), giu)
          close()
        }
      drawPath(fascia, if (i % 2 == 0) torre else m.viva)
    }
    drawRect(c.terre[3], Offset(928f, 314f), Size(64f, 8f))
    drawRect(c.terre[3], Offset(942f, 272f), Size(36f, 44f))
    drawRect(Colori.finestra, Offset(946f, 278f), Size(28f, 34f), alpha = 0.35f + 0.65f * c.stelle)
    drawPath(triangolo(Offset(960f, 244f), Offset(934f, 274f), Offset(986f, 274f)), c.terre[3])
  }

  override fun Palco.vivo() {
    cieloVivo()
    scia(ORIZZONTE, 16)
    increspature(ORIZZONTE + 12..ALTA - 8, 0f..900f, 66)
    val p = (t / 85f + 0.2f).mod(1f)
    sagoma("nave", 1280 - p * 1500, 510f + sin(t * 0.9f) * 2, giro = sin(t * 0.7f) * 1f, perno = Offset(105f, 50f), specchia = true)
  }

  override fun Palco.vivoDavanti() {
    if (c.stelle > 0.05f) {
      // Il fascio gira: visto di lato si allunga e si accorcia, verso chi guarda abbaglia.
      val angolo = t * 0.75f
      val lungo = cos(angolo)
      for (verso in listOf(1f, -1f)) {
        val punta = LAMPADA + Offset(verso * lungo * 1100, -verso * sin(angolo) * 50)
        val apre = 34 + 46 * abs(lungo)
        val luce = c.stelle * (0.2f + 0.3f * abs(lungo))
        drawPath(triangolo(LAMPADA, punta - Offset(0f, apre), punta + Offset(0f, apre)), Brush.linearGradient(listOf(Colori.finestra.copy(alpha = luce), Colori.finestra.copy(alpha = 0f)), LAMPADA, punta))
      }
      val lampo = (sin(angolo).coerceAtLeast(0f)).let { it * it * it * it }
      val r = 40 + 130 * lampo
      drawCircle(Brush.radialGradient(listOf(Colori.finestra.copy(alpha = c.stelle * (0.35f + 0.5f * lampo)), Colori.finestra.copy(alpha = 0f)), LAMPADA, r), r, LAMPADA)
    }
    for ((n, dove) in listOf(Offset(724f, 748f), Offset(790f, 690f), Offset(690f, 790f)).withIndex()) {
      evento(t, 5.5f + n, 1.8f, n * 2.1f)?.let { p ->
        val gocce =
          List(24) { i ->
            val via = (sorte(i, 381 + n) - 0.62f) * 170
            dove + Offset(via * p, -(sin(p * PI.toFloat()) * (40 + sorte(i, 385 + n) * 95)) + p * 16)
          }
        drawPoints(gocce, PointMode.Points, c.neve, 7f - p * 3, StrokeCap.Round, alpha = 0.9f * (1 - p * 0.7f))
        drawOval(c.neve, dove + Offset(-70 * p - 20, -8f), Size(140 * p + 40, 18f), alpha = 0.35f * (1 - p))
      }
    }
    // I gabbiani intorno alla torre.
    if (m.astro.sole) for (i in 0..4) {
      val g = t * (0.32f + sorte(i, 391) * 0.2f) + i * 1.9f
      ala(Offset(880 + cos(g) * (170 + i * 26), 300 + i * 26 + sin(g) * 52), 13f, 0.35f + 0.65f * sin(t * 5 + i), c.neve, 0.95f)
    }
  }
}

/** I tetti di notte: un gatto passeggia sul colmo, l'insegna sfarfalla e i panni si muovono. */
internal object Tetti : Paesaggio(List(5) { Rect(Offset(1010f + (it % 3) * 78, 372f + (it / 3) * 92), Size(54f, 50f)) }) {
  private const val COLMO = 596f
  private val LONTANI = Fila(23, 560f, 60f, 250f, 0.3f)

  override val sagome =
    mapOf(
      "gatto" to
        Sagoma(110, 70) { m ->
          val nero = m.c.terre[3]
          drawPath(morbida(18f, 34f, 46f, 26f, 76f, 30f, 82f, 46f, 60f, 52f, 26f, 52f), nero)
          drawPath(morbida(70f, 16f, 90f, 12f, 104f, 22f, 100f, 38f, 80f, 40f, 70f, 32f), nero)
          drawPath(triangolo(Offset(74f, 2f), Offset(72f, 20f), Offset(86f, 14f)), nero)
          drawPath(triangolo(Offset(98f, 2f), Offset(88f, 14f), Offset(102f, 20f)), nero)
          for (x in listOf(84f, 95f)) drawCircle(Colori.finestra, 2.4f, Offset(x, 24f))
          drawLine(m.viva, Offset(74f, 37f), Offset(88f, 41f), 4f, StrokeCap.Round)
        },
      "seduto" to
        Sagoma(80, 100) { m ->
          val nero = m.c.terre[3]
          drawPath(morbida(34f, 38f, 54f, 36f, 64f, 70f, 66f, 100f, 18f, 100f, 18f, 72f), nero)
          drawPath(morbida(32f, 18f, 48f, 12f, 66f, 20f, 66f, 38f, 48f, 44f, 32f, 36f), nero)
          drawPath(triangolo(Offset(33f, 2f), Offset(32f, 24f), Offset(46f, 15f)), nero)
          drawPath(triangolo(Offset(64f, 2f), Offset(52f, 15f), Offset(66f, 24f)), nero)
          for (x in listOf(43f, 56f)) drawCircle(Colori.finestra, 2.6f, Offset(x, 27f))
          drawLine(m.viva, Offset(37f, 43f), Offset(60f, 43f), 4f, StrokeCap.Round)
        },
      "maglia" to
        Sagoma(70, 80) { m -> drawPath(tela(14f, 4f, 56f, 4f, 70f, 22f, 58f, 32f, 54f, 26f, 54f, 76f, 16f, 76f, 16f, 26f, 12f, 32f, 0f, 22f), lerp(m.c.neve, m.c.terre[1], 0.25f)) },
      "telo" to
        Sagoma(70, 90) { m ->
          drawRect(m.viva, Offset(6f, 4f), Size(58f, 80f))
          drawCircle(lerp(m.c.neve, m.c.terre[1], 0.2f), 17f, Offset(35f, 42f))
        },
    )

  private fun tela(vararg xy: Float) =
    Path().apply {
      moveTo(xy[0], xy[1])
      for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1])
      close()
    }

  override fun DrawScope.fondo(m: Momento) {
    cielo(m)
    fila(LONTANI, m.c.terre[0], m.c.stelle)
    nebbia(m.c, 540f)
  }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    // Il palazzo con le stanze.
    drawRect(c.terre[2], Offset(980f, 330f), Size(LARGA - 980, 400f))
    drawRect(c.terre[3], Offset(968f, 318f), Size(LARGA - 968, 14f))
    // Il serbatoio e l'antenna.
    drawRect(c.terre[3], Offset(1180f, 250f), Size(64f, 54f))
    drawPath(triangolo(Offset(1212f, 226f), Offset(1172f, 252f), Offset(1252f, 252f)), c.terre[3])
    for (x in listOf(1186f, 1234f)) drawRect(c.terre[3], Offset(x, 300f), Size(5f, 22f))
    drawRect(c.terre[3], Offset(1036f, 238f), Size(4f, 84f))
    for (i in 0..2) drawRect(c.terre[3], Offset(1016f + i * 5, 246f + i * 14), Size(44f - i * 10, 3.5f))
    // I pali del bucato.
    for (x in listOf(596f, 916f)) drawRect(c.terre[3], Offset(x, 440f), Size(7f, 180f))
    // I tetti di tegole in primo piano.
    tegole(c, 300f, 640f, 420f, lerp(c.terre[2], c.terre[1], 0.5f))
    tegole(c, 860f, COLMO, 620f, c.terre[3])
  }

  private fun DrawScope.tegole(c: Cielo, x: Float, y: Float, mezza: Float, colore: Color) {
    val falda =
      Path().apply {
        moveTo(x - mezza * 0.7f, y)
        lineTo(x + mezza * 0.7f, y)
        quadraticTo(x + mezza * 0.86f, y + 110, x + mezza * 1.25f, 810f)
        lineTo(x - mezza * 1.25f, 810f)
        quadraticTo(x - mezza * 0.86f, y + 110, x - mezza * 0.7f, y)
        close()
      }
    drawPath(falda, colore)
    val segno = lerp(colore, c.terre[0], 0.45f)
    // Le file scendono aprendosi, e ogni tegola è un mezzo tondo.
    for (r in 0..5) {
      val giu = y + 26 + r * 34
      val apre = 0.72f + (giu - y) * 0.0014f
      val passo = 30 + r * 3f
      var k = -(mezza * apre / passo).toInt()
      while (k * passo < mezza * apre) {
        drawArc(segno, 0f, 180f, false, Offset(x + k * passo, giu - 9), Size(passo, 18f), style = Stroke(2f))
        k++
      }
    }
    drawRoundRect(lerp(colore, c.terre[0], 0.4f), Offset(x - mezza * 0.72f, y - 8), Size(mezza * 1.44f, 16f), CornerRadius(8f))
  }

  override fun Palco.vivo() {
    cieloVivo()
    luciVive(LONTANI, 401)
  }

  override fun Palco.vivoDavanti() {
    // Il filo del bucato, con i panni mossi dal vento.
    val filo =
      Path().apply {
        moveTo(600f, 446f)
        quadraticTo(758f, 476f, 919f, 446f)
      }
    drawPath(filo, c.terre[3], style = Stroke(2f))
    for ((i, cosa) in listOf("maglia", "telo", "maglia").withIndex()) {
      sagoma(cosa, 636f + i * 84, 454f + (if (i == 1) 6 else 3), giro = sin(t * 1.3f + i * 0.9f) * 6 + sin(t * 2.9f + i) * 2, perno = Offset(35f, 2f))
    }
    insegna()
    gatto()
    fumo(Offset(1110f, 316f), 6, 100f, 20f, 0.35f)
  }

  /** Una ciotola di ramen al neon, che ogni tanto sfarfalla. */
  private fun Palco.insegna() {
    val guizza = evento(t, 8f, 0.9f)?.let { if (sin(it * 40) > 0) 1f else 0.25f } ?: 1f
    val neon = lerp(m.viva, Colori.stella, 0.3f)
    drawRect(c.terre[3], Offset(1012f, 548f), Size(214f, 34f))
    a(960f, 392f) {
      drawRoundRect(c.terre[3], Offset(-46f, -56f), Size(92f, 128f), CornerRadius(12f))
      drawRoundRect(neon, Offset(-40f, -50f), Size(80f, 116f), CornerRadius(9f), alpha = guizza, style = Stroke(3.5f))
      drawArc(neon, 0f, 180f, true, Offset(-27f, -10f), Size(54f, 58f), alpha = guizza, style = Stroke(3.5f))
      for (k in 0..2) {
        val x = -14f + k * 14
        val vapore =
          Path().apply {
            moveTo(x, -4f)
            quadraticTo(x + 6 * sin(t * 2 + k), -14f, x, -22f)
            quadraticTo(x - 6 * sin(t * 2 + k), -30f, x, -38f)
          }
        drawPath(vapore, Colori.finestra, alpha = guizza, style = Stroke(3f, cap = StrokeCap.Round))
      }
      drawLine(Colori.finestra, Offset(8f, 6f), Offset(34f, -26f), 3f, StrokeCap.Round, alpha = guizza)
    }
    drawCircle(Brush.radialGradient(listOf(neon.copy(alpha = 0.3f * guizza * (0.4f + 0.6f * c.stelle)), neon.copy(alpha = 0f)), Offset(960f, 400f), 150f), 150f, Offset(960f, 400f))
  }

  /** Cammina, si siede a guardare, poi torna indietro. */
  private fun Palco.gatto() {
    val giro = 40f
    val g = t.mod(giro)
    val (x, verso) =
      when {
        g < 12 -> 1210 - g * 42 to -1
        g < 20 -> 706f to 0
        g < 32 -> 706 + (g - 20) * 42 to 1
        else -> 1210f to 0
      }
    fun coda(da: Offset, lato: Int, su: Float) {
      val onda = sin(t * 2.2f) * 12
      val p =
        Path().apply {
          moveTo(da.x, da.y)
          cubicTo(da.x + lato * 26, da.y - su * 0.1f, da.x + lato * 22 + onda * 0.4f, da.y - su * 0.7f, da.x + lato * 34 + onda, da.y - su)
        }
      drawPath(p, c.terre[3], style = Stroke(7f, cap = StrokeCap.Round))
    }
    val y = COLMO - 8
    if (verso == 0) {
      coda(Offset(x - 14, y - 6), -1, 26f)
      sagoma("seduto", x - 40, y - 99)
      // Gli occhi si chiudono.
      if (evento(t, 3.7f, 0.18f) != null) for (o in listOf(43f, 56f)) drawCircle(c.terre[3], 3.6f, Offset(x - 40 + o, y - 72))
    } else {
      coda(Offset(x - verso * 34, y - 30), -verso, 44f)
      for (i in 0..3) {
        val da = Offset(x + verso * (if (i < 2) 20f else -26f), y - 22)
        val passo = t * 7 + i * PI.toFloat() / 2 * (if (i < 2) 1 else 3)
        drawLine(c.terre[3], da, Offset(da.x + verso * sin(passo) * 9, y - maxOf(0f, cos(passo)) * 5), 7f, StrokeCap.Round)
      }
      sagoma("gatto", x - 55, y - 66 + abs(sin(t * 7)) * 1.5f, specchia = verso < 0, perno = Offset(55f, 35f))
    }
  }
}
