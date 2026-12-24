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
import space.ron1n.home.casa.Rete
import space.ron1n.home.casa.Scena
import space.ron1n.home.casa.Tipo
import space.ron1n.home.casa.attesa
import space.ron1n.home.casa.descrizione
import space.ron1n.home.nuvio.StatoNuvio

/** Scene e dispositivi stanza per stanza (HOME-005), con i widget a destra (HOME-015). */
@Composable
fun PaginaCasa(
  casa: Casa,
  rete: Rete,
  comandi: Comandi,
  immagine: suspend (String) -> ByteArray?,
  onRegola: (Dispositivo) -> Unit,
  nuvio: StatoNuvio?,
  onNuvio: () -> Unit,
) {
  val robot = casa.dispositivi.filter { it.tipo == Tipo.ROBOT }
  val altri = casa.dispositivi - robot.toSet()
  val conWidget = robot.isNotEmpty() || casa.lettori.isNotEmpty() || casa.console != null || casa.ron1nos != null || nuvio != null

  Row(Modifier.fillMaxSize(), Arrangement.spacedBy(24.dp)) {
    val colonne = if (conWidget) 3 else 4
    Column(
      Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
      Arrangement.spacedBy(16.dp),
    ) {
      Griglia(casa.scene, colonne) { scena ->
        Riquadro(
          iconaScena(scena.nome),
          scena.nome,
          "Scena",
          Modifier.weight(1f),
          inCorso = comandi.inCorso(scena.id),
          onClick = { comandi.manda(scena.nome, scena.id, "scene", "turn_on") },
        )
      }
      for ((stanza, dispositivi) in altri.groupBy { it.stanza }) {
        BasicText(stanza ?: "Senza stanza", Modifier.padding(top = 8.dp), style = titolo(20.sp))
        Griglia(dispositivi, colonne) { RiquadroDispositivo(it, comandi, onRegola, Modifier.weight(1f)) }
      }
      if (rete == Rete.COLLEGATO && casa.dispositivi.isEmpty()) {
        BasicText("Nessun dispositivo: aggiungili in Home Assistant e compaiono qui", style = testo(20.sp, Colori.tenue))
      }
    }
    if (conWidget) {
      Column(
        Modifier.width(340.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
        Arrangement.spacedBy(16.dp),
      ) {
        for (l in casa.lettori) WidgetLettore(l, comandi, immagine)
        casa.console?.let { WidgetConsole(it, immagine) }
        for (r in robot) WidgetRobot(r, comandi)
        if (nuvio != null) WidgetNuvio(nuvio, immagine, onNuvio)
        casa.ron1nos?.let { WidgetRon1nos(it) }
      }
    }
  }
}

/** Una stanza alla volta, con le luci tutte accese o tutte spente (HOME-006). */
@Composable
fun PaginaStanze(
  casa: Casa,
  stanza: String?,
  comandi: Comandi,
  onStanza: (String) -> Unit,
  onRegola: (Dispositivo) -> Unit,
) {
  if (stanza == null) {
    BasicText("Assegna i dispositivi alle stanze in Home Assistant e compaiono qui", style = testo(20.sp, Colori.tenue))
    return
  }
  val qui = casa.dispositivi.filter { it.stanza == stanza }
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), Arrangement.spacedBy(20.dp)) {
    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
      for (s in casa.stanze) Scelta(s, s == stanza) { onStanza(s) }
    }
    Griglia(qui.filter { it.tipo != Tipo.ROBOT }, 4) {
      RiquadroDispositivo(it, comandi, onRegola, Modifier.weight(1f))
    }
    // Largo due riquadri: ha i suoi pulsanti.
    Griglia(qui.filter { it.tipo == Tipo.ROBOT }, 2) { WidgetRobot(it, comandi, Modifier.weight(1f)) }

    // Solo le luci: a una presa può essere attaccato un computer.
    val luci = qui.filter { it.raggiungibile && it.tipo == Tipo.LUCE }
    if (luci.isNotEmpty()) {
      Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
        Pulsante("Accendi le luci", { luci.filter { !it.acceso }.forEach(comandi::tocca) }, Modifier.weight(1f))
        Pulsante("Spegni le luci", { luci.filter { it.acceso }.forEach(comandi::tocca) }, Modifier.weight(1f))
      }
    }
  }
}

/** Le automazioni di Home Assistant: si avviano o si sospendono (HOME-010). */
@Composable
fun PaginaAutomazioni(automazioni: List<Automazione>, comandi: Comandi) {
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
            if (!a.raggiungibile) "Non disponibile" else if (a.attiva) "Attiva" else "Sospesa",
            style = testo(16.sp, if (a.raggiungibile) Colori.tenue else Colori.rossoTesto),
          )
        }
        Tondo(R.drawable.ic_riprendi, "Avvia ${a.nome}") { comandi.manda(a.nome, a.id, "automation", "trigger") }
        Interruttore(a.attiva, "Attiva o sospendi ${a.nome}") {
          comandi.manda(a.nome, a.id, "automation", if (a.attiva) "turn_off" else "turn_on")
        }
      }
    }
  }
}

@Composable
private fun RiquadroDispositivo(
  d: Dispositivo,
  comandi: Comandi,
  onRegola: (Dispositivo) -> Unit,
  modifier: Modifier = Modifier,
) {
  Riquadro(
    icona(d),
    d.nome,
    comandi.attesa(d) ?: d.copy(stanza = null).descrizione(),
    modifier,
    aspetto =
      when {
        !d.raggiungibile && !d.dorme -> Aspetto.PROBLEMA
        d.acceso -> Aspetto.ACCESO
        else -> Aspetto.SPENTO
      },
    inCorso = comandi.inCorso(d.id),
    onRegola = { onRegola(d) }.takeIf { d.regola != null && d.raggiungibile },
    onClick = { comandi.tocca(d) },
  )
}

@Composable
fun Scelta(nome: String, scelta: Boolean, onClick: () -> Unit) {
  Box(
    Modifier.toccabile(28.dp, nome, onClick = onClick)
      .vetro(28.dp, if (scelta) Colori.chiaro else Colori.vetro)
      .heightIn(min = 56.dp)
      .padding(horizontal = 28.dp)
      .semantics { selected = scelta },
    Alignment.Center,
  ) {
    BasicText(nome, style = testo(17.sp, if (scelta) Colori.suRosso else Colori.chiaro, FontWeight.SemiBold))
  }
}
