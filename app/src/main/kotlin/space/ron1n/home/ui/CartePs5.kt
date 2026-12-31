package space.ron1n.home.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.ron1n.home.R
import space.ron1n.home.casa.ComandoPs5
import space.ron1n.home.casa.Console
import space.ron1n.home.casa.UltimoGioco
import space.ron1n.home.casa.adesso
import space.ron1n.home.casa.descrizione
import space.ron1n.home.casa.di
import space.ron1n.home.casa.giocato
import space.ron1n.home.casa.misure

/** Le carte con i comandi della PlayStation, una per cosa: a console spenta restano al loro posto e lo dicono. */
@Composable
internal fun CartaGiochiPs5(p: Posto, c: Console, d: DatiBento, modifier: Modifier) {
  val ps5 = c.ps5
  // Una volta sola e fuori dall'elenco: chiesta riga per riga, quando la console si accende l'app si chiude.
  val ora = adesso()
  val oggi = ora.toLocalDate()
  val stato = c.descrizione(ora.toInstant())
  val ultimo = c.ultimo
  if (p.larga == 1 || p.alta == 1) {
    val riprende = ultimo?.let { ps5?.riprende(it) }
    Essenziale(
      p,
      R.drawable.ic_riprendi,
      ultimo?.titolo ?: "Giochi",
      if (riprende != null) "Tocca per avviarlo" else stato,
      modifier,
      sfondo = sfondoDi(ultimo?.copertina, d.immagine, nitido = true),
      onClick = riprende?.let { { d.comandi.avviaGioco(it) } } ?: d.onConsole.takeIf { ps5 != null },
    )
    return
  }
  Scheda(modifier, scorre = true, spazio = 12.dp) {
    TitoloPs5(if (ps5 == null) "Ultimi giochi" else "Avvia un gioco", if (ps5?.codice != null) "Prima chiudi dalla console quello in corso" else stato)
    // Accesa, quelli che si possono avviare; spenta, gli ultimi. Ogni riga ha la sua chiave: quando la console si
    // accende l'elenco cambia, e senza chiave Compose tiene la riga vecchia, senza il pulsante.
    val avviabili = ps5?.giochi.orEmpty().map { g -> c.recenti.firstOrNull { it.di(g) }?.copy(titolo = g.nome) to g }
    val righe = avviabili.map { (visto, g) -> (visto ?: UltimoGioco(g.nome, null)) to g }.ifEmpty { c.recenti.map { it to null } }
    for ((visto, g) in righe) {
      key(visto.titolo, visto.codice, g?.opzione, ps5?.puoAvviare) {
        RigaGioco(visto.titolo, visto.giocato(oggi), visto.copertina, d.immagine) {
          if (g != null && ps5?.puoAvviare == true) Tondo(R.drawable.ic_riprendi, "Avvia ${g.nome}", lato = 48.dp) { d.comandi.avviaGioco(g) }
        }
      }
    }
  }
}

@Composable
internal fun CartaMisurePs5(p: Posto, c: Console, d: DatiBento, modifier: Modifier) {
  val misure = c.ps5?.misure().orEmpty()
  val stato = c.descrizione(adesso().toInstant())
  if (p.larga == 1 || p.alta == 1 || misure.isEmpty()) {
    val prima = misure.firstOrNull()
    Essenziale(p, R.drawable.ic_console, prima?.second ?: "Misure", prima?.first ?: stato, modifier, numerica = prima != null, onClick = d.onConsole.takeIf { c.ps5 != null }) {
      if (misure.size > 1) BasicText(misure.drop(1).take(2).joinToString(" · ") { it.second }, style = numeri(16.sp))
    }
    return
  }
  Scheda(modifier, scorre = true, spazio = 16.dp) {
    TitoloPs5("PlayStation", stato)
    for (riga in misure.chunked(if (p.larga > 3) 5 else 3)) Misure(riga)
    c.ps5?.trofeo?.let { t ->
      Column {
        BasicText("Ultimo trofeo · ${t.grado}", style = testo(14.sp, Colori.tenue))
        BasicText(t.nome, style = testo(16.sp, peso = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CartaLucePs5(p: Posto, c: Console, d: DatiBento, modifier: Modifier) {
  val ps5 = c.ps5
  val stato = if (ps5 == null) c.descrizione() else if (ps5.luci.isEmpty()) NON_ATTIVO else ps5.luce?.nome ?: "Scegli un colore"
  if (p.larga == 1 || p.alta == 1 || ps5 == null || ps5.luci.isEmpty()) {
    Essenziale(p, R.drawable.ic_luce, "Luce", stato, modifier, onClick = d.onConsole.takeIf { ps5?.luci.orEmpty().isNotEmpty() })
    return
  }
  Scheda(modifier, scorre = true, spazio = 8.dp) {
    TitoloPs5("Luce PlayStation", stato)
    FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Arrangement.spacedBy(4.dp), maxItemsInEachRow = if (p.larga > 2) ps5.luci.size else 4) {
      for (l in ps5.luci) Campione(l.campione, l.nome, l == ps5.luce, l.segno) { d.comandi.cambiaLuce(l) }
    }
  }
}

/** Un pulsante solo: tutta la carta si tocca. */
@Composable
internal fun CartaComandoPs5(p: Posto, c: Console, comandi: Comandi, modifier: Modifier) {
  val comando = p.tipo.comando ?: return
  val pronto = comando in c.ps5?.comandi.orEmpty()
  Essenziale(
    p,
    if (comando == ComandoPs5.SPEGNI) R.drawable.ic_accendi else R.drawable.ic_notte,
    comando.nome,
    if (pronto) "PlayStation" else if (c.ps5 == null) c.descrizione() else NON_ATTIVO,
    modifier,
    onClick = if (pronto) ({ comandi.ps5DaConfermare = comando }) else null,
  )
}

private const val NON_ATTIVO = "Non attivo sulla console"

@Composable
private fun TitoloPs5(nome: String, sotto: String) {
  Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) {
      BasicText(nome, style = testo(18.sp, peso = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
      BasicText(sotto, style = testo(15.sp, Colori.tenue), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}
