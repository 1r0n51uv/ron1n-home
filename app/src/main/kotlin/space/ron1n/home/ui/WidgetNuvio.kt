package space.ron1n.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.ron1n.home.R
import space.ron1n.home.casa.Lettore
import space.ron1n.home.casa.UltimoVisto
import space.ron1n.home.nuvio.Profilo
import space.ron1n.home.nuvio.StatoNuvio
import space.ron1n.home.nuvio.Titolo
import space.ron1n.home.nuvio.senza

/** Quello che si può fare con l'account Nuvio dal pannello. */
class AzioniNuvio(val collega: () -> Unit, val annulla: () -> Unit, val scegli: (Profilo) -> Unit, val scollega: () -> Unit)

/**
 * Quello che è in riproduzione, con i suoi comandi, e sotto "Continua a guardare" di Nuvio (HOME-015). Senza
 * niente in riproduzione né titoli da riprendere c'è l'ultima cosa vista. [onRiproduci] riprende un titolo sulla TV.
 */
@Composable
fun WidgetGuarda(
  lettore: Lettore?,
  ultimo: UltimoVisto?,
  stato: StatoNuvio?,
  comandi: Comandi,
  immagine: suspend (String) -> ByteArray?,
  onNuvio: () -> Unit,
  modifier: Modifier = Modifier,
  scorre: Boolean = false,
  colonne: Int = 1,
  /** Quanto è grande la copertina quando sotto non ci sono titoli. */
  lato: Dp = 72.dp,
  onRiproduci: ((Titolo) -> Unit)? = null,
) {
  val titoli = (stato as? StatoNuvio.Collegato)?.titoli?.senza(lettore)
  val visto = ultimo?.takeIf { lettore == null && titoli.isNullOrEmpty() }
  Scheda(modifier, scorre, sfondo = sfondoDi(lettore?.copertina ?: titoli?.firstOrNull()?.locandina ?: visto?.copertina, immagine)) {
    val copertina = if (titoli.isNullOrEmpty()) lato else 72.dp
    if (lettore != null) InRiproduzione(lettore, comandi, immagine, copertina)
    if (visto != null) UltimaRiproduzione(visto, immagine, copertina)
    if (stato == null) {
      if (lettore == null && visto == null) BasicText("Niente in riproduzione", style = testo(18.sp, peso = FontWeight.SemiBold))
      return@Scheda
    }
    // Con qualcosa in riproduzione, che sotto non ci sia altro si vede da sé.
    if (lettore != null && titoli != null && titoli.isEmpty()) return@Scheda
    IntestazioneNuvio(stato, onNuvio)
    Griglia(titoli.orEmpty(), colonne) { t -> RigaTitolo(t, immagine, Modifier.weight(1f), onRiproduci?.takeIf { t.riproducibile }?.let { { it(t) } }) }
  }
}

/** Solo questa riga apre il collegamento all'account: un tocco mancato sui comandi non deve farlo. */
@Composable
private fun IntestazioneNuvio(stato: StatoNuvio, onApri: () -> Unit) {
  val sotto =
    when (stato) {
      is StatoNuvio.Scollegato -> stato.problema ?: "Tocca per collegarlo"
      is StatoNuvio.InAttesa -> "In attesa del codice"
      is StatoNuvio.Scelta -> "Scegli il profilo"
      is StatoNuvio.Collegato -> if (stato.titoli == null) "Carico i titoli" else "Niente a metà".takeIf { stato.titoli.isEmpty() }
    }
  Row(
    Modifier.toccabile(16.dp, "Nuvio", onClick = onApri).fillMaxWidth().heightIn(min = 48.dp),
    Arrangement.spacedBy(12.dp),
    Alignment.CenterVertically,
  ) {
    Column(Modifier.weight(1f)) {
      BasicText(if (stato is StatoNuvio.Collegato) "Continua a guardare" else "Nuvio", style = testo(18.sp, peso = FontWeight.SemiBold))
      if (sotto != null) BasicText(sotto, style = testo(15.sp, Colori.tenue))
    }
    Image(painterResource(R.drawable.ic_apri), null, Modifier.size(20.dp), colorFilter = ColorFilter.tint(Colori.tenue))
  }
}

@Composable
private fun RigaTitolo(titolo: Titolo, immagine: suspend (String) -> ByteArray?, modifier: Modifier, onRiproduci: (() -> Unit)?) {
  Row(modifier, Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
    // Una locandina è 2:3: tagliata a quadrato perde il titolo.
    Copertina(titolo.locandina, immagine, larga = 48.dp)
    Column(Modifier.weight(1f)) {
      BasicText(titolo.nome, style = testo(16.sp, peso = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
      BasicText(titolo.dettaglio, style = testo(14.sp, Colori.tenue), maxLines = 1, overflow = TextOverflow.Ellipsis)
      Avanzamento(titolo.percento, Modifier.padding(top = 8.dp))
    }
    if (onRiproduci != null) Tondo(R.drawable.ic_riprendi, "Riprendi ${titolo.nome} sulla TV", lato = 48.dp, onClick = onRiproduci)
  }
}

/** Collegamento con il codice, scelta del profilo e scollegamento. */
@Composable
fun PannelloNuvio(stato: StatoNuvio, azioni: AzioniNuvio, onChiudi: () -> Unit) {
  Sopra(onChiudi) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      BasicText("Nuvio", style = titolo(26.sp))
      BasicText(
        when (stato) {
          is StatoNuvio.Scollegato -> stato.problema ?: "Mostra qui i titoli lasciati a metà sulla TV"
          is StatoNuvio.InAttesa -> "Apri nuvio.tv/link sul telefono, entra e scrivi il codice"
          is StatoNuvio.Scelta -> "Di chi mostro i titoli?"
          is StatoNuvio.Collegato -> "Collegato"
        },
        style = testo(17.sp, if ((stato as? StatoNuvio.Scollegato)?.problema != null) Colori.rossoTesto else Colori.tenue),
      )
    }
    when (stato) {
      is StatoNuvio.Scollegato -> Pulsante("Collega", azioni.collega, Modifier.fillMaxWidth(), primario = true)
      is StatoNuvio.InAttesa -> {
        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), Alignment.Center) {
          BasicText(stato.codice ?: "Chiedo il codice", style = if (stato.codice != null) numeri(56.sp) else testo(20.sp, Colori.tenue))
        }
        Pulsante("Annulla", azioni.annulla, Modifier.fillMaxWidth())
      }
      is StatoNuvio.Scelta ->
        for (p in stato.profili) Pulsante(p.nome, { azioni.scegli(p) }, Modifier.fillMaxWidth())
      is StatoNuvio.Collegato -> Pulsante("Scollega", azioni.scollega, Modifier.fillMaxWidth())
    }
    Pulsante("Chiudi", onChiudi, Modifier.fillMaxWidth())
  }
}
