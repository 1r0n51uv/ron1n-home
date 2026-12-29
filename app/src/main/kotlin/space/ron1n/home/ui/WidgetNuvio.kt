package space.ron1n.home.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.ron1n.home.R
import space.ron1n.home.nuvio.Profilo
import space.ron1n.home.nuvio.StatoNuvio
import space.ron1n.home.nuvio.Titolo

/** Quello che si può fare con l'account Nuvio dal pannello. */
class AzioniNuvio(val collega: () -> Unit, val annulla: () -> Unit, val scegli: (Profilo) -> Unit, val scollega: () -> Unit)

/** "Continua a guardare" di Nuvio (HOME-015). Toccandolo si apre il collegamento all'account; [onRiproduci] riprende un titolo sulla TV. */
@Composable
fun WidgetNuvio(stato: StatoNuvio, immagine: suspend (String) -> ByteArray?, onApri: () -> Unit, modifier: Modifier = Modifier, scorre: Boolean = false, onRiproduci: ((Titolo) -> Unit)? = null) {
  val titoli = (stato as? StatoNuvio.Collegato)?.titoli
  Scheda(modifier.toccabile(28.dp, "Nuvio", onClick = onApri), scorre, sfondo = sfondoDi(titoli?.firstOrNull()?.locandina, immagine)) {
    Column {
      BasicText(if (titoli == null) "Nuvio" else "Continua a guardare", style = testo(18.sp, peso = FontWeight.SemiBold))
      val sotto =
        when (stato) {
          is StatoNuvio.Scollegato -> stato.problema ?: "Tocca per collegarlo"
          is StatoNuvio.InAttesa -> "In attesa del codice"
          is StatoNuvio.Scelta -> "Scegli il profilo"
          is StatoNuvio.Collegato ->
            if (titoli == null) "Carico i titoli" else "Niente a metà".takeIf { titoli.isEmpty() }
        }
      if (sotto != null) BasicText(sotto, style = testo(15.sp, Colori.tenue))
    }
    for (t in titoli.orEmpty()) RigaTitolo(t, immagine, onRiproduci?.takeIf { t.riproducibile }?.let { { it(t) } })
  }
}

@Composable
private fun RigaTitolo(titolo: Titolo, immagine: suspend (String) -> ByteArray?, onRiproduci: (() -> Unit)?) {
  Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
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
