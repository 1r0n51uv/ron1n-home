package space.ron1n.home.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.ron1n.home.R
import space.ron1n.home.casa.Automazione
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.Oggi
import space.ron1n.home.casa.Rete
import space.ron1n.home.casa.Sole
import space.ron1n.home.casa.Tipo
import space.ron1n.home.casa.adesso
import space.ron1n.home.casa.attesa
import space.ron1n.home.casa.descrizione
import space.ron1n.home.casa.problema
import space.ron1n.home.casa.riepiloghi
import space.ron1n.home.nuvio.StatoNuvio

/** Scene, quello che è acceso e le stanze (HOME-005), con i widget a destra (HOME-015). */
@Composable
fun PaginaCasa(
  casa: Casa,
  rete: Rete,
  comandi: Comandi,
  immagine: suspend (String) -> ByteArray?,
  oggi: Oggi?,
  problemaConsumi: String?,
  nuvio: StatoNuvio?,
  onRegola: (Dispositivo) -> Unit,
  onStanza: (String) -> Unit,
  onConsumi: () -> Unit,
  onNuvio: () -> Unit,
  onPasti: () -> Unit,
  onConsole: () -> Unit,
) {
  Column(Modifier.fillMaxSize(), Arrangement.spacedBy(20.dp)) {
    // Le prime tre in grande, le altre sotto come riquadri.
    if (casa.scene.isNotEmpty()) {
      Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
        for (s in casa.scene.take(3)) {
          RiquadroScena(s, casa.descrizione(s), comandi.inCorso(s.id), Modifier.weight(1f)) { comandi.avvia(s, casa) }
        }
      }
    }
    Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(24.dp)) {
      Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp)) {
        Griglia(casa.scene.drop(3), 3) { s ->
          Riquadro(iconaScena(s.nome), s.nome, casa.descrizione(s), Modifier.weight(1f), inCorso = comandi.inCorso(s.id)) { comandi.avvia(s, casa) }
        }
        if (rete == Rete.COLLEGATO && casa.dispositivi.isEmpty()) {
          BasicText("Nessun dispositivo: aggiungili in Home Assistant e compaiono qui", style = testo(20.sp, Colori.tenue))
          return@Column
        }
        BasicText("Acceso adesso", style = titolo(20.sp))
        val adesso = casa.adesso()
        if (adesso.isEmpty()) BasicText("Tutto spento", style = testo(18.sp, Colori.tenue))
        Griglia(adesso, 3) { RiquadroDispositivo(it, comandi, onRegola, Modifier.weight(1f), conStanza = true) }
        val stanze = casa.riepiloghi()
        if (stanze.isNotEmpty()) BasicText("Stanze", Modifier.padding(top = 8.dp), style = titolo(20.sp))
        Griglia(stanze, 3) { r ->
          Riquadro(
            iconaStanza(r.nome),
            r.nome,
            r.testo,
            Modifier.weight(1f),
            if (r.problema) Aspetto.problema() else if (r.acceso != null) Aspetto.acceso(r.acceso) else Aspetto.spento(),
          ) {
            onStanza(r.nome)
          }
        }
        // Senza stanza non comparirebbero da nessuna parte.
        val sparsi = casa.dispositivi.filter { it.stanza == null && it.tipo != Tipo.ROBOT }
        if (sparsi.isNotEmpty()) BasicText("Senza stanza", Modifier.padding(top = 8.dp), style = titolo(20.sp))
        Griglia(sparsi, 3) { RiquadroDispositivo(it, comandi, onRegola, Modifier.weight(1f)) }
      }
      Column(Modifier.width(340.dp).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp)) {
        if (casa.rifiuti.isNotEmpty()) WidgetRifiuti(casa.rifiuti)
        casa.pasti?.let { WidgetPasti(it, immagine, onApri = onPasti) }
        val guarda =
          @Composable {
            WidgetGuarda(casa.lettori.firstOrNull(), casa.ultimoVisto, nuvio, comandi, immagine, onNuvio, onRiproduci = casa.riproduceSu?.let { tv -> { comandi.riproduci(it, tv) } })
          }
        if (casa.lettori.isNotEmpty()) guarda()
        for (l in casa.lettori.drop(1)) WidgetLettore(l, comandi, immagine)
        casa.console?.takeIf { it.gioco != null }?.let { WidgetConsole(it, casa.accendePs5, comandi, immagine, onConsole) }
        casa.pc?.takeIf { it.inGioco }?.let { WidgetPc(it, casa.accendePc, casa.spegnePc, comandi, immagine) }
        for (r in casa.dispositivi.filter { it.tipo == Tipo.ROBOT }) WidgetRobot(r, comandi)
        if (casa.consumi.isNotEmpty()) WidgetConsumi(oggi, problemaConsumi, onConsumi)
        if (casa.automazioni.isNotEmpty()) WidgetAutomazioni(casa.automazioni, casa.sole, comandi)
        if (casa.lettori.isEmpty() && (nuvio != null || casa.ultimoVisto != null)) guarda()
        casa.console?.takeIf { it.gioco == null }?.let { WidgetConsole(it, casa.accendePs5, comandi, immagine, onConsole) }
        casa.pc?.takeIf { !it.inGioco }?.let { WidgetPc(it, casa.accendePc, casa.spegnePc, comandi, immagine) }
        casa.ron1nos?.let { WidgetRon1nos(it) }
      }
    }
  }
}

/** Una stanza alla volta: la luce scelta con i suoi comandi, poi le altre luci e le prese (HOME-006). */
@Composable
fun PaginaStanze(casa: Casa, stanza: String?, comandi: Comandi, onStanza: (String) -> Unit) {
  if (stanza == null) {
    BasicText("Assegna i dispositivi alle stanze in Home Assistant e compaiono qui", style = testo(20.sp, Colori.tenue))
    return
  }
  var scelta by remember(stanza) { mutableStateOf<String?>(null) }
  val qui = casa.dispositivi.filter { it.stanza == stanza }
  val regolabili = qui.filter { it.regola != null && it.raggiungibile }
  val luce = regolabili.firstOrNull { it.id == scelta } ?: regolabili.firstOrNull { it.acceso } ?: regolabili.firstOrNull()
  val scegli = { d: Dispositivo -> scelta = d.id }

  Column(Modifier.fillMaxSize(), Arrangement.spacedBy(20.dp)) {
    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
      for (s in casa.stanze) Scelta(s, s == stanza) { onStanza(s) }
    }
    Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(16.dp)) {
      if (luce != null) {
        Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp)) {
          Box(Modifier.fillMaxWidth().vetro(28.dp).padding(24.dp)) {
            // Un'altra luce è un altro cursore: non deve ereditare il valore della prima.
            key(luce.id) {
              ComandiLuce(
                luce,
                comandi.attesa(luce) ?: luce.copy(stanza = null).descrizione(),
                problema = false,
                onInterruttore = { comandi.tocca(luce) },
                onRegola = { comandi.manda(luce.nome, luce.id, "light", "turn_on", it) },
              )
            }
          }
          // Solo le luci: a una presa può essere attaccato un computer.
          val luci = qui.filter { it.raggiungibile && it.tipo == Tipo.LUCE }
          if (luci.size > 1) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
              Pulsante("Accendi le luci", { luci.filter { !it.acceso }.forEach(comandi::tocca) }, Modifier.weight(1f))
              Pulsante("Spegni le luci", { luci.filter { it.acceso }.forEach(comandi::tocca) }, Modifier.weight(1f))
            }
          }
        }
      }
      Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp)) {
        val colonne = if (luce != null) 2 else 4
        val altre = qui.filter { it.tipo == Tipo.LUCE && it.id != luce?.id }
        Gruppo(if (luce != null) "Altre luci" else "Luci", altre, colonne, comandi, scegli)
        Gruppo("Prese", qui.filter { it.tipo == Tipo.PRESA }, colonne, comandi, scegli)
        Gruppo("TV", qui.filter { it.tipo == Tipo.TV }, colonne, comandi, scegli)
        // Largo due riquadri: ha i suoi pulsanti.
        Griglia(qui.filter { it.tipo == Tipo.ROBOT }, colonne / 2) { WidgetRobot(it, comandi, Modifier.weight(1f)) }
      }
    }
  }
}

@Composable
private fun Gruppo(nome: String, dispositivi: List<Dispositivo>, colonne: Int, comandi: Comandi, onRegola: (Dispositivo) -> Unit) {
  if (dispositivi.isEmpty()) return
  BasicText(nome, style = titolo(20.sp))
  Griglia(dispositivi, colonne) { RiquadroDispositivo(it, comandi, onRegola, Modifier.weight(1f)) }
}

/** Le automazioni di Home Assistant: si avviano o si sospendono (HOME-010). */
@Composable
fun PaginaAutomazioni(automazioni: List<Automazione>, sole: Sole?, comandi: Comandi) {
  if (automazioni.isEmpty()) {
    BasicText("Nessuna automazione: creale in Home Assistant e compaiono qui", style = testo(20.sp, Colori.tenue))
    return
  }
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
    for (a in automazioni) {
      Row(
        Modifier.fillMaxWidth().vetro(28.dp).padding(horizontal = 20.dp, vertical = 14.dp),
        Arrangement.spacedBy(16.dp),
        Alignment.CenterVertically,
      ) {
        Column(Modifier.weight(1f)) {
          BasicText(a.nome, style = testo(20.sp, peso = FontWeight.SemiBold))
          BasicText(
            a.descrizione(sole, adesso()),
            style = testo(16.sp, if (a.raggiungibile) Colori.tenue else Colori.rossoTesto),
          )
        }
        Tondo(R.drawable.ic_riprendi, "Avvia ${a.nome}") { comandi.manda(a.nome, a.id, "automation", "trigger") }
        Interruttore(a.attiva, "Attiva o sospendi ${a.nome}") { comandi.sospendi(a) }
      }
    }
  }
}

@Composable
fun RiquadroDispositivo(
  d: Dispositivo,
  comandi: Comandi,
  onRegola: ((Dispositivo) -> Unit)?,
  modifier: Modifier = Modifier,
  conStanza: Boolean = false,
  lungo: Boolean = true,
) {
  Riquadro(
    icona(d),
    d.nome,
    comandi.attesa(d) ?: (if (conStanza) d else d.copy(stanza = null)).descrizione(),
    modifier,
    aspetto =
      when {
        d.problema -> Aspetto.problema()
        d.acceso -> Aspetto.acceso(d.tipo)
        else -> Aspetto.spento()
      },
    inCorso = comandi.inCorso(d.id),
    onRegola = onRegola?.let { { it(d) } }?.takeIf { d.regola != null && d.raggiungibile },
    lungo = lungo,
    righe = 2,
    onClick = { comandi.tocca(d) },
  )
}

@Composable
fun Scelta(nome: String, scelta: Boolean, onClick: () -> Unit) {
  Box(
    Modifier.toccabile(28.dp, nome, onClick = onClick)
      .vetro(28.dp, if (scelta) Colori.pieno else Colori.vetro)
      .heightIn(min = 56.dp)
      .padding(horizontal = 28.dp)
      .semantics { selected = scelta },
    Alignment.Center,
  ) {
    BasicText(nome, style = testo(17.sp, if (scelta) Colori.suPieno else Colori.testo, FontWeight.SemiBold))
  }
}
