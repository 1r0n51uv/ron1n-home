package space.ron1n.home.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.ron1n.home.R
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Consumo
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.Meteo
import space.ron1n.home.casa.Rete
import space.ron1n.home.casa.Storico
import space.ron1n.home.casa.attesa
import space.ron1n.home.casa.descrizione
import space.ron1n.home.casa.riassunto
import space.ron1n.home.casa.watt
import space.ron1n.home.nuvio.StatoNuvio

private enum class Pagina(val nome: String, @DrawableRes val icona: Int) {
  CASA("Casa", R.drawable.ic_casa),
  STANZE("Stanze", R.drawable.ic_stanze),
  CONSUMI("Consumi", R.drawable.ic_consumi),
  AUTOMAZIONI("Automazioni", R.drawable.ic_automazioni),
}

/** Menu a sinistra, pagina al centro e, su Casa, i widget a destra. */
@Composable
fun SchermataCasa(
  casa: Casa,
  rete: Rete,
  chiama: Chiama,
  immagine: suspend (String) -> ByteArray?,
  storico: suspend (List<Consumo>) -> Map<String, Storico>,
  nuvio: StatoNuvio?,
  azioniNuvio: AzioniNuvio?,
  bloccata: Boolean,
  onCambiaAccesso: () -> Unit,
  onBlocca: () -> Unit,
) {
  val comandi = rememberComandi(casa, chiama)
  var pagina by remember { mutableStateOf(Pagina.CASA) }
  var stanza by remember { mutableStateOf<String?>(null) }
  // La luce aperta, per id: il pannello segue lo stato in tempo reale.
  var aperta by remember { mutableStateOf<String?>(null) }
  var nuvioAperto by remember { mutableStateOf(false) }
  // Bloccandosi torna alla prima pagina, senza pannelli aperti.
  LaunchedEffect(bloccata) {
    if (!bloccata) return@LaunchedEffect
    pagina = Pagina.CASA
    aperta = null
    nuvioAperto = false
    comandi.daConfermare = null
  }
  val apri = { d: Dispositivo -> aperta = d.id }

  Row(Modifier.fillMaxSize().padding(24.dp), Arrangement.spacedBy(32.dp)) {
    Menu(Pagina.entries.filter { it != Pagina.CONSUMI || casa.consumi.isNotEmpty() }, pagina, { pagina = it }, bloccata, onBlocca)
    Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(20.dp)) {
      val stanzaOra = stanza?.takeIf { it in casa.stanze } ?: casa.stanze.firstOrNull()
      Testata(
        if (pagina == Pagina.STANZE && stanzaOra != null) stanzaOra else pagina.nome,
        when {
          rete == Rete.IN_CORSO -> "Mi collego"
          pagina == Pagina.STANZE && stanzaOra != null -> casa.riassunto(stanzaOra)
          pagina == Pagina.AUTOMAZIONI ->
            if (casa.automazioni.isEmpty()) "" else "Tocca per avviarne una, l'interruttore la sospende"
          pagina == Pagina.CONSUMI && casa.consumi.isNotEmpty() -> "${watt(casa.consumi.sumOf { it.watt ?: 0.0 })} adesso, in tutto"
          else -> casa.riassunto()
        },
        comandi.avviso ?: "Collegamento perso, riprovo da solo".takeIf { rete == Rete.PERSA },
        casa.meteo,
      ) {
        if (rete == Rete.PERSA) Pulsante("Cambia accesso", onCambiaAccesso)
      }
      when (pagina) {
        Pagina.CASA -> PaginaCasa(casa, rete, comandi, immagine, apri, nuvio) { nuvioAperto = true }
        Pagina.STANZE -> PaginaStanze(casa, stanzaOra, comandi, { stanza = it }, apri)
        Pagina.CONSUMI -> PaginaConsumi(casa.consumi, storico)
        Pagina.AUTOMAZIONI -> PaginaAutomazioni(casa.automazioni, comandi)
      }
    }
  }

  casa.dispositivi.firstOrNull { it.id == aperta && it.raggiungibile }?.let { luce ->
    PannelloLuce(
      luce,
      stato = comandi.avviso ?: comandi.attesa(luce) ?: luce.copy(stanza = null).descrizione(),
      problema = comandi.avviso != null,
      onInterruttore = { comandi.tocca(luce) },
      onRegola = { comandi.manda(luce.nome, luce.id, "light", "turn_on", it) },
      onChiudi = { aperta = null },
    )
  }
  // Se nel frattempo si è spento da sé non c'è più niente da chiedere.
  comandi.daConfermare?.let { d -> casa.dispositivi.firstOrNull { it.id == d.id && it.acceso } }?.let { d ->
    Sopra(onChiudi = { comandi.daConfermare = null }) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText("Spengo ${d.nome}?", style = titolo(26.sp))
        BasicText("Toglie corrente a quello che è attaccato", style = testo(17.sp, Colori.tenue))
      }
      Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
        Pulsante("Annulla", { comandi.daConfermare = null }, Modifier.weight(1f))
        Pulsante("Spegni", comandi::conferma, Modifier.weight(1f), primario = true)
      }
    }
  }
  if (nuvioAperto && nuvio != null && azioniNuvio != null) PannelloNuvio(nuvio, azioniNuvio) { nuvioAperto = false }
}

@Composable
private fun Menu(pagine: List<Pagina>, scelta: Pagina, onPagina: (Pagina) -> Unit, bloccata: Boolean, onBlocca: () -> Unit) {
  Column(
    Modifier.width(96.dp).fillMaxHeight().vetro(32.dp).padding(8.dp),
    Arrangement.spacedBy(8.dp),
    Alignment.CenterHorizontally,
  ) {
    Sigillo(56.dp, Modifier.padding(vertical = 6.dp))
    for (p in pagine) VoceMenu(p.icona, p.nome, p == scelta) { onPagina(p) }
    Spacer(Modifier.weight(1f))
    VoceMenu(R.drawable.ic_blocca, if (bloccata) "Sblocca" else "Blocca", false, Colori.vetroForte, onBlocca)
  }
}

@Composable
private fun VoceMenu(
  @DrawableRes icona: Int,
  nome: String,
  scelta: Boolean,
  fondo: Color = Color.Transparent,
  onClick: () -> Unit,
) {
  val tinta = if (scelta) Colori.suRosso else Colori.chiaro
  Column(
    Modifier.toccabile(24.dp, nome, onClick = onClick)
      .fillMaxWidth()
      .height(80.dp)
      .clip(RoundedCornerShape(24.dp))
      .background(if (scelta) Colori.chiaro else fondo)
      .semantics { selected = scelta },
    Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    Alignment.CenterHorizontally,
  ) {
    Image(painterResource(icona), null, Modifier.size(24.dp), colorFilter = ColorFilter.tint(tinta))
    BasicText(nome, style = testo(11.sp, tinta, FontWeight.SemiBold), maxLines = 1)
  }
}

@Composable
private fun Testata(nome: String, sotto: String, problema: String?, meteo: Meteo?, azione: @Composable () -> Unit) {
  Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) {
      BasicText(nome, style = titolo(36.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
      BasicText(problema ?: sotto, style = testo(18.sp, if (problema == null) Colori.tenue else Colori.rossoTesto))
    }
    azione()
    Column(horizontalAlignment = Alignment.End) {
      BasicText(oraAdesso(), style = numeri(36.sp))
      if (meteo != null) BasicText(meteo.descrizione(), style = testo(17.sp, Colori.tenue))
    }
  }
}
