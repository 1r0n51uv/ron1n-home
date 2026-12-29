package space.ron1n.home.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import space.ron1n.home.Home
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Sole
import space.ron1n.home.casa.adesso
import space.ron1n.home.casa.oggi
import space.ron1n.home.casa.riassunto
import space.ron1n.home.casa.riepiloghi
import space.ron1n.home.eGiorno

/** Chi c'è in cielo e quanta strada ha fatto, da 0 (sorge) a 1 (tramonta). */
internal data class Astro(val sole: Boolean, val strada: Float) {
  /** Da 0 a 1 il giorno, da 1 a 2 la notte. */
  val quando
    get() = if (sole) strada else 1 + strada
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
internal fun <T> finestre(stanze: List<T>, quante: Int): List<T?> =
  List(quante) { if (stanze.isEmpty()) null else if (stanze.size >= quante) stanze[it] else stanze[it * stanze.size / quante] }

private const val FOTOGRAMMA_NS = 30_000_000L
private const val SFUMA_MS = 1500

/** Un paesaggio che gira: [t] parte ogni volta da un punto diverso, così non succedono sempre le stesse cose. */
private class InScena(val allestito: Allestito, private val da: Float) {
  var t by mutableFloatStateOf(da)
    private set

  private var inizio = 0L

  fun avanza(adesso: Long) {
    if (inizio == 0L) inizio = adesso
    t = da + (adesso - inizio) / 1e9f
  }
}

/**
 * Il salvaschermo (HOME-017): paesaggi animati che seguono il sole e il tempo
 * veri e cambiano ogni minuto. Le finestre accese sono le stanze. Le parti
 * ferme si preparano fuori dal filo della schermata; quelle che si muovono si
 * ridisegnano trenta volte al secondo.
 */
@Composable
internal fun Salvaschermo(casa: Casa, avviso: String?) {
  val ora = adesso()
  val tema = Colori.tema
  val astro = astro(ora, casa.sole)
  val scelto = paesaggio(ora, astro)
  val accese = finestre(casa.riepiloghi(), scelto.finestre.size).map { it?.acceso != null }
  val tempo = casa.meteo?.condizione
  var misura by remember { mutableStateOf(IntSize.Zero) }
  var prima by remember { mutableStateOf<InScena?>(null) }
  var inScena by remember { mutableStateOf<InScena?>(null) }
  val velo = remember { Animatable(1f) }

  LaunchedEffect(scelto, tema, accese, tempo, misura) {
    if (misura.width == 0 || misura.height == 0) return@LaunchedEffect
    val pronto = withContext(Dispatchers.Default) { scelto.allestisci(Momento(tema, astro, tempo, accese), misura).apply { tutti.forEach { it.prepareToDraw() } } }
    val stesso = inScena?.takeIf { it.allestito.paesaggio === scelto }
    velo.snapTo(0f)
    prima = inScena
    // Se è cambiata solo una luce il paesaggio continua da dov'era.
    inScena = InScena(pronto, stesso?.t ?: (sorte(ora.dayOfYear * 1440 + ora.hour * 60 + ora.minute) * 600))
    velo.animateTo(1f, tween(SFUMA_MS))
    prima = null
  }
  LaunchedEffect(Unit) {
    var ultimo = 0L
    while (true) {
      withFrameNanos { adesso ->
        if (adesso - ultimo < FOTOGRAMMA_NS) return@withFrameNanos
        ultimo = adesso
        prima?.avanza(adesso)
        inScena?.avanza(adesso)
      }
    }
  }

  Box(Modifier.fillMaxSize().background(tema.cieli.cielo(astro.quando).terre.last()).onSizeChanged { misura = it }) {
    prima?.let { Quadro(it) { 1f } }
    inScena?.let { Quadro(it) { velo.value } }
    val colore = if (scelto.scuro || tema.cieli.cielo(astro.quando).aria[0].luminance() < 0.3f) Colori.suScuro else VETRO_CHIARO.testo
    Column(Modifier.padding(start = 56.dp, top = 32.dp), Arrangement.spacedBy(8.dp)) {
      BasicText(oraAdesso(), style = numeri(148.sp).copy(color = colore, letterSpacing = (-5).sp), maxLines = 1)
      BasicText(ora.perEsteso(), style = testo(26.sp, colore, FontWeight.SemiBold))
      if (casa.meteo != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
          Image(painterResource(icona(casa.meteo)), null, Modifier.size(24.dp), colorFilter = ColorFilter.tint(colore))
          BasicText(casa.meteo.inBreve(), style = testo(20.sp, colore))
        }
      }
      BasicText(avviso ?: casa.riassunto(), style = testo(20.sp, colore))
    }
  }
}

@Composable
private fun Quadro(q: InScena, velo: () -> Float) =
  Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = velo() }) { fotogramma(q.allestito, q.t) }
