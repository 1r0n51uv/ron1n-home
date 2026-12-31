package space.ron1n.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.ron1n.home.R
import space.ron1n.home.casa.ComandoPs5
import space.ron1n.home.casa.Console
import space.ron1n.home.casa.LucePs5
import space.ron1n.home.casa.Ps5
import space.ron1n.home.casa.misure

/** Tutto quello che la PS5 dice e accetta: misure, giochi da avviare, luce e riposo. */
@Composable
fun PannelloConsole(console: Console, ps5: Ps5, comandi: Comandi, immagine: suspend (String) -> ByteArray?, onChiudi: () -> Unit) {
  Sopra(onChiudi, larga = 760.dp) {
    TestaConsole(console, immagine) { if (comandi.avviso != null) BasicText(comandi.avviso.orEmpty(), Modifier.weight(1f), style = testo(15.sp, Colori.tenue)) }
    Misure(ps5.misure())
    ps5.trofeo?.let { t ->
      Column {
        BasicText("Ultimo trofeo · ${t.grado}", style = testo(15.sp, Colori.tenue))
        BasicText(t.nome, style = testo(17.sp, peso = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
    if (ps5.giochi.isNotEmpty()) {
      Column(Modifier.weight(1f, fill = false), Arrangement.spacedBy(8.dp)) {
        BasicText("Avvia un gioco", style = testo(17.sp, peso = FontWeight.SemiBold))
        if (ps5.puoAvviare) {
          LazyColumn(Modifier.fillMaxWidth().heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ps5.giochi, key = { it.opzione }) { g ->
              Row(
                Modifier.toccabile(20.dp, "Avvia", onClick = { comandi.avviaGioco(g); onChiudi() }).vetro(20.dp).fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 18.dp),
                Arrangement.spacedBy(12.dp),
                Alignment.CenterVertically,
              ) {
                BasicText(g.nome, Modifier.weight(1f), style = testo(17.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Image(painterResource(R.drawable.ic_riprendi), null, Modifier.size(20.dp), colorFilter = ColorFilter.tint(Colori.testo))
              }
            }
          }
        } else {
          BasicText("Prima chiudi dalla console quello in corso", style = testo(15.sp, Colori.tenue))
        }
      }
    }
    if (ps5.luci.isNotEmpty()) {
      Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        BasicText("Luce", style = testo(17.sp, peso = FontWeight.SemiBold))
        for (l in ps5.luci) Campione(l.campione, l.nome, l == ps5.luce, l.segno) { comandi.cambiaLuce(l) }
      }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
      if (ComandoPs5.SPEGNI in ps5.comandi) Pulsante("Spegni", { comandi.ps5DaConfermare = ComandoPs5.SPEGNI }, Modifier.weight(1f))
      if (ps5.riposo) Pulsante("Riposo", { comandi.ps5DaConfermare = ComandoPs5.RIPOSO }, Modifier.weight(1f))
      Pulsante("Chiudi", onChiudi, Modifier.weight(1f))
    }
  }
}

internal val LucePs5.campione: Color
  get() = if (this == LucePs5.SPENTA) Colori.vetroForte else rgb?.let { (r, g, b) -> Color(r, g, b) } ?: Colori.vetroForte

/** Automatica e spenta non hanno un colore da mostrare. */
internal val LucePs5.segno
  get() =
    when (this) {
      LucePs5.SISTEMA -> "A"
      LucePs5.SPENTA -> "–"
      else -> null
    }
