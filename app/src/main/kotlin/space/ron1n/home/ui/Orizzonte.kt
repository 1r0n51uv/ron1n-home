package space.ron1n.home.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.sin
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Riepilogo
import space.ron1n.home.casa.Sole
import space.ron1n.home.casa.riassunto
import space.ron1n.home.casa.riepiloghi
import space.ron1n.home.eGiorno

/** Chi c'è in cielo e quanta strada ha fatto, da 0 (sorge) a 1 (tramonta). */
internal data class Astro(val sole: Boolean, val strada: Float)

/** Home Assistant dà la prossima alba e il prossimo tramonto: quelli passati sono di un giorno prima. */
internal fun astro(adesso: ZonedDateTime, sole: Sole?): Astro {
  val su = eGiorno(sole?.su, adesso.toLocalTime())
  fun oggi(ora: Int) = adesso.with(LocalTime.of(ora, 0)).toInstant()
  fun dopo(i: Instant): Instant = if (i > adesso.toInstant()) i else i.plus(Duration.ofDays(1))
  val alba = sole?.alba ?: dopo(oggi(7))
  val tramonto = sole?.tramonto ?: dopo(oggi(19))
  val (da, a) = if (su) alba.minus(Duration.ofDays(1)) to tramonto else tramonto.minus(Duration.ofDays(1)) to alba
  val tutta = Duration.between(da, a).toMillis().coerceAtLeast(1)
  return Astro(su, (Duration.between(da, adesso.toInstant()).toMillis() / tutta.toFloat()).coerceIn(0f, 1f))
}

private const val CASA_X = 960f
private const val TERRA = 664f

/** Le finestre della casa: quattro sotto e una sopra. */
private val FINESTRE =
  listOf(-170f, -82f, 10f, 98f).map { Rect(Offset(CASA_X + it, TERRA - 64), Size(72f, 54f)) } + Rect(Offset(CASA_X - 36, TERRA - 180), Size(72f, 30f))

/** A ogni finestra la sua stanza: se le stanze sono poche ne prendono più d'una, se sono troppe le ultime restano fuori. */
internal fun <T> finestre(stanze: List<T>, quante: Int = FINESTRE.size): List<T?> =
  List(quante) { if (stanze.isEmpty()) null else if (stanze.size >= quante) stanze[it] else stanze[it * stanze.size / quante] }

/** Un paesaggio che segue il sole vero; le finestre sono le stanze, accese o spente. */
@Composable
internal fun BoxScope.HomeOrizzonte(casa: Casa, comandi: Comandi, onStanza: (String) -> Unit) {
  val ora = adesso()
  val tema = Colori.tema
  val astro = astro(ora, casa.sole)
  val stanze = finestre(casa.riepiloghi())
  val accese = stanze.map { it?.acceso != null }
  val tempo = casa.meteo?.condizione
  Dipinto(astro, tema, accese, tempo) { paesaggio(if (astro.sole) tema.giorno else tema.notte, astro, accese, tempo) }
  for ((f, stanza) in FINESTRE.zip(stanze)) if (stanza != null) Finestra(f, stanza, onStanza)
  Column(Modifier.padding(start = DOPO_IL_MENU, top = 28.dp), Arrangement.spacedBy(8.dp)) {
    BasicText(oraAdesso(), style = numeri(148.sp).copy(letterSpacing = (-5).sp), maxLines = 1)
    BasicText(ora.perEsteso(), style = testo(26.sp, peso = FontWeight.SemiBold))
    RigaMeteo(casa.meteo, Colori.tenue, aggiunta = casa.riassunto())
  }
  PilloleScene(casa, comandi, Modifier.align(Alignment.BottomStart).padding(start = DOPO_IL_MENU, bottom = 28.dp))
}

/** Il posto da toccare sopra una finestra, un po' più grande del disegno. */
@Composable
private fun Finestra(f: Rect, stanza: Riepilogo, onStanza: (String) -> Unit) {
  Box(
    Modifier.offset((f.left - 6).dp, (f.center.y - 38).dp)
      .toccabile(16.dp, stanza.nome) { onStanza(stanza.nome) }
      .size(84.dp, 76.dp)
      .semantics { contentDescription = "${stanza.nome}, ${stanza.testo}" },
  )
}

private fun DrawScope.paesaggio(p: Paesaggio, astro: Astro, accese: List<Boolean>, tempo: String?) {
  val tutto = Size(LARGA, ALTA)
  val caso = Caso()
  drawRect(Brush.verticalGradient(p.cielo, 0f, 620f), size = tutto)
  if (p.stelle) repeat(110) { drawCircle(Colori.filo, caso.prossimo() * 1.3f + 0.4f, Offset(caso.prossimo() * LARGA, caso.prossimo() * 420), alpha = caso.prossimo() * 0.7f + 0.1f) }

  // Sorge dietro il monte e tramonta a destra, senza passare sull'ora.
  val centro = Offset(640 + astro.strada * 580, 430 - sin(astro.strada * PI.toFloat()) * 270)
  drawRect(Brush.radialGradient(0.18f to p.alone, 1f to p.alone.copy(alpha = 0f), center = centro, radius = 320f), size = tutto)
  if (astro.sole) {
    drawCircle(p.astro, 88f, centro)
  } else {
    // Una falce: il disco meno un altro disco spostato.
    val disco = Path().apply { addOval(Rect(centro, 52f)) }
    val ombra = Path().apply { addOval(Rect(centro + Offset(22f, -12f), 48f)) }
    drawPath(Path.combine(PathOperation.Difference, disco, ombra), p.astro)
  }
  if (tempo in NUVOLOSI) nuvole(p, caso)

  monte(p)
  cresta(p.monti[1], 590f, 60f, 0.006f, 1f)
  cresta(p.monti[2], 650f, 50f, 0.0045f, 3.2f)
  val terra =
    Path().apply {
      moveTo(0f, ALTA)
      lineTo(0f, 690f)
      cubicTo(300f, 640f, 560f, 672f, 800f, 660f)
      cubicTo(1000f, 650f, 1150f, 640f, LARGA, 668f)
      lineTo(LARGA, ALTA)
      close()
    }
  drawPath(terra, p.monti[3])
  casa(p.monti[3])
  FINESTRE.zip(accese).forEach { (f, accesa) -> finestra(f, accesa, p) }

  when (tempo) {
    "rainy",
    "pouring",
    "lightning-rainy" ->
      repeat(if (tempo == "rainy") 120 else 240) {
        val da = Offset(caso.prossimo() * LARGA, caso.prossimo() * ALTA)
        drawLine(Colori.filo, da, da + Offset(-6f, 22f), 1.5f, StrokeCap.Round, alpha = 0.28f)
      }
    "snowy",
    "snowy-rainy",
    "hail" -> repeat(150) { drawCircle(Colori.filo, caso.prossimo() * 2.4f + 1.2f, Offset(caso.prossimo() * LARGA, caso.prossimo() * ALTA), alpha = 0.7f) }
  }
}

private val NUVOLOSI = setOf("cloudy", "partlycloudy", "rainy", "pouring", "lightning", "lightning-rainy", "snowy", "snowy-rainy", "hail", "windy-variant")

private fun DrawScope.nuvole(p: Paesaggio, caso: Caso) {
  for (x in listOf(700f, 930f, 1130f)) {
    val y = 120 + caso.prossimo() * 170
    val nuvola =
      Path().apply {
        addOval(Rect(Offset(x, y), 26f))
        addOval(Rect(Offset(x + 38, y - 16), 36f))
        addOval(Rect(Offset(x + 80, y - 2), 28f))
        addRect(Rect(x, y, x + 80, y + 26))
      }
    drawPath(nuvola, p.neve, alpha = if (p.stelle) 0.16f else 0.5f)
  }
}

/** Il Fuji, con la neve in cima. */
private fun DrawScope.monte(p: Paesaggio) {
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
  drawPath(monte, p.monti[0])
  val neve =
    Path().apply {
      moveTo(500f, 300f)
      lineTo(660f, 300f)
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
  clipPath(monte) { drawPath(neve, p.neve) }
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

private fun DrawScope.casa(colore: Color) {
  /** Un piano con il suo tetto: mezza larghezza dei muri, della gronda e del colmo. */
  fun piano(base: Float, muro: Float, altoMuro: Float, gronda: Float, colmo: Float, altoTetto: Float) {
    drawRect(colore, Offset(CASA_X - muro, base - altoMuro), Size(muro * 2, altoMuro + 6))
    val sotto = base - altoMuro + 8
    val tetto =
      Path().apply {
        moveTo(CASA_X - gronda, sotto)
        quadraticTo(CASA_X - (gronda + colmo) / 2 + 5, sotto - 16, CASA_X - colmo, sotto - altoTetto)
        lineTo(CASA_X + colmo, sotto - altoTetto)
        quadraticTo(CASA_X + (gronda + colmo) / 2 - 5, sotto - 16, CASA_X + gronda, sotto)
        close()
      }
    drawPath(tetto, colore)
  }
  piano(TERRA, muro = 190f, altoMuro = 84f, gronda = 250f, colmo = 140f, altoTetto = 74f)
  piano(TERRA - 146, muro = 100f, altoMuro = 44f, gronda = 140f, colmo = 60f, altoTetto = 50f)
}

private fun DrawScope.finestra(f: Rect, accesa: Boolean, p: Paesaggio) {
  if (accesa) {
    val luce = Colori.finestra
    drawCircle(Brush.radialGradient(listOf(luce.copy(alpha = 0.55f), luce.copy(alpha = 0f)), f.center, 90f), 90f, f.center)
  }
  drawRect(if (accesa) Colori.finestra else p.finestra, f.topLeft, f.size)
  for (i in 1..3) (f.left + f.width * i / 4).let { drawLine(p.monti[3], Offset(it, f.top), Offset(it, f.bottom), 2.5f) }
  drawLine(p.monti[3], f.centerLeft, f.centerRight, 2.5f)
}
