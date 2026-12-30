package space.ron1n.home.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.ron1n.home.R
import space.ron1n.home.casa.Rifiuto
import space.ron1n.home.casa.Ritiro
import space.ron1n.home.casa.aVoce
import space.ron1n.home.casa.dopo
import space.ron1n.home.casa.inParole

private fun icona(r: Rifiuto) =
  when (r) {
    Rifiuto.PLASTICA -> R.drawable.ic_rifiuto_plastica
    Rifiuto.CARTA -> R.drawable.ic_rifiuto_carta
    Rifiuto.UMIDO -> R.drawable.ic_rifiuto_umido
    Rifiuto.VETRO -> R.drawable.ic_rifiuto_vetro
    Rifiuto.LATTINE -> R.drawable.ic_rifiuto_lattine
    Rifiuto.INDIFFERENZIATO -> R.drawable.ic_rifiuto_indifferenziato
  }

/** In piccolo cosa va fuori stasera, o la prossima volta; più grande anche le sere dopo. */
@Composable
fun CartaRifiuti(p: Posto, ritiri: List<Ritiro>, modifier: Modifier) {
  if (p.larga > 1 && p.alta > 1) return WidgetRifiuti(ritiri, modifier, dopo = (p.alta * 108 - 128) / 40, scorre = true)
  val oggi = adesso().toLocalDate()
  val stasera = ritiri.firstOrNull { it.data == oggi }?.tipi.orEmpty()
  val poi = ritiri.dopo(oggi).firstOrNull()
  val tipi = stasera.ifEmpty { poi?.tipi.orEmpty() }
  val tinte = if (stasera.isEmpty()) Colori.vetroForte to Colori.testo else Colori.pieno to Colori.suPieno
  val quando = if (stasera.isNotEmpty()) "Stasera" else poi?.data?.aVoce(oggi)?.replaceFirstChar { it.uppercase() }
  Essenziale(
    p,
    tipi.firstOrNull()?.let(::icona) ?: R.drawable.ic_rifiuto_indifferenziato,
    if (p.larga > 1) tipi.inParole().ifEmpty { "Niente in calendario" } else quando ?: "Rifiuti",
    if (p.larga > 1) quando else tipi.inParole().ifEmpty { "Niente in calendario" },
    modifier,
    tinte = tinte,
    inizio = if (tipi.size < 2 || (p.larga == 1 && p.alta == 1)) null else ({ Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { for (t in tipi) Icona(icona(t), tinte.first, tinte.second) } }),
  )
}

/** Cosa si mette fuori stasera, con un'icona per tipo, e le [dopo] raccolte che seguono. */
@Composable
fun WidgetRifiuti(ritiri: List<Ritiro>, modifier: Modifier = Modifier, dopo: Int = 2, scorre: Boolean = false) {
  val oggi = adesso().toLocalDate()
  val stasera = ritiri.firstOrNull { it.data == oggi }?.tipi.orEmpty()
  Scheda(modifier, scorre) {
    Titolo("Fuori stasera", "Niente da mettere fuori".takeIf { stasera.isEmpty() })
    if (stasera.isNotEmpty()) {
      Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        for (t in stasera) {
          Row(Modifier.weight(1f), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Icona(icona(t), Colori.pieno, Colori.suPieno, 52.dp)
            BasicText(t.nome, style = testo(17.sp, peso = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      for (r in ritiri.dopo(oggi).take(dopo.coerceAtLeast(1))) Dopo(r.data.aVoce(oggi).replaceFirstChar { it.uppercase() }, r.tipi)
    }
  }
}

@Composable
private fun Dopo(quando: String, tipi: List<Rifiuto>) {
  Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
    BasicText(quando, Modifier.width(92.dp), style = testo(15.sp, Colori.tenue), maxLines = 1, overflow = TextOverflow.Ellipsis)
    for (t in tipi) Icona(icona(t), Colori.vetroForte, Colori.testo, 32.dp)
    BasicText(tipi.inParole(), Modifier.weight(1f), style = testo(15.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
}
