package space.ron1n.home.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/* I paesaggi dove contano persone e animali. */

/** Una luce calda e tonda. */
private fun DrawScope.alone(dove: Offset, raggio: Float, forza: Float, colore: Color = Colori.finestra) =
  drawCircle(Brush.radialGradient(listOf(colore.copy(alpha = forza), colore.copy(alpha = 0f)), dove, raggio), raggio, dove)

/** Fili d'erba fermi lungo il terreno. */
private fun DrawScope.erbetta(quanti: Int, da: Float, a: Float, y: (Float) -> Float, alta: Float, colore: (Float) -> Color, seme: Int) {
  for (i in 0 until quanti) {
    val x = da + sorte(i, seme) * (a - da)
    val piede = y(x) + 3
    val h = alta * (0.5f + sorte(i, seme + 1))
    pennello(tratto(x, piede, x + (sorte(i, seme + 2) - 0.5f) * 6, piede - h * 0.6f, x + (sorte(i, seme + 2) - 0.5f) * 20, piede - h), colore(sorte(i, seme + 3)), 1.8f)
  }
}

/** Una lanterna rossa appesa, con le costole; dondola attorno al gancio in ([x], [y]). */
private fun Palco.lanterna(x: Float, y: Float, s: Float, fase: Float) {
  a(x, y, s, giro = sin(t * 1.3f + fase) * 4) {
    val rosso = lerp(m.viva, Colori.finestra, 0.22f)
    alone(Offset(0f, 30f), 74f, 0.3f + 0.25f * c.stelle, rosso)
    drawLine(c.terre[3], Offset.Zero, Offset(0f, 10f), 1.6f)
    drawOval(Brush.radialGradient(listOf(Colori.finestra, rosso, lerp(rosso, c.terre[3], 0.35f)), Offset(0f, 30f), 25f), Offset(-19f, 11f), Size(38f, 38f))
    for (k in 1..4) drawOval(lerp(rosso, c.terre[3], 0.5f), Offset(-19f + abs(k - 2.5f) * 2.4f, 10f + k * 7.6f), Size(38f - abs(k - 2.5f) * 4.8f, 3f), alpha = 0.5f, style = Stroke(1f))
    for (yy in listOf(9f, 47f)) drawRoundRect(c.terre[3], Offset(-9f, yy), Size(18f, 4f), CornerRadius(1.5f))
    for (k in -1..1) drawLine(m.viva, Offset(k * 3f, 51f), Offset(k * 3.6f, 60f), 1.4f)
  }
}

// I cervi

/** Una radura: una cerva e il piccolo brucano, il maschio arriva, si ferma ad ascoltare e se ne va. */
internal object Cervi : Paesaggio() {
  private const val GIRO = 52f
  override val sagome = SAGOME_CERVO

  private fun suolo(x: Float) = 700 + 10 * sin(x * 0.005f + 1) + 4 * sin(x * 0.017f)

  override fun DrawScope.fondo(m: Momento) {
    val c = m.c
    cielo(m)
    cresta(c.terre[0], 540f, 90f, 0.0045f, 3.4f)
    nebbia(c, 520f)
    // Il bosco si perde nella nebbia: tre file di tronchi, sempre più scure.
    for ((fila, colore) in listOf(lerp(c.terre[0], c.aria[2], 0.35f), lerp(c.terre[1], c.aria[2], 0.18f), c.terre[1]).withIndex()) {
      for (i in 0 until 13) {
        val x = 540 + (i + sorte(i, 701 + fila)) * 64f
        val alto = 150f + fila * 60 + sorte(i, 704 + fila) * 90
        abete(x, 668f + fila * 8, alto, colore, i + fila * 20)
      }
      for (i in 0 until 6) abete(i * 92f + sorte(i, 707 + fila) * 60, 668f + fila * 8, 90f + sorte(i, 708 + fila) * 70, colore, i + 70)
      nebbia(c, 600f + fila * 18, 0.4f)
    }
    torii(c, 610f, 690f, 0.62f)
  }

  private fun DrawScope.abete(x: Float, y: Float, alto: Float, colore: Color, seme: Int) {
    drawPath(fusto(listOf(Offset(x, y), Offset(x + 1, y - alto * 0.5f), Offset(x, y - alto)), alto * 0.022f, alto * 0.015f, 0.6f), colore)
    for (i in 0..8) {
      val su = y - alto * (0.16f + i * 0.095f)
      val mezza = alto * 0.2f * (1 - i / 9.6f) * (0.8f + 0.4f * sorte(seme * 9 + i, 709))
      drawPath(forma(x, su - alto * 0.12f, x, su - alto * 0.12f, x + mezza * 0.5f, su - alto * 0.02f, x + mezza, su + alto * 0.035f, x + mezza, su + alto * 0.035f, x + mezza * 0.3f, su + alto * 0.012f, x, su + alto * 0.03f, x - mezza * 0.3f, su + alto * 0.012f, x - mezza, su + alto * 0.035f, x - mezza, su + alto * 0.035f, x - mezza * 0.5f, su - alto * 0.02f), colore)
    }
  }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    val prato = lerp(c.terre[2], c.terre[1], 0.45f)
    val bordo = curva(listOf(Offset(-20f, 830f), Offset(-20f, 830f), Offset(-20f, suolo(-20f)), Offset(-20f, suolo(-20f))) + List(12) { i -> (i * 120f).let { Offset(it, suolo(it)) } } + listOf(Offset(1320f, 830f), Offset(1320f, 830f)))
    drawPath(bordo, Brush.verticalGradient(listOf(prato, c.terre[2], c.terre[3]), 690f, 800f))
    erbetta(170, 0f, LARGA, ::suolo, 13f, { lerp(prato, c.neve, 0.08f + it * 0.16f) }, 711)
    // La luce che scende tra i rami.
    if (m.astro.sole) for (i in 0..4) drawPath(forma(700f + i * 105, 160f, 700f + i * 105, 160f, 730f + i * 105, 160f, 730f + i * 105, 160f, 640f + i * 120, 700f, 640f + i * 120, 700f, 560f + i * 120, 700f, 560f + i * 120, 700f), Brush.verticalGradient(listOf(c.neve.copy(alpha = 0f), c.neve.copy(alpha = 0.15f), c.neve.copy(alpha = 0f)), 160f, 690f))
    // Il tronco vicino, con la corteccia e il muschio.
    val tronco = forma(1186f, 830f, 1186f, 830f, 1206f, 690f, 1200f, 480f, 1210f, 200f, 1204f, -20f, 1204f, -20f, 1300f, -20f, 1300f, -20f, 1300f, 830f, 1300f, 830f)
    drawPath(tronco, Brush.horizontalGradient(listOf(lerp(c.terre[2], c.terre[1], 0.4f), c.terre[3]), 1196f, 1270f))
    for (i in 0 until 40) (1212 + sorte(i, 715) * 66).let { x -> pennello(tratto(x, sorte(i, 716) * 780, x + 4, sorte(i, 716) * 780 + 30, x, sorte(i, 716) * 780 + 40 + sorte(i, 717) * 40), c.terre[3], 2.4f, 0.8f) }
  }

  override fun Palco.vivo() = cieloVivo()

  override fun Palco.vivoDavanti() {
    fun bruca(ogni: Float, sfasa: Float) = 1 - dolce((evento(t, ogni, 5f, sfasa)?.let { sfuma(it, 0.22f) } ?: 0f))
    cervo(960f, suolo(960f) + 6, 0f, true, 1.02f, bruca(17f, 3f), corna = false, cammina = 0f, seme = 1)
    val g = t.mod(GIRO)
    // Entra da destra, si ferma, bruca un po', riprende il cammino ed esce a sinistra.
    val fatta = if (g < 16) g * 46 else if (g < 36) 736f else 736 + (g - 36) * 58
    val x = 1420 - fatta
    val va = minOf(1f, abs(g - 16) / 0.6f, abs(g - 36) / 0.6f).let { if (g < 16 || g > 36) it else 0f }
    val giu = dolce((g - 21) / 1.6f) * (1 - dolce((g - 29) / 1.2f))
    cervo(x, suolo(x) + 26, fatta / 1.32f, false, 1.32f, giu, corna = true, cammina = va)
    // Il piccolo saltella e torna vicino alla madre.
    val s = evento(t, 19f, 4f, 8f)
    val salto = if (s == null) 0f else abs(sin(s * PI.toFloat() * 4)) * 16
    cervo(1090f - (s?.let { sin(it * PI.toFloat()) * 70 } ?: 0f), suolo(1090f) + 22 - salto, t * 30, (s ?: 0f) > 0.5f, 0.6f, if (s == null) bruca(11f, 6f) else 0f, corna = false, cammina = if (s == null) 0f else 1f, seme = 3)
    for (i in 0 until 16) {
      val p = (t / (11 + sorte(i, 721) * 8) + sorte(i, 722)).mod(1f)
      a(520 + sorte(i, 723) * 800 - p * 170 + sin(p * 13 + i) * 28, 120 + p * 620, giro = sin(p * 15 + i) * 70) {
        drawPath(forma(-7f, 0f, -7f, 0f, 0f, -4f, 8f, 0f, 8f, 0f, 0f, 4f), if (i % 3 == 0) Colori.finestra else m.viva, alpha = sfuma(p, 0.1f) * 0.9f)
      }
    }
    if (m.notte) lucciole(22, 480f..1240f, 500f..760f)
  }
}

// Il vicolo

/** Un vicolo sotto la pioggia: le botteghe accese, la gente con gli ombrelli e le luci sul selciato bagnato. */
internal object Vicolo : Paesaggio(List(5) { Rect(Offset(660f + it * 122, 312f), Size(78f, 62f)) }) {
  private const val STRADA = 646f
  private val LONTANI = Fila(31, 560f, 40f, 190f, 0.3f)
  private val PORTE = listOf(70f, 300f, 560f, 800f, 1040f)

  override val sagome =
    mapOf(
      "tenda" to
        Sagoma(150, 52) { m ->
          for (i in 0..3) {
            drawRect(m.viva, Offset(2f + i * 37, 2f), Size(35f, 46f))
            // Un segno a pennello su ogni telo.
            pennello(tratto(12f + i * 37, 14f, 28f + i * 37, 13f), chiaro(m), 2.6f)
            pennello(tratto(20f + i * 37, 10f, 19f + i * 37, 24f, 12f + i * 37, 36f), chiaro(m), 2.6f)
            pennello(tratto(20f + i * 37, 24f, 29f + i * 37, 36f), chiaro(m), 2.6f)
          }
        },
      "seduto" to SAGOME_GATTO.getValue("seduto"),
    )

  override fun DrawScope.fondo(m: Momento) {
    val c = m.c
    cielo(m)
    fila(LONTANI, c.terre[0], maxOf(0.5f, c.stelle))
    nebbia(c, 480f, 0.5f)
  }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    // Le case: basse a sinistra, a due piani a destra.
    val legno = lerp(c.terre[2], c.terre[1], 0.25f)
    drawRect(legno, Offset(0f, 440f), Size(560f, 220f))
    drawRect(legno, Offset(560f, 270f), Size(720f, 390f))
    for (i in 0 until 64) drawRect(c.terre[3], Offset(i * 20f, if (i < 28) 440f else 270f), Size(2f, 390f), alpha = 0.35f)
    falda(c, 0f, 560f, 440f)
    falda(c, 540f, LARGA, 268f)
    falda(c, 560f, LARGA, 440f)
    for ((i, x) in PORTE.withIndex()) bottega(m, x, i)
    // Le insegne a bandiera, con segni che non dicono niente.
    for ((x, y, h) in listOf(Triple(536f, 316f, 118f), Triple(1010f, 300f, 124f))) {
      drawRoundRect(lerp(m.viva, c.terre[3], 0.12f), Offset(x, y), Size(34f, h), CornerRadius(4f))
      drawRoundRect(Colori.finestra, Offset(x + 3, y + 3), Size(28f, h - 6), CornerRadius(3f), style = Stroke(1.4f))
      for (k in 0..2) {
        val yy = y + 14 + k * 34
        pennello(tratto(x + 9, yy, x + 25, yy - 1), chiaro(m), 2.6f)
        pennello(tratto(x + 17, yy - 5, x + 17, yy + 18), chiaro(m), 2.6f)
        pennello(tratto(x + 9, yy + 9, x + 25, yy + 8 + k), chiaro(m), 2.6f)
        pennello(tratto(x + 16, yy + 10, x + 9, yy + 20), chiaro(m), 2.2f)
      }
    }
    selciato(m)
  }

  private fun DrawScope.falda(c: Cielo, da: Float, a: Float, y: Float) {
    val tegola = lerp(c.terre[3], c.terre[1], 0.18f)
    drawPath(forma(da - 14, y + 16, da - 14, y + 16, da + 16, y - 26, da + 16, y - 26, a - 16, y - 26, a - 16, y - 26, a + 14, y + 16, a + 14, y + 16), tegola)
    var x = da
    while (x < a) {
      drawLine(lerp(tegola, c.aria[1], 0.25f), Offset(x + 12, y - 24), Offset(x, y + 14), 2f, alpha = 0.7f)
      drawCircle(lerp(tegola, c.aria[1], 0.16f), 4.6f, Offset(x + 8, y + 15))
      x += 16
    }
    drawRect(tegola, Offset(da + 8, y - 30), Size(a - da - 16, 7f))
  }

  private fun DrawScope.bottega(m: Momento, x: Float, i: Int) {
    val c = m.c
    val luce = Brush.verticalGradient(listOf(Colori.finestra, lerp(Colori.finestra, m.viva, 0.28f)), 470f, STRADA)
    drawRect(c.terre[3], Offset(x - 6, 470f), Size(172f, STRADA - 470))
    drawRect(luce, Offset(x, 476f), Size(160f, STRADA - 480))
    when (i % 3) {
      // Le porte di carta.
      0 -> for (k in 0..7) {
        drawLine(c.terre[3], Offset(x + k * 23f, 476f), Offset(x + k * 23f, STRADA), if (k % 4 == 0) 4f else 1.6f)
        drawLine(c.terre[3], Offset(x, 500f + k * 21), Offset(x + 160, 500f + k * 21), 1.6f)
      }
      // Gli scaffali con le ceramiche.
      1 -> for (r in 0..2) {
        drawRect(c.terre[3], Offset(x, 530f + r * 36), Size(160f, 4f))
        for (k in 0..6) {
          val xx = x + 12 + k * 21f
          val tinta = listOf(m.viva, c.terre[1], c.terre[2])[(k + r) % 3]
          if ((k * 3 + r) % 4 == 0) drawPath(forma(xx, 530f + r * 36, xx - 6, 520f + r * 36, xx - 2, 510f + r * 36, xx + 2, 510f + r * 36, xx + 6, 520f + r * 36), tinta) else drawArc(tinta, 0f, 180f, true, Offset(xx - 8, 512f + r * 36), Size(16f, 34f))
        }
      }
      // Un banco con qualcuno dietro.
      else -> {
        drawPath(forma(x + 92, 560f, x + 102, 552f, x + 116, 552f, x + 126, 562f, x + 128, 604f, x + 128, 604f, x + 88, 604f, x + 88, 604f), lerp(c.terre[2], c.terre[1], 0.4f))
        drawCircle(lerp(pelle(m), c.terre[3], 0.25f), 11f, Offset(x + 109, 541f))
        drawArc(c.terre[3], 180f, 180f, true, Offset(x + 97, 528f), Size(24f, 22f))
        drawRect(c.terre[3], Offset(x, 600f), Size(160f, 46f))
        for (k in 0..5) drawArc(chiaro(m), 0f, 180f, true, Offset(x + 10 + k * 13, 584f), Size(12f, 18f))
      }
    }
    alone(Offset(x + 80, 560f), 190f, 0.2f)
  }

  /** Pietre lucide: sotto ogni porta la luce si allunga. */
  private fun DrawScope.selciato(m: Momento) {
    val c = m.c
    drawRect(Brush.verticalGradient(listOf(lerp(c.terre[2], c.aria[1], 0.25f), c.terre[3]), STRADA, ALTA), Offset(0f, STRADA), Size(LARGA, ALTA - STRADA))
    drawRect(c.terre[3], Offset(0f, STRADA - 3), Size(LARGA, 6f))
    for (x in PORTE) for (i in 0 until 16) {
      val y = STRADA + 8 + i * 9f
      val mezza = (78 - i * 2) * (0.6f + 0.5f * sorte(i, 731))
      drawLine(Colori.finestra, Offset(x + 80 - mezza + sorte(i, 732) * 16, y), Offset(x + 80 + mezza, y), 4f, StrokeCap.Round, alpha = 0.34f * (1 - i / 17f))
    }
    for (r in 0..5) for (k in 0..18) {
      val y = STRADA + 10 + r * (18 + r * 3f)
      val larga = 70f + r * 8
      drawRoundRect(c.terre[3], Offset(k * larga - (r % 2) * larga / 2, y), Size(larga - 4, 15f + r * 3), CornerRadius(5f), alpha = 0.45f, style = Stroke(1.5f))
    }
  }

  override fun Palco.vivo() = cieloVivo(uccelli = false)

  private fun Palco.gente() =
    listOf(
      Persona(m.viva, chiaro(m), Capo.CHIGNON, Porta.OMBRELLO),
      Persona(lerp(c.terre[1], c.neve, 0.3f), m.viva, Capo.CORTO, Porta.OMBRELLO),
      Persona(lerp(c.terre[1], c.terre[2], 0.3f), lerp(c.terre[0], Colori.finestra, 0.5f), Capo.PAGLIA, Porta.BASTONE, lungo = false),
      Persona(lerp(c.neve, m.viva, 0.35f), lerp(m.viva, c.terre[2], 0.3f), Capo.CHIGNON, Porta.OMBRELLO),
      Persona(lerp(c.terre[0], c.neve, 0.12f), Colori.finestra, Capo.CORTO, Porta.OMBRELLO, lungo = false),
    )

  override fun Palco.vivoDavanti() {
    for ((i, x) in listOf(70f, 560f, 1040f).withIndex()) {
      a(x + 80, 474f) { sagoma("tenda", -75f, -2f, giro = sin(t * 1.1f + i) * 1.2f, perno = Offset(75f, 0f)) }
      lanterna(x + 178, 462f, 0.9f, i * 1.4f)
    }
    for ((i, x) in listOf(262f, 772f, 1004f).withIndex()) lanterna(x, 462f, 0.9f, 4f + i)
    gattoSeduto(286f, 676f, 0.7f)
    val gente = gente()
    // Più lontani e più piccoli quelli che camminano rasente alle case.
    for (i in 0..4) {
      val vicino = i >= 2
      val s = if (vicino) 1.62f else 1.26f
      val passo = (if (vicino) 44f else 32f) * (0.85f + 0.3f * sorte(i, 741))
      val fatta = (t * passo + sorte(i, 742) * 1900).mod(1900f)
      val destra = i % 2 == 0
      val y = if (vicino) 772f - (i % 2) * 14 else 690f
      val x = if (destra) fatta - 300 else 1580 - fatta
      // Il riflesso sulle pietre bagnate.
      a(x, y + 2) { clipRect(-90f, 0f, 90f, 60f) { drawOval(gente[i].abito, Offset(-16 * s, -6f), Size(32 * s, 62f), alpha = 0.22f) } }
      persona(x, y, fatta / s, destra, s, gente[i])
    }
    pioggia()
  }

  private fun Palco.pioggia() {
    if (!m.piove) {
      val gocce = ArrayList<Offset>(140)
      for (i in 0 until 70) {
        val y = (sorte(i, 751) * 860 + t * (560 + sorte(i, 752) * 260)).mod(860f) - 40
        val x = (sorte(i, 753) * 1340 - y * 0.14f).mod(1340f) - 30
        gocce += Offset(x, y)
        gocce += Offset(x - 3.4f, y + 24)
      }
      drawPoints(gocce, PointMode.Lines, Colori.stella, 1.4f, alpha = 0.26f)
    }
    for (i in 0 until 22) {
      val p = (t * 1.3f + sorte(i, 754) * 9).mod(1f)
      val n = volta(t * 1.3f + sorte(i, 754) * 9, 1f)
      val dove = Offset(sorte(n, 755 + i) * LARGA, STRADA + 14 + sorte(n, 777 + i) * 136)
      drawOval(c.neve, dove - Offset(16 * p, 4 * p), Size(32 * p, 8 * p), alpha = 0.5f * (1 - p), style = Stroke(1.3f))
    }
  }
}

// Il fondale

/** Sul fondo del mare: una tartaruga, le meduse, un branco che gira e una balena lontana. */
internal object Fondale : Paesaggio() {
  override val scuro = true

  override val sagome =
    SAGOME_FONDALE +
      mapOf(
        "pesce" to
          Sagoma(46, 26) { m ->
            val corpo = lerp(m.viva, Colori.finestra, 0.35f)
            drawPath(forma(12f, 13f, 2f, 4f, 2f, 4f, 5f, 13f, 2f, 22f, 2f, 22f), lerp(corpo, m.c.terre[3], 0.2f))
            drawPath(forma(17f, 7f, 24f, 1f, 32f, 5f, 24f, 9f), lerp(corpo, m.c.terre[3], 0.2f))
            drawPath(forma(10f, 13f, 20f, 6f, 34f, 5f, 44f, 13f, 34f, 20f, 20f, 20f), Brush.verticalGradient(listOf(corpo, lerp(corpo, Colori.stella, 0.55f)), 5f, 20f))
            for (x in listOf(19f, 32f)) drawPath(tratto(x, 6.5f, x + 2, 13f, x, 19.5f), Colori.stella, alpha = 0.85f, style = Stroke(3f))
            drawCircle(m.c.terre[3], 1.8f, Offset(38.5f, 11f))
          },
        "balena" to SAGOMA_BALENA,
      )

  private fun acque(m: Momento) = listOf(lerp(m.c.aria[1], m.c.terre[2], 0.5f), lerp(m.c.terre[1], m.c.terre[2], 0.45f), lerp(m.c.terre[2], m.c.terre[3], 0.6f))

  override fun DrawScope.fondo(m: Momento) {
    val c = m.c
    drawRect(Brush.verticalGradient(acque(m), 0f, ALTA), size = TUTTO)
    alone(Offset(840f, -60f), 620f, if (m.notte) 0.2f else 0.5f, lerp(c.neve, c.aria[2], 0.4f))
    // La luce che entra dall'alto, a lame.
    for (i in 0..7) {
      val x = 560f + i * 84
      drawPath(forma(x, -10f, x, -10f, x + 34, -10f, x + 34, -10f, x + (i - 3) * 64 + 50, 660f, x + (i - 3) * 64 + 50, 660f, x + (i - 3) * 64 - 40, 660f, x + (i - 3) * 64 - 40, 660f), Brush.verticalGradient(listOf(c.neve.copy(alpha = if (m.notte) 0.08f else 0.17f), c.neve.copy(alpha = 0f)), 0f, 640f))
    }
    cresta(lerp(acque(m)[1], acque(m)[2], 0.45f), 690f, 70f, 0.006f, 1.3f)
  }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    val sabbia = lerp(c.terre[1], c.neve, 0.14f)
    // Un torii sommerso, un po' storto, con le incrostazioni.
    a(980f, 760f, giro = -5f) { torii(m.c, 0f, 0f, 1.15f) }
    for (i in 0 until 40) drawCircle(lerp(c.terre[1], c.neve, sorte(i, 761) * 0.4f), 2 + sorte(i, 762) * 4, Offset((if (i % 2 == 0) 903f else 1057f) + (sorte(i, 763) - 0.5f) * 20, 590 + sorte(i, 764) * 160))
    val fondo = curva(listOf(Offset(-20f, 830f), Offset(-20f, 830f), Offset(-20f, 730f), Offset(-20f, 730f)) + List(9) { i -> Offset(60f + i * 150, 734f + 16 * sin(i * 1.7f)) } + listOf(Offset(1330f, 830f), Offset(1330f, 830f)))
    drawPath(fondo, Brush.verticalGradient(listOf(sabbia, c.terre[3]), 716f, 806f))
    for (i in 0..5) pennello(curva(List(7) { k -> Offset(k * 220f - i * 30, 748f + i * 9 + 5 * sin(k * 1.9f + i)) }, chiusa = false), lerp(sabbia, c.terre[3], 0.35f), 1.6f, 0.6f)
    // Gli scogli e i coralli.
    for ((x, w, h) in listOf(Triple(180f, 210f, 90f), Triple(1210f, 230f, 150f), Triple(700f, 130f, 44f))) {
      drawPath(forma(x - w / 2, 780f, x - w * 0.42f, 760 - h * 0.6f, x - w * 0.1f, 752 - h, x + w * 0.22f, 756 - h * 0.8f, x + w * 0.48f, 768 - h * 0.3f, x + w / 2, 790f), Brush.verticalGradient(listOf(lerp(c.terre[2], c.terre[1], 0.4f), c.terre[3]), 752 - h, 780f))
    }
    for ((x, y, s) in listOf(Triple(120f, 700f, 1f), Triple(1160f, 640f, 1.2f), Triple(700f, 720f, 0.7f))) corallo(Offset(x, y), -90f, 34 * s, 7 * s, 5, lerp(m.viva, Colori.finestra, 0.15f))
    corallo(Offset(238f, 720f), -80f, 26f, 5f, 5, lerp(m.viva, c.neve, 0.4f))
    corallo(Offset(1256f, 640f), -100f, 28f, 6f, 5, lerp(m.viva, c.neve, 0.35f))
    // Una stella marina.
    val stella = curva(List(10) { i -> (i * PI.toFloat() / 5).let { g -> Offset(470 + cos(g) * (if (i % 2 == 0) 21f else 8f), 776 + sin(g) * (if (i % 2 == 0) 14f else 5f)) } })
    drawPath(stella, lerp(m.viva, Colori.finestra, 0.4f))
  }

  private fun DrawScope.corallo(da: Offset, giro: Float, lungo: Float, largo: Float, quanti: Int, colore: Color) {
    if (quanti == 0) return
    val a = da + Offset(lungo, 0f).girato(giro)
    drawPath(fusto(listOf(da, (da + a) / 2f + Offset(lungo * 0.08f, 0f), a), largo, largo * 0.85f, largo * 0.8f), colore)
    val n = (da.x + lungo).toInt()
    corallo(a, giro - 24 - sorte(n, 765) * 16, lungo * 0.8f, largo * 0.74f, quanti - 1, colore)
    corallo(a, giro + 22 + sorte(n, 766) * 18, lungo * 0.76f, largo * 0.7f, quanti - 1, lerp(colore, Colori.stella, 0.05f))
  }

  override fun Palco.vivo() {
    // Lontana, quasi del colore dell'acqua.
    val b = (t / 120f + 0.3f).mod(1f)
    sagoma("balena", 1300 - b * 1800, 410f + sin(t * 0.3f) * 16, scala = 1.15f, alpha = 0.3f, giro = sin(t * 0.25f) * 3, perno = Offset(165f, 80f))
    val lame = 0.5f + 0.5f * sin(t * 0.5f)
    alone(Offset(760f + sin(t * 0.2f) * 60, -40f), 420f, 0.12f * lame, c.neve)
  }

  override fun Palco.vivoDavanti() {
    alghe(listOf(330f, 352f, 372f, 590f, 610f, 842f, 860f, 1110f), 748f)
    branco()
    val g = (t / 64f + 0.15f).mod(1f)
    tartaruga(-220 + g * 1740, 520 - 60 * sin(g * 5) + sin(t * 0.8f) * 6, true, 1.05f, -8 * cos(g * 5))
    for ((i, dove) in listOf(Triple(1130f, 230f, 1.05f), Triple(700f, 170f, 0.66f), Triple(920f, 330f, 0.8f), Triple(560f, 420f, 0.5f)).withIndex()) {
      medusa(dove.first + sin(t * 0.13f + i) * 34, dove.second + sin(t * 0.21f + i * 2) * 44, dove.third, if (i % 2 == 0) lerp(m.viva, Colori.stella, 0.2f) else lerp(c.neve, c.aria[1], 0.25f), i * 1.8f)
    }
    for (i in 0 until 18) {
      val p = (t / (9 + sorte(i, 771) * 6) + sorte(i, 772)).mod(1f)
      val r = 2 + p * 5 * (0.5f + sorte(i, 773))
      val dove = Offset(listOf(180f, 700f, 1210f)[i % 3] + sin(p * 16 + i) * 9 + sorte(i, 774) * 30, 720 - p * 740)
      drawCircle(c.neve, r, dove, alpha = 0.55f * sfuma(p, 0.1f), style = Stroke(1.3f))
      drawCircle(Colori.stella, r * 0.25f, dove - Offset(r * 0.35f, r * 0.35f), alpha = 0.7f * sfuma(p, 0.1f))
    }
  }

  private fun Palco.alghe(dove: List<Float>, y: Float) {
    dove.forEachIndexed { i, x ->
      val alta = 90 + sorte(i, 775) * 110
      val stelo = List(7) { k -> Offset(x + sin(t * 0.9f - k * 0.55f + i) * k * k * 0.9f, y - alta * k / 6) }
      drawPath(fusto(stelo, 4f, 6.5f, 6.5f, 6f, 5f, 3.4f, 0.6f), lerp(c.terre[2], c.terre[0], 0.25f + 0.35f * sorte(i, 776)))
    }
  }

  /** Ognuno segue lo stesso giro, un po' prima o un po' dopo. */
  private fun Palco.branco() {
    fun dove(u: Float) = Offset(840 + 330 * sin(u * 0.31f), 470 + 110 * sin(u * 0.47f + 1))
    for (i in 0 until 34) {
      val u = t - sorte(i, 781) * 2.4f
      val qui = dove(u) + Offset((sorte(i, 782) - 0.5f) * 170 + sin(t * 0.9f + i) * 8, (sorte(i, 783) - 0.5f) * 130 + sin(t * 1.3f + i * 2) * 7)
      val va = dove(u + 0.2f) - dove(u)
      val s = 0.55f + 0.4f * sorte(i, 784)
      sagoma("pesce", qui.x - 23, qui.y - 13, scala = s, specchia = va.x < 0, giro = va.y * 4 + sin(t * 9 + i) * 5, perno = Offset(23f, 13f))
    }
  }
}

// Il drago

/** Il drago insegue la perla sopra un mare di nuvole, e a metà strada fa un giro su se stesso. */
internal object Drago : Paesaggio(listOf(Rect(Offset(1094f, 522f), Size(18f, 14f)), Rect(Offset(1094f, 494f), Size(18f, 12f)))) {
  private const val CORRE = 112f
  private const val GIRO = 44f
  private val CENTRO = Offset(880f, 372f)
  private const val RAGGIO = 158f
  private const val PRIMA = 1640f

  override val sagome = mapOf("drago" to SAGOMA_TESTA_DRAGO)

  override fun DrawScope.fondo(m: Momento) {
    val c = m.c
    cielo(m)
    cresta(lerp(c.terre[0], c.aria[2], 0.3f), 600f, 130f, 0.0055f, 0.7f)
    nebbia(c, 560f, 0.7f)
    // Le cime che escono dalle nuvole; su una c'è un tempio.
    for ((x, y, w) in listOf(Triple(300f, 560f, 210f), Triple(640f, 590f, 160f), Triple(1104f, 556f, 230f))) picco(c, x, y, w)
    for (i in 0..2) {
      drawRect(c.terre[3], Offset(1086f + i * 2, 520f - i * 28), Size(34f - i * 4, 34f))
      tetto(c.terre[3], 1103f, 524f - i * 28, 30f - i * 3, 15f - i * 2, 13f, 4f)
    }
    drawRect(c.terre[3], Offset(1101.5f, 430f), Size(3f, 28f))
    for ((x, h) in listOf(1062f to 34f, 1146f to 40f, 1160f to 28f, 290f to 36f, 316f to 30f, 636f to 26f)) pino(x, if (x > 1000) 566f else if (x < 400) 572f else 598f, h, c.terre[3])
  }

  private fun DrawScope.picco(c: Cielo, x: Float, y: Float, w: Float) {
    val roccia = forma(x - w * 0.7f, 800f, x - w * 0.7f, 800f, x - w * 0.36f, y + 70, x - w * 0.22f, y + 10, x - w * 0.02f, y - 2, x + w * 0.2f, y + 8, x + w * 0.32f, y + 60, x + w * 0.66f, 800f, x + w * 0.66f, 800f)
    drawPath(roccia, Brush.horizontalGradient(listOf(lerp(c.terre[1], c.terre[0], 0.4f), c.terre[2]), x - w * 0.4f, x + w * 0.4f))
    for (i in 0 until 9) pennello(tratto(x - w * 0.22f + i * w * 0.055f, y + 16 + sorte(i, 791) * 20, x - w * 0.25f + i * w * 0.065f, y + 60, x - w * 0.3f + i * w * 0.08f, y + 120 + sorte(i, 792) * 50), c.terre[3], 2.2f, 0.45f)
  }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    for ((fila, y) in listOf(640f, 690f, 748f).withIndex()) {
      val colore = lerp(lerp(c.aria[2], c.neve, 0.25f + fila * 0.16f), c.terre[1], if (m.notte) 0.42f - fila * 0.08f else 0.12f)
      banco(y, fila, colore, lerp(colore, c.neve, 0.35f))
    }
  }

  /** Un banco di nuvole come nelle stampe: gobbe tonde, con il ricciolo. */
  private fun DrawScope.banco(y: Float, fila: Int, colore: Color, orlo: Color) {
    for (i in -1..13) {
      val x = i * 104f + fila * 47 + sorte(i + 3, 793 + fila) * 30
      val r = 44 + sorte(i + 3, 796 + fila) * 30
      drawCircle(colore, r, Offset(x, y + 26))
      pennello(curva(List(9) { k -> (200f + k * 16).let { g -> Offset(x, y + 26) + Offset(r - 3, 0f).girato(g) } }, chiusa = false), orlo, 2.6f, 0.8f)
      pennello(curva(List(9) { k -> Offset(x + 4, y + 28) + Offset(r * (0.62f - k * 0.055f), 0f).girato(190f + k * 42) }, chiusa = false), orlo, 2f, 0.6f)
    }
    drawRect(colore, Offset(0f, y + 26), Size(LARGA, 200f))
  }

  /** Dritto, poi un cerchio completo, poi dritto. */
  private fun strada(u: Float): Offset {
    val giro = 2 * PI.toFloat() * RAGGIO
    val base = CENTRO.y + RAGGIO
    if (u < PRIMA) return Offset(CENTRO.x - PRIMA + u, base)
    if (u > PRIMA + giro) return Offset(CENTRO.x + u - PRIMA - giro, base)
    val a = (u - PRIMA) / RAGGIO
    return CENTRO + Offset(sin(a) * RAGGIO, cos(a) * RAGGIO)
  }

  override fun Palco.vivo() {
    cieloVivo()
    val testa = t.mod(GIRO) * CORRE
    fun mossa(u: Float): Offset {
      val qui = strada(u)
      val dir = (strada(u + 4) - strada(u - 4)) / 8f
      // Nel giro ondeggia meno, altrimenti si accavalla.
      val calmo = 1 - 0.75f * sfuma(((u - PRIMA + 200) / (2 * PI.toFloat() * RAGGIO + 400)).coerceIn(0f, 1f), 0.25f)
      return qui + Offset(-dir.y, dir.x) * (sin(u * 0.0125f - t * 0.7f) * 42 * calmo)
    }
    val perla = mossa(testa + 230) + Offset(0f, sin(t * 3) * 6)
    alone(perla, 90f, 0.6f)
    for (k in 0..5) (k * 60f + t * 70).let { g -> drawPath(curva(listOf(perla + Offset(12f, 0f).girato(g), perla + Offset(22f, 5f).girato(g + 14), perla + Offset(32f + 4 * sin(t * 9 + k), 0f).girato(g + 34), perla + Offset(32f + 4 * sin(t * 9 + k), 0f).girato(g + 34), perla + Offset(15f, 0f).girato(g + 32))), lerp(m.viva, Colori.finestra, 0.4f), alpha = 0.85f) }
    drawCircle(Brush.radialGradient(listOf(Colori.stella, Colori.finestra), perla - Offset(4f, 4f), 15f), 14f, perla)
    drago(::mossa, testa, 14.6f, 0.92f)
  }

  override fun Palco.vivoDavanti() {
    // Veli di nuvola che passano davanti a tutto.
    for (i in 0..5) {
      val x = (sorte(i, 798) * 1700 + t * (12 + i * 3)).mod(1700f) - 220
      for (k in 0..3) sbuffo(Offset(x + k * 54, 610f + sorte(i, 799) * 130 + sin(k + t * 0.3f) * 8), 58f + k % 2 * 20, 0.3f)
    }
  }
}

// Il bivacco

/** Una notte all'aperto: un ronin attizza il fuoco, il cane dorme e nel bosco si aprono degli occhi. */
internal object Bivacco : Paesaggio(giorno = false) {
  private val FUOCO = Offset(850f, 704f)

  override val sagome =
    mapOf(
      "cane" to SAGOMA_CANE,
      "ronin-seduto" to
        Sagoma(170, 170, 1.2f) { m ->
          // L'origine della figura è in (80, 160).
          val nero = m.c.terre[3]
          val stoffa = lerp(nero, m.c.terre[1], 0.6f)
          val fuoco = lerp(stoffa, Colori.finestra, 0.5f)
          // Il cappello appoggiato sulla schiena.
          drawPath(forma(22f, 70f, 22f, 70f, 40f, 62f, 58f, 70f, 60f, 96f, 48f, 122f, 48f, 122f, 28f, 104f), lerp(lerp(m.c.neve, Colori.finestra, 0.5f), nero, 0.55f))
          for (k in 0..3) pennello(tratto(26f + k * 8, 70f, 38f + k * 5, 94f, 48f, 120f), nero, 1.2f, 0.5f)
          // Il busto in avanti, con la luce del fuoco addosso.
          val busto = forma(46f, 142f, 44f, 104f, 54f, 74f, 72f, 62f, 92f, 68f, 102f, 88f, 104f, 116f, 102f, 142f)
          drawPath(busto, Brush.horizontalGradient(listOf(nero, stoffa, fuoco), 46f, 106f))
          pennello(tratto(80f, 66f, 94f, 86f, 90f, 118f), chiaro(m), 3f, 0.8f)
          pennello(tratto(86f, 66f, 82f, 90f, 66f, 122f), nero, 2f)
          drawPath(forma(46f, 122f, 74f, 126f, 104f, 120f, 105f, 131f, 74f, 137f, 45f, 133f), lerp(m.viva, nero, 0.1f))
          // Le gambe incrociate nei calzoni larghi.
          drawPath(forma(30f, 160f, 34f, 142f, 60f, 130f, 96f, 132f, 126f, 140f, 146f, 152f, 144f, 161f, 144f, 161f, 30f, 161f), Brush.horizontalGradient(listOf(nero, stoffa, fuoco), 36f, 150f))
          pennello(tratto(52f, 152f, 84f, 142f, 120f, 148f, 140f, 156f), nero, 2f, 0.8f)
          pennello(tratto(70f, 136f, 98f, 146f, 118f, 158f), nero, 1.6f, 0.7f)
          drawPath(forma(122f, 152f, 146f, 151f, 156f, 157f, 154f, 162f, 154f, 162f, 124f, 162f), lerp(pelle(m), Colori.finestra, 0.3f))
          // Il collo e la testa, con la barba corta e i capelli legati.
          val carne = lerp(pelle(m), Colori.finestra, 0.28f)
          drawPath(fusto(listOf(Offset(76f, 68f), Offset(82f, 54f)), 8f, 8f), lerp(carne, nero, 0.4f))
          drawPath(forma(70f, 36f, 78f, 24f, 92f, 24f, 97f, 32f, 97.5f, 37f, 103f, 43f, 98.5f, 45f, 99f, 50f, 96f, 58f, 86f, 60f, 76f, 54f), Brush.horizontalGradient(listOf(lerp(carne, nero, 0.45f), carne), 72f, 98f))
          drawPath(forma(98f, 50f, 96f, 60f, 86f, 62f, 76f, 55f, 82f, 50f, 90f, 53f), lerp(nero, carne, 0.25f))
          drawPath(forma(96f, 27f, 86f, 17f, 72f, 20f, 64f, 34f, 68f, 50f, 74f, 53f, 78f, 44f, 80f, 34f), lerp(nero, m.c.terre[1], 0.15f))
          drawPath(forma(68f, 24f, 56f, 14f, 50f, 20f, 48f, 32f, 58f, 28f), lerp(nero, m.c.terre[1], 0.15f))
          drawRect(m.viva, Offset(63f, 21f), Size(5f, 8f))
          pennello(tratto(90f, 37f, 95f, 37.5f), nero, 1.8f)
          pennello(tratto(88f, 32.5f, 96f, 32f), nero, 2f)
          pennello(tratto(98f, 49f, 93f, 49.5f), lerp(m.viva, nero, 0.5f), 1.6f)
          // La katana appoggiata alla spalla.
          drawLine(lerp(nero, m.viva, 0.3f), Offset(58f, 158f), Offset(64f, 58f), 5f, StrokeCap.Round)
          drawLine(m.viva, Offset(64.4f, 52f), Offset(66f, 26f), 4.6f, StrokeCap.Round)
          for (k in 0..4) drawLine(nero, Offset(62f, 48f - k * 5), Offset(68f, 45f - k * 5), 1.2f)
          drawLine(Colori.finestra, Offset(58f, 54.6f), Offset(70f, 55.4f), 3f, StrokeCap.Round)
        },
      "occhi" to Sagoma(24, 10) { for (x in listOf(5f, 19f)) drawOval(Colori.finestra, Offset(x - 3.4f, 2f), Size(6.8f, 6f)) },
    )

  override fun DrawScope.fondo(m: Momento) {
    val c = m.c
    cielo(m)
    cresta(c.terre[0], 520f, 150f, 0.005f, 0.3f)
    nebbia(c, 500f)
    // Il lago, con la luna dentro.
    drawRect(Brush.verticalGradient(listOf(c.aria[2], c.aria[1]), 566f, 640f), Offset(0f, 566f), Size(LARGA, 90f))
    for (i in 0..8) drawLine(c.astro, Offset(m.centro.x - 40 + sorte(i, 801) * 30, 574f + i * 8), Offset(m.centro.x + 20 + sorte(i, 802) * 40, 574f + i * 8), 2.4f, StrokeCap.Round, alpha = 0.4f)
    for (i in 0 until 20) (sorte(i, 803) * 1300).let { pino(it, 612f + sorte(i, 804) * 8, 70 + sorte(i, 805) * 60, c.terre[1]) }
  }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    val prato = lerp(c.terre[2], c.terre[3], 0.35f)
    for (i in 0 until 9) pino(980f + i * 42, 680f, 220 + sorte(i, 806) * 170, c.terre[2])
    for (i in 0 until 5) pino(-10f + i * 70, 684f, 110 + sorte(i, 807) * 90, c.terre[2])
    cresta(prato, 676f, 16f, 0.004f, 1f)
    drawOval(Brush.radialGradient(listOf(lerp(prato, Colori.finestra, 0.42f), prato.copy(alpha = 0f)), FUOCO, 330f), FUOCO - Offset(330f, 56f), Size(660f, 130f))
    erbetta(120, 0f, LARGA, { 676f + 34 * sorte(it.toInt(), 811) }, 12f, { lerp(prato, c.terre[0], 0.2f + it * 0.3f) }, 812)
    // La tenda, un telo su tre pali.
    val telo = lerp(c.terre[1], c.neve, 0.16f)
    drawPath(forma(1040f, 716f, 1040f, 716f, 1130f, 520f, 1130f, 520f, 1262f, 716f, 1262f, 716f), Brush.horizontalGradient(listOf(lerp(telo, Colori.finestra, 0.4f), telo, c.terre[2]), 1040f, 1240f))
    drawPath(forma(1066f, 716f, 1066f, 716f, 1130f, 540f, 1130f, 540f, 1126f, 640f, 1106f, 716f, 1106f, 716f), c.terre[3])
    for ((a, b) in listOf(Offset(1034f, 720f) to Offset(1138f, 496f), Offset(1266f, 720f) to Offset(1122f, 496f))) drawLine(lerp(c.terre[2], c.terre[1], 0.5f), a, b, 5f, StrokeCap.Round)
    // I sassi attorno al fuoco e la legna.
    for (i in 0 until 9) (PI.toFloat() * (0.05f + i / 8f * 0.9f)).let { g -> drawOval(lerp(c.terre[2], Colori.finestra, 0.16f), FUOCO + Offset(cos(g) * 58 - 13, sin(g) * 16 - 4), Size(26f, 17f)) }
    for ((a, b) in listOf(Offset(-36f, 4f) to Offset(30f, -8f), Offset(36f, 4f) to Offset(-28f, -8f), Offset(-10f, 8f) to Offset(12f, -14f))) drawLine(lerp(c.terre[3], m.viva, 0.2f), FUOCO + a, FUOCO + b, 10f, StrokeCap.Round)
    // Il treppiede con il paiolo.
    for (x in listOf(-64f, 62f)) drawLine(c.terre[3], FUOCO + Offset(x, 10f), FUOCO + Offset(0f, -132f), 4.5f, StrokeCap.Round)
  }

  override fun Palco.vivo() {
    cieloVivo(uccelli = false)
    for (i in 0..4) evento(t, 13f + i * 2, 6f, i * 4.1f)?.let { p ->
      val batte = if (p in 0.45f..0.49f || p in 0.6f..0.63f) 0f else 1f
      sagoma("occhi", 1000 + sorte(volta(t, 13f + i * 2, i * 4.1f), 821 + i) * 240, 560 + sorte(i, 822) * 60, alpha = sfuma(p, 0.12f) * batte)
    }
  }

  override fun Palco.vivoDavanti() {
    val guizzo = 0.8f + 0.12f * sin(t * 9) + 0.08f * sin(t * 23)
    alone(FUOCO - Offset(0f, 40f), 330f * guizzo, 0.36f)
    val attizza = evento(t, 12f, 3.4f)?.let { sfuma(it, 0.25f) } ?: 0f
    figura(660f, 732f, true, 1.12f) {
      sagoma("ronin-seduto", -80f, -160f + sin(t * 1.3f) * 0.8f)
      // Il braccio con il ramo, che ogni tanto smuove le braci.
      val mano = Offset(46f + attizza * 26, -50f + attizza * 14 + sin(t * 7) * 2.5f * attizza)
      drawLine(lerp(c.terre[2], Colori.finestra, 0.2f), mano - Offset(14f, 4f), mano + Offset(74f, 14f), 4f, StrokeCap.Round)
      val spalla = Offset(-2f, -86f)
      val gomito = piega(spalla, mano, 38f, 36f, 1f)
      drawCircle(lerp(pelle(m), Colori.finestra, 0.35f), 5.6f, mano)
      drawPath(curva(listOf(spalla + Offset(-10f, 2f), spalla + Offset(8f, -8f), mano + Offset(-8f, -8f), mano + Offset(-8f, -8f), mano + Offset(-12f, 16f), mano + Offset(-12f, 16f), gomito + Offset(-4f, 14f), gomito + Offset(-10f, 0f))), Brush.horizontalGradient(listOf(c.terre[3], lerp(c.terre[2], Colori.finestra, 0.5f)), -14f, 60f))
    }
    fiamme(guizzo, attizza)
    // Il paiolo che bolle.
    drawLine(c.terre[3], FUOCO + Offset(0f, -130f), FUOCO + Offset(0f, -98f), 2.4f)
    drawPath(forma(FUOCO.x - 30, FUOCO.y - 98, FUOCO.x + 30, FUOCO.y - 98, FUOCO.x + 34, FUOCO.y - 80, FUOCO.x + 20, FUOCO.y - 62, FUOCO.x - 20, FUOCO.y - 62, FUOCO.x - 34, FUOCO.y - 80), Brush.verticalGradient(listOf(c.terre[3], lerp(c.terre[2], m.viva, 0.5f)), FUOCO.y - 98, FUOCO.y - 60))
    drawOval(lerp(c.terre[2], Colori.finestra, 0.4f), FUOCO + Offset(-29f, -102f), Size(58f, 9f))
    fumo(FUOCO + Offset(4f, -104f), 7, 190f, 24f, 0.4f)
    // Il cane respira piano, e una zampa sogna.
    val respiro = sin(t * 1.6f)
    a(960f, 744f, 1f) { sagoma("cane", 0f, -88f - respiro * 0.8f, giro = respiro * 0.5f, perno = Offset(60f, 88f), specchia = true) }
    lucciole(10, 80f..560f, 560f..740f)
  }

  private fun Palco.fiamme(guizzo: Float, attizza: Float) {
    for ((strato, colore) in listOf(m.viva, lerp(m.viva, Colori.finestra, 0.6f), Colori.finestra, lerp(Colori.finestra, Colori.stella, 0.6f)).withIndex()) {
      val q = 1 - strato * 0.23f
      for (i in -1..1) {
        val alta = (74 - abs(i) * 24) * q * guizzo * (1 + attizza * 0.15f) * (0.85f + 0.2f * sin(t * (7 + i) + i * 2 + strato))
        val x = FUOCO.x + i * 17 * q
        val piega = sin(t * 5 + i * 1.7f) * 7 * q
        drawPath(forma(x - 15 * q, FUOCO.y - 2, x - 13 * q, FUOCO.y - alta * 0.4f, x + piega, FUOCO.y - alta, x + piega, FUOCO.y - alta, x + 12 * q, FUOCO.y - alta * 0.42f, x + 15 * q, FUOCO.y - 2, x, FUOCO.y + 5), colore, alpha = 0.92f)
      }
    }
    for (i in 0 until 16) {
      val p = (t / (2.2f + sorte(i, 831) * 1.8f) + sorte(i, 832)).mod(1f)
      drawCircle(lerp(Colori.finestra, m.viva, p), 2.4f * (1 - p * 0.6f), FUOCO + Offset((sorte(i, 833) - 0.5f) * 50 + sin(p * 9 + i) * 18 + p * 30, -30 - p * (150 + 120 * sorte(i, 834))), alpha = 1 - p)
    }
  }
}

// Il banco del ramen

/** Un banco del ramen: il cuoco scola gli spaghetti, i clienti mangiano, il vapore sale e un gatto spera. */
internal object Ramen : Paesaggio() {
  private const val TERRA = 716f
  private val LONTANI = Fila(41, 590f, 60f, 230f, 0.34f)

  override val sagome =
    mapOf(
      "seduto" to SAGOME_GATTO.getValue("seduto"),
      "cuoco" to
        Sagoma(120, 130, 1.3f) { m ->
          val carne = pelle(m)
          val nero = m.c.terre[3]
          drawPath(forma(14f, 130f, 16f, 98f, 34f, 82f, 60f, 78f, 86f, 82f, 104f, 98f, 106f, 130f, 106f, 130f, 14f, 130f), lerp(m.c.terre[2], m.c.terre[1], 0.5f))
          drawPath(forma(40f, 130f, 42f, 98f, 48f, 84f, 48f, 84f, 72f, 84f, 72f, 84f, 78f, 98f, 80f, 130f, 80f, 130f), chiaro(m))
          drawPath(fusto(listOf(Offset(60f, 84f), Offset(60f, 72f)), 9f, 9f), lerp(carne, nero, 0.22f))
          for (x in listOf(33f, 87f)) drawOval(lerp(carne, nero, 0.12f), Offset(x - 5, 44f), Size(10f, 15f))
          drawPath(forma(35f, 44f, 40f, 24f, 60f, 17f, 80f, 24f, 85f, 44f, 82f, 62f, 70f, 76f, 60f, 79f, 50f, 76f, 38f, 62f), Brush.radialGradient(listOf(lerp(carne, Colori.finestra, 0.12f), carne, lerp(carne, nero, 0.15f)), Offset(58f, 46f), 40f))
          drawPath(forma(33f, 42f, 36f, 20f, 60f, 9f, 84f, 20f, 87f, 42f, 80f, 30f, 60f, 26f, 40f, 30f), nero)
          // La fascia annodata in testa.
          drawPath(forma(33f, 34f, 46f, 27f, 60f, 25f, 74f, 27f, 87f, 34f, 87f, 41f, 74f, 35f, 60f, 33f, 46f, 35f, 33f, 41f), Colori.stella)
          drawCircle(m.viva, 4f, Offset(60f, 29f))
          drawPath(forma(86f, 32f, 98f, 24f, 104f, 28f, 94f, 36f), Colori.stella)
          for (v in listOf(-1f, 1f)) {
            pennello(tratto(60 + v * 7, 48f, 60 + v * 12.5f, 45f, 60 + v * 18, 48f), nero, 2.2f)
            pennello(tratto(60 + v * 6, 41f, 60 + v * 13, 38.5f, 60 + v * 20, 41f), nero, 2.6f)
            drawCircle(m.viva, 5f, Offset(60 + v * 17, 56f), alpha = 0.28f)
          }
          pennello(tratto(59f, 48f, 57f, 56f, 62f, 57f), lerp(carne, nero, 0.4f), 1.6f)
          drawPath(forma(50f, 63f, 50f, 63f, 60f, 65f, 70f, 63f, 70f, 63f, 60f, 71f), lerp(m.viva, nero, 0.4f))
          pennello(tratto(50f, 60.5f, 60f, 59.5f, 70f, 60.5f), nero, 2f, 0.8f)
        },
      "tendina" to
        Sagoma(312, 56) { m ->
          for (i in 0..5) {
            drawRect(Brush.verticalGradient(listOf(lerp(m.viva, m.c.terre[3], 0.2f), m.viva), 0f, 50f), Offset(2f + i * 52, 2f), Size(49f, 50f))
            // Una ciotola stilizzata, bianca.
            val x = 26f + i * 52
            drawArc(chiaro(m), 0f, 180f, true, Offset(x - 13, 16f), Size(26f, 26f))
            for (k in -1..1) pennello(tratto(x + k * 7, 25f, x + k * 7 + 2, 20f, x + k * 7 - 1, 14f), chiaro(m), 1.8f)
          }
        },
    )

  override fun DrawScope.fondo(m: Momento) {
    val c = m.c
    cielo(m)
    fila(LONTANI, c.terre[0], maxOf(0.35f, c.stelle))
    nebbia(c, 560f)
    // Un muretto con il glicine e il ciliegio dietro.
    drawRect(lerp(c.terre[2], c.terre[1], 0.35f), Offset(0f, 610f), Size(LARGA, 110f))
    for (r in 0..3) for (k in 0..21) drawRect(c.terre[2], Offset(k * 62f - (r % 2) * 31, 616f + r * 26), Size(59f, 23f), alpha = 0.6f)
    drawRect(c.terre[3], Offset(0f, 602f), Size(LARGA, 10f))
    drawRect(Brush.verticalGradient(listOf(lerp(c.terre[2], c.terre[1], 0.2f), c.terre[3]), TERRA, ALTA), Offset(0f, TERRA), Size(LARGA, ALTA - TERRA))
    alone(Offset(850f, 720f), 420f, 0.3f)
    // L'interno del banco, caldo, con gli scaffali.
    drawRect(Brush.verticalGradient(listOf(lerp(Colori.finestra, m.viva, 0.2f), Colori.finestra), 440f, 620f), Offset(706f, 440f), Size(300f, 180f))
    drawRect(lerp(c.terre[2], m.viva, 0.25f), Offset(706f, 512f), Size(300f, 5f))
    for (k in 0..11) {
      val x = 716f + k * 24.5f
      if (k % 4 == 3) drawPath(forma(x + 4, 512f, x + 3, 496f, x + 6, 484f, x + 11, 484f, x + 14, 496f, x + 13, 512f), lerp(c.terre[2], c.terre[1], 0.5f)) else for (j in 0..1) drawArc(if ((k + j) % 2 == 0) chiaro(m) else m.viva, 0f, 180f, true, Offset(x, 490f - j * 7), Size(20f, 28f))
    }
  }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    val legno = lerp(c.terre[2], c.terre[1], 0.35f)
    // Le ruote, il piano e i montanti: il cuoco sta dietro, tra fondo e davanti.
    drawRect(Brush.verticalGradient(listOf(legno, c.terre[3]), 606f, 690f), Offset(690f, 606f), Size(332f, 78f))
    for (k in 0..12) drawLine(c.terre[3], Offset(694f + k * 27, 618f), Offset(694f + k * 27, 684f), 1.8f, alpha = 0.7f)
    drawRoundRect(lerp(legno, Colori.finestra, 0.3f), Offset(676f, 596f), Size(360f, 14f), CornerRadius(3f))
    for (x in listOf(698f, 1006f)) drawRect(c.terre[3], Offset(x, 420f), Size(9f, 180f))
    for (x in listOf(760f, 956f)) {
      drawCircle(c.terre[3], 38f, Offset(x, 686f), style = Stroke(7f))
      for (k in 0..5) (k * 30f).let { drawLine(c.terre[3], Offset(x, 686f) - Offset(35f, 0f).girato(it), Offset(x, 686f) + Offset(35f, 0f).girato(it), 3.4f) }
      drawCircle(legno, 7f, Offset(x, 686f))
    }
    // Il tetto, con le tegole di legno.
    drawPath(forma(640f, 436f, 640f, 436f, 690f, 380f, 690f, 380f, 1022f, 380f, 1022f, 380f, 1072f, 436f, 1072f, 436f), Brush.verticalGradient(listOf(lerp(c.terre[3], c.terre[1], 0.35f), c.terre[3]), 380f, 436f))
    for (r in 0..2) for (k in 0..15) drawLine(lerp(c.terre[3], c.terre[0], 0.4f), Offset(664f + k * 25 - r * 13, 398f + r * 16), Offset(684f + k * 25 - r * 13, 398f + r * 16), 1.8f)
    drawRect(lerp(legno, Colori.finestra, 0.15f), Offset(636f, 434f), Size(440f, 7f))
    // La pentola, le bacchette e le ciotole pronte.
    drawRoundRect(Brush.horizontalGradient(listOf(c.terre[3], lerp(c.terre[1], c.neve, 0.4f), c.terre[2]), 868f, 948f), Offset(868f, 556f), Size(80f, 42f), CornerRadius(5f))
    drawRect(lerp(c.terre[1], c.neve, 0.5f), Offset(864f, 553f), Size(88f, 6f))
    drawRect(m.viva, Offset(968f, 572f), Size(18f, 24f))
    for (k in 0..4) drawLine(lerp(legno, Colori.finestra, 0.5f), Offset(971f + k * 3, 574f), Offset(967f + k * 5, 550f), 1.8f)
    // Gli sgabelli.
    for (x in listOf(610f, 1110f)) {
      drawRoundRect(lerp(legno, m.viva, 0.4f), Offset(x - 26, 662f), Size(52f, 9f), CornerRadius(4f))
      for (v in listOf(-1f, 1f)) drawLine(c.terre[3], Offset(x + v * 16, 670f), Offset(x + v * 22, 726f), 4.5f, StrokeCap.Round)
      drawLine(c.terre[3], Offset(x - 19, 702f), Offset(x + 19, 702f), 3f)
    }
  }

  override fun Palco.vivo() {
    cieloVivo()
    cuoco()
  }

  /** Alza il colino, lo scuote due volte e lo rimette nell'acqua. */
  private fun Palco.cuoco() {
    val su = evento(t, 9f, 5.4f)?.let { sfuma(it, 0.22f) } ?: 0f
    val scuote = if (su > 0.95f) abs(sin(t * 8)) * 16 else 0f
    sagoma("cuoco", 770f, 474f + sin(t * 1.2f) * 1.2f, giro = su * 2.5f, perno = Offset(60f, 120f))
    val manica = lerp(c.terre[2], c.terre[1], 0.62f)
    val carne = pelle(m)
    val mano = Offset(902f, 546f - su * 62 + scuote)
    for ((spalla, dove, verso) in listOf(Triple(Offset(866f, 566f), mano, -1f), Triple(Offset(794f, 566f), Offset(776f + sin(t * 2) * 5, 598f), 1f))) {
      val gomito = piega(spalla, dove, 34f, 34f, verso)
      drawPath(fusto(listOf(gomito, dove), 5.4f, 4.4f), carne)
      drawPath(fusto(listOf(spalla, (spalla + gomito) / 2f, gomito), 11f, 10.5f, 9.5f), manica)
      drawCircle(carne, 6f, dove)
    }
    // Il colino con gli spaghetti che pendono.
    drawLine(c.terre[3], mano - Offset(2f, 4f), mano + Offset(10f, 24f), 3.6f, StrokeCap.Round)
    drawArc(lerp(c.terre[1], c.neve, 0.5f), 0f, 180f, true, mano + Offset(-6f, 12f), Size(34f, 34f))
    for (i in 0..8) {
      val x = mano.x - 3 + i * 3.6f
      pennello(tratto(x, mano.y + 26, x + sin(t * 5 + i) * 2.6f * su, mano.y + 38 + su * 10, x + sin(t * 5 + i + 1) * 3.6f * su, mano.y + 44 + su * (22 + sorte(i, 841) * 14)), lerp(Colori.finestra, Colori.stella, 0.35f), 2f, su)
    }
  }

  override fun Palco.vivoDavanti() {
    cliente(610f, true, Persona(lerp(c.terre[1], c.neve, 0.28f), m.viva, Capo.CORTO), 0f)
    cliente(1110f, false, Persona(m.viva, chiaro(m), Capo.CHIGNON), 3.3f)
    sagoma("tendina", 700f, 438f, giro = sin(t * 0.9f) * 0.5f, perno = Offset(156f, 0f))
    for ((i, x) in listOf(656f, 1056f).withIndex()) lanterna(x, 438f, 1.15f, i * 2f)
    fumo(Offset(906f, 552f), 9, 210f, 38f, 0.55f)
    for (x in listOf(660f, 1060f)) fumo(Offset(x, 584f), 4, 60f, 11f, 0.4f)
    gattoSeduto(532f, 752f, 0.92f, 1f)
    evento(t, 38f, 24f, 20f)?.let { p -> persona(-80 + p * 1460, 782f, p * 1460 / 1.5f, true, 1.5f, Persona(lerp(c.terre[1], c.terre[2], 0.3f), Colori.finestra, Capo.CORTO, Porta.LANTERNA)) }
    for (i in 0 until 14) {
      val p = (t / (9 + sorte(i, 851) * 7) + sorte(i, 852)).mod(1f)
      a(1330 - sorte(i, 853) * 900 - p * 260, 300 + p * 460 + sin(p * 12 + i) * 16, giro = t * 50 + i * 40) { drawOval(lerp(c.neve, m.viva, 0.4f), Offset(-4.6f, -2.8f), Size(9.2f, 5.6f), alpha = 0.85f * sfuma(p, 0.1f)) }
    }
  }

  /** Seduto sullo sgabello, porta gli spaghetti alla bocca con le bacchette. */
  private fun Palco.cliente(x: Float, destra: Boolean, p: Persona, sfasa: Float) =
    figura(x, 664f, destra, 1.42f) {
      val mangia = evento(t, 6f, 3.2f, sfasa)?.let { sfuma(it, 0.3f) } ?: 0f
      val buio = lerp(p.abito, c.terre[3], 0.4f)
      // La gamba piegata, il piede sulla traversa.
      drawPath(fusto(listOf(Offset(-2f, -4f), Offset(20f, -5f), Offset(19f, 16f), Offset(16f, 28f)), 8f, 7.4f, 5f, 3.4f), buio)
      drawPath(forma(11f, 26f, 18f, 25f, 27f, 30f, 27f, 32.6f, 27f, 32.6f, 11f, 32.6f, 11f, 32.6f), chiaro(m))
      drawPath(forma(-11f, 4f, -11f, -12f, 2f, -14f, 24f, -12f, 27f, -4f, 24f, 14f, 24f, 14f, 13f, 14f, 13f, 14f, 8f, 4f), Brush.horizontalGradient(listOf(buio, p.abito), -11f, 22f))
      drawPath(forma(-10f, -6f, -12f, -22f, -7f, -36f, 2f, -40f, 9f, -35f, 10f, -20f, 8f, -6f), Brush.horizontalGradient(listOf(buio, p.abito), -12f, 8f))
      pennello(tratto(2f, -39f, 8f, -30f, 7f, -14f), chiaro(m), 1.8f)
      drawRoundRect(p.fascia, Offset(-11f, -17f), Size(20f, if (p.capo == Capo.CHIGNON) 11f else 5f), CornerRadius(2f))
      val testa = Offset(6f + mangia * 3, -48f + mangia * 3)
      testa(p, testa)
      val mano = Offset(22f, -34f) + Offset(-5f, -7f) * mangia
      val bocca = testa + Offset(7f, 5f)
      val ciotola = Offset(33f, -48f)
      // La ciotola sul banco, poi le bacchette con gli spaghetti.
      drawArc(Brush.verticalGradient(listOf(m.viva, lerp(m.viva, c.terre[3], 0.4f)), ciotola.y - 6, ciotola.y + 6), 0f, 180f, true, ciotola - Offset(10f, 11f), Size(20f, 22f))
      val punta = ciotola + (bocca - ciotola) * mangia + Offset(0f, -1f)
      for (k in 0..2) pennello(curva(listOf(punta + Offset(k * 1.2f - 1, 0f), punta + (ciotola - punta) * 0.5f + Offset(sin(t * 7 + k) * 1.4f, 5f * mangia), ciotola + Offset(k * 2f - 3, 0f)), chiusa = false), lerp(Colori.finestra, Colori.stella, 0.35f), 1f, minOf(1f, mangia * 2))
      for (k in 0..1) drawLine(lerp(c.terre[2], Colori.finestra, 0.4f), mano + Offset(0f, -k * 1.6f), punta, 1.1f, StrokeCap.Round)
      braccioA(Offset(0f, -33f), mano, p.abito)
    }
}

// Il gufo

/** Un gufo sul ramo, da vicino: gira la testa, sbatte gli occhi. Nel tronco ci sono i piccoli. */
internal object Gufo : Paesaggio() {
  override val sagome = SAGOME_GUFO

  override fun DrawScope.fondo(m: Momento) {
    val c = m.c
    cielo(m)
    cresta(c.terre[0], 600f, 90f, 0.0048f, 5.1f)
    nebbia(c, 560f, 0.6f)
    for (i in 0 until 18) pino(sorte(i, 861) * 1300, 700f, 110 + sorte(i, 862) * 120, lerp(c.terre[1], c.aria[2], 0.12f))
    nebbia(c, 640f, 0.5f)
    for (i in 0 until 12) pino(sorte(i, 863) * 1300, 800f, 150 + sorte(i, 864) * 90, c.terre[2])
  }

  override fun DrawScope.davanti(m: Momento) {
    val c = m.c
    val legno = lerp(c.terre[2], c.terre[1], 0.3f)
    val luce = Brush.horizontalGradient(listOf(lerp(legno, c.aria[2], 0.22f), legno, c.terre[3]), 1090f, 1280f)
    drawPath(forma(1080f, 830f, 1080f, 830f, 1104f, 640f, 1094f, 420f, 1106f, 180f, 1100f, -20f, 1100f, -20f, 1310f, -20f, 1310f, -20f, 1310f, 830f, 1310f, 830f), luce)
    // La corteccia, a solchi lunghi.
    for (i in 0 until 60) {
      val x = 1108 + sorte(i, 865) * 172
      val y = sorte(i, 866) * 800
      pennello(tratto(x, y, x + 5, y + 34, x - 2, y + 60 + sorte(i, 867) * 40), if (i % 4 == 0) lerp(legno, c.aria[2], 0.2f) else c.terre[3], 2.6f, 0.75f)
    }
    // La cavità con i piccoli.
    drawPath(forma(1140f, 330f, 1160f, 262f, 1200f, 250f, 1240f, 270f, 1256f, 330f, 1236f, 384f, 1196f, 398f, 1156f, 380f), lerp(legno, c.terre[3], 0.4f))
    drawPath(forma(1150f, 330f, 1168f, 274f, 1200f, 264f, 1232f, 280f, 1246f, 330f, 1228f, 374f, 1196f, 386f, 1164f, 370f), c.terre[3])
    // Il ramo che attraversa, con il muschio e i rametti.
    val ramo = listOf(Offset(1130f, 560f), Offset(1000f, 590f), Offset(860f, 606f), Offset(700f, 590f), Offset(580f, 604f), Offset(500f, 590f))
    drawPath(fusto(ramo, 44f, 30f, 25f, 19f, 11f, 3f), Brush.verticalGradient(listOf(lerp(legno, c.aria[2], 0.16f), c.terre[3]), 566f, 636f))
    for (i in 0 until 22) (560 + i * 26f).let { x -> pennello(tratto(x, 594f + sorte(i, 868) * 14, x + 20, 596f + sorte(i, 869) * 12, x + 44, 592f + sorte(i, 868) * 14), c.terre[3], 2f, 0.6f) }
    drawPath(fusto(listOf(Offset(690f, 592f), Offset(640f, 540f), Offset(610f, 470f)), 9f, 6f, 1.6f), legno)
    drawPath(fusto(listOf(Offset(640f, 540f), Offset(590f, 520f), Offset(556f, 524f)), 5f, 3.4f, 1.2f), legno)
    drawPath(fusto(listOf(Offset(960f, 610f), Offset(930f, 670f), Offset(940f, 730f)), 10f, 6f, 1.6f), legno)
    for (i in 0 until 70) (740 + sorte(i, 871) * 380).let { x -> drawCircle(lerp(c.terre[1], Colori.finestra, 0.12f + 0.2f * sorte(i, 872)), 3 + sorte(i, 873) * 4, Offset(x, 582f - (x - 860).coerceAtLeast(0f) * 0.07f + sorte(i, 874) * 5)) }
    for ((x, y, g) in listOf(Triple(610f, 470f, -100f), Triple(616f, 490f, -30f), Triple(624f, 510f, -150f), Triple(556f, 524f, 180f), Triple(574f, 521f, -130f), Triple(940f, 730f, 80f), Triple(936f, 700f, 20f), Triple(500f, 590f, 190f), Triple(536f, 598f, 120f), Triple(934f, 684f, 150f))) foglia(m, x, y, g)
  }

  private fun DrawScope.foglia(m: Momento, x: Float, y: Float, giro: Float) =
    a(x, y, giro = giro) {
      val verde = lerp(m.viva, m.c.terre[1], 0.3f)
      drawPath(forma(0f, 0f, 0f, 0f, 14f, -11f, 40f, 0f, 40f, 0f, 14f, 11f), verde)
      pennello(tratto(0f, 0f, 20f, 0.6f, 38f, 0f), lerp(verde, m.c.terre[3], 0.45f), 1.4f)
    }

  override fun Palco.vivo() = cieloVivo()

  override fun Palco.vivoDavanti() {
    // I piccoli si affacciano a turno: si vedono solo dentro la cavità.
    val esce = dolce(evento(t, 15f, 10f, 4f)?.let { sfuma(it, 0.15f) } ?: 0f)
    solo(Rect(1152f, 262f, 1244f, 378f)) {
      gufo(1178f, 452f - esce * 26, 0.36f, seme = 3)
      gufo(1220f, 460f - esce * 34, 0.33f, seme = 5)
    }
    gufo(850f, 586f, 1.12f)
    for (i in 0..4) falena(i)
    for (i in 0 until 10) {
      val p = (t / (12 + sorte(i, 881) * 8) + sorte(i, 882)).mod(1f)
      a(500 + sorte(i, 883) * 800 - p * 200 + sin(p * 12 + i) * 34, -20 + p * 860, giro = sin(p * 14 + i) * 80) {
        drawPath(forma(-10f, 0f, -10f, 0f, 0f, -6f, 12f, 0f, 12f, 0f, 0f, 6f), lerp(m.viva, c.terre[1], 0.25f), alpha = 0.9f)
      }
    }
    if (m.notte) lucciole(24, 60f..1060f, 420f..780f)
  }

  /** Piccole falene chiare che girano, con le ali che si chiudono. */
  private fun Palco.falena(i: Int) {
    val u = t * (0.5f + 0.1f * i) + i * 2
    val dove = Offset(700 + 190 * sin(u * 0.7f + i) + 60 * sin(u * 2.3f), 400 + 130 * sin(u * 0.9f + i * 2) + 30 * cos(u * 3.1f))
    val apre = abs(sin(t * 11 + i * 2))
    for (v in listOf(-1f, 1f)) {
      drawPath(forma(dove.x, dove.y - 2, dove.x + v * 9 * apre, dove.y - 9, dove.x + v * 13 * apre, dove.y - 3, dove.x + v * 4 * apre, dove.y + 2), c.neve, alpha = 0.9f)
      drawPath(forma(dove.x, dove.y, dove.x + v * 8 * apre, dove.y + 2, dove.x + v * 6 * apre, dove.y + 8, dove.x, dove.y + 4), lerp(c.neve, c.terre[1], 0.25f), alpha = 0.9f)
    }
    drawLine(c.terre[2], dove - Offset(0f, 4f), dove + Offset(0f, 5f), 2f, StrokeCap.Round)
  }
}
