package space.ron1n.home.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay
import space.ron1n.home.casa.Consumo
import space.ron1n.home.casa.ErroreCasa
import space.ron1n.home.casa.Giorno
import space.ron1n.home.casa.Punto
import space.ron1n.home.casa.Storico
import space.ron1n.home.casa.kWh
import space.ron1n.home.casa.scala
import space.ron1n.home.casa.watt

private const val OGNI_MS = 5 * 60_000L
private const val PUNTI_IN_UN_ORA = 12
private const val UN_GIORNO_MS = 24 * 60 * 60_000L
private val ORA = DateTimeFormatter.ofPattern("HH:mm")
private val GIORNO = DateTimeFormatter.ofPattern("EEE", Locale.ITALIAN)

/** Lo storico di ogni presa, null finché non è arrivato, e l'ultimo problema. */
data class Raccolta(val dati: Map<String, Storico>? = null, val problema: String? = null)

/** Lo rilegge ogni 5 minuti, una volta sola per la pagina Consumi e per i widget. */
@Composable
fun rememberRaccolta(consumi: List<Consumo>, collegato: Boolean, storico: suspend (List<Consumo>) -> Map<String, Storico>): Raccolta {
  var raccolta by remember { mutableStateOf(Raccolta()) }
  // Solo quando cambiano le prese, non a ogni nuovo valore.
  LaunchedEffect(consumi.map { it.potenza to it.energia }, collegato) {
    while (collegato && consumi.isNotEmpty()) {
      raccolta =
        try {
          Raccolta(storico(consumi))
        } catch (e: ErroreCasa) {
          raccolta.copy(problema = e.message)
        }
      delay(OGNI_MS)
    }
  }
  return raccolta
}

/** Quanto consuma ogni presa che misura: potenza nelle ultime 24 ore o energia degli ultimi 7 giorni. */
@Composable
fun PaginaConsumi(consumi: List<Consumo>, raccolta: Raccolta) {
  if (consumi.isEmpty()) {
    BasicText("Nessuna presa misura i consumi", style = testo(20.sp, Colori.tenue))
    return
  }
  var perGiorno by remember { mutableStateOf(false) }
  val (dati, problema) = raccolta

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp)) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
      Scelta("24 ore", !perGiorno) { perGiorno = false }
      Scelta("7 giorni", perGiorno) { perGiorno = true }
      if (problema != null) BasicText(problema, style = testo(17.sp, Colori.rossoTesto))
    }
    Griglia(consumi, 2) { c ->
      Scheda(Modifier.weight(1f)) {
        val s = dati?.get(c.potenza) ?: Storico()
        if (perGiorno) Settimana(c, s.giorni) else Giornata(c, s.watt, caricato = dati != null)
      }
    }
  }
}

@Composable
private fun Giornata(c: Consumo, storico: List<Punto>, caricato: Boolean) {
  var dito by remember { mutableStateOf<Float?>(null) }
  val fine = remember(storico, c.watt) { System.currentTimeMillis() }
  val inizio = fine - UN_GIORNO_MS
  // Le medie arrivano ogni 5 minuti: l'ultimo punto è il valore di adesso.
  val punti = storico.filter { it.inizio >= inizio } + listOfNotNull(c.watt?.let { Punto(fine, it) })
  val istante = dito?.let { inizio + (it * UN_GIORNO_MS).toLong() }
  val scelto = istante?.let { vicino(punti, it) }
  val massimo = scala(punti.maxOfOrNull { it.valore } ?: 0.0, 10.0)

  Intestazione(
    c,
    when {
      scelto != null -> watt(scelto.valore)
      istante != null -> "Nessun dato"
      c.watt != null -> watt(c.watt)
      else -> "Non risponde"
    },
    (scelto?.inizio ?: istante)?.let(::ora) ?: "adesso",
  )
  Linea(
    punti,
    inizio,
    fine,
    massimo,
    scelto,
    Modifier.fillMaxWidth().height(130.dp).siLegge { dito = it }.semantics {
      contentDescription = "Potenza nelle ultime 24 ore, massimo ${watt(punti.maxOfOrNull { it.valore } ?: 0.0)}"
    },
  )
  Assi(listOf(ora(inizio), ora((inizio + fine) / 2), "adesso"), "fondo scala ${watt(massimo)}")
  if (caricato && storico.size < PUNTI_IN_UN_ORA) BasicText("Raccolgo i dati, il grafico si riempie con le ore", style = testo(14.sp, Colori.tenue))
}

@Composable
private fun Settimana(c: Consumo, giorni: List<Giorno>) {
  var dito by remember { mutableStateOf<Float?>(null) }
  val oggi = giorni.lastIndex
  val scelto = dito?.let { (it * giorni.size).toInt().coerceIn(0, oggi.coerceAtLeast(0)) } ?: oggi
  val giorno = giorni.getOrNull(scelto)
  val massimo = scala(giorni.maxOfOrNull { it.kWh } ?: 0.0, 0.1)

  Intestazione(c, giorno?.let { kWh(it.kWh) } ?: "", if (scelto == oggi) "oggi" else giorno?.data?.format(GIORNO).orEmpty())
  Barre(
    giorni.map { it.kWh },
    massimo,
    scelto,
    Modifier.fillMaxWidth().height(130.dp).siLegge { dito = it }.semantics {
      contentDescription = giorni.joinToString { "${it.data.format(GIORNO)} ${kWh(it.kWh)}" }
    },
  )
  Row(Modifier.fillMaxWidth()) {
    for (g in giorni) {
      BasicText(g.data.format(GIORNO), Modifier.weight(1f), style = testo(13.sp, Colori.tenue).copy(textAlign = TextAlign.Center))
    }
  }
}

@Composable
private fun Intestazione(c: Consumo, valore: String, quando: String) {
  Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) {
      BasicText(c.nome, style = testo(18.sp, peso = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
      BasicText(c.stanza ?: "Senza stanza", style = testo(15.sp, Colori.tenue), maxLines = 1)
    }
    Column(horizontalAlignment = Alignment.End) {
      BasicText(valore, style = numeri(22.sp))
      BasicText(quando, style = testo(14.sp, Colori.tenue))
    }
  }
}

@Composable
private fun Assi(tempi: List<String>, scala: String) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
      for (t in tempi) BasicText(t, style = testo(13.sp, Colori.tenue))
    }
    BasicText(scala, style = testo(13.sp, Colori.tenue))
  }
}

private fun ora(millisecondi: Long) = Instant.ofEpochMilli(millisecondi).atZone(ZoneId.systemDefault()).format(ORA)
