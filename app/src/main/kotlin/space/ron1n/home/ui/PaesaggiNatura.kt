package space.ron1n.home.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Il Fuji, con una mongolfiera e lo shinkansen che passa ai suoi piedi. */
internal object Monte : Paesaggio(finestreCasa(960f, 664f)) {
  private const val BINARI = 628f

  override val sagome =
    mapOf(
      "treno" to
        Sagoma(560, 34) { m ->
          val bianco = lerp(m.c.neve, Colori.stella, 0.4f)
          val corpo =
            Path().apply {
              moveTo(4f, 30f)
              quadraticTo(26f, 6f, 78f, 4f)
              lineTo(482f, 4f)
              quadraticTo(534f, 6f, 556f, 30f)
              close()
            }
          drawPath(corpo, bianco)
          drawRect(m.viva, Offset(30f, 21f), Size(500f, 3f))
          for (i in 0 until 28) if (i % 7 != 6) drawRect(if (m.notte) Colori.finestra else m.c.terre[1], Offset(82f + i * 14.2f, 10f), Size(9f, 6f))
          for (x in listOf(176f, 280f, 384f)) drawLine(m.c.terre[2], Offset(x, 5f), Offset(x, 30f), 1.5f, alpha = 0.5f)
        },
      "mongolfiera" to
        Sagoma(90, 130) { m ->
          val pallone = Path().apply { addOval(Rect(5f, 4f, 85f, 84f)) }
          val sotto = triangolo(Offset(13f, 64f), Offset(77f, 64f), Offset(45f, 112f))
          val intero = Path.combine(PathOperation.Union, pallone, sotto)
          drawPath(intero, m.viva)
          for (x in listOf(24f, 52f)) drawPath(Path.combine(PathOperation.Intersect, intero, Path().apply { addOval(Rect(x, -10f, x + 14, 112f)) }), m.c.neve)
          linea(m.c.terre[3], 1.4f, 36f, 98f, 39f, 114f)
          linea(m.c.terre[3], 1.4f, 54f, 98f, 51f, 114f)
          drawRect(m.c.terre[3], Offset(37f, 112f), Size(16f, 12f))
        },
    )

  override fun DrawScope.fondo(m: Momento) {
    cielo(m)
    fuji(m.c)
    cresta(m.c.terre[1], 590f, 60f, 0.006f, 1f)
    nebbia(m.c, 575f, 0.3f)
  }

  private fun DrawScope.fuji(c: Cielo) {
    val monte =
      Path().apply {
        moveTo(190f, 600f)
        cubicTo(390f, 560f, 480f, 400f, 545f, 330f)
        lineTo(615f, 330f)
        cubicTo(680f, 400f, 770f, 560f, 970f, 600f)
        lineTo(970f, 720f)
        lineTo(190f, 720f)
        close()
      }
    drawPath(monte, c.terre[0])
    val neve =
      Path().apply {
        moveTo(460f, 300f)
        for ((x, y) in listOf(700f to 300f, 662f to 388f, 636f to 376f, 620f to 402f, 596f to 374f, 574f to 410f, 550f to 378f, 522f to 394f, 496f to 382f)) lineTo(x, y)
        close()
      }
    // Non un ritaglio: su Android il suo bordo è seghettato.
    drawPath(Path.combine(PathOperation.Intersect, neve, monte), c.neve)
  }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    // Il viadotto.
    drawRect(c.terre[2], Offset(0f, BINARI), Size(LARGA, 9f))
    for (x in 20..LARGA.toInt() step 84) drawRect(c.terre[2], Offset(x.toFloat(), BINARI), Size(12f, 60f))
    cresta(c.terre[2], 684f, 34f, 0.0045f, 3.2f)
    terra(c.terre[3])
    casa(c.terre[3], 960f, 664f)
    drawRect(c.terre[3], Offset(1050f, 560f), Size(20f, 50f))
  }

  override fun Palco.vivo() {
    cieloVivo()
    val p = (t / 75f + 0.35f).mod(1f)
    // Prende quota solo dopo le scritte.
    val quota = sin(((p - 0.38f) / 0.62f).coerceIn(0f, 1f) * PI.toFloat()) * 200
    sagoma("mongolfiera", -100 + p * 1500, 385 - quota + sin(t * 0.5f) * 8, giro = sin(t * 0.6f) * 2.5f, perno = Offset(45f, 0f))
    evento(t, 17f, 3.4f, 12f)?.let { q -> sagoma("treno", LARGA + 20 - q * (LARGA + 620), BINARI - 31) }
  }

  override fun Palco.vivoDavanti() = fumo(Offset(1060f, 556f))
}

/** Un torii nell'acqua, una vela che passa e ogni tanto una balena. */
internal object Mare : Paesaggio(finestreCasa(960f, 664f)) {
  private const val ORIZZONTE = 540f

  override val sagome =
    mapOf(
      "vela" to SAGOMA_VELA,
      "balena" to
        Sagoma(250, 130) { m ->
          val corpo = morbida(12f, 62f, 40f, 26f, 110f, 14f, 168f, 34f, 206f, 66f, 236f, 74f, 226f, 92f, 190f, 92f, 150f, 104f, 80f, 112f, 26f, 100f)
          drawPath(corpo, m.c.terre[3])
          val pancia = Path().apply { addOval(Rect(4f, 72f, 150f, 140f)) }
          drawPath(Path.combine(PathOperation.Intersect, corpo, pancia), lerp(m.c.neve, m.c.terre[1], 0.35f))
          for (y in listOf(84f, 92f, 100f)) linea(m.c.terre[2], 1.6f, 30f, y, 90f, y + 5)
          drawPath(morbida(214f, 74f, 236f, 48f, 248f, 40f, 244f, 66f, 236f, 78f, 246f, 100f, 226f, 90f), m.c.terre[3])
          drawPath(morbida(92f, 88f, 112f, 88f, 126f, 126f, 104f, 116f), m.c.terre[3])
          drawCircle(m.c.neve, 3f, Offset(46f, 68f))
        },
    )

  override fun DrawScope.fondo(m: Momento) {
    val c = m.c
    cielo(m)
    cresta(c.terre[0], ORIZZONTE + 14, 42f, 0.0052f, 2.2f)
    acqua(c, ORIZZONTE)
  }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    torii(c, 420f, 676f, 1f)
    val isola =
      Path().apply {
        moveTo(610f, 712f)
        cubicTo(700f, 690f, 720f, 662f, 800f, 660f)
        lineTo(1180f, 660f)
        cubicTo(1230f, 662f, 1240f, 690f, LARGA, 696f)
        lineTo(LARGA, ALTA)
        lineTo(560f, ALTA)
        close()
      }
    drawPath(isola, c.terre[3])
    casa(c.terre[3], 960f, 664f)
    pino(1220f, 690f, 150f, c.terre[3])
  }

  override fun Palco.vivo() {
    cieloVivo()
    scia(ORIZZONTE)
    increspature(ORIZZONTE + 14..ALTA - 10, quante = 72)
    val p = (t / 80f).mod(1f)
    sagoma("vela", -120 + p * 1500, 470f + sin(t * 1.1f) * 2.5f, giro = sin(t * 0.8f) * 3f, perno = Offset(60f, 100f))
    evento(t, 23f, 3.6f, 14f)?.let { q -> balena(q) }
  }

  private fun Palco.balena(p: Float) {
    val acqua = 640f
    val su = sin(p * PI.toFloat())
    sopraA(acqua) { sagoma("balena", 210 - p * 90, acqua - 20 - su * 150, giro = 38 - p * 76, perno = Offset(125f, 65f)) }
    for ((inizio, x) in listOf(0f to 330f, 0.72f to 200f)) {
      val q = (p - inizio) / 0.28f
      if (q in 0f..1f) {
        val gocce = List(26) { i -> Offset(x + (sorte(i, 81) - 0.5f) * 210 * q.coerceAtLeast(0.25f), acqua - sin(q * PI.toFloat()) * (30 + sorte(i, 82) * 95)) }
        drawPoints(gocce, PointMode.Points, c.neve, 6f, StrokeCap.Round, alpha = 1 - q * 0.6f)
      }
    }
    drawOval(c.neve, Offset(170 - p * 40, acqua - 6), Size(210f, 13f), alpha = 0.4f * sfuma(p), style = Stroke(2.5f))
  }

  override fun Palco.vivoDavanti() {
    // Il riflesso del torii trema.
    for (i in 0..8) {
      val y = 684 + i * 9f
      for (lato in listOf(-66f, 66f)) {
        val x = 420 + lato + sin(t * 1.4f + i) * 4
        drawLine(c.tinta, Offset(x - 13 + i, y), Offset(x + 13 - i, y), 3f, StrokeCap.Round, alpha = 0.55f - i * 0.055f)
      }
    }
  }
}

internal fun DrawScope.acqua(c: Cielo, orizzonte: Float) =
  drawRect(Brush.verticalGradient(listOf(lerp(c.aria[2], c.terre[1], 0.35f), c.terre[2], c.terre[3]), orizzonte, ALTA + 40), Offset(0f, orizzonte), Size(LARGA, ALTA - orizzonte))

/** Un bosco di bambù che ondeggia, con un panda che fa merenda e di notte le lucciole. */
internal object Bambu : Paesaggio(finestreCasa(980f, 664f, 0.9f)) {
  private val CANNE = listOf(664f to 0, 700f to 1, 738f to 2, 1216f to 1, 1246f to 0, 1272f to 2)

  override val sagome =
    List(3) { i -> "canna$i" to Sagoma(200, 800) { m -> canna(m.c.terre[3], 100f, 800f, 15f + i * 3, Caso(11L + i), foglie = 13) } }.toMap() +
      mapOf(
        "foglia" to Sagoma(28, 12) { m -> drawPath(foglia(28f, 12f), lerp(m.c.terre[1], m.c.neve, 0.35f)) },
        "panda" to
          Sagoma(150, 150) { m ->
            val bianco = lerp(m.c.neve, Colori.stella, 0.3f)
            val nero = m.c.terre[3]
            drawPath(morbida(36f, 70f, 75f, 52f, 114f, 70f, 134f, 118f, 118f, 150f, 32f, 150f, 16f, 118f), bianco)
            drawPath(morbida(30f, 66f, 75f, 54f, 120f, 66f, 122f, 92f, 75f, 84f, 28f, 92f), nero)
            drawCircle(nero, 21f, Offset(34f, 134f))
            drawCircle(nero, 21f, Offset(116f, 134f))
            drawCircle(bianco, 9f, Offset(34f, 137f), alpha = 0.35f)
            drawCircle(bianco, 9f, Offset(116f, 137f), alpha = 0.35f)
          },
        "testa" to
          Sagoma(100, 84) { m ->
            val bianco = lerp(m.c.neve, Colori.stella, 0.3f)
            val nero = m.c.terre[3]
            drawCircle(nero, 14f, Offset(18f, 18f))
            drawCircle(nero, 14f, Offset(82f, 18f))
            drawOval(bianco, Offset(8f, 8f), Size(84f, 72f))
            drawPath(morbida(26f, 34f, 42f, 34f, 42f, 50f, 28f, 56f, 20f, 48f), nero)
            drawPath(morbida(74f, 34f, 58f, 34f, 58f, 50f, 72f, 56f, 80f, 48f), nero)
            drawCircle(bianco, 3f, Offset(34f, 43f))
            drawCircle(bianco, 3f, Offset(66f, 43f))
            drawOval(nero, Offset(44f, 52f), Size(12f, 8f))
          },
        "ramo" to
          Sagoma(110, 40) { m ->
            linea(m.c.terre[2], 6f, 4f, 30f, 104f, 12f)
            for ((x, y) in listOf(80f to 14f, 96f to 12f)) a(x, y, giro = -40f) { drawPath(foglia(26f, 10f), m.c.terre[2]) }
          },
      )

  private fun foglia(larga: Float, alta: Float) =
    Path().apply {
      moveTo(0f, alta / 2)
      quadraticTo(larga * 0.4f, -alta * 0.2f, larga, alta * 0.4f)
      quadraticTo(larga * 0.4f, alta * 1.2f, 0f, alta / 2)
    }

  private fun DrawScope.canna(colore: Color, x: Float, alta: Float, larga: Float, caso: Caso, foglie: Int, cima: Float = 0f) {
    var y = alta
    val nodo = larga * 6.5f
    while (y > cima) {
      drawRect(colore, Offset(x - larga / 2, y - nodo + 3), Size(larga, nodo - 3))
      drawRect(colore, Offset(x - larga / 2 - 1.5f, y - nodo), Size(larga + 3, 3f))
      y -= nodo + 2
    }
    repeat(foglie) {
      val da = Offset(x, cima + caso.prossimo() * (alta - cima) * 0.55f)
      val lato = if (caso.prossimo() > 0.5f) 1f else -1f
      val lunga = larga * (2.6f + caso.prossimo() * 2)
      val foglia =
        Path().apply {
          moveTo(da.x, da.y)
          quadraticTo(da.x + lato * lunga * 0.5f, da.y - larga * 0.5f, da.x + lato * lunga, da.y + lunga * 0.42f)
          quadraticTo(da.x + lato * lunga * 0.4f, da.y + larga * 0.55f, da.x, da.y)
        }
      drawPath(foglia, colore)
    }
  }

  override fun DrawScope.fondo(m: Momento) {
    val c = m.c
    val caso = Caso()
    cielo(m)
    cresta(c.terre[0], 560f, 70f, 0.004f, 0.4f)
    nebbia(c, 520f)
    cresta(c.terre[1], 620f, 46f, 0.005f, 2.4f)
    repeat(16) { canna(c.terre[1], 560 + caso.prossimo() * 720, 640f, 8 + caso.prossimo() * 5, caso, foglie = 5, cima = 200 + caso.prossimo() * 130) }
    nebbia(c, 600f)
  }

  override fun DrawScope.davanti(m: Momento) {
    // Un dosso più chiaro dietro al panda, che altrimenti sparirebbe nel terreno.
    val dosso = morbida(20f, 780f, 90f, 540f, 380f, 440f, 580f, 560f, 660f, 790f)
    drawPath(dosso, lerp(m.c.terre[1], m.c.aria[2], 0.3f))
    terra(m.c.terre[3], 22f)
    casa(m.c.terre[3], 980f, 664f, 0.9f)
  }

  override fun Palco.vivo() = cieloVivo()

  override fun Palco.vivoDavanti() {
    panda()
    CANNE.forEachIndexed { i, (x, quale) -> sagoma("canna$quale", x - 100, -20f, giro = sin(t * (0.5f + sorte(i, 91) * 0.3f) + i * 1.3f) * 1.3f, perno = Offset(100f, 760f)) }
    for (i in 0 until 14) {
      val p = (t / (9 + sorte(i, 92) * 6) + sorte(i, 93)).mod(1f)
      sagoma("foglia", 560 + sorte(i, 94) * 760 - p * 160 + sin(p * 14 + i) * 26, 140 + p * 600, giro = sin(p * 16 + i) * 60, perno = Offset(14f, 6f), alpha = sfuma(p, 0.1f))
    }
    if (c.stelle > 0.3f) lucciole(26, 480f..1280f, 460f..740f)
  }

  private fun Palco.panda() {
    val morde = evento(t, 5f, 3f)?.let { sfuma(it, 0.2f) } ?: 0f
    sagoma("panda", 285f, 580f)
    sagoma("testa", 310f, 548 + morde * 4, giro = sin(t * 0.8f) * 3 + sin(t * 11) * 1.5f * morde, perno = Offset(50f, 74f))
    // Il ramo sale alla bocca e scende.
    sagoma("ramo", 380f, 632 - morde * 34, giro = -8 - morde * 22, perno = Offset(4f, 30f))
    drawLine(c.terre[3], Offset(402f, 668f), Offset(386f, 660 - morde * 32), 20f, StrokeCap.Round)
  }
}

/** Puntini di luce che girano piano e si spengono a turno. */
internal fun Palco.lucciole(quante: Int, x: ClosedFloatingPointRange<Float>, y: ClosedFloatingPointRange<Float>) {
  for (i in 0 until quante) {
    val luce = (0.5f + 0.5f * sin(t * (0.8f + sorte(i, 101)) + i * 1.7f)).let { it * it }
    val dove = Offset(x.start + sorte(i, 102) * (x.endInclusive - x.start) + sin(t * 0.31f + i) * 40, y.start + sorte(i, 103) * (y.endInclusive - y.start) + sin(t * 0.43f + i * 2) * 26)
    drawCircle(Colori.finestra, 9f, dove, alpha = 0.18f * luce)
    drawCircle(Colori.finestra, 2.4f, dove, alpha = luce)
  }
}

/** Una cascata, l'acqua calda che fuma e due macachi a mollo. */
internal object Cascata : Paesaggio(finestreCasa(1090f, 652f, 0.62f)) {
  override val sagome =
    mapOf(
      "macaco" to
        Sagoma(110, 110) { m ->
          val pelo = lerp(m.c.terre[1], m.c.neve, 0.45f)
          val viso = lerp(m.viva, m.c.neve, 0.45f)
          drawPath(morbida(20f, 110f, 18f, 76f, 38f, 62f, 72f, 62f, 92f, 76f, 90f, 110f), pelo)
          drawCircle(pelo, 9f, Offset(24f, 42f))
          drawCircle(pelo, 9f, Offset(86f, 42f))
          drawOval(pelo, Offset(24f, 12f), Size(62f, 62f))
          drawPath(morbida(38f, 34f, 55f, 38f, 72f, 34f, 74f, 52f, 66f, 68f, 44f, 68f, 36f, 52f), viso)
          for (x in listOf(47f, 63f)) linea(m.c.terre[3], 2.4f, x - 4, 48f, x, 50f, x + 4, 48f)
          linea(m.c.terre[3], 2f, 50f, 60f, 60f, 60f)
          // L'asciugamano piegato in testa.
          drawRoundRect(Colori.stella, Offset(36f, 4f), Size(38f, 11f), CornerRadius(4f))
          drawRect(m.viva, Offset(64f, 4f), Size(4f, 11f))
        },
      "gru" to
        Sagoma(120, 50) { m ->
          drawPath(morbida(30f, 26f, 56f, 18f, 78f, 24f, 70f, 34f, 44f, 34f), m.c.neve)
          linea(m.c.neve, 5f, 74f, 26f, 92f, 20f, 108f, 22f)
          linea(m.c.terre[3], 2.5f, 34f, 30f, 6f, 36f)
          drawCircle(m.c.neve, 5f, Offset(107f, 21f))
          drawCircle(m.viva, 3.2f, Offset(106f, 17.5f))
          linea(m.c.terre[3], 2.4f, 111f, 22f, 119f, 25f)
        },
    )

  override fun DrawScope.fondo(m: Momento) {
    val c = m.c
    cielo(m)
    cresta(c.terre[0], 560f, 110f, 0.0045f, 4.2f)
    nebbia(c, 520f)
    // La parete, con il salto dell'acqua in mezzo.
    drawPath(morbida(560f, 700f, 640f, 520f, 700f, 330f, 800f, 262f, 900f, 300f, 1040f, 280f, 1140f, 200f, 1290f, 170f, 1400f, 500f, 1300f, 720f), c.terre[1])
    drawPath(morbida(700f, 690f, 740f, 500f, 790f, 380f, 836f, 330f, 846f, 700f), c.terre[2])
    drawPath(morbida(946f, 700f, 956f, 320f, 1010f, 350f, 1060f, 480f, 1130f, 560f, 1200f, 700f), c.terre[2])
    val acqua = lerp(c.neve, c.aria[1], 0.25f)
    drawRect(Brush.horizontalGradient(listOf(lerp(acqua, c.terre[1], 0.5f), acqua, lerp(acqua, c.terre[1], 0.45f)), 838f, 954f), Offset(838f, 292f), Size(116f, 400f))
    for ((x, y, h) in listOf(Triple(690f, 420f, 90f), Triple(740f, 340f, 70f), Triple(1060f, 330f, 100f), Triple(1130f, 262f, 110f), Triple(1200f, 236f, 90f))) pino(x, y, h, c.terre[2])
  }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    terra(c.terre[2], -4f)
    casa(c.terre[3], 1090f, 652f, 0.62f)
    // La vasca.
    drawOval(c.terre[3], Offset(210f, 640f), Size(660f, 170f))
    drawOval(Brush.verticalGradient(listOf(lerp(c.aria[2], c.neve, 0.3f), c.aria[1], c.terre[1]), 655f, 800f), Offset(232f, 656f), Size(616f, 150f))
    for (i in 0 until 11) {
      val angolo = PI.toFloat() * (1 + i / 10f)
      val x = 540 + cos(angolo) * 330
      val y = 730 + sin(angolo) * 82
      val r = 26 + sorte(i, 111) * 22
      drawPath(morbida(x - r, y + r * 0.6f, x - r * 0.8f, y - r * 0.5f, x + r * 0.1f, y - r * 0.8f, x + r, y - r * 0.2f, x + r, y + r * 0.6f), if (i % 3 == 0) c.terre[2] else c.terre[3])
    }
  }

  override fun Palco.vivo() {
    for (k in 0..1) {
      val fili = ArrayList<Offset>()
      for (i in k until 40 step 2) {
        val p = (t * (0.5f + sorte(i, 112) * 0.35f) + sorte(i, 113)).mod(1f)
        val x = 846 + sorte(i, 114) * 100
        val y = 292 + p * p * 370
        fili += Offset(x, y)
        fili += Offset(x, y + 22 + p * 50)
      }
      drawPoints(fili, PointMode.Lines, if (k == 0) Colori.stella else c.terre[1], 3f, StrokeCap.Round, alpha = if (k == 0) 0.75f else 0.28f)
    }
    for (i in 0 until 9) {
      val p = (t / 3.2f + i / 9f).mod(1f)
      sbuffo(Offset(850 + sorte(i, 115) * 100 + (sorte(i, 116) - 0.5f) * p * 120, 664 - p * 46), 40 + p * 60, 0.5f * sfuma(p, 0.3f))
    }
    // Dopo l'acqua, così le nuvole basse coprono anche il salto.
    cieloVivo(uccelli = false)
    evento(t, 27f, 13f, 20f)?.let { p -> gru(Offset(-130 + p * 1540, 400 - sin(p * 3) * 90 + sin(t * 2.2f) * 5)) }
  }

  private fun Palco.gru(dove: Offset) {
    val colpo = sin(t * 4.4f)
    val spalla = dove + Offset(56f, 24f)
    for (lato in listOf(-1f, 1f)) {
      val punta = spalla + Offset(-18 + lato * 34, -colpo * 52 - 8)
      val aperta =
        Path().apply {
          moveTo(spalla.x - 14, spalla.y)
          quadraticTo(spalla.x - 10 + lato * 16, spalla.y - colpo * 20 - 14, punta.x, punta.y)
          quadraticTo(spalla.x + 16 + lato * 12, spalla.y - colpo * 14, spalla.x + 14, spalla.y + 2)
          close()
        }
      drawPath(aperta, if (lato < 0) lerp(c.neve, c.terre[1], 0.4f) else c.neve)
      drawLine(c.terre[3], punta, punta + (spalla - punta) * 0.3f, 5f, StrokeCap.Round)
    }
    sagoma("gru", dove.x, dove.y)
  }

  override fun Palco.vivoDavanti() {
    for ((x, y, s) in listOf(Triple(400f, 650f, 1f), Triple(560f, 672f, 1.15f))) {
      val su = sin(t * 0.9f + x) * 3
      sopraA(y + 86 * s) { sagoma("macaco", x, y + su, scala = s, specchia = x > 500, perno = Offset(55f, 55f), giro = sin(t * 0.5f + x) * 2) }
      for (i in 0..1) {
        val p = (t / 4 + i * 0.5f + x).mod(1f)
        drawOval(c.neve, Offset(x + 55 - 48 * s - p * 40, y + 78 * s - p * 6), Size(96 * s + p * 80, 16 + p * 12), alpha = 0.5f * (1 - p), style = Stroke(2f))
      }
    }
    increspature(700f..790f, 300f..780f, 24)
    for (i in 0..4) fumo(Offset(300f + i * 110, 716f), 5, 230f, 64f, forza = 0.3f)
  }
}

/** Un prato d'erba alta dove due ronin si incontrano, si sfidano in un lampo e riprendono la strada. */
internal object Susuki : Paesaggio() {
  private const val GIRO = 24f
  private const val CAMMINO = 7f
  private const val SCATTO = 11.5f
  private const val RIPARTE = 15.5f

  override val sagome = mapOf(RONIN to SAGOMA_RONIN)

  override fun DrawScope.fondo(m: Momento) {
    val c = m.c
    cielo(m)
    cresta(c.terre[0], 600f, 60f, 0.0035f, 2.6f)
    nebbia(c, 570f, 0.7f)
    cresta(lerp(c.terre[1], c.aria[2], 0.2f), 668f, 40f, 0.004f, 0.6f)
  }

  override fun DrawScope.davanti(m: Momento) {
    terra(lerp(m.c.terre[2], m.c.terre[3], 0.4f), 44f)
  }

  override fun Palco.vivo() {
    cieloVivo()
    erba(70, 700f, 70f, c.terre[1], lerp(c.terre[1], c.neve, 0.45f), 0)
  }

  override fun Palco.vivoDavanti() {
    val g = t.mod(GIRO)
    val alpha = minOf(1f, g / 0.8f, (GIRO - g) / 0.8f)
    val scatto = ((g - SCATTO) / 0.28f).coerceIn(0f, 1f)
    // Metà strada: arrivano dai lati, si scambiano di posto e vanno via dalla parte opposta.
    val dove =
      when {
        g < CAMMINO -> -470 + dolce(g / CAMMINO) * 300
        g < RIPARTE -> -170 + 340 * scatto
        else -> 170 + ((g - RIPARTE) / (GIRO - RIPARTE)) * 340
      }
    val passo = if (g < CAMMINO || g > RIPARTE) dove / 9f else 0.6f
    val meta = 860f
    val terreno = 706f
    // Con la lama fuori da poco prima dello scatto a poco dopo.
    val lama = g in CAMMINO + 1.5f..RIPARTE - 1.4f
    for (verso in listOf(1, -1)) {
      val x = meta + verso * dove
      ronin(x, terreno, passo, verso > 0, 1.7f, alpha)
      if (lama) {
        val dopo = scatto >= 1f
        // Alta davanti a sé prima del colpo, bassa dopo.
        val mano = Offset(x + verso * 40, terreno - (if (dopo) 70 else 92))
        drawLine(c.terre[3], Offset(x + verso * 14, terreno - 100), mano, 11f, StrokeCap.Round)
        drawLine(Colori.stella, mano, mano + if (dopo) Offset(verso * 84f, 36f) else Offset(verso * 34f, -96f), 4f, StrokeCap.Round)
      }
    }
    if (g in SCATTO..SCATTO + 0.6f) {
      val p = (g - SCATTO) / 0.6f
      drawRect(Colori.stella, size = TUTTO, alpha = 0.32f * (1 - p) * (1 - p))
      drawLine(Colori.stella, Offset(meta - 520 * dolce(p * 3), terreno - 60 + 60 * dolce(p * 3)), Offset(meta + 520 * dolce(p * 3), terreno - 70 - 70 * dolce(p * 3)), 7 * (1 - p), StrokeCap.Round)
    }
    // I petali che si alzano con il colpo.
    if (g in SCATTO..SCATTO + 5f) {
      val p = (g - SCATTO) / 5f
      for (i in 0 until 26) {
        val petalo = Offset(meta + (sorte(i, 121) - 0.4f) * 520 * dolce(p * 1.6f) + p * 120, terreno - 60 - sin(p * PI.toFloat()) * (60 + sorte(i, 122) * 230) + sin(t * 3 + i) * 8)
        drawCircle(c.tinta, 4.5f, petalo, alpha = 1 - p)
      }
    }
    erba(64, 830f, 128f, c.terre[3], lerp(c.terre[2], c.neve, 0.6f), 200)
    if (m.notte) lucciole(12, 100f..1240f, 560f..760f)
  }

  /** Steli piegati dal vento, che passa a onde. */
  private fun Palco.erba(quanti: Int, base: Float, alta: Float, stelo: Color, spiga: Color, da: Int) {
    val steli = ArrayList<Offset>(quanti * 4)
    val spighe = ArrayList<Offset>(quanti * 4)
    for (i in da until da + quanti) {
      val x = (i - da + sorte(i, 131)) * LARGA / quanti
      val lunga = alta * (0.6f + sorte(i, 132) * 0.6f)
      val vento = (sin(t * 0.9f - x * 0.006f) * 0.5f + sin(t * 2.1f - x * 0.013f + i) * 0.14f + 0.45f) * lunga * 0.36f
      val piede = Offset(x, base)
      val meta = Offset(x + vento * 0.3f, base - lunga * 0.55f)
      val cima = Offset(x + vento, base - lunga)
      steli += piede
      steli += meta
      steli += meta
      steli += cima
      spighe += cima
      spighe += cima + Offset(vento * 0.55f + 4, -lunga * 0.1f)
      spighe += cima + Offset(vento * 0.55f + 4, -lunga * 0.1f)
      spighe += cima + Offset(vento * 1.25f + 10, -lunga * 0.08f)
    }
    drawPoints(steli, PointMode.Lines, stelo, 3f)
    drawPoints(spighe, PointMode.Lines, spiga, if (alta > 120) 8f else 5f, StrokeCap.Round)
  }
}

/** Uno stagno visto dall'alto: le carpe girano, le ninfee stanno ferme e ogni tanto cade una goccia. */
internal object Koi : Paesaggio() {
  override val scuro = true

  override fun DrawScope.fondo(m: Momento) {
    val c = m.c
    val chiaro = if (m.notte) lerp(c.terre[0], c.aria[2], 0.5f) else lerp(c.terre[1], c.aria[1], 0.45f)
    drawRect(Brush.radialGradient(listOf(chiaro, lerp(c.terre[1], c.terre[2], if (m.notte) 0f else 1f), lerp(c.terre[2], c.terre[3], if (m.notte) 0f else 0.6f)), Offset(820f, 340f), 940f), size = TUTTO)
    // I sassi sul fondo.
    for (i in 0 until 34) {
      val r = 16 + sorte(i, 141) * 34
      drawOval(c.terre[3], Offset(sorte(i, 142) * LARGA, sorte(i, 143) * ALTA), Size(r * 2, r * 1.5f), alpha = 0.16f)
    }
  }

  private val NINFEE = listOf(Triple(1180f, 110f, 84f), Triple(1050f, 60f, 54f), Triple(1236f, 260f, 48f), Triple(90f, 716f, 80f), Triple(214f, 770f, 58f), Triple(1130f, 720f, 74f), Triple(1236f, 640f, 56f))

  override val sagome =
    NINFEE.mapIndexed { i, (_, _, r) ->
      "ninfea$i" to
        Sagoma((r * 2.4f).toInt(), (r * 2.4f).toInt()) { m ->
          val centro = Offset(r * 1.2f, r * 1.2f)
          val foglia = Path().apply { addArc(Rect(centro, r), 20f + i * 70, 325f); lineTo(centro.x, centro.y); close() }
          a(6f, 9f) { drawPath(foglia, Color.Black, alpha = 0.22f) }
          val verde = if (m.notte) lerp(m.c.terre[0], m.c.neve, 0.14f) else lerp(m.c.terre[1], m.c.terre[3], 0.55f)
          drawPath(foglia, verde)
          for (k in 0..8) (0.52f + i * 1.22f + k * 0.62f).let { drawLine(lerp(verde, m.c.neve, 0.2f), centro, centro + Offset(cos(it), sin(it)) * (r * 0.86f), 1.6f) }
          // Su qualcuna c'è il fiore.
          if (i % 3 == 0) {
            for (giro in 0..1) for (k in 0 until 8) a(centro.x, centro.y, giro = k * 45f + giro * 22) {
              val lungo = r * (0.62f - giro * 0.2f)
              drawPath(morbida(0f, 0f, lungo * 0.4f, -lungo * 0.26f, lungo, 0f, lungo * 0.4f, lungo * 0.26f), lerp(m.c.neve, m.viva, 0.18f + giro * 0.25f))
            }
            drawCircle(Colori.finestra, r * 0.13f, centro)
          }
        }
    }
      .toMap()

  override fun Palco.vivo() {
    for (i in 0 until 7) carpa(i)
    for (i in 0 until 5) {
      val ogni = 5f + i * 1.3f
      evento(t, ogni, 3.4f, i * 2f)?.let { p -> cerchi(Offset(120 + sorte(volta(t, ogni, i * 2f), 151 + i) * 1060, 80 + sorte(volta(t, ogni, i * 2f), 161 + i) * 660), p) }
    }
    if (m.piove) for (i in 0 until 16) cerchi(Offset(sorte(volta(t, 1.3f, i * 0.4f), 171 + i) * LARGA, sorte(volta(t, 1.3f, i * 0.4f), 191 + i) * ALTA), (t + i * 0.4f).mod(1.3f) / 1.3f, 40f)
  }

  private fun Palco.cerchi(dove: Offset, p: Float, raggio: Float = 110f) {
    for (k in 0..2) {
      val q = p - k * 0.16f
      if (q > 0) drawCircle(c.neve, raggio * q, dove, alpha = 0.4f * (1 - p), style = Stroke(2.4f))
    }
  }

  /** Dove va la carpa [i]: giri larghi, mai uguali. A sinistra restano in basso, lontane dalle scritte. */
  private fun strada(i: Int, u: Float): Offset {
    val x = 680 + (500 - i * 20) * sin(u * (0.55f + sorte(i, 201) * 0.25f) + i * 2.4f) + 60 * sin(u * 1.7f + i)
    val y = 410 + 300 * sin(u * (0.42f + sorte(i, 202) * 0.3f) + i * 1.3f) + 40 * cos(u * 1.3f + i * 2)
    val cima = 460 - 390 * dolce(((x - 560) / 260).coerceIn(0f, 1f))
    return Offset(x, cima + (y - 70) / 680 * (750 - cima))
  }

  private fun Palco.carpa(i: Int) {
    val lunga = 150 + sorte(i, 203) * 90
    val u = t * (0.24f + sorte(i, 204) * 0.12f) + i * 7
    // La spina: la testa indica la direzione, il resto ondeggia sempre di più verso la coda.
    val testa = strada(i, u)
    val avanti = strada(i, u + 0.05f) - testa
    val rotta = atan2(avanti.y, avanti.x)
    val svolta = (strada(i, u + 0.4f) - testa).let { atan2(it.y, it.x) } - rotta
    val curva = atan2(sin(svolta), cos(svolta)).coerceIn(-0.7f, 0.7f)
    val vertebre = 9
    val spina = ArrayList<Offset>(vertebre)
    var qui = testa
    val angoli = FloatArray(vertebre)
    for (k in 0 until vertebre) {
      val q = k / (vertebre - 1f)
      angoli[k] = rotta - curva * q * 0.7f + sin(t * 3.4f + i - q * 4.2f) * 0.34f * q
      spina += qui
      qui -= Offset(cos(angoli[k]), sin(angoli[k])) * (lunga * 0.8f / vertebre)
    }
    fun lato(k: Int, quanto: Float) = spina[k] + Offset(-sin(angoli[k]), cos(angoli[k])) * quanto
    val largo = lunga * 0.125f
    val profilo = FloatArray(vertebre) { k -> val q = k / (vertebre - 1f); largo * (sqrt((q * 1.15f + 0.06f).coerceAtMost(1f)) * 1.75f * (1 - q * 0.82f)).coerceAtMost(1f) }
    val muso = spina[0] + Offset(cos(angoli[0]), sin(angoli[0])) * (largo * 0.75f)
    val corpo = morbida(listOf(muso) + (0 until vertebre).map { lato(it, profilo[it]) } + (vertebre - 1 downTo 0).map { lato(it, -profilo[it]) })
    val coda = spina.last()
    val dietro = angoli.last() + sin(t * 3.4f + i - 5f) * 0.35f
    fun punta(giro: Float, r: Float) = coda - Offset(cos(dietro + giro), sin(dietro + giro)) * r
    val pinna = morbida(listOf(coda, punta(0.45f, lunga * 0.2f), punta(0.38f, lunga * 0.3f), punta(0f, lunga * 0.17f), punta(-0.38f, lunga * 0.3f), punta(-0.45f, lunga * 0.2f)))
    val base = when (i % 4) { 1 -> m.viva; 3 -> lerp(c.terre[1], c.neve, 0.35f); else -> c.neve }
    val macchia = when (i % 4) { 1 -> c.neve; 3 -> m.viva; else -> m.viva }
    a(14f, 22f) {
      drawPath(corpo, Color.Black, alpha = 0.18f)
      drawPath(pinna, Color.Black, alpha = 0.12f)
    }
    drawPath(pinna, base, alpha = 0.72f)
    for (s in listOf(1f, -1f)) {
      val attacco = lato(2, s * profilo[2] * 0.8f)
      val batte = angoli[2] + s * (2.3f + 0.25f * sin(t * 2.6f + i))
      val fuori = attacco + Offset(cos(batte), sin(batte)) * (lunga * 0.17f)
      val giu = attacco - Offset(cos(angoli[2]), sin(angoli[2])) * (lunga * 0.12f)
      drawPath(triangolo(attacco, fuori, giu), base, alpha = 0.7f)
    }
    drawPath(corpo, base)
    if (i % 4 != 1) {
      drawCircle(macchia, profilo[1] * 0.78f, spina[1])
      drawCircle(macchia, profilo[3] * 0.72f, lato(3, profilo[3] * 0.15f))
      drawCircle(macchia, profilo[4] * 0.66f, lato(4, -profilo[4] * 0.12f))
    }
    drawCircle(macchia, profilo[6] * 0.62f, spina[6])
    for (s in listOf(1f, -1f)) drawCircle(c.terre[3], 2.6f, lato(0, s * profilo[0] * 0.75f))
  }

  override fun Palco.vivoDavanti() {
    NINFEE.forEachIndexed { i, (x, y, r) ->
      sagoma("ninfea$i", x - r * 1.2f + sin(t * 0.4f + i) * 4, y - r * 1.2f + cos(t * 0.33f + i * 2) * 4, giro = sin(t * 0.25f + i) * 5, perno = Offset(r * 1.2f, r * 1.2f))
    }
    // Petali che scivolano sull'acqua.
    for (i in 0 until 12) {
      val x = (sorte(i, 211) * 1360 + t * (9 + sorte(i, 212) * 8)).mod(1360f) - 40
      val y = sorte(i, 213) * ALTA + sin(t * 0.4f + i) * 18
      a(x, y, giro = t * 14 + i * 40) { drawOval(lerp(c.neve, m.viva, 0.3f), Offset(-7f, -4f), Size(14f, 8f)) }
    }
    if (m.notte) lucciole(16, 60f..1220f, 40f..760f)
  }
}
