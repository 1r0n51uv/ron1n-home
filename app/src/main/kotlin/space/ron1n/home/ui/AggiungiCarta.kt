package space.ron1n.home.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.ron1n.home.R

/** Quanto è larga una colonna della griglia sul tablet, e quanto si rimpicciolisce qui. */
private val COLONNA = 172.dp
private const val SCALA = 0.7f

/** Le carte che mancano, come saranno nella griglia e con i dati di adesso, in sezioni che si chiudono. */
@Composable
fun AggiungiCarta(
  carte: Map<Categoria, List<Posto>>,
  dati: DatiBento,
  chiuse: Set<Categoria>,
  onChiuse: (Set<Categoria>) -> Unit,
  onAggiungi: (Posto) -> Unit,
  onChiudi: () -> Unit,
) {
  Sopra(onChiudi, larga = 1120.dp) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
      Column(Modifier.weight(1f)) {
        BasicText("Aggiungi un riquadro", style = titolo(26.sp))
        BasicText(if (carte.isEmpty()) "Sono già tutti nella griglia" else "Toccane uno: va nel primo spazio libero", style = testo(17.sp, Colori.tenue))
      }
      Pulsante("Chiudi", onChiudi)
    }
    if (carte.isNotEmpty()) {
      LazyColumn(Modifier.fillMaxWidth().heightIn(max = 580.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((categoria, sue) in carte) {
          val aperta = categoria !in chiuse
          item(categoria) {
            Column {
              Intestazione(categoria, sue.size, aperta) { onChiuse(if (aperta) chiuse + categoria else chiuse - categoria) }
              AnimatedVisibility(aperta) { Anteprime(sue, dati, onAggiungi) }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun Intestazione(categoria: Categoria, quante: Int, aperta: Boolean, onClick: () -> Unit) {
  val giro by animateFloatAsState(if (aperta) 90f else 0f, label = "freccia")
  Row(
    Modifier.toccabile(20.dp, if (aperta) "Chiudi" else "Apri", onClick = onClick)
      .semantics { stateDescription = if (aperta) "Aperta" else "Chiusa" }
      .fillMaxWidth()
      .heightIn(min = 56.dp)
      .padding(horizontal = 12.dp),
    Arrangement.spacedBy(12.dp),
    Alignment.CenterVertically,
  ) {
    Image(painterResource(R.drawable.ic_apri), null, Modifier.size(24.dp).rotate(giro), colorFilter = ColorFilter.tint(Colori.tenue))
    BasicText(categoria.nome, Modifier.weight(1f), style = testo(20.sp, peso = FontWeight.SemiBold))
    BasicText("$quante", style = numeri(17.sp).copy(color = Colori.tenue))
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Anteprime(carte: List<Posto>, dati: DatiBento, onAggiungi: (Posto) -> Unit) {
  FlowRow(
    Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
    Arrangement.spacedBy(16.dp),
    Arrangement.spacedBy(20.dp),
  ) {
    for (p in carte) Anteprima(p, dati) { onAggiungi(p) }
  }
}

@Composable
private fun Anteprima(p: Posto, dati: DatiBento, onClick: () -> Unit) {
  val nome = dati.casa.dispositivi.firstOrNull { it.id == p.cosa }?.nome ?: p.tipo.nome
  val larga = lato(p.larga, COLONNA)
  val alta = lato(p.alta, RIGA)
  Column(
    Modifier.width(larga * SCALA)
      .toccabile(20.dp, "Aggiungi", onClick = onClick)
      .clearAndSetSemantics { contentDescription = nome },
    Arrangement.spacedBy(8.dp),
  ) {
    Box(Modifier.size(larga * SCALA, alta * SCALA)) {
      val vera = LocalDensity.current
      // La carta vera, a misura di griglia, su uno schermo che per lei è più piccolo.
      CompositionLocalProvider(LocalDensity provides Density(vera.density * SCALA, vera.fontScale)) {
        CartaBento(p, dati, Modifier.fillMaxSize())
      }
      // Sta sopra e prende lei i tocchi: qui la carta si sceglie, non si comanda.
      Box(Modifier.matchParentSize().pointerInput(Unit) {})
    }
    // I dispositivi il nome ce l'hanno già scritto sopra.
    if (p.cosa == null) {
      BasicText(nome, Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 8.dp), style = testo(15.sp, Colori.tenue, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}
