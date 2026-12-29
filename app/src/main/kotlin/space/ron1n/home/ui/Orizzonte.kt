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
internal data class Astro(val sole: Boolean, val strada: Float) {
  /** Da 0 a 1 il giorno, da 1 a 2 la notte. */
  val quando
    get() = if (sole) strada else 1 + strada
}

/** Vetro chiaro è sempre di giorno e Vetro scuro sempre di notte, anche quando fuori non lo è: i testi si devono leggere. */
internal fun Tavolozza.vede(astro: Astro): Astro =
  when {
    cieli.none { it.first > 1f } -> astro.copy(sole = true)
    cieli.none { it.first < 1f } -> astro.copy(sole = false)
    else -> astro
  }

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

/** A ogni finestra la sua stanza: se le stanze sono poche ne prendono più d'una, se sono troppe le ultime restano fuori. */
internal fun <T> finestre(stanze: List<T>, quante: Int = FINESTRE): List<T?> =
  List(quante) { if (stanze.isEmpty()) null else if (stanze.size >= quante) stanze[it] else stanze[it * stanze.size / quante] }

/** Un paesaggio che segue il sole vero e cambia ogni minuto; le finestre sono le stanze, accese o spente. */
@Composable
internal fun BoxScope.HomeOrizzonte(casa: Casa, comandi: Comandi, onStanza: (String) -> Unit) {
  val ora = adesso()
  val tema = Colori.tema
  val astro = tema.vede(astro(ora, casa.sole))
  val scenario = scenario(ora, astro)
  val stanze = finestre(casa.riepiloghi())
  val accese = stanze.map { it?.acceso != null }
  val tempo = casa.meteo?.condizione
  Dipinto(scenario, astro, tema, accese, tempo) { paesaggio(scenario, tema.cieli.cielo(astro.quando), astro, accese, tempo) }
  for ((f, stanza) in scenario.finestre.zip(stanze)) if (stanza != null) Finestra(f, stanza, onStanza)
  Column(Modifier.padding(start = DOPO_IL_MENU, top = 28.dp), Arrangement.spacedBy(8.dp)) {
    BasicText(oraAdesso(), style = numeri(148.sp).copy(letterSpacing = (-5).sp), maxLines = 1)
    BasicText(ora.perEsteso(), style = testo(26.sp, peso = FontWeight.SemiBold))
    if (casa.meteo != null) RigaMeteo(casa.meteo, Colori.testo)
    BasicText(casa.riassunto(), style = testo(20.sp))
  }
  PilloleScene(casa, comandi, Modifier.align(Alignment.BottomStart).padding(start = DOPO_IL_MENU, bottom = 28.dp))
}

/** Il posto da toccare sopra una finestra, un po' più grande del disegno. */
@Composable
private fun Finestra(f: Rect, stanza: Riepilogo, onStanza: (String) -> Unit) {
  Box(
    Modifier.offset((f.center.x - 42).dp, (f.center.y - 38).dp)
      .toccabile(16.dp, stanza.nome) { onStanza(stanza.nome) }
      .size(84.dp, 76.dp)
      .semantics { contentDescription = "${stanza.nome}, ${stanza.testo}" },
  )
}
