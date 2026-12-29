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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/* Gli animali che non camminano: seduti, in volo, nell'acqua. */

/** Pelo a ciocche corte dentro [corpo], tutte girate da [giro]. */
private fun DrawScope.manto(corpo: Path, colore: Color, quanti: Int, giro: Float, lungo: Float = 6f, seme: Int = 0) {
  val r = corpo.getBounds()
  clipPath(corpo) {
    for (i in 0 until quanti) {
      val dove = Offset(r.left + sorte(i, 601 + seme) * r.width, r.top + sorte(i, 602 + seme) * r.height)
      drawLine(colore, dove, dove + Offset(lungo, 0f).girato(giro + (sorte(i, 603) - 0.5f) * 40), 1.1f, StrokeCap.Round, alpha = 0.25f + 0.3f * sorte(i, 604))
    }
  }
}

// Il panda, seduto a mangiare

internal val SAGOME_PANDA =
  mapOf(
    "panda" to
      Sagoma(170, 170) { m ->
        val bianco = lerp(m.c.neve, Colori.stella, 0.3f)
        val nero = m.c.terre[3]
        val grigio = lerp(nero, m.c.aria[1], 0.25f)
        val corpo = forma(58f, 34f, 110f, 34f, 138f, 66f, 150f, 108f, 142f, 148f, 116f, 164f, 54f, 164f, 28f, 148f, 20f, 108f, 32f, 66f)
        drawPath(corpo, Brush.radialGradient(listOf(bianco, lerp(bianco, m.c.terre[1], 0.35f)), Offset(92f, 88f), 90f))
        manto(corpo, m.c.terre[1], 130, 90f, 7f)
        // La fascia nera delle spalle.
        val spalle = forma(54f, 34f, 84f, 44f, 114f, 34f, 140f, 60f, 146f, 88f, 122f, 78f, 85f, 70f, 48f, 78f, 24f, 88f, 30f, 60f)
        drawPath(spalle, Brush.verticalGradient(listOf(grigio, nero), 30f, 84f))
        // Le zampe dietro, con i cuscinetti verso chi guarda.
        for (v in listOf(-1f, 1f)) {
          val x = 85 + v * 46
          drawOval(Brush.radialGradient(listOf(grigio, nero), Offset(x, 138f), 30f), Offset(x - 25, 118f), Size(50f, 48f))
          drawOval(bianco, Offset(x - 10, 140f), Size(20f, 14f), alpha = 0.32f)
          for (k in -1..1) drawCircle(bianco, 4f, Offset(x + k * 10.5f, 133f - (1 - abs(k)) * 3), alpha = 0.32f)
        }
      },
    "panda-testa" to
      Sagoma(116, 96) { m ->
        val bianco = lerp(m.c.neve, Colori.stella, 0.3f)
        val nero = m.c.terre[3]
        val grigio = lerp(nero, m.c.aria[1], 0.3f)
        for (x in listOf(22f, 94f)) {
          drawCircle(nero, 15f, Offset(x, 20f))
          drawCircle(grigio, 8f, Offset(x + (58 - x) * 0.06f, 22f))
        }
        val muso = forma(12f, 46f, 26f, 20f, 58f, 11f, 90f, 20f, 104f, 46f, 100f, 70f, 80f, 88f, 58f, 92f, 36f, 88f, 16f, 70f)
        drawPath(muso, Brush.radialGradient(listOf(bianco, lerp(bianco, m.c.terre[1], 0.3f)), Offset(58f, 44f), 56f))
        manto(muso, m.c.terre[1], 70, 90f, 5f, 5)
        for (v in listOf(-1f, 1f)) {
          fun p(x: Float, y: Float) = Offset(58 + v * x, y)
          drawPath(curva(listOf(p(12f, 40f), p(22f, 34f), p(33f, 42f), p(34f, 56f), p(26f, 62f), p(15f, 54f))), nero)
          drawCircle(lerp(nero, m.c.terre[0], 0.5f), 5.4f, p(21f, 47f))
          drawCircle(nero, 3.8f, p(21f, 47f))
          drawCircle(Colori.stella, 1.7f, Offset(58 + v * 21 + 1.6f, 45.4f))
        }
        drawOval(lerp(bianco, Colori.stella, 0.5f), Offset(41f, 58f), Size(34f, 27f))
        drawPath(forma(50f, 60f, 58f, 58f, 66f, 60f, 64f, 66f, 58f, 69f, 52f, 66f), nero)
        drawOval(Colori.stella, Offset(54f, 60f), Size(6f, 2.4f), alpha = 0.5f)
        pennello(tratto(58f, 69f, 58f, 73f, 52f, 77f, 47f, 75f), nero, 1.8f)
        pennello(tratto(58f, 73f, 64f, 77f, 69f, 75f), nero, 1.8f)
      },
  )

/** L'origine è dove sta seduto. Porta il ramo alla bocca, mastica e lo riabbassa. */
internal fun Palco.panda(x: Float, y: Float, s: Float, destra: Boolean = true) =
  figura(x, y, destra, s) {
    val nero = c.terre[3]
    val porta = evento(t, 7f, 4.4f)?.let { sfuma(it, 0.18f) } ?: 0f
    val mastica = if (porta > 0.95f) sin(t * 9) else 0f
    val respira = sin(t * 1.4f) * 1.2f
    sagoma("panda", -85f, -164f)
    sagoma("panda-testa", -58f, -218f + respira + porta * 3, giro = sin(t * 0.6f) * 3 * (1 - porta) - porta * 4 + mastica * 0.8f, perno = Offset(58f, 88f))
    val mano = Offset(28f, -90f) + Offset(-14f, -44f) * porta + Offset(0f, respira)
    a(mano.x, mano.y, giro = -14 - porta * 20) {
      val verde = lerp(c.terre[1], Colori.finestra, 0.18f)
      drawLine(verde, Offset(-34f, 5f), Offset(62f, -8f), 6.5f, StrokeCap.Round)
      for (k in 0..3) drawLine(nero, Offset(-20f + k * 22, 1f - k * 3), Offset(-19f + k * 22, 6f - k * 3), 1.4f)
      for ((k, g) in listOf(-58f, -20f, 24f, 60f).withIndex()) drawPath(forma(56f - k * 6, -7f + k, 66f - k * 6 + 8 * cos(g / 57), -7f + 10 * sin(g / 57) - 4, 56f - k * 6 + 32 * cos(g / 57), -7f + 32 * sin(g / 57), 56f - k * 6 + 32 * cos(g / 57), -7f + 32 * sin(g / 57), 62f - k * 6 + 12 * cos(g / 57), -4f + 14 * sin(g / 57)), lerp(verde, c.neve, 0.12f * k))
    }
    // Le due braccia, spesse, con gli artigli.
    val lontana = Offset(-40f, -92f + respira)
    for ((spalla, m2) in listOf(Offset(-46f, -116f) to lontana + Offset(20f * porta + 8, -4f - 30 * porta), Offset(48f, -114f) to mano)) {
      val gomito = piega(spalla, m2, 30f, 32f, if (spalla.x < 0) -1f else 1f)
      drawPath(fusto(listOf(spalla, gomito, m2), 18f, 16f, 13f), nero)
      pennello(curva(listOf(spalla + Offset(0f, -8f), gomito + Offset(4f, -8f), m2 + Offset(0f, -9f)), chiusa = false), lerp(nero, c.aria[1], 0.35f), 2f, 0.6f)
    }
  }

// Il macaco nell'acqua calda

internal val SAGOMA_MACACO =
  Sagoma(120, 120) { m ->
    val pelo = lerp(m.c.terre[1], m.c.neve, 0.5f)
    val scuro = lerp(pelo, m.c.terre[3], 0.4f)
    val viso = lerp(m.viva, m.c.neve, 0.5f)
    val corpo = forma(14f, 120f, 14f, 90f, 30f, 68f, 60f, 62f, 90f, 68f, 106f, 90f, 106f, 120f, 106f, 120f, 14f, 120f)
    drawPath(corpo, Brush.verticalGradient(listOf(lerp(pelo, m.c.neve, 0.2f), scuro), 60f, 120f))
    manto(corpo, m.c.neve, 160, 95f, 7f)
    manto(corpo, m.c.terre[3], 60, 95f, 7f, 9)
    for (x in listOf(24f, 96f)) {
      drawOval(scuro, Offset(x - 7, 34f), Size(14f, 18f))
      drawOval(viso, Offset(x - 4, 37f), Size(8f, 12f), alpha = 0.8f)
    }
    // La criniera della testa, a ciocche.
    val testa = curva(List(26) { i -> (i / 26f * 2 * PI.toFloat()).let { g -> Offset(60 + cos(g) * (36 + (i % 2) * 4.5f), 42 + sin(g) * (33 + (i % 2) * 4.5f)) } })
    drawPath(testa, Brush.radialGradient(listOf(lerp(pelo, m.c.neve, 0.35f), pelo, scuro), Offset(56f, 30f), 46f))
    manto(testa, scuro, 80, 90f, 6f, 3)
    drawPath(forma(38f, 36f, 48f, 28f, 60f, 32f, 72f, 28f, 82f, 36f, 80f, 52f, 73f, 66f, 60f, 71f, 47f, 66f, 40f, 52f), Brush.radialGradient(listOf(lerp(viso, Colori.stella, 0.15f), viso, lerp(viso, m.c.terre[2], 0.3f)), Offset(60f, 46f), 32f))
    // Occhi chiusi, beati.
    for (v in listOf(-1f, 1f)) {
      pennello(tratto(60 + v * 7, 44f, 60 + v * 12, 47.5f, 60 + v * 17, 44f), m.c.terre[3], 2.2f)
      pennello(tratto(60 + v * 6, 37f, 60 + v * 13, 35f, 60 + v * 18, 38f), lerp(viso, m.c.terre[3], 0.4f), 1.6f)
      drawCircle(m.viva, 5f, Offset(60 + v * 15, 54f), alpha = 0.25f)
    }
    pennello(tratto(57f, 47f, 57f, 53f, 55f, 56f), lerp(viso, m.c.terre[3], 0.4f), 1.3f)
    for (v in listOf(-1f, 1f)) drawCircle(m.c.terre[3], 1.3f, Offset(60 + v * 2.6f, 56.5f))
    pennello(tratto(51f, 61.5f, 60f, 64f, 69f, 61.5f), m.c.terre[3], 1.6f)
    // L'asciugamano piegato in testa, con la neve.
    drawRoundRect(Colori.stella, Offset(38f, 2f), Size(44f, 7f), CornerRadius(3f))
    drawRoundRect(lerp(Colori.stella, m.c.terre[1], 0.25f), Offset(38f, 8f), Size(44f, 6f), CornerRadius(3f))
    drawRect(m.viva, Offset(70f, 2f), Size(4f, 12f))
  }

// La gru

internal val SAGOMA_GRU =
  Sagoma(170, 50) { m ->
    val bianco = lerp(m.c.neve, Colori.stella, 0.4f)
    val nero = m.c.terre[3]
    // Le zampe tese dietro, poi le penne nere della coda.
    for (y in listOf(29f, 32f)) pennello(tratto(56f, y, 24f, y + 3, 4f, y + 2), nero, 1.8f)
    for (k in 0..4) drawPath(forma(62f, 24f + k * 2, 46f, 21f + k * 3.4f, 36f, 23f + k * 4, 36f, 23f + k * 4, 48f, 26f + k * 3), nero)
    drawPath(forma(48f, 27f, 62f, 18f, 84f, 17f, 100f, 21f, 104f, 26f, 92f, 33f, 70f, 35f), Brush.verticalGradient(listOf(bianco, lerp(bianco, m.c.terre[1], 0.35f)), 17f, 35f))
    drawPath(fusto(listOf(Offset(94f, 25f), Offset(112f, 22f), Offset(128f, 20f), Offset(141f, 18f)), 6.5f, 3.8f, 3f, 3f), bianco)
    drawPath(fusto(listOf(Offset(112f, 24f), Offset(128f, 22.4f), Offset(139f, 20.6f)), 1.2f, 2f, 1.6f), nero)
    drawPath(forma(135f, 16f, 142f, 12.6f, 149f, 16f, 149f, 20f, 141f, 22f), bianco)
    drawPath(forma(138f, 14.4f, 143f, 12f, 148f, 14.6f, 143f, 16f), m.viva)
    drawPath(triangolo(Offset(148f, 16f), Offset(148f, 20f), Offset(167f, 21f)), lerp(m.c.terre[2], Colori.finestra, 0.4f))
    drawCircle(nero, 1f, Offset(145f, 17.6f))
  }

/** Una gru in volo, che batte le ali e ogni tanto plana. L'origine è il corpo. */
internal fun Palco.gru(x: Float, y: Float, destra: Boolean, s: Float, sfasa: Float = 0f) =
  figura(x, y, destra, s) {
    val plana = sfuma((t * 0.11f + sfasa).mod(1f), 0.3f)
    val colpo = sin(t * 4.2f + sfasa * 9) * (1 - plana * 0.85f) + plana * 0.25f
    ala(colpo, lontana = true)
    sagoma("gru", -84f, -26f - colpo * 3)
    ala(colpo, lontana = false)
  }

/** Il braccio, poi il ventaglio delle penne: quelle in punta sono nere. */
private fun Palco.ala(colpo: Float, lontana: Boolean) {
  val bianco = lerp(lerp(c.neve, Colori.stella, 0.4f), c.terre[1], if (lontana) 0.35f else 0f)
  val nero = c.terre[3]
  val v = if (lontana) 0.92f else 1f
  val spalla = Offset(if (lontana) 12f else 6f, -5f - colpo * 3)
  val polso = spalla + Offset(6f + (if (lontana) 14f else 0f), -(20 + 26 * colpo)) * v
  val punta = polso + Offset(-14f + (if (lontana) 16f else 0f), -(4 + 62 * colpo) - (1 - abs(colpo)) * 8) * v
  val base = spalla + Offset(-36f, 6f)
  // Le secondarie: una vela con il bordo a scaglie.
  val bordo = List(7) { i -> (i / 6f).let { q -> base + (punta + Offset(-34f, 12f) - base) * q + Offset(-10 * sin(q * PI.toFloat()) - (i % 2) * 5, (i % 2) * 2f) } }
  drawPath(curva(listOf(spalla + Offset(4f, 3f), polso + Offset(4f, 0f), punta) + bordo.reversed()), Brush.linearGradient(listOf(bianco, lerp(bianco, c.terre[1], 0.3f)), polso, base))
  for (i in 0..5) {
    val q = i / 5f
    val da = polso + (punta - polso) * (q * 0.8f)
    val a = punta + Offset(-46f + q * 38, 26 - q * 30) * v
    drawPath(fusto(listOf(da, (da + a) / 2f + Offset(-3f, 2f), a), 2f, 3.4f, 1.2f), if (i % 1 == 0) nero else bianco)
  }
  for (i in 1..5) bordo[i].let { drawLine(lerp(bianco, c.terre[1], 0.45f), it, it + (polso - it) * 0.5f, 0.9f) }
  drawPath(fusto(listOf(spalla, polso, punta), 5f, 3.4f, 1.4f), bianco)
}

/** Un gabbiano: corpo bianco, dorso grigio e punte nere. */
internal fun Palco.gabbiano(x: Float, y: Float, destra: Boolean, s: Float, fase: Float) =
  figura(x, y, destra, s) {
    val bianco = lerp(c.neve, Colori.stella, 0.5f)
    val grigio = lerp(c.neve, c.terre[1], 0.4f)
    val plana = sfuma((t * 0.17f + fase).mod(1f), 0.25f)
    val colpo = sin(t * 5 + fase * 11) * (1 - plana * 0.9f) + plana * 0.3f
    fun ala(avanti: Float, tinta: Color) {
      val gomito = Offset(3f + avanti, -3f - colpo * 9)
      val punta = Offset(-13f + avanti, -7f - colpo * 21)
      drawPath(curva(listOf(Offset(5f + avanti * 0.4f, -1f), gomito, punta, punta, gomito + Offset(-9f, 6f), Offset(-6f + avanti * 0.4f, 1f))), tinta)
      drawPath(curva(listOf(gomito + (punta - gomito) * 0.62f, punta, punta, gomito + (punta - gomito) * 0.6f + Offset(-3f, 3f))), c.terre[3])
    }
    ala(6f, lerp(grigio, c.terre[2], 0.25f))
    drawPath(forma(-19f, -1f, -19f, -1f, -10f, -3.4f, 4f, -4.4f, 11f, -5f, 14f, -2.4f, 10f, 1.6f, 0f, 3f, -11f, 2f, -19f, 2f, -19f, 2f), bianco)
    drawPath(triangolo(Offset(13f, -3.6f), Offset(13f, -1f), Offset(19f, -1.8f)), Colori.finestra)
    drawCircle(c.terre[3], 0.9f, Offset(10.6f, -3f))
    ala(0f, grigio)
  }

/** Un passero posato: l'origine è il filo sotto le zampe. */
internal fun Palco.passero(x: Float, y: Float, destra: Boolean, s: Float) =
  figura(x, y, destra, s) {
    val bruno = lerp(fulvo(m), c.terre[3], 0.5f)
    drawPath(forma(-6f, -5f, -16f, 1f, -16f, 1f, -14f, 3f, -14f, 3f, -4f, -2f), c.terre[3])
    drawPath(forma(-8f, -6f, -4f, -12f, 2f, -15f, 7f, -15.5f, 10f, -12f, 8f, -6f, 4f, -1f, -3f, -1f), lerp(c.neve, bruno, 0.25f))
    drawPath(forma(-9f, -4f, -5f, -11f, 1f, -13f, 4f, -9f, 0f, -4f), bruno)
    drawPath(forma(1f, -13f, 4f, -17f, 9f, -16f, 11f, -12.6f, 5f, -12f), bruno)
    drawPath(triangolo(Offset(10f, -14f), Offset(10f, -12f), Offset(13.6f, -12.6f)), c.terre[3])
    drawCircle(c.terre[3], 0.9f, Offset(8f, -13.8f))
    for (k in listOf(-1f, 2f)) drawLine(c.terre[3], Offset(k, -2f), Offset(k, 0.6f), 1f)
  }

// La megattera

internal val SAGOMA_BALENA =
  Sagoma(330, 170) { m ->
    val dorso = lerp(m.c.terre[3], m.c.terre[1], 0.2f)
    val pancia = lerp(m.c.neve, m.c.terre[1], 0.25f)
    // La coda, con le due pale.
    drawPath(forma(276f, 96f, 296f, 70f, 326f, 58f, 326f, 58f, 318f, 82f, 306f, 98f, 318f, 118f, 322f, 140f, 322f, 140f, 296f, 128f, 280f, 108f), lerp(dorso, m.c.terre[3], 0.4f))
    val corpo = forma(8f, 78f, 22f, 56f, 62f, 40f, 118f, 34f, 170f, 42f, 204f, 58f, 214f, 56f, 222f, 68f, 262f, 88f, 292f, 94f, 290f, 104f, 256f, 108f, 206f, 116f, 150f, 124f, 92f, 122f, 40f, 108f, 14f, 94f)
    drawPath(corpo, Brush.verticalGradient(listOf(lerp(dorso, m.c.aria[2], 0.16f), dorso, m.c.terre[3]), 34f, 124f))
    val sotto = forma(8f, 84f, 40f, 88f, 90f, 90f, 140f, 96f, 190f, 110f, 220f, 122f, 150f, 140f, 60f, 134f, 0f, 110f)
    clipPath(corpo) {
      drawPath(sotto, pancia)
      for (k in 0..7) pennello(tratto(12f + k * 3, 91f + k * 4, 70f, 94f + k * 4.6f, 130f - k * 3, 100f + k * 5), lerp(pancia, m.c.terre[3], 0.55f), 1.5f)
      for (i in 0 until 26) drawCircle(m.c.neve, 0.8f + sorte(i, 621) * 1.6f, Offset(20 + sorte(i, 622) * 230, 44 + sorte(i, 623) * 46), alpha = 0.35f)
    }
    // La bocca, i nodi sul muso, l'occhio e le cicatrici.
    pennello(tratto(8f, 80f, 40f, 84f, 74f, 84f, 88f, 92f), m.c.terre[3], 2f)
    for ((x, y) in listOf(26f to 64f, 38f to 56f, 52f to 52f, 44f to 66f, 60f to 62f)) drawCircle(lerp(dorso, m.c.neve, 0.3f), 2.2f, Offset(x, y))
    drawOval(m.c.terre[3], Offset(84f, 78f), Size(9f, 6f))
    drawCircle(m.c.neve, 1.2f, Offset(87f, 80f))
    // La pinna lunga, bianca sotto e con il bordo a gobbe.
    drawPath(forma(112f, 100f, 134f, 98f, 156f, 118f, 172f, 142f, 182f, 164f, 182f, 164f, 164f, 158f, 158f, 150f, 148f, 148f, 142f, 138f, 132f, 134f, 122f, 120f), lerp(pancia, dorso, 0.25f))
    pennello(tratto(116f, 101f, 140f, 108f, 164f, 134f, 181f, 163f), dorso, 3f)
  }

// Il gufo

/** Il corpo con le penne a file; testa e occhi si muovono a parte. L'origine della figura è in (110, 262). */
internal val SAGOME_GUFO =
  mapOf(
    "gufo" to
      Sagoma(220, 330) { m ->
        val bruno = lerp(fulvo(m), m.c.terre[2], 0.6f)
        val petto = lerp(chiaro(m), bruno, 0.3f)
        // La coda, sotto il ramo.
        for (k in -2..2) drawPath(forma(110f + k * 11, 230f, 118f + k * 13, 270f, 112f + k * 16, 318f, 104f + k * 15, 318f, 100f + k * 12, 270f), if (k % 2 == 0) lerp(bruno, m.c.terre[3], 0.35f) else bruno)
        val corpo = forma(110f, 40f, 158f, 62f, 180f, 120f, 176f, 190f, 150f, 246f, 110f, 262f, 70f, 246f, 44f, 190f, 40f, 120f, 62f, 62f)
        drawPath(corpo, Brush.radialGradient(listOf(petto, lerp(petto, bruno, 0.6f)), Offset(110f, 130f), 120f))
        clipPath(corpo) {
          // Dal basso in alto, così ogni fila copre quella sotto.
          for (r in 11 downTo 0) for (k in -5..5) {
            val x = 110f + (k + (r % 2) * 0.5f) * 17
            val y = 74f + r * 16
            drawPath(forma(x - 8, y, x + 8, y, x + 7, y + 13, x, y + 21, x - 7, y + 13), lerp(petto, bruno, 0.12f + 0.5f * sorte(r * 11 + k, 631)))
            drawLine(lerp(bruno, m.c.terre[3], 0.55f), Offset(x, y + 3), Offset(x, y + 18), 2.4f, StrokeCap.Round, alpha = 0.75f)
            for (v in listOf(-1f, 1f)) drawLine(lerp(bruno, m.c.terre[3], 0.55f), Offset(x, y + 12), Offset(x + v * 5, y + 8), 1.2f, StrokeCap.Round, alpha = 0.6f)
          }
        }
        // Le ali chiuse ai lati.
        for (v in listOf(-1f, 1f)) {
          fun p(x: Float, y: Float) = Offset(110 + v * x, y)
          val ala = curva(listOf(p(44f, 74f), p(72f, 96f), p(82f, 150f), p(74f, 210f), p(48f, 266f), p(48f, 266f), p(48f, 210f), p(54f, 150f), p(46f, 104f)))
          drawPath(ala, Brush.verticalGradient(listOf(bruno, lerp(bruno, m.c.terre[3], 0.55f)), 74f, 266f))
          clipPath(ala) {
            for (r in 0..8) pennello(curva(listOf(p(40f, 104f + r * 17), p(58f, 114f + r * 17), p(84f, 100f + r * 17)), chiusa = false), lerp(petto, bruno, 0.25f), 2.2f, 0.65f)
            for (k in 0..3) pennello(curva(listOf(p(50f + k * 8, 180f), p(48f + k * 7, 225f), p(46f + k * 3, 262f)), chiusa = false), m.c.terre[3], 1.6f, 0.7f)
          }
        }
      },
    "gufo-testa" to
      Sagoma(190, 150) { m ->
        val bruno = lerp(fulvo(m), m.c.terre[2], 0.6f)
        val petto = lerp(chiaro(m), bruno, 0.25f)
        val nero = m.c.terre[3]
        for (v in listOf(-1f, 1f)) {
          fun p(x: Float, y: Float) = Offset(95 + v * x, y)
          drawPath(curva(listOf(p(22f, 40f), p(44f, 26f), p(66f, 2f), p(66f, 2f), p(70f, 34f), p(62f, 58f))), lerp(bruno, nero, 0.25f))
          drawPath(curva(listOf(p(40f, 38f), p(52f, 28f), p(62f, 12f), p(62f, 12f), p(62f, 36f), p(56f, 48f))), lerp(bruno, petto, 0.4f))
        }
        val testa = forma(95f, 30f, 140f, 36f, 168f, 68f, 164f, 108f, 132f, 136f, 95f, 142f, 58f, 136f, 26f, 108f, 22f, 68f, 50f, 36f)
        drawPath(testa, Brush.radialGradient(listOf(lerp(bruno, petto, 0.3f), bruno, lerp(bruno, nero, 0.3f)), Offset(95f, 60f), 86f))
        manto(testa, nero, 90, -80f, 8f, 2)
        for (v in listOf(-1f, 1f)) {
          val o = Offset(95 + v * 33, 84f)
          drawCircle(Brush.radialGradient(listOf(petto, petto, lerp(petto, bruno, 0.6f)), o, 37f), 36f, o)
          for (k in 0 until 26) (k / 26f * 2 * PI.toFloat()).let { g -> drawLine(lerp(bruno, nero, 0.3f), o + Offset(cos(g), sin(g)) * 22f, o + Offset(cos(g), sin(g)) * (31f + sorte(k, 641) * 5), 1.3f, StrokeCap.Round, alpha = 0.55f) }
          drawCircle(lerp(bruno, nero, 0.6f), 36f, o, style = Stroke(2.6f))
          drawCircle(nero, 20f, o)
          // Le ciglia bianche, che scendono verso il becco.
          drawPath(curva(listOf(Offset(95 + v * 3, 78f), Offset(95 + v * 16, 52f), Offset(95 + v * 46, 38f), Offset(95 + v * 46, 38f), Offset(95 + v * 24, 58f))), lerp(petto, Colori.stella, 0.35f))
        }
        drawPath(forma(95f, 84f, 103f, 92f, 101f, 104f, 95f, 114f, 95f, 114f, 89f, 104f, 87f, 92f), lerp(nero, Colori.finestra, 0.35f))
        pennello(tratto(95f, 86f, 97f, 98f, 95.5f, 110f), lerp(nero, Colori.finestra, 0.7f), 1.6f)
      },
  )

/** L'origine è il ramo sotto le zampe. */
internal fun Palco.gufo(x: Float, y: Float, s: Float, seme: Int = 0) =
  figura(x, y, true, s) {
    // La testa scatta da una parte all'altra e poi resta ferma.
    val ora = t + seme * 2.3f
    val n = volta(ora, 6f) + seme * 50
    fun guarda(k: Int) = (sorte(k, 651) - 0.5f) * 2
    val q = dolce((ora.mod(6f) / 0.7f).coerceIn(0f, 1f))
    val sguardo = guarda(n - 1) + (guarda(n) - guarda(n - 1)) * q
    val respira = sin(t * 1.3f) * 1.5f
    sagoma("gufo", -110f, -262f)
    val o = Offset(-95f + sguardo * 9, -258f + respira)
    sagoma("gufo-testa", o.x, o.y, giro = sguardo * 13, perno = Offset(95f, 100f))
    val chiude = maxOf(evento(ora, 5.1f, 0.34f)?.let { sfuma(it, 0.45f) } ?: 0f, evento(t, 23f, 3.5f, 7f)?.let { sfuma(it, 0.2f) * 0.75f } ?: 0f)
    for (v in listOf(-1f, 1f)) {
      val occhio = o + Offset(95f, 100f) + Offset(v * 33, -16f).girato(sguardo * 13)
      drawCircle(Brush.radialGradient(listOf(Colori.finestra, lerp(Colori.finestra, m.viva, 0.55f)), occhio, 18f), 17.5f, occhio)
      drawCircle(c.terre[3], 9f + 2 * sin(t * 0.7f), occhio + Offset(sguardo * 3, 0f))
      drawCircle(Colori.stella, 3.2f, occhio + Offset(-5f, -6f))
      if (chiude > 0f) {
        val palpebra = lerp(chiaro(m), fulvo(m), 0.45f)
        clipPath(Path().apply { addOval(Rect(occhio, 18.5f)) }) { drawRect(palpebra, occhio - Offset(19f, 19f), Size(38f, 38f * chiude)) }
      }
    }
    // Gli artigli sul ramo.
    for (v in listOf(-24f, 24f)) for (k in -1..1) {
      drawPath(fusto(listOf(Offset(v + k * 9, -8f), Offset(v + k * 11, 3f), Offset(v + k * 11, 12f)), 5.5f, 5f, 2f), lerp(chiaro(m), Colori.finestra, 0.35f))
      drawPath(triangolo(Offset(v + k * 11 - 3, 11f), Offset(v + k * 11 + 3, 11f), Offset(v + k * 11, 21f)), c.terre[3])
    }
  }

// Il drago

internal val SAGOMA_TESTA_DRAGO =
  Sagoma(230, 170) { m ->
    // Il collo arriva in (60, 104).
    val pelle = squama(m)
    val nero = m.c.terre[3]
    val osso = lerp(m.c.neve, Colori.finestra, 0.35f)
    // La criniera, a fiamme.
    for (i in 0..8) {
      val g = 150f + i * 17
      val lunga = 62f + sorte(i, 661) * 34
      val p = Offset(74f, 92f)
      drawPath(curva(listOf(p + Offset(16f, -9f).girato(g), p + Offset(lunga * 0.6f, -8f).girato(g), p + Offset(lunga, 6f).girato(g), p + Offset(lunga, 6f).girato(g), p + Offset(lunga * 0.5f, 9f).girato(g), p + Offset(14f, 9f).girato(g))), if (i % 2 == 0) m.viva else lerp(m.viva, Colori.finestra, 0.35f))
    }
    // Le corna ramificate.
    for ((d, tinta) in listOf(12f to lerp(osso, nero, 0.35f), 0f to osso)) {
      drawPath(fusto(listOf(Offset(92f + d, 70f), Offset(72f + d, 46f), Offset(44f + d, 28f), Offset(14f + d, 22f)), 5.5f, 4.4f, 3.2f, 1f), tinta)
      drawPath(fusto(listOf(Offset(62f + d, 38f), Offset(52f + d, 20f), Offset(38f + d, 8f)), 3.4f, 2.4f, 0.8f), tinta)
    }
    // La mandibola, poi la gola rossa con i denti, poi il muso.
    drawPath(forma(80f, 112f, 110f, 122f, 150f, 134f, 186f, 134f, 194f, 140f, 176f, 148f, 140f, 148f, 100f, 138f, 76f, 126f), lerp(pelle, nero, 0.25f))
    drawPath(forma(100f, 104f, 150f, 112f, 200f, 110f, 190f, 134f, 150f, 134f, 108f, 122f), lerp(m.viva, nero, 0.45f))
    drawPath(forma(116f, 124f, 150f, 122f, 186f, 126f, 200f, 134f, 178f, 134f, 140f, 132f), m.viva)
    for (i in 0..5) drawPath(triangolo(Offset(128f + i * 11, 133f), Offset(134f + i * 11, 133f), Offset(132f + i * 11, 123f)), osso)
    val muso = forma(66f, 88f, 80f, 70f, 104f, 62f, 122f, 66f, 140f, 80f, 170f, 82f, 190f, 78f, 206f, 86f, 214f, 98f, 206f, 110f, 180f, 112f, 150f, 110f, 124f, 114f, 100f, 122f, 74f, 118f)
    drawPath(muso, Brush.verticalGradient(listOf(lerp(pelle, m.c.neve, 0.25f), pelle, lerp(pelle, nero, 0.4f)), 62f, 122f))
    clipPath(muso) { for (r in 0..4) for (k in 0..9) drawArc(lerp(pelle, nero, 0.45f), 20f, 140f, false, Offset(64f + k * 9 + (r % 2) * 4.5f, 72f + r * 9), Size(9f, 9f), style = Stroke(1.2f)) }
    for (i in 0..6) drawPath(triangolo(Offset(136f + i * 10, 110f), Offset(142f + i * 10, 110.5f), Offset(138f + i * 10, if (i == 5) 130f else 119f)), osso)
    // Il naso, la fronte e l'occhio.
    drawPath(forma(188f, 80f, 196f, 72f, 206f, 76f, 210f, 88f, 200f, 90f), lerp(pelle, m.c.neve, 0.2f))
    drawOval(nero, Offset(199f, 84f), Size(8f, 5f))
    drawPath(forma(98f, 74f, 116f, 62f, 138f, 72f, 146f, 84f, 146f, 84f, 126f, 78f), lerp(m.viva, Colori.finestra, 0.2f))
    drawPath(forma(112f, 82f, 122f, 77f, 134f, 84f, 124f, 90f), Colori.finestra)
    drawOval(nero, Offset(122f, 79f), Size(4.4f, 9.4f))
    drawCircle(Colori.stella, 1.4f, Offset(122f, 82f))
    // La barba.
    for (i in 0..4) drawPath(curva(listOf(Offset(150f - i * 12, 144f), Offset(140f - i * 13, 158f), Offset(120f - i * 13, 168f - i), Offset(120f - i * 13, 168f - i), Offset(132f - i * 12, 152f))), if (i % 2 == 0) chiaro(m) else lerp(chiaro(m), pelle, 0.3f))
  }

internal fun squama(m: Momento) = lerp(lerp(m.c.terre[1], m.viva, 0.42f), m.c.terre[3], 0.1f + 0.15f * m.c.stelle)

/** Il drago lungo la [strada], da testa a coda: [da] è dove ha la testa. */
internal fun Palco.drago(strada: (Float) -> Offset, da: Float, passo: Float, s: Float) {
  val pelle = squama(m)
  val nero = c.terre[3]
  val osso = lerp(c.neve, Colori.finestra, 0.35f)
  val vertebre = 46
  val spina = List(vertebre) { strada(da - it * passo) }
  fun dir(i: Int) = (spina[maxOf(0, i - 1)] - spina[minOf(vertebre - 1, i + 1)]).let { it / it.getDistance().coerceAtLeast(0.01f) }
  fun mezza(i: Int) = s * (if (i < 6) 15f + i * 1.6f else 24.6f * (1 - ((i - 6f) / (vertebre - 6)).let { it * it * 0.92f }))
  // Il ventre sta sempre verso il basso di chi vola verso destra.
  fun sotto(i: Int) = dir(i).let { Offset(-it.y, it.x) }
  fun zampa(i: Int, lontana: Boolean, fase: Float) {
    val anca = spina[i] + sotto(i) * mezza(i) * 0.4f
    val avanti = dir(i)
    val muove = sin(t * 1.6f + fase) * 10
    val piede = anca + sotto(i) * (58f * s) + avanti * ((muove - 6) * s)
    val ginocchio = piega(anca, piede, 36f * s, 34f * s, if (i < 20) 1f else -1f)
    val tinta = if (lontana) lerp(pelle, nero, 0.5f) else pelle
    drawPath(fusto(listOf(anca, ginocchio, piede), 13f * s, 8f * s, 5f * s), tinta)
    for (k in -1..2) {
      val dito = piede + (sotto(i) * 0.75f + avanti * (k * 0.62f)) * (19f * s)
      drawPath(fusto(listOf(piede, (piede + dito) / 2f + avanti * (2 * s), dito), 4.4f * s, 3.8f * s, 2.4f * s), tinta)
      drawPath(fusto(listOf(dito, dito + (sotto(i) + avanti * 0.2f) * (9f * s)), 2.4f * s, 0.5f), osso)
    }
    // Il ciuffo dietro il ginocchio.
    drawPath(fusto(listOf(ginocchio, ginocchio - avanti * (18f * s) - sotto(i) * (6f * s)), 6f * s, 0.6f), m.viva)
  }
  for ((i, f) in listOf(11 to 0f, 30 to 2f)) zampa(i, true, f)
  // La cresta, a fiammelle.
  for (i in 3 until vertebre - 2) {
    val su = sotto(i) * -mezza(i)
    val d = dir(i)
    val alta = s * (15f + 5 * sin(t * 3 - i * 0.7f)) * (1 - i / 70f)
    val piede = spina[i] + su * 0.86f
    drawPath(triangolo(piede + d * (8f * s), piede - d * (9f * s), piede + su / mezza(i) * alta - d * (15f * s)), if (i % 2 == 0) m.viva else lerp(m.viva, Colori.finestra, 0.3f))
  }
  // Il ciuffo della coda.
  val coda = spina.last()
  val via = dir(vertebre - 1) * -1f
  for (k in -2..2) {
    val g = k * 24f + sin(t * 2.4f + k) * 8
    drawPath(curva(listOf(coda + via.girato(g + 70) * (5f * s), coda + via.girato(g + 10) * (26f * s), coda + via.girato(g) * (52f * s), coda + via.girato(g) * (52f * s), coda + via.girato(g - 12) * (24f * s))), if (k % 2 == 0) m.viva else lerp(m.viva, Colori.finestra, 0.35f))
  }
  val corpo = fusto(spina, *FloatArray(vertebre) { mezza(it) })
  drawPath(corpo, lerp(pelle, nero, 0.12f))
  // Il ventre a fasce chiare, le squame sul dorso.
  val ventre = List(vertebre) { spina[it] + sotto(it) * mezza(it) * 0.95f } + List(vertebre) { vertebre - 1 - it }.map { spina[it] + sotto(it) * mezza(it) * 0.36f }
  drawPath(curva(ventre), lerp(osso, pelle, 0.3f))
  val fasce = ArrayList<Offset>()
  val squame = ArrayList<Offset>()
  for (i in 0 until vertebre - 1) for (h in 0..1) {
    val qui = if (h == 0) spina[i] else (spina[i] + spina[i + 1]) / 2f
    fasce += qui + sotto(i) * mezza(i) * 0.38f
    fasce += qui + sotto(i) * mezza(i) * 0.93f - dir(i) * (4f * s)
    for (r in 0..3) {
      val q = 0.16f - r * 0.27f - h * 0.13f
      val p = qui + sotto(i) * mezza(i) * q
      squame += p + sotto(i) * (3.4f * s) + dir(i) * (2.6f * s)
      squame += p - dir(i) * (2f * s)
      squame += p - dir(i) * (2f * s)
      squame += p - sotto(i) * (3.4f * s) + dir(i) * (2.6f * s)
    }
  }
  drawPoints(fasce, PointMode.Lines, lerp(pelle, nero, 0.3f), 1.5f * s)
  drawPoints(squame, PointMode.Lines, lerp(pelle, c.neve, 0.42f), 1.3f * s, alpha = 0.8f)
  for ((i, f) in listOf(9 to 1.4f, 28 to 3.6f)) zampa(i, false, f)
  // I baffi, lunghi, e la testa.
  val d = dir(0)
  val giro = atan2(d.y, d.x) * 180 / PI.toFloat()
  val testa = spina[0] - d * (14f * s)
  sagoma("drago", testa.x - 60, testa.y - 104, giro = giro + sin(t * 1.1f) * 4, perno = Offset(60f, 104f), scala = s)
  for (v in 0..1) {
    val naso = testa + Offset(134f, -4f + v * 8).girato(giro) * s
    val baffo = List(6) { k -> naso + Offset(-k * 26f + 16 * minOf(k, 1), (if (v == 0) -1 else 1) * (k * 11f) + sin(t * 2.6f - k * 0.9f + v) * k * 4.5f).girato(giro) * s }
    drawPath(fusto(baffo, 2.6f * s, 2.4f * s, 2f * s, 1.7f * s, 1.2f * s, 0.5f), osso)
  }
}

// Sott'acqua

internal val SAGOME_FONDALE =
  mapOf(
    "tartaruga" to
      Sagoma(200, 120) { m ->
        // Il centro del guscio è in (92, 58).
        val pelle = lerp(m.c.terre[0], m.c.neve, 0.35f)
        val guscio = lerp(lerp(m.c.terre[1], m.viva, 0.3f), m.c.terre[3], 0.15f)
        drawPath(fusto(listOf(Offset(136f, 60f), Offset(156f, 56f), Offset(174f, 54f)), 13f, 11f, 12f), pelle)
        val testa = forma(160f, 42f, 176f, 38f, 190f, 46f, 196f, 56f, 188f, 64f, 170f, 68f, 158f, 62f)
        drawPath(testa, pelle)
        for (i in 0 until 9) drawCircle(lerp(pelle, m.c.terre[3], 0.45f), 2.6f, Offset(163f + i % 5 * 5.4f, 45f + i / 5 * 7f))
        drawOval(m.c.terre[3], Offset(180f, 48f), Size(7f, 6f))
        drawCircle(Colori.stella, 1.2f, Offset(184f, 50f))
        pennello(tratto(195f, 58f, 186f, 60f, 178f, 58f), m.c.terre[3], 1.3f)
        drawPath(forma(24f, 62f, 40f, 80f, 90f, 92f, 132f, 78f, 146f, 62f), lerp(pelle, m.c.neve, 0.35f))
        val sopra = forma(16f, 60f, 34f, 34f, 70f, 16f, 106f, 18f, 136f, 38f, 148f, 62f, 120f, 72f, 80f, 76f, 40f, 72f)
        drawPath(sopra, Brush.verticalGradient(listOf(lerp(guscio, m.c.neve, 0.3f), guscio, lerp(guscio, m.c.terre[3], 0.5f)), 16f, 76f))
        clipPath(sopra) {
          val riga = lerp(guscio, m.c.neve, 0.55f)
          for (k in 0..4) {
            val x = 34f + k * 24
            drawPath(forma(x - 9, 30f, x - 9, 30f, x + 9, 30f, x + 9, 30f, x + 14, 44f, x + 14, 44f, x + 8, 58f, x + 8, 58f, x - 8, 58f, x - 8, 58f, x - 13, 44f, x - 13, 44f), lerp(guscio, m.c.terre[3], 0.28f))
            drawPath(forma(x - 9, 30f, x - 9, 30f, x + 9, 30f, x + 9, 30f, x + 14, 44f, x + 14, 44f, x + 8, 58f, x + 8, 58f, x - 8, 58f, x - 8, 58f, x - 13, 44f, x - 13, 44f), riga, alpha = 0.6f, style = Stroke(1.6f))
            drawLine(riga, Offset(x + 12, 58f), Offset(x + 10, 76f), 1.6f, alpha = 0.6f)
            drawLine(riga, Offset(x + 10, 30f), Offset(x + 6, 14f), 1.6f, alpha = 0.6f)
          }
        }
        pennello(tratto(16f, 61f, 40f, 73f, 80f, 77f, 120f, 73f, 148f, 63f), lerp(guscio, m.c.neve, 0.45f), 2.6f)
      },
  )

/** L'origine è il centro del guscio; le pinne remano. */
internal fun Palco.tartaruga(x: Float, y: Float, destra: Boolean, s: Float, giro: Float) =
  figura(x, y, destra, s) {
    a(0f, 0f, giro = giro) {
      val pelle = lerp(c.terre[0], c.neve, 0.35f)
      val rema = sin(t * 1.5f)
      fun pinna(da: Offset, angolo: Float, lunga: Float, tinta: Color) {
        val punta = da + Offset(lunga, 0f).girato(angolo)
        val mezzo = da + Offset(lunga * 0.5f, 0f).girato(angolo - 22)
        val p = curva(listOf(da + Offset(6f, -7f), mezzo + Offset(6f, -5f), punta, punta, mezzo + Offset(-12f, 9f), da + Offset(-10f, 5f)))
        drawPath(p, tinta)
        val macchia = lerp(tinta, c.terre[3], 0.4f)
        clipPath(p) { for (i in 0 until 14) drawCircle(macchia, 3f, da + (punta - da) * (i % 7 / 6.5f) + Offset(-3f, if (i < 7) -4f else 4f)) }
      }
      pinna(Offset(46f, -2f), 100 - rema * 34, 78f, lerp(pelle, c.terre[2], 0.5f))
      pinna(Offset(-52f, 4f), 140 + rema * 14, 34f, lerp(pelle, c.terre[2], 0.5f))
      sagoma("tartaruga", -92f, -58f)
      pinna(Offset(38f, 8f), 116 - rema * 40, 88f, pelle)
      pinna(Offset(-56f, 10f), 150 + rema * 18, 40f, pelle)
    }
  }

/** Una medusa che si stringe e sale. */
internal fun Palco.medusa(x: Float, y: Float, s: Float, tinta: Color, fase: Float) {
  val stringe = (sin(t * 1.7f + fase) * 0.5f + 0.5f).let { it * it }
  val larga = 46f - stringe * 11
  val alta = 40f + stringe * 9
  a(x, y - stringe * 8, s, giro = sin(t * 0.4f + fase) * 9) {
    drawCircle(Brush.radialGradient(listOf(tinta.copy(alpha = 0.28f), tinta.copy(alpha = 0f)), Offset(0f, -10f), 100f), 100f, Offset(0f, -10f))
    // I tentacoli sottili, poi le braccia a nastro.
    for (i in 0..8) {
      val da = (i - 4) / 4f * larga * 0.88f
      pennello(curva(List(6) { k -> Offset(da * (1 - k * 0.06f) + sin(t * 1.6f + fase - k * 0.8f + i * 0.5f) * k * 3.4f, k * (22f + sorte(i, 671) * 9)) }, chiusa = false), tinta, 1.3f, 0.55f)
    }
    for (i in -1..1) drawPath(fusto(List(6) { k -> Offset(i * 9f + sin(t * 1.9f + fase - k * 1.1f + i) * (3 + k * 2.6f), k * 17f) }, 6f, 8f, 6.5f, 6f, 4f, 1f), lerp(tinta, Colori.stella, 0.3f), 0.5f)
    val campana =
      Path().apply {
        moveTo(-larga, 0f)
        cubicTo(-larga * 1.05f, -alta * 0.95f, -larga * 0.45f, -alta * 1.25f, 0f, -alta * 1.25f)
        cubicTo(larga * 0.45f, -alta * 1.25f, larga * 1.05f, -alta * 0.95f, larga, 0f)
        for (k in 0 until 6) (larga - k * larga / 3).let { quadraticTo(it - larga / 6, 9f, it - larga / 3, 0f) }
        close()
      }
    drawPath(campana, Brush.verticalGradient(listOf(lerp(tinta, Colori.stella, 0.55f), tinta), -alta * 1.25f, 6f), alpha = 0.72f)
    for (i in -3..3) pennello(curva(listOf(Offset(i * 3f, -alta * 1.2f), Offset(i * larga * 0.26f, -alta * 0.6f), Offset(i * larga * 0.3f, 2f)), chiusa = false), Colori.stella, 1f, 0.35f)
    for (v in listOf(-1f, 1f)) for (k in 0..1) drawOval(lerp(tinta, c.terre[2], 0.2f), Offset(v * (9 + k * 11) - 6, -alta * (0.75f - k * 0.1f)), Size(12f, 9f), alpha = 0.6f)
    pennello(curva(listOf(Offset(-larga * 0.66f, -alta * 0.62f), Offset(-larga * 0.4f, -alta), Offset(-larga * 0.05f, -alta * 1.13f)), chiusa = false), Colori.stella, 3f, 0.55f)
  }
}

// Il cane che dorme vicino al fuoco

internal val SAGOMA_CANE =
  Sagoma(170, 90) { m ->
    val pelo = lerp(fulvo(m), chiaro(m), 0.18f)
    val crema = chiaro(m)
    val nero = m.c.terre[3]
    val corpo = forma(20f, 86f, 12f, 66f, 26f, 44f, 58f, 34f, 92f, 38f, 118f, 52f, 128f, 72f, 122f, 86f)
    drawPath(corpo, Brush.verticalGradient(listOf(lerp(pelo, nero, 0.12f), pelo, lerp(pelo, crema, 0.4f)), 34f, 88f))
    manto(corpo, nero, 90, 170f, 6f, 1)
    manto(corpo, crema, 70, 170f, 6f, 4)
    // La coscia piegata e la coda arricciata.
    pennello(tratto(26f, 80f, 26f, 62f, 42f, 54f, 58f, 64f, 58f, 82f), lerp(pelo, nero, 0.4f), 1.8f)
    drawPath(fusto(listOf(Offset(22f, 56f), Offset(8f, 48f), Offset(10f, 32f), Offset(26f, 28f), Offset(34f, 38f)), 6f, 8.5f, 9f, 8f, 3f), lerp(pelo, crema, 0.5f))
    drawPath(fusto(listOf(Offset(110f, 80f), Offset(130f, 83f), Offset(150f, 84f)), 6f, 5f, 4.6f), crema)
    // La testa sulle zampe.
    drawPath(forma(104f, 48f, 100f, 30f, 100f, 30f, 114f, 38f, 118f, 46f), lerp(pelo, nero, 0.3f))
    val testa = forma(98f, 58f, 108f, 44f, 124f, 40f, 138f, 48f, 146f, 58f, 162f, 64f, 164f, 72f, 154f, 77f, 134f, 79f, 112f, 78f, 100f, 70f)
    drawPath(testa, pelo)
    drawPath(forma(162f, 66f, 163f, 73f, 153f, 77f, 134f, 79f, 116f, 78f, 126f, 70f, 144f, 66f), crema)
    drawPath(forma(122f, 42f, 122f, 24f, 122f, 24f, 134f, 34f, 136f, 47f), pelo)
    drawPath(forma(125f, 40f, 125.5f, 30f, 125.5f, 30f, 131f, 37f, 132f, 44f), nero, alpha = 0.5f)
    pennello(tratto(136f, 58f, 141f, 61f, 146f, 60f), nero, 2f)
    drawOval(nero, Offset(158f, 62f), Size(8f, 6f))
    pennello(tratto(160f, 71f, 152f, 73f, 144f, 71f), nero, 1.3f)
  }
