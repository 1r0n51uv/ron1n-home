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
import space.ron1n.home.Aggiornamento
import space.ron1n.home.Home
import space.ron1n.home.Impostazioni
import space.ron1n.home.Principale
import space.ron1n.home.R
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Consumo
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.Meteo
import space.ron1n.home.casa.Rete
import space.ron1n.home.casa.Storico
import space.ron1n.home.casa.attesa
import space.ron1n.home.casa.descrizione
import space.ron1n.home.casa.oggi
import space.ron1n.home.casa.riassunto
import space.ron1n.home.casa.watt
import space.ron1n.home.nuvio.StatoNuvio

private enum class Pagina(val nome: String, @DrawableRes val icona: Int) {
  CASA("Casa", R.drawable.ic_casa),
  STANZE("Stanze", R.drawable.ic_stanze),
  WIDGET("Widget", R.drawable.ic_widget),
  CONSUMI("Consumi", R.drawable.ic_consumi),
  AUTOMAZIONI("Automazioni", R.drawable.ic_automazioni),
  OPZIONI("Opzioni", R.drawable.ic_opzioni),
}

private val Principale.pagina
  get() =
    when (this) {
      Principale.CASA -> Pagina.CASA
      Principale.STANZE -> Pagina.STANZE
      Principale.WIDGET -> Pagina.WIDGET
    }

private const val VUOTA = "VUOTA"

/** Menu a sinistra e la pagina scelta a destra. */
@Composable
fun SchermataCasa(
  casa: Casa,
  rete: Rete,
  chiama: Chiama,
  immagine: suspend (String) -> ByteArray?,
  storico: suspend (List<Consumo>) -> Map<String, Storico>,
  nuvio: StatoNuvio?,
  azioniNuvio: AzioniNuvio?,
  opzioni: Impostazioni,
  aggiornamento: Aggiornamento,
  azioniTablet: AzioniTablet,
  bloccata: Boolean,
  onBlocca: () -> Unit,
) {
  val comandi = rememberComandi(casa, chiama)
  val raccolta = rememberRaccolta(casa.consumi, rete == Rete.COLLEGATO, storico)
  val minuto = adesso()
  val oggi = remember(raccolta, minuto.hour) { raccolta.dati?.let { oggi(it.values, minuto.toInstant()) } }
  var pagina by remember { mutableStateOf(opzioni.principale.pagina) }
  var stanza by remember { mutableStateOf<String?>(null) }
  // La luce aperta, per id: il pannello segue lo stato in tempo reale.
  var aperta by remember { mutableStateOf<String?>(null) }
  var nuvioAperto by remember { mutableStateOf(false) }
  var modifica by remember { mutableStateOf(false) }
  var aggiungi by remember { mutableStateOf(false) }
  // Bloccandosi torna alla prima pagina, senza pannelli aperti.
  LaunchedEffect(bloccata) {
    if (!bloccata) return@LaunchedEffect
    pagina = opzioni.principale.pagina
    aperta = null
    nuvioAperto = false
    modifica = false
    aggiungi = false
    comandi.daConfermare = null
  }
  val apri = { d: Dispositivo -> aperta = d.id }
  val vaiAllaStanza = { s: String ->
    stanza = s
    pagina = Pagina.STANZE
  }
  // Finché non la si cambia, la griglia segue i dispositivi che ci sono.
  val posti =
    when (opzioni.griglia) {
      "" -> predefinita(casa)
      VUOTA -> emptyList()
      else -> remember(opzioni.griglia) { leggiGriglia(opzioni.griglia) }
    }
  val salva = { nuovi: List<Posto> -> opzioni.griglia = nuovi.scrivi().ifEmpty { VUOTA } }

  val installa = azioniTablet.installa.takeIf { aggiornamento is Aggiornamento.Disponibile }
  val home: @Composable (Home) -> Unit = { quale ->
    HomeAlternativa(
      quale,
      casa,
      comandi,
      onRegola = apri,
      onStanza = vaiAllaStanza,
      onStanze = { pagina = Pagina.STANZE },
      onConsumi = { pagina = Pagina.CONSUMI },
      oggi = oggi,
      raccolta = raccolta,
      altri = { AltriWidget(casa, comandi, immagine, nuvio) { nuvioAperto = true } },
      installa = installa.takeIf { pagina == Pagina.CASA },
    )
  }
  val alternativa = pagina == Pagina.CASA && opzioni.home != Home.CLASSICA
  if (alternativa) {
    home(opzioni.home)
    val avviso = comandi.avviso ?: "Mi collego".takeIf { rete == Rete.IN_CORSO } ?: "Collegamento perso, riprovo da solo".takeIf { rete == Rete.PERSA }
    if (avviso != null) AvvisoHome(avviso, opzioni.home)
  }

  Row(Modifier.fillMaxSize().padding(24.dp), Arrangement.spacedBy(32.dp)) {
    Menu(
      Pagina.entries.filter { it != Pagina.CONSUMI || casa.consumi.isNotEmpty() },
      pagina,
      {
        pagina = it
        modifica = false
      },
      bloccata,
      onBlocca.takeIf { opzioni.pin },
    )
    if (!alternativa) Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(20.dp)) {
      val stanzaOra = stanza?.takeIf { it in casa.stanze } ?: casa.stanze.firstOrNull()
      Testata(
        if (pagina == Pagina.STANZE && stanzaOra != null) stanzaOra else pagina.nome,
        when {
          rete == Rete.IN_CORSO -> "Mi collego"
          pagina == Pagina.STANZE && stanzaOra != null -> casa.riassunto(stanzaOra)
          pagina == Pagina.WIDGET ->
            if (modifica) "Trascina per spostare, dall'angolo per ridimensionare" else "Tieni premuto per spostare o ridimensionare"
          pagina == Pagina.AUTOMAZIONI ->
            if (casa.automazioni.isEmpty()) "" else "Tocca per avviarne una, l'interruttore la sospende"
          pagina == Pagina.CONSUMI && casa.consumi.isNotEmpty() -> "${watt(casa.consumi.sumOf { it.watt ?: 0.0 })} adesso, in tutto"
          pagina == Pagina.OPZIONI -> "Valgono subito"
          else -> casa.riassunto()
        },
        comandi.avviso ?: "Collegamento perso, riprovo da solo".takeIf { rete == Rete.PERSA },
        casa.meteo,
      ) {
        when {
          rete == Rete.PERSA -> Pulsante("Cambia accesso", azioniTablet.cambiaAccesso)
          pagina == Pagina.WIDGET && modifica -> {
            Pulsante("Aggiungi", { aggiungi = true })
            Pulsante("Fatto", { modifica = false })
          }
          pagina == Pagina.WIDGET -> Pulsante("Modifica", { modifica = true })
          pagina != Pagina.OPZIONI && installa != null -> Pulsante("Aggiorna l'app", installa)
        }
      }
      when (pagina) {
        Pagina.CASA ->
          PaginaCasa(
            casa,
            rete,
            comandi,
            immagine,
            oggi,
            raccolta.problema,
            nuvio,
            onRegola = apri,
            onStanza = vaiAllaStanza,
            onConsumi = { pagina = Pagina.CONSUMI },
            onNuvio = { nuvioAperto = true },
          )
        Pagina.STANZE -> PaginaStanze(casa, stanzaOra, comandi) { stanza = it }
        Pagina.WIDGET ->
          PaginaWidget(posti, modifica, { modifica = it }, salva) { posto, misura ->
            fun dispositivo() = casa.dispositivi.firstOrNull { it.id == posto.cosa }
            when (posto.tipo) {
              TipoWidget.ORA -> WidgetOra(misura)
              TipoWidget.METEO -> WidgetMeteo(casa.meteo, misura)
              TipoWidget.SCENE -> WidgetScene(casa.scene, { comandi.avvia(it, casa) }, { comandi.inCorso(it.id) }, misura, scorre = true)
              TipoWidget.STANZE -> WidgetStanze(casa, vaiAllaStanza, misura, scorre = true)
              TipoWidget.DISPOSITIVO ->
                // Largo una casella non ha posto per il pulsante che regola la luce: basta allargarlo.
                dispositivo()?.let { RiquadroDispositivo(it, comandi, apri.takeIf { posto.larga > 1 }, misura, lungo = false) } ?: Assente(posto, misura)
              TipoWidget.ROBOT -> dispositivo()?.let { WidgetRobot(it, comandi, misura) } ?: Assente(posto, misura)
              TipoWidget.CONSUMI -> WidgetConsumi(oggi, raccolta.problema, { pagina = Pagina.CONSUMI }, misura)
              TipoWidget.AUTOMAZIONI -> WidgetAutomazioni(casa.automazioni, casa.sole, comandi, misura, scorre = true)
              TipoWidget.LETTORE ->
                casa.lettori.firstOrNull()?.let { WidgetLettore(it, comandi, immagine, misura) } ?: Scheda(misura) { Titolo("In riproduzione", "Niente per ora") }
              TipoWidget.CONSOLE -> casa.console?.let { WidgetConsole(it, immagine, misura, scorre = true) } ?: Assente(posto, misura)
              TipoWidget.PC -> casa.pc?.let { WidgetPc(it, immagine, misura, scorre = true) } ?: Assente(posto, misura)
              TipoWidget.NUVIO -> nuvio?.let { WidgetNuvio(it, immagine, { nuvioAperto = true }, misura, scorre = true) } ?: Assente(posto, misura)
              TipoWidget.RON1NOS -> casa.ron1nos?.let { WidgetRon1nos(it, misura) } ?: Assente(posto, misura)
            }
          }
        Pagina.CONSUMI -> PaginaConsumi(casa.consumi, raccolta)
        Pagina.AUTOMAZIONI -> PaginaAutomazioni(casa.automazioni, casa.sole, comandi)
        Pagina.OPZIONI -> PaginaOpzioni(opzioni, aggiornamento, azioniTablet, home)
      }
    }
  }

  if (aggiungi) {
    AggiungiWidget(
      posti,
      casa,
      conNuvio = nuvio != null,
      onAggiungi = { tipo, cosa ->
        salva(posti.aggiungi(tipo, cosa))
        aggiungi = false
      },
      onChiudi = { aggiungi = false },
    )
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

/** Il dispositivo o la fonte di questo widget non c'è più. */
@Composable
private fun Assente(posto: Posto, modifier: Modifier) = Scheda(modifier) { Titolo(posto.tipo.nome, "Non c'è più") }

@Composable
private fun Menu(pagine: List<Pagina>, scelta: Pagina, onPagina: (Pagina) -> Unit, bloccata: Boolean, onBlocca: (() -> Unit)?) {
  Column(
    Modifier.width(96.dp).fillMaxHeight().vetro(32.dp).padding(8.dp),
    Arrangement.spacedBy(8.dp),
    Alignment.CenterHorizontally,
  ) {
    Sigillo(56.dp, Modifier.padding(vertical = 6.dp))
    for (p in pagine) {
      if (p == Pagina.OPZIONI) Spacer(Modifier.weight(1f))
      VoceMenu(p.icona, p.nome, p == scelta) { onPagina(p) }
    }
    if (onBlocca != null) VoceMenu(R.drawable.ic_blocca, if (bloccata) "Sblocca" else "Blocca", false, Colori.vetroForte, onBlocca)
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
  val tinta = if (scelta) Colori.suPieno else Colori.testo
  Column(
    Modifier.toccabile(24.dp, nome, onClick = onClick)
      .fillMaxWidth()
      .height(80.dp)
      .clip(RoundedCornerShape(24.dp))
      .background(if (scelta) Colori.pieno else fondo)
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
      if (meteo != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
          Image(painterResource(icona(meteo)), meteo.descrizione(), Modifier.size(22.dp), colorFilter = ColorFilter.tint(Colori.meteo))
          BasicText(meteo.gradi?.let { "$it°" } ?: meteo.descrizione(), style = numeri(18.sp))
        }
      }
    }
  }
}
