package space.ron1n.home.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.Tipo
import space.ron1n.home.casa.attesa
import space.ron1n.home.casa.descrizione
import space.ron1n.home.casa.problema

private const val NOME = 14
private const val STANZA = 9
private const val STATO = 12
private const val DATA = 17
private val PASSO = 29.dp
private val TRA_COLONNE = 16.dp
private val BREVE: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMMM", Locale.ITALIAN)

internal fun ZonedDateTime.inPalette() = format(BREVE).uppercase(Locale.ITALIAN)

/** Lo stato in al massimo dodici lettere, quante ne stanno sulle palette. */
internal fun Dispositivo.inPalette(): String =
  when {
    problema -> "Non risponde"
    tipo == Tipo.ROBOT && stato == "returning" -> "Rientra"
    tipo == Tipo.ROBOT && stato == "error" -> "Problema"
    tipo == Tipo.ROBOT -> copy(stanza = null, percento = null, fermoDa = null).descrizione()
    stato == "playing" -> "In onda"
    acceso && percento != null -> "$percento%"
    acceso && watt != null -> "$watt W"
    acceso -> "Accesa"
    else -> "Spenta"
  }.uppercase(Locale.ITALIAN)

/** I dispositivi come le partenze in stazione: si tocca la riga, e le palette girano quando la casa risponde. */
@Composable
internal fun BoxScope.HomeTabellone(casa: Casa, comandi: Comandi, onRegola: (Dispositivo) -> Unit, ferma: Boolean) {
  val palette = Colori.tema.palette
  Column(Modifier.fillMaxSize().padding(start = DOPO_IL_MENU, end = 26.dp, top = 36.dp, bottom = 28.dp), Arrangement.spacedBy(12.dp)) {
    val ora = oraAdesso()
    Row(Modifier.fillMaxWidth().height(124.dp), Arrangement.SpaceBetween) {
      Row(Modifier.semantics(true) { contentDescription = "Sono le $ora" }, Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        RigaPalette(ora.take(2), 2, palette.testo, ferma, 92.dp, 84.dp, 124.dp)
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) { repeat(2) { Box(Modifier.size(10.dp).background(Colori.testo)) } }
        RigaPalette(ora.takeLast(2), 2, palette.testo, ferma, 92.dp, 84.dp, 124.dp)
      }
      Column(Modifier.align(Alignment.CenterVertically), Arrangement.spacedBy(16.dp)) {
        RigaPalette(adesso().inPalette(), DATA, palette.testo, ferma)
        RigaPalette(casa.meteo?.inBreve()?.replace(" · ", " ")?.uppercase(Locale.ITALIAN).orEmpty(), DATA, palette.testo, ferma)
      }
    }
    Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(TRA_COLONNE)) {
      for ((nome, quante) in listOf("Dispositivo" to NOME, "Stanza" to STANZA, "Stato" to STATO)) {
        BasicText(nome, Modifier.width(PASSO * quante), style = testo(16.sp, Colori.tenue, FontWeight.SemiBold))
      }
    }
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
      if (casa.dispositivi.isEmpty()) RigaPalette("NESSUN DISPOSITIVO", NOME + STANZA, palette.tenue, ferma)
      for (d in casa.dispositivi) {
        key(d.id) {
          val stato = comandi.attesa(d)?.uppercase(Locale.ITALIAN)?.take(STATO) ?: d.inPalette()
          Row(
            Modifier.toccabile(10.dp, d.nome, onLungo = { onRegola(d) }.takeIf { d.regola != null && d.raggiungibile }) { comandi.tocca(d) }
              .semantics(true) { contentDescription = listOfNotNull(d.nome, d.stanza, stato.lowercase()).joinToString(", ") }
              .padding(vertical = 1.dp),
            Arrangement.spacedBy(TRA_COLONNE),
            Alignment.CenterVertically,
          ) {
            RigaPalette(d.nome.uppercase(Locale.ITALIAN), NOME, palette.testo, ferma)
            RigaPalette(d.stanza.orEmpty().uppercase(Locale.ITALIAN), STANZA, palette.tenue, ferma)
            RigaPalette(stato, STATO, if (d.acceso) palette.acceso else if (d.problema) Colori.rossoTesto else palette.tenue, ferma)
            Box(Modifier.size(14.dp).clip(CircleShape).background(if (d.acceso || d.problema) Colori.rosso else Colori.vetroForte))
          }
        }
      }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) {
      for (s in casa.scene.take(4)) PillolaScena(s, casa, comandi, Colori.vetro, Colori.testo, Modifier.weight(1f))
    }
  }
}

private const val GIRO_MS = 900
private const val SCATTI = 4
private const val LETTERE = "ABCDEFGHILMNOPRSTUVZ0123456789"

/** Cosa si vede su una paletta mentre la riga gira: la lettera e quanto è aperta, da 0 a 1. */
internal fun paletta(da: Char, a: Char, i: Int, quante: Int, giro: Float): Pair<Char, Float> {
  if (da == a || giro >= 1f) return a to 1f
  // Partono una dopo l'altra, da sinistra.
  val p = (giro * (quante + 8) - i) / 8
  if (p <= 0f) return da to 1f
  if (p >= 1f) return a to 1f
  val scatto = (p * SCATTI).toInt()
  val lettera = if (scatto == SCATTI - 1) a else LETTERE[(i * 7 + scatto * 11 + a.code) % LETTERE.length]
  return lettera to abs(cos(PI * (p * SCATTI - scatto))).toFloat()
}

/** Una riga di [quante] palette: quando [testo] cambia, girano solo quelle diverse. */
@Composable
private fun RigaPalette(testo: String, quante: Int, colore: Color, ferma: Boolean, corpo: Dp = 27.dp, larga: Dp = 26.dp, alta: Dp = 46.dp) {
  val nuovo = testo.take(quante).padEnd(quante)
  var prima by remember { mutableStateOf(if (ferma) nuovo else " ".repeat(quante)) }
  var ora by remember { mutableStateOf(prima) }
  val giro = remember { Animatable(1f) }
  LaunchedEffect(nuovo) {
    if (nuovo == ora) return@LaunchedEffect
    giro.snapTo(0f)
    prima = ora
    ora = nuovo
    if (!ferma) giro.animateTo(1f, tween(GIRO_MS, easing = LinearEasing)) else giro.snapTo(1f)
  }
  val misura = rememberTextMeasurer(cacheSize = 48)
  val passo = if (larga == 26.dp) PASSO else larga + 8.dp
  Canvas(Modifier.size(passo * quante, alta)) {
    val foglio = Size(larga.toPx(), alta.toPx())
    for (i in 0 until quante) {
      val (lettera, aperta) = paletta(prima[i], ora[i], i, quante, giro.value)
      foglietto(lettera, aperta, Offset(passo.toPx() * i, 0f), foglio, colore, corpo.toPx(), misura)
    }
  }
}

private fun DrawScope.foglietto(lettera: Char, aperta: Float, dove: Offset, foglio: Size, colore: Color, corpo: Float, misura: TextMeasurer) {
  val p = Colori.tema.palette
  val centro = dove + Offset(foglio.width / 2, foglio.height / 2)
  drawRoundRect(Brush.verticalGradient(0f to p.basso, 0.49f to p.alto, 0.51f to p.basso, 1f to p.alto, endY = foglio.height), dove, foglio, CornerRadius(foglio.width * 0.14f))
  if (lettera != ' ') {
    val disegno = misura.measure(lettera.toString(), numeri(corpo.toSp()).copy(fontFamily = Caratteri.palette))
    scale(1f, aperta, centro) { drawText(disegno, colore, centro - Offset(disegno.size.width / 2f, disegno.size.height / 2f)) }
  }
  drawRect(p.piega, Offset(dove.x, centro.y - 1), Size(foglio.width, 2.dp.toPx().coerceAtMost(2f)))
}
