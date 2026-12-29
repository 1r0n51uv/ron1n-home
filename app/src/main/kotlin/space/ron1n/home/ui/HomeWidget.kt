package space.ron1n.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import kotlin.math.roundToInt
import space.ron1n.home.R
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Consumo
import space.ron1n.home.casa.Oggi
import space.ron1n.home.casa.Storico
import space.ron1n.home.casa.Tipo
import space.ron1n.home.casa.adesso
import space.ron1n.home.casa.kWh
import space.ron1n.home.casa.riassunto
import space.ron1n.home.casa.scala
import space.ron1n.home.casa.watt
import space.ron1n.home.nuvio.StatoNuvio

/** Robot, lettori, console, automazioni e Nuvio: quello che c'è, nell'ordine della pagina Casa. */
@Composable
fun AltriWidget(casa: Casa, comandi: Comandi, immagine: suspend (String) -> ByteArray?, nuvio: StatoNuvio?, onNuvio: () -> Unit) {
  for (l in casa.lettori) WidgetLettore(l, comandi, immagine)
  casa.console?.takeIf { it.gioco != null }?.let { WidgetConsole(it, immagine) }
  casa.pc?.takeIf { it.inGioco }?.let { WidgetPc(it, immagine) }
  for (r in casa.dispositivi.filter { it.tipo == Tipo.ROBOT }) WidgetRobot(r, comandi)
  if (casa.automazioni.isNotEmpty()) WidgetAutomazioni(casa.automazioni, casa.sole, comandi)
  if (nuvio != null) WidgetNuvio(nuvio, immagine, onNuvio)
  casa.console?.takeIf { it.gioco == null }?.let { WidgetConsole(it, immagine) }
  casa.pc?.takeIf { !it.inGioco }?.let { WidgetPc(it, immagine) }
  casa.ron1nos?.let { WidgetRon1nos(it) }
}

// Marea

private const val MEZZORE = 48
private const val MEZZORA_MS = 30 * 60_000L

/** Sotto questa altezza il mare sembrerebbe vuoto. */
private const val CALMA = 0.05f

/**
 * La potenza di tutte le prese nelle ultime 24 ore, una media ogni mezz'ora e
 * per ultimo il valore di adesso, da [CALMA] a 1 rispetto al massimo.
 */
internal fun onde(storico: Collection<Storico>, watt: Double, adesso: Instant): List<Float> {
  val fine = adesso.toEpochMilli()
  val somme = DoubleArray(MEZZORE + 1)
  for (s in storico) {
    s.watt
      .groupBy { MEZZORE - 1 - Math.floorDiv(fine - it.inizio, MEZZORA_MS).toInt() }
      .forEach { (i, punti) -> if (i in 0 until MEZZORE) somme[i] += punti.map { it.valore }.average() }
  }
  somme[MEZZORE] = watt
  val massimo = maxOf(somme.max(), 10.0)
  return somme.map { (it / massimo).toFloat().coerceIn(CALMA, 1f) }
}

/** Il consumo della casa come mare: l'onda sono le ultime 24 ore, la barca è adesso. */
@Composable
internal fun BoxScope.HomeMarea(casa: Casa, comandi: Comandi, oggi: Oggi?, raccolta: Raccolta, onConsumi: () -> Unit) {
  val ora = adesso()
  val mare = Colori.tema.mare
  val totale = casa.consumi.sumOf { it.watt ?: 0.0 }
  // Al minuto e non a ogni nuovo valore: il disegno costa.
  val valori = remember(ora, raccolta.dati) { onde(raccolta.dati?.values.orEmpty(), totale, ora.toInstant()) }
  Dipinto(valori, mare) { marea(valori, mare) }
  Column(Modifier.padding(start = DOPO_IL_MENU, top = 36.dp).toccabile(24.dp, "Consumi", onClick = onConsumi), Arrangement.spacedBy(2.dp)) {
    BasicText("Consumo adesso", style = testo(22.sp, Colori.tenue))
    BasicText(if (casa.consumi.isEmpty()) "Nessuna presa misura" else watt(totale), style = numeri(if (casa.consumi.isEmpty()) 40.sp else 120.sp).copy(letterSpacing = (-3).sp), maxLines = 1)
    val sotto = oggi?.let { "Oggi ${kWh(it.kWh)}" } ?: raccolta.problema
    BasicText(listOfNotNull(sotto, casa.riassunto()).joinToString(" · "), style = testo(20.sp))
  }
  Column(Modifier.align(Alignment.TopEnd).padding(end = 32.dp, top = 28.dp), Arrangement.spacedBy(6.dp), Alignment.End) {
    BasicText(oraAdesso(), style = numeri(76.sp), maxLines = 1)
    BasicText(ora.perEsteso(), style = testo(20.sp))
    if (casa.meteo != null) RigaMeteo(casa.meteo, Colori.tenue)
    Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(14.dp)) {
      for (s in casa.scene.take(3)) {
        Box(Modifier.toccabile(32.dp, s.nome) { comandi.avvia(s, casa) }.size(64.dp).semantics { contentDescription = s.nome }, Alignment.Center) {
          Icona(iconaScena(s.nome), Colori.scena(s.nome), Colori.suPieno, 64.dp)
          if (comandi.inCorso(s.id)) Caricamento(Colori.suPieno, Modifier.matchParentSize())
        }
      }
    }
  }
  Row(Modifier.align(Alignment.BottomStart).padding(start = DOPO_IL_MENU - 20.dp, end = 24.dp, bottom = 24.dp).fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
    val robot = casa.dispositivi.firstOrNull { it.tipo == Tipo.ROBOT }
    val prime = casa.consumi.sortedByDescending { it.watt ?: -1.0 }.take(if (robot == null) 4 else 3)
    for (c in prime) PresaInMare(c, totale, Modifier.weight(1f), onConsumi)
    if (robot != null) Box(Modifier.weight(1.4f).clip(RoundedCornerShape(28.dp)).background(Colori.sopra)) { WidgetRobot(robot, comandi, Modifier.height(116.dp)) }
  }
}

/** Quanto pesa una presa sul consumo di adesso. */
@Composable
private fun PresaInMare(c: Consumo, totale: Double, modifier: Modifier, onClick: () -> Unit) {
  Column(
    modifier.toccabile(28.dp, c.nome, onClick = onClick).vetro(28.dp, Colori.sopra).height(116.dp).padding(horizontal = 18.dp, vertical = 14.dp),
    Arrangement.SpaceBetween,
  ) {
    BasicText(c.nome, style = testo(17.sp, Colori.tenue, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
    BasicText(c.watt?.let(::watt) ?: "Non risponde", style = if (c.watt != null) numeri(28.sp) else testo(18.sp, Colori.rossoTesto), maxLines = 1)
    Avanzamento(if (totale > 0) ((c.watt ?: 0.0) / totale * 100).roundToInt() else 0)
  }
}

// Bentō

/** Le caselle di un bentō: l'ora sulla lacca, i consumi in grande e a destra i widget di quello che c'è. */
@Composable
internal fun HomeBento(
  casa: Casa,
  comandi: Comandi,
  oggi: Oggi?,
  problema: String?,
  onConsumi: () -> Unit,
  altri: @Composable () -> Unit,
  installa: (() -> Unit)?,
) {
  Row(Modifier.fillMaxSize().padding(start = 144.dp, top = 24.dp, end = 24.dp, bottom = 24.dp), Arrangement.spacedBy(16.dp)) {
    Column(Modifier.width(312.dp).fillMaxHeight(), Arrangement.spacedBy(16.dp)) {
      OraLacca(Modifier.weight(1f))
      WidgetMeteo(casa.meteo)
      if (casa.scene.isNotEmpty()) WidgetScene(casa.scene.take(3), { comandi.avvia(it, casa) }, { comandi.inCorso(it.id) })
    }
    Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(16.dp)) {
      if (casa.consumi.isNotEmpty()) ConsumiBento(casa.consumi, oggi, problema, onConsumi)
      Scheda(Modifier.weight(1f), scorre = true) {
        val accesi = casa.adesso()
        Titolo("Acceso adesso", "Tutto spento".takeIf { accesi.isEmpty() })
        Griglia(accesi, 2) { RiquadroDispositivo(it, comandi, null, Modifier.weight(1f).height(92.dp), conStanza = true) }
        // Anche quelli spenti, per accenderli da qui.
        val spenti = casa.dispositivi.filter { it.tipo != Tipo.ROBOT && it !in accesi }
        if (spenti.isNotEmpty()) Titolo("Spento")
        Griglia(spenti, 2) { RiquadroDispositivo(it, comandi, null, Modifier.weight(1f).height(92.dp), conStanza = true) }
      }
    }
    Column(Modifier.width(320.dp).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp)) {
      if (installa != null) Pulsante("Aggiorna l'app", installa, Modifier.fillMaxWidth())
      altri()
    }
  }
}

/** L'ora su fondo pieno, con un sole che esce dal bordo. */
@Composable
private fun OraLacca(modifier: Modifier) {
  Column(
    modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(28.dp))
      .background(Colori.lacca)
      .drawBehind { drawCircle(Colori.suLacca, size.width * 0.42f, Offset(size.width * 0.86f, size.height * 0.1f), alpha = 0.16f) }
      .padding(22.dp),
    Arrangement.Bottom,
  ) {
    BasicText(oraAdesso(), style = numeri(84.sp).copy(color = Colori.suLacca, letterSpacing = (-3).sp), maxLines = 1)
    BasicText(adesso().perEsteso(), style = testo(20.sp, Colori.suLacca, FontWeight.SemiBold), maxLines = 1)
  }
}

@Composable
private fun ConsumiBento(consumi: List<Consumo>, oggi: Oggi?, problema: String?, onApri: () -> Unit) {
  Scheda(Modifier.toccabile(28.dp, "Consumi", onClick = onApri).height(292.dp)) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
      Image(painterResource(R.drawable.ic_consumi), null, Modifier.size(22.dp), colorFilter = ColorFilter.tint(Colori.barraScelta))
      BasicText("Consumi", Modifier.weight(1f), style = testo(18.sp, peso = FontWeight.SemiBold))
      BasicText(oggi?.let { "Oggi ${kWh(it.kWh)}" } ?: problema ?: "Carico i dati", style = testo(17.sp, if (oggi == null && problema != null) Colori.rossoTesto else Colori.tenue))
    }
    BasicText(watt(consumi.sumOf { it.watt ?: 0.0 }), style = numeri(52.sp), maxLines = 1)
    if (oggi != null) {
      Barre(
        oggi.ore,
        scala(oggi.ore.max(), 0.01),
        oggi.ore.lastIndex,
        Modifier.fillMaxWidth().weight(1f).semantics { contentDescription = "Energia delle ultime ${oggi.ore.size} ore" },
      )
    }
    BasicText(
      consumi.sortedByDescending { it.watt ?: -1.0 }.take(3).joinToString(" · ") { "${it.nome} ${it.watt?.let(::watt) ?: "non risponde"}" },
      style = testo(16.sp, Colori.tenue),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
