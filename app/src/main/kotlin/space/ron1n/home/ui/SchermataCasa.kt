package space.ron1n.home.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import space.ron1n.home.casa.ComandoPs5
import space.ron1n.home.casa.Consumo
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.Meteo
import space.ron1n.home.casa.Rete
import space.ron1n.home.casa.Storico
import space.ron1n.home.casa.acceso
import space.ron1n.home.casa.attesa
import space.ron1n.home.casa.descrizione
import space.ron1n.home.casa.oggi
import space.ron1n.home.casa.riassunto
import space.ron1n.home.casa.watt
import space.ron1n.home.nuvio.StatoNuvio

private enum class Pagina(val nome: String, @DrawableRes val icona: Int) {
  CASA("Casa", R.drawable.ic_casa),
  STANZE("Stanze", R.drawable.ic_stanze),
  CONSUMI("Consumi", R.drawable.ic_consumi),
  AUTOMAZIONI("Automazioni", R.drawable.ic_automazioni),
  OPZIONI("Opzioni", R.drawable.ic_opzioni),
}

private val Principale.pagina
  get() =
    when (this) {
      Principale.CASA -> Pagina.CASA
      Principale.STANZE -> Pagina.STANZE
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
  var pastiAperti by remember { mutableStateOf(false) }
  var consoleAperta by remember { mutableStateOf(false) }
  var modifica by remember { mutableStateOf(false) }
  var aggiungi by remember { mutableStateOf(false) }
  // Le sezioni chiuse in "Aggiungi": restano chiuse anche riaprendolo.
  var chiuse by remember { mutableStateOf(emptySet<Categoria>()) }
  // Bloccandosi torna alla prima pagina, senza pannelli aperti.
  LaunchedEffect(bloccata) {
    if (!bloccata) return@LaunchedEffect
    pagina = opzioni.principale.pagina
    aperta = null
    nuvioAperto = false
    pastiAperti = false
    consoleAperta = false
    modifica = false
    aggiungi = false
    comandi.daConfermare = null
    comandi.ps5DaConfermare = null
    comandi.pcDaSpegnere = false
  }
  val apri = { d: Dispositivo -> aperta = d.id }
  val vaiAllaStanza = { s: String ->
    stanza = s
    pagina = Pagina.STANZE
  }
  // Finché non la si cambia, la griglia segue i dispositivi che ci sono.
  val posti =
    when (opzioni.griglia) {
      "" -> predefinita(casa, conNuvio = nuvio != null)
      VUOTA -> emptyList()
      else -> remember(opzioni.griglia) { leggiGriglia(opzioni.griglia) }
    }
  val salva = { nuovi: List<Posto> -> opzioni.griglia = nuovi.scrivi().ifEmpty { VUOTA } }

  val installa = azioniTablet.installa.takeIf { aggiornamento is Aggiornamento.Disponibile }
  val bento = pagina == Pagina.CASA && opzioni.home == Home.BENTO

  val dati =
    DatiBento(
      casa,
      comandi,
      immagine,
      oggi,
      raccolta,
      nuvio,
      onRegola = apri,
      onStanza = vaiAllaStanza,
      onStanze = { pagina = Pagina.STANZE },
      onConsumi = { pagina = Pagina.CONSUMI },
      onAutomazioni = { pagina = Pagina.AUTOMAZIONI },
      onNuvio = { nuvioAperto = true },
      onPasti = { pastiAperti = true },
      onConsole = { consoleAperta = true },
    )

  Row(Modifier.fillMaxSize().padding(24.dp), Arrangement.spacedBy(if (bento) 24.dp else 32.dp)) {
    Menu(
      Pagina.entries.filter { it != Pagina.CONSUMI || casa.consumi.isNotEmpty() },
      pagina,
      {
        pagina = it
        modifica = false
      },
      bloccata,
      onBlocca.takeIf { opzioni.pin },
      installa,
    )
    if (bento) {
      Box(Modifier.weight(1f).fillMaxHeight()) {
        PaginaBento(posti, modifica, { modifica = it }, salva) { posto, misura -> CartaBento(posto, dati, misura) }
        val avviso = comandi.avviso ?: comandi.annuncio ?: "Mi collego".takeIf { rete == Rete.IN_CORSO } ?: "Collegamento perso, riprovo da solo".takeIf { rete == Rete.PERSA }
        if (avviso != null) {
          BasicText(avviso, Modifier.align(Alignment.TopCenter).vetro(28.dp, Colori.sopra).padding(horizontal = 28.dp, vertical = 16.dp), style = testo(20.sp, peso = FontWeight.SemiBold))
        }
        if (modifica) {
          Row(
            Modifier.align(Alignment.BottomCenter).vetro(36.dp, Colori.sopra).padding(start = 28.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
            Arrangement.spacedBy(12.dp),
            Alignment.CenterVertically,
          ) {
            BasicText("Trascina per spostare, dall'angolo per ridimensionare", style = testo(17.sp, Colori.tenue))
            Pulsante("Ripristina", { opzioni.griglia = "" })
            Pulsante("Aggiungi", { aggiungi = true })
            Pulsante("Fatto", { modifica = false }, primario = true)
          }
        }
      }
    } else Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(20.dp)) {
      val stanzaOra = stanza?.takeIf { it in casa.stanze } ?: casa.stanze.firstOrNull()
      Testata(
        if (pagina == Pagina.STANZE && stanzaOra != null) stanzaOra else pagina.nome,
        when {
          rete == Rete.IN_CORSO -> "Mi collego"
          pagina == Pagina.STANZE && stanzaOra != null -> casa.riassunto(stanzaOra)
          pagina == Pagina.AUTOMAZIONI ->
            if (casa.automazioni.isEmpty()) "" else "Tocca per avviarne una, l'interruttore la sospende"
          pagina == Pagina.CONSUMI && casa.consumi.isNotEmpty() -> "${watt(casa.consumi.sumOf { it.watt ?: 0.0 })} adesso, in tutto"
          pagina == Pagina.OPZIONI -> "Valgono subito"
          else -> casa.riassunto()
        },
        comandi.avviso ?: comandi.annuncio ?: "Collegamento perso, riprovo da solo".takeIf { rete == Rete.PERSA },
        casa.meteo,
      ) {
        if (rete == Rete.PERSA) Pulsante("Cambia accesso", azioniTablet.cambiaAccesso)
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
            onPasti = { pastiAperti = true },
            onConsole = { consoleAperta = true },
          )
        Pagina.STANZE -> PaginaStanze(casa, stanzaOra, comandi) { stanza = it }
        Pagina.CONSUMI -> PaginaConsumi(casa.consumi, raccolta)
        Pagina.AUTOMAZIONI -> PaginaAutomazioni(casa.automazioni, casa.sole, comandi)
        Pagina.OPZIONI ->
          PaginaOpzioni(opzioni, aggiornamento, azioniTablet) {
            pagina = Pagina.CASA
            modifica = true
          }
      }
    }
  }

  if (aggiungi) {
    AggiungiCarta(
      daAggiungere(posti, casa),
      dati,
      chiuse,
      onChiuse = { chiuse = it },
      onAggiungi = { p ->
        salva(posti.aggiungi(p.tipo, p.cosa))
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
  // Se intanto la console si spegne non c'è più niente da comandare.
  val console = casa.console
  val ps5 = console?.ps5
  if (consoleAperta && console != null && ps5 != null) PannelloConsole(console, ps5, comandi, immagine) { consoleAperta = false }
  comandi.ps5DaConfermare?.let { c -> ps5?.comandi?.get(c)?.let { c to it } }?.let { (c, id) ->
    val spegne = c == ComandoPs5.SPEGNI
    Sopra(onChiudi = { comandi.ps5DaConfermare = null }) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText(if (spegne) "Spengo la PlayStation?" else "Metto a riposo la PlayStation?", style = titolo(26.sp))
        BasicText(
          when {
            spegne -> "Toglie il jailbreak: per rivederla qui va rifatto"
            casa.accendePs5 != null -> "Poi la riaccendi da qui"
            else -> "Da qui non si riaccende: serve il controller"
          },
          style = testo(17.sp, Colori.tenue),
        )
      }
      Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
        Pulsante("Annulla", { comandi.ps5DaConfermare = null }, Modifier.weight(1f))
        Pulsante(c.nome, { comandi.confermaPs5(id) }, Modifier.weight(1f), primario = true)
      }
    }
  }
  casa.spegnePc?.takeIf { comandi.pcDaSpegnere && casa.pc?.acceso == true }?.let { pulsante ->
    Sopra(onChiudi = { comandi.pcDaSpegnere = false }) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText("Spengo il PC?", style = titolo(26.sp))
        BasicText("Si spegne dopo 30 secondi, anche con un gioco aperto", style = testo(17.sp, Colori.tenue))
      }
      Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
        Pulsante("Annulla", { comandi.pcDaSpegnere = false }, Modifier.weight(1f))
        Pulsante("Spegni", { comandi.spegniPc(pulsante) }, Modifier.weight(1f), primario = true)
      }
    }
  }
  if (nuvioAperto && nuvio != null && azioniNuvio != null) PannelloNuvio(nuvio, azioniNuvio) { nuvioAperto = false }
  casa.pasti?.takeIf { pastiAperti }?.let { PannelloPasti(it, immagine) { pastiAperti = false } }
}

@Composable
private fun Menu(pagine: List<Pagina>, scelta: Pagina, onPagina: (Pagina) -> Unit, bloccata: Boolean, onBlocca: (() -> Unit)?, installa: (() -> Unit)?) {
  Column(
    Modifier.width(96.dp).fillMaxHeight().vetro(32.dp).padding(8.dp),
    Arrangement.spacedBy(8.dp),
    Alignment.CenterHorizontally,
  ) {
    Sigillo(56.dp, Modifier.padding(vertical = 6.dp))
    for (p in pagine) {
      if (p == Pagina.OPZIONI) {
        Spacer(Modifier.weight(1f))
        // Compare solo quando c'è una versione nuova.
        if (installa != null) VoceMenu(R.drawable.ic_scena, "Aggiorna", false, Colori.vetroAttivo, installa)
      }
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
