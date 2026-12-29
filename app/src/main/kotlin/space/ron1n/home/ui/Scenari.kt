package space.ron1n.home.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Quante finestre ha la casa di ogni scenario. */
internal const val FINESTRE = 5
private const val CASA_X = 960f
private const val TERRA = 664f

/** Quattro finestre sotto e una sopra. */
private val DELLA_CASA =
  listOf(-170f, -82f, 10f, 98f).map { Rect(Offset(CASA_X + it, TERRA - 64), Size(72f, 54f)) } + Rect(Offset(CASA_X - 36, TERRA - 180), Size(72f, 30f))

private const val PIANO = 84f

/** Una per piano, dal basso. */
private val DELLA_PAGODA = List(FINESTRE) { i -> Rect(Offset(CASA_X, TERRA - 34 - i * PIANO), Size(76f - i * 8, 34f)).let { it.translate(-it.width / 2, -it.height / 2) } }

/** I paesaggi della home Orizzonte, con le finestre da accendere in ognuno. */
internal enum class Scenario(val finestre: List<Rect>) {
  MONTE(DELLA_CASA),
  MARE(DELLA_CASA),
  BAMBU(DELLA_CASA),
  CITTA(DELLA_CASA),
  PAGODA(DELLA_PAGODA),
}

/** Quelli adatti all'ora, uno al minuto: all'alba e al tramonto l'orizzonte aperto, di notte le luci. */
internal fun scenario(ora: ZonedDateTime, astro: Astro): Scenario {
  val adatti =
    when {
      astro.sole && (astro.strada < 0.15f || astro.strada > 0.85f) -> listOf(Scenario.MARE, Scenario.PAGODA, Scenario.MONTE)
      astro.sole -> listOf(Scenario.MONTE, Scenario.BAMBU, Scenario.PAGODA, Scenario.MARE)
      else -> listOf(Scenario.CITTA, Scenario.PAGODA, Scenario.MARE, Scenario.BAMBU, Scenario.MONTE)
    }
  return adatti[(ora.toLocalTime().toSecondOfDay() / 60) % adatti.size]
}

internal fun DrawScope.paesaggio(scenario: Scenario, c: Cielo, astro: Astro, accese: List<Boolean>, tempo: String?) {
  val tutto = Size(LARGA, ALTA)
  val caso = Caso()
  drawRect(Brush.verticalGradient(c.aria, 0f, 620f), size = tutto)
  repeat(130) {
    val dove = Offset(caso.prossimo() * LARGA, caso.prossimo() * 440)
    drawCircle(Colori.stella, caso.prossimo() * 1.3f + 0.4f, dove, alpha = (caso.prossimo() * 0.7f + 0.1f) * c.stelle)
  }
  if (c.stelle > 0.95f) stellaCadente(caso)

  // Sorge a metà schermo e tramonta a destra, senza passare sull'ora.
  val centro = Offset(640 + astro.strada * 580, 430 - sin(astro.strada * PI.toFloat()) * 270)
  drawRect(Brush.radialGradient(0.18f to c.alone, 1f to c.alone.copy(alpha = 0f), center = centro, radius = 320f), size = tutto)
  if (astro.sole) {
    drawCircle(c.astro, 88f, centro)
  } else {
    // Una falce: il disco meno un altro disco spostato.
    val disco = Path().apply { addOval(Rect(centro, 52f)) }
    val ombra = Path().apply { addOval(Rect(centro + Offset(22f, -12f), 48f)) }
    drawPath(Path.combine(PathOperation.Difference, disco, ombra), c.astro)
  }
  if (tempo in NUVOLOSI) nuvole(c, caso)
  // Gli uccelli escono con il sole.
  if (astro.sole && tempo !in PIOVOSI) uccelli(c, caso)

  when (scenario) {
    Scenario.MONTE -> {
      monte(c)
      cresta(c.terre[1], 590f, 60f, 0.006f, 1f)
      cresta(c.terre[2], 650f, 50f, 0.0045f, 3.2f)
      terra(c)
      casa(c.terre[3])
    }
    Scenario.MARE -> mare(c, astro, centro, caso)
    Scenario.BAMBU -> bambu(c, caso)
    Scenario.CITTA -> citta(c, caso)
    Scenario.PAGODA -> giardino(c, caso)
  }
  scenario.finestre.zip(accese).forEach { (f, accesa) -> finestra(f, accesa, c) }

  when (tempo) {
    "rainy",
    "pouring",
    "lightning-rainy" ->
      repeat(if (tempo == "rainy") 120 else 240) {
        val da = Offset(caso.prossimo() * LARGA, caso.prossimo() * ALTA)
        drawLine(Colori.stella, da, da + Offset(-6f, 22f), 1.5f, StrokeCap.Round, alpha = 0.28f)
      }
    "snowy",
    "snowy-rainy",
    "hail" -> repeat(150) { drawCircle(Colori.stella, caso.prossimo() * 2.4f + 1.2f, Offset(caso.prossimo() * LARGA, caso.prossimo() * ALTA), alpha = 0.7f) }
  }
}

private val PIOVOSI = setOf("rainy", "pouring", "lightning", "lightning-rainy", "snowy", "snowy-rainy", "hail")
private val NUVOLOSI = PIOVOSI + setOf("cloudy", "partlycloudy", "windy-variant")

private fun DrawScope.stellaCadente(caso: Caso) {
  val testa = Offset(700 + caso.prossimo() * 300, 90 + caso.prossimo() * 60)
  val coda = testa + Offset(130f, -52f)
  drawLine(Brush.linearGradient(listOf(Colori.stella, Colori.stella.copy(alpha = 0f)), testa, coda), testa, coda, 2.5f, StrokeCap.Round)
}

private fun DrawScope.nuvole(c: Cielo, caso: Caso) {
  for (x in listOf(700f, 930f, 1130f)) {
    val y = 120 + caso.prossimo() * 170
    val nuvola =
      listOf(Rect(Offset(x, y), 26f), Rect(Offset(x + 38, y - 16), 36f), Rect(Offset(x + 80, y - 2), 28f)).fold(Path().apply { addRect(Rect(x, y, x + 80, y + 26)) }) { p, cerchio ->
        Path.combine(PathOperation.Union, p, Path().apply { addOval(cerchio) })
      }
    drawPath(nuvola, c.neve, alpha = 0.5f - 0.32f * c.stelle)
  }
}

private fun DrawScope.uccelli(c: Cielo, caso: Caso) {
  repeat(5) {
    val x = 660 + caso.prossimo() * 220
    val y = 250 + caso.prossimo() * 90
    val ala = 9 + caso.prossimo() * 7
    val volo =
      Path().apply {
        moveTo(x - ala, y - ala * 0.45f)
        quadraticTo(x - ala * 0.4f, y - ala * 0.6f, x, y)
        quadraticTo(x + ala * 0.4f, y - ala * 0.6f, x + ala, y - ala * 0.45f)
      }
    drawPath(volo, c.terre[3], alpha = 0.75f, style = Stroke(2.2f, cap = StrokeCap.Round))
  }
}

private fun DrawScope.terra(c: Cielo) {
  val terra =
    Path().apply {
      moveTo(0f, ALTA)
      lineTo(0f, 690f)
      cubicTo(300f, 640f, 560f, 672f, 800f, 660f)
      cubicTo(1000f, 650f, 1150f, 640f, LARGA, 668f)
      lineTo(LARGA, ALTA)
      close()
    }
  drawPath(terra, c.terre[3])
}

/** Il Fuji, con la neve in cima. */
private fun DrawScope.monte(c: Cielo) {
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
      lineTo(700f, 300f)
      lineTo(662f, 388f)
      lineTo(636f, 376f)
      lineTo(620f, 402f)
      lineTo(596f, 374f)
      lineTo(574f, 410f)
      lineTo(550f, 378f)
      lineTo(522f, 394f)
      lineTo(496f, 382f)
      close()
    }
  // Non un ritaglio: su Android il suo bordo è seghettato.
  drawPath(Path.combine(PathOperation.Intersect, neve, monte), c.neve)
}

private fun DrawScope.cresta(colore: Color, base: Float, alta: Float, onda: Float, inizio: Float) {
  val profilo =
    Path().apply {
      moveTo(0f, ALTA)
      for (x in 0..LARGA.toInt() step 8) {
        lineTo(
          x.toFloat(),
          base - alta * (0.5f + 0.5f * sin(x * onda + inizio)) - alta * 0.35f * sin(x * onda * 2.7f + inizio * 2) - alta * 0.12f * sin(x * onda * 7 + inizio),
        )
      }
      lineTo(LARGA, ALTA)
      close()
    }
  drawPath(profilo, colore)
}

/** Un tetto che si apre verso la gronda: [gronda] e [colmo] sono metà larghezza. */
private fun DrawScope.tetto(colore: Color, sotto: Float, gronda: Float, colmo: Float, alto: Float, piega: Float = 16f) {
  val tetto =
    Path().apply {
      moveTo(CASA_X - gronda, sotto)
      quadraticTo(CASA_X - (gronda + colmo) / 2 + 5, sotto - piega, CASA_X - colmo, sotto - alto)
      lineTo(CASA_X + colmo, sotto - alto)
      quadraticTo(CASA_X + (gronda + colmo) / 2 - 5, sotto - piega, CASA_X + gronda, sotto)
      close()
    }
  drawPath(tetto, colore)
}

private fun DrawScope.casa(colore: Color) {
  drawRect(colore, Offset(CASA_X - 190, TERRA - 84), Size(380f, 90f))
  tetto(colore, TERRA - 76, 250f, 140f, 74f)
  drawRect(colore, Offset(CASA_X - 100, TERRA - 190), Size(200f, 50f))
  tetto(colore, TERRA - 182, 140f, 60f, 50f)
}

private fun DrawScope.finestra(f: Rect, accesa: Boolean, c: Cielo) {
  if (accesa) {
    val luce = Colori.finestra
    drawCircle(Brush.radialGradient(listOf(luce.copy(alpha = 0.55f), luce.copy(alpha = 0f)), f.center, 90f), 90f, f.center)
    drawRect(luce, f.topLeft, f.size)
  } else {
    drawRect(Colori.stella, f.topLeft, f.size, alpha = 0.13f)
  }
  for (i in 1..3) (f.left + f.width * i / 4).let { drawLine(c.terre[3], Offset(it, f.top), Offset(it, f.bottom), 2.5f) }
  drawLine(c.terre[3], f.centerLeft, f.centerRight, 2.5f)
}

/** Un torii nell'acqua, la scia del sole e la casa sulla sua isola. */
private fun DrawScope.mare(c: Cielo, astro: Astro, centro: Offset, caso: Caso) {
  val orizzonte = 540f
  cresta(c.terre[0], orizzonte + 14, 42f, 0.0052f, 2.2f)
  drawRect(Brush.verticalGradient(listOf(lerpa(c.aria[2], c.terre[1], 0.35f), c.terre[2], c.terre[3]), orizzonte, ALTA - 60), Offset(0f, orizzonte), Size(LARGA, ALTA - orizzonte))
  // La scia si allarga verso chi guarda.
  for (i in 0 until 22) {
    val y = orizzonte + 8 + i * 9f
    val mezza = 20 + i * 5 + caso.prossimo() * 34
    val x = centro.x + (caso.prossimo() - 0.5f) * 22
    drawLine(c.astro, Offset(x - mezza, y), Offset(x + mezza, y), 3f, StrokeCap.Round, alpha = (if (astro.sole) 0.75f else 0.4f) * (1 - i / 24f))
  }
  repeat(46) {
    val y = orizzonte + 16 + caso.prossimo() * 200
    val x = caso.prossimo() * LARGA
    val lunga = 14 + (y - orizzonte) * 0.22f
    drawLine(c.neve, Offset(x, y), Offset(x + lunga, y), 2f, StrokeCap.Round, alpha = 0.22f)
  }
  torii(c, 420f, 676f, 1f)
  // L'isola.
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
  casa(c.terre[3])
  // La riva davanti, dove stanno le scene.
  drawRect(Brush.verticalGradient(listOf(c.terre[3].copy(alpha = 0f), c.terre[3]), 680f, 730f), Offset(0f, 680f), Size(LARGA, 120f))
}

private fun lerpa(a: Color, b: Color, t: Float) = lerp(a, b, t)

private fun DrawScope.torii(c: Cielo, x: Float, base: Float, scala: Float) {
  fun trave(sinistra: Float, su: Float, larga: Float, alta: Float) = drawRect(c.tinta, Offset(x + sinistra * scala, base - su * scala), Size(larga * scala, alta * scala))
  trave(-74f, 170f, 15f, 176f)
  trave(59f, 170f, 15f, 176f)
  trave(-92f, 138f, 184f, 13f)
  trave(-8f, 172f, 16f, 36f)
  val cima =
    Path().apply {
      moveTo(x - 126 * scala, base - 206 * scala)
      quadraticTo(x, base - 180 * scala, x + 126 * scala, base - 206 * scala)
      lineTo(x + 116 * scala, base - 178 * scala)
      quadraticTo(x, base - 160 * scala, x - 116 * scala, base - 178 * scala)
      close()
    }
  drawPath(cima, c.tinta)
  // Il riflesso, a tratti.
  for (i in 0..5) {
    val y = base + 8 + i * 8f
    for (lato in listOf(-66f, 66f)) drawLine(c.tinta, Offset(x + lato - 12 + i, y), Offset(x + lato + 12 - i, y), 3f, StrokeCap.Round, alpha = 0.55f - i * 0.08f)
  }
}

/** La casa tra le canne, con la nebbia tra le colline; di notte le lucciole. */
private fun DrawScope.bambu(c: Cielo, caso: Caso) {
  cresta(c.terre[0], 560f, 70f, 0.004f, 0.4f)
  nebbia(c, 520f)
  cresta(c.terre[1], 620f, 46f, 0.005f, 2.4f)
  // Quelle lontane, sottili e chiare.
  repeat(16) { canna(c.terre[1], 560 + caso.prossimo() * 720, 640f, 8 + caso.prossimo() * 5, 200 + caso.prossimo() * 130, caso, foglie = 5) }
  nebbia(c, 600f)
  terra(c)
  casa(c.terre[3])
  for (x in listOf(664f, 698f, 736f, 1212f, 1244f, 1268f)) canna(c.terre[3], x, 720f, 15 + caso.prossimo() * 7, 0f, caso, foglie = 13)
  if (c.stelle > 0.3f) {
    repeat(26) {
      val dove = Offset(560 + caso.prossimo() * 720, 470 + caso.prossimo() * 240)
      drawCircle(Brush.radialGradient(listOf(Colori.finestra.copy(alpha = 0.7f), Colori.finestra.copy(alpha = 0f)), dove, 11f), 11f, dove)
      drawCircle(Colori.finestra, 2.2f, dove)
    }
  }
}

private fun DrawScope.nebbia(c: Cielo, y: Float) =
  drawRect(Brush.verticalGradient(listOf(c.aria[2].copy(alpha = 0f), c.aria[2].copy(alpha = 0.45f), c.aria[2].copy(alpha = 0f)), y - 50, y + 90), Offset(0f, y - 50), Size(LARGA, 140f))

private fun DrawScope.canna(colore: Color, x: Float, base: Float, larga: Float, cima: Float, caso: Caso, foglie: Int) {
  var y = base
  val nodo = larga * 6.5f
  while (y > cima) {
    drawRect(colore, Offset(x - larga / 2, y - nodo + 3), Size(larga, nodo - 3))
    drawRect(colore, Offset(x - larga / 2 - 1.5f, y - nodo), Size(larga + 3, 3f))
    y -= nodo + 2
  }
  repeat(foglie) {
    val da = Offset(x, cima + caso.prossimo() * (base - cima) * 0.55f)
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

/** Palazzi in due file con le finestre accese di sera, e una torre. */
private fun DrawScope.citta(c: Cielo, caso: Caso) {
  fun fila(colore: Color, base: Float, minima: Float, massima: Float, accese: Float) {
    var x = -10f
    while (x < LARGA) {
      val larga = 46 + caso.prossimo() * 58
      val alta = minima + caso.prossimo() * (massima - minima)
      drawRect(colore, Offset(x, base - alta), Size(larga, ALTA - base + alta))
      if (caso.prossimo() > 0.6f) drawRect(colore, Offset(x + larga / 2 - 1.5f, base - alta - 26), Size(3f, 28f))
      var y = base - alta + 14
      while (y < base - 6) {
        var f = x + 9
        while (f < x + larga - 12) {
          if (caso.prossimo() < accese) drawRect(Colori.finestra, Offset(f, y), Size(6f, 8f), alpha = 0.35f + caso.prossimo() * 0.5f)
          f += 14
        }
        y += 18
      }
      x += larga + 3
    }
  }
  fila(c.terre[0], 600f, 80f, 230f, 0.22f * c.stelle)
  torre(c)
  nebbia(c, 560f)
  fila(c.terre[1], 650f, 50f, 150f, 0.34f * c.stelle)
  cresta(c.terre[2], 660f, 30f, 0.0045f, 3.2f)
  terra(c)
  casa(c.terre[3])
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

/** Una pagoda con una stanza per piano, un ponte sul laghetto e un acero che perde le foglie. */
private fun DrawScope.giardino(c: Cielo, caso: Caso) {
  cresta(c.terre[0], 570f, 80f, 0.0042f, 5.2f)
  nebbia(c, 540f)
  cresta(c.terre[1], 630f, 44f, 0.0055f, 0.8f)
  terra(c)
  // Il laghetto, con il cielo dentro.
  drawOval(Brush.verticalGradient(listOf(c.aria[2], c.aria[1]), 672f, 716f), Offset(330f, 672f), Size(390f, 40f), alpha = 0.8f)
  ponte(c)
  // La pagoda: ogni piano più stretto di quello sotto.
  for (i in 0 until FINESTRE) {
    val base = TERRA + 6 - i * PIANO
    val muro = 78f - i * 9
    drawRect(c.terre[3], Offset(CASA_X - muro, base - PIANO), Size(muro * 2, PIANO))
    tetto(c.terre[3], base - 56, muro + 62, muro - 8, 32f, piega = 8f)
  }
  val cima = TERRA - FINESTRE * PIANO
  drawRect(c.terre[3], Offset(CASA_X - 2.5f, cima - 62), Size(5f, 70f))
  for (i in 0..3) drawRect(c.terre[3], Offset(CASA_X - 11 + i * 2, cima - 12 - i * 11), Size(22f - i * 4, 4f))
  acero(c, caso)
}

private fun DrawScope.ponte(c: Cielo) {
  fun arco(su: Float) =
    Path().apply {
      moveTo(350f, 686f - su)
      quadraticTo(525f, 584f - su, 700f, 686f - su)
    }
  drawPath(arco(0f), c.tinta, style = Stroke(13f))
  drawPath(arco(34f), c.tinta, style = Stroke(6f))
  for (i in 0..8) {
    val t = i / 8f
    val x = 350 + 350 * t
    val y = 686 - 2 * t * (1 - t) * 102
    drawLine(c.tinta, Offset(x, y), Offset(x, y - 42), 6f)
  }
}

private fun DrawScope.acero(c: Cielo, caso: Caso) {
  val tronco =
    Path().apply {
      moveTo(1236f, 690f)
      quadraticTo(1246f, 560f, 1196f, 470f)
      lineTo(1206f, 466f)
      quadraticTo(1240f, 520f, 1250f, 560f)
      quadraticTo(1262f, 500f, 1290f, 470f)
      lineTo(1296f, 690f)
      close()
    }
  drawPath(tronco, c.terre[3])
  repeat(120) {
    // Più fitto al centro della chioma.
    val x = 1226 + (caso.prossimo() - caso.prossimo()) * 118
    val y = 440 + (caso.prossimo() - caso.prossimo()) * 78 + abs(x - 1226) * 0.25f
    drawCircle(c.tinta, 9 + caso.prossimo() * 15, Offset(x, y), alpha = 0.55f + caso.prossimo() * 0.45f)
  }
  repeat(26) {
    val dove = Offset(1000 + caso.prossimo() * 270, 520 + caso.prossimo() * 190)
    drawOval(c.tinta, dove, Size(8f, 4.5f), alpha = 0.85f)
  }
}

/** Il consumo delle ultime 24 ore come un'onda, da 0 a 1 in [valori]: la barca sta su adesso. */
internal fun DrawScope.marea(valori: List<Float>, m: Mare) {
  val sotto = 640f
  val alta = 270f
  // La storia arriva fino a STORIA; poi si passa al valore di adesso, dove la barca sta in piano.
  val ultimo = valori.lastIndex
  val punti = List(valori.size) { i -> Offset(if (i == ultimo) ADESSO else STORIA * i / (ultimo - 1), valori[i]) } + Offset(LARGA + 10, valori[ultimo])
  val pendenze = pendenze(punti)
  fun onda(quanto: Float, giu: Float, avanti: Float): Path =
    Path().apply {
      fun x(i: Int) = punti[i].x - avanti
      fun y(v: Float) = sotto - alta * quanto * v + giu
      moveTo(x(0), y(punti[0].y))
      for (i in 1..punti.lastIndex) {
        val terzo = (punti[i].x - punti[i - 1].x) / 3
        cubicTo(x(i - 1) + terzo, y(punti[i - 1].y + pendenze[i - 1] * terzo), x(i) - terzo, y(punti[i].y - pendenze[i] * terzo), x(i), y(punti[i].y))
      }
      lineTo(LARGA + 10, y(punti.last().y))
    }
  fun chiusa(linea: Path) =
    Path().apply {
      addPath(linea)
      lineTo(LARGA, ALTA)
      lineTo(0f, ALTA)
      close()
    }
  drawPath(chiusa(onda(0.82f, -26f, 70f)), m.dietro)
  val cima = onda(1f, 0f, 0f)
  val acqua = chiusa(cima)
  drawPath(acqua, m.davanti)
  // Seigaiha: file di archi sfalsate, ognuna copre quella sopra.
  clipPath(acqua) {
    val raggio = 40f
    var riga = 0
    var y = sotto - alta - raggio
    while (y < ALTA + raggio) {
      var x = if (riga % 2 == 0) 0f else raggio
      while (x < LARGA + raggio) {
        val centro = Offset(x, y + raggio)
        drawCircle(m.davanti, raggio, centro)
        for (r in listOf(38f, 27f, 16f, 6f)) drawCircle(m.trama, r, centro, style = Stroke(2.5f))
        x += raggio * 2
      }
      y += raggio / 2
      riga++
    }
    drawRect(Brush.verticalGradient(listOf(m.davanti.copy(alpha = 0f), m.davanti), sotto - 60, ALTA), Offset(0f, sotto - 60), Size(LARGA, ALTA - sotto + 60))
  }
  // Comincia dopo il menu, per non passare sulle sue scritte.
  drawPath(cima, Brush.horizontalGradient(listOf(m.schiuma.copy(alpha = 0f), m.schiuma), 124f, 200f), style = Stroke(5f, cap = StrokeCap.Round))
  barca(m, Offset((ADESSO + LARGA) / 2, sotto - alta * valori[ultimo]))
}

private const val STORIA = 1120f
private const val ADESSO = 1190f

/** Le pendenze di una curva che passa per i [punti] senza gradini e senza superarli (Fritsch-Butland). */
internal fun pendenze(punti: List<Offset>): List<Float> {
  val tratti = punti.zipWithNext { a, b -> (b.y - a.y) / (b.x - a.x) }
  return List(punti.size) { i ->
    val prima = tratti.getOrNull(i - 1) ?: 0f
    val dopo = tratti.getOrNull(i) ?: 0f
    if (prima * dopo <= 0f) 0f else 2 * prima * dopo / (prima + dopo)
  }
}

private fun DrawScope.barca(m: Mare, dove: Offset) {
  val scafo =
    Path().apply {
      moveTo(dove.x - 40, dove.y - 16)
      quadraticTo(dove.x, dove.y + 2, dove.x + 44, dove.y - 22)
      quadraticTo(dove.x + 24, dove.y + 12, dove.x, dove.y + 12)
      quadraticTo(dove.x - 28, dove.y + 10, dove.x - 40, dove.y - 16)
    }
  val vela =
    Path().apply {
      moveTo(dove.x - 2, dove.y - 78)
      quadraticTo(dove.x + 34, dove.y - 50, dove.x + 24, dove.y - 18)
      lineTo(dove.x - 2, dove.y - 14)
      close()
    }
  drawLine(m.barca, dove + Offset(-3f, -82f), dove + Offset(-3f, -6f), 4f, StrokeCap.Round)
  drawPath(vela, m.schiuma)
  drawPath(scafo, m.barca)
  drawPath(scafo, m.schiuma, alpha = 0.6f, style = Stroke(1.5f))
}
