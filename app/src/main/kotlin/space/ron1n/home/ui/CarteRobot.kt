package space.ron1n.home.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.ron1n.home.R
import space.ron1n.home.casa.AzioneBase
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.LavoroBase
import space.ron1n.home.casa.LavoroStanza
import space.ron1n.home.casa.Regolazione
import space.ron1n.home.casa.Robot
import space.ron1n.home.casa.Routine
import space.ron1n.home.casa.SceltaRobot
import space.ron1n.home.casa.Tipo
import space.ron1n.home.casa.perStanza

private const val PASSO_VOLUME = 10

/** Quello che ora non si può usare resta al suo posto, ma si vede che è fermo. */
private const val FERMO = 0.45f

/** Le pulizie preparate nell'app: una stanza per riga, con aspira e lava. */
@Composable
fun CartaPulizie(p: Posto, robot: Robot, comandi: Comandi, modifier: Modifier) {
  val prima = robot.routine.firstOrNull() ?: return Essenziale(p, R.drawable.ic_robot, "Pulizie", "Creale nell'app del robot", modifier)
  if (p.larga == 1) {
    val sotto = if (comandi.inCorso(prima.id)) "Si avvia" else if (prima.pronta) prima.lavoro?.nome ?: "Pulizia" else "Non disponibile"
    return Essenziale(p, prima.icona, prima.stanza ?: prima.nome, sotto, modifier, tinte = Colori.tondoSuVetro(Tipo.ROBOT), onClick = { comandi.avvia(prima) })
  }
  if (p.alta == 1) {
    return Row(modifier.vetro(28.dp).fillMaxSize().padding(horizontal = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
      for (x in robot.routine.take(p.larga)) Tasto(x.nome, Modifier.weight(1f), comandi.inCorso(x.id), x.pronta) { comandi.avvia(x) }
    }
  }
  Scheda(modifier, scorre = true, spazio = 10.dp) {
    Titolo("Pulizie", if (robot.routine.none { it.pronta }) "Il cloud del robot non risponde" else null)
    val stanze = robot.routine.perStanza()
    Griglia(stanze.filterKeys { it != null }.toList(), p.larga / 2) { (stanza, sue) ->
      Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        BasicText(stanza.orEmpty(), Modifier.weight(1f), style = testo(17.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        for (x in sue) Tasto(x.lavoro?.nome ?: x.nome, inCorso = comandi.inCorso(x.id), pronto = x.pronta, descrizione = x.nome) { comandi.avvia(x) }
      }
    }
    Griglia(stanze[null].orEmpty(), p.larga) { x -> Tasto(x.nome, Modifier.weight(1f), comandi.inCorso(x.id), x.pronta) { comandi.avvia(x) } }
  }
}

/** Modo, potenza, acqua e percorso: valgono per la prossima pulizia avviata da qui, le routine hanno i loro. */
@Composable
fun CartaModo(p: Posto, r: Dispositivo, robot: Robot, comandi: Comandi, modifier: Modifier) {
  if (p.alta == 1 || p.larga == 1) {
    val s = robot.scelta(Regolazione.MODO) ?: robot.pulizia.firstOrNull()
    return Essenziale(p, R.drawable.ic_regola, s?.valore(r) ?: "Come pulisce", s?.regolazione?.titolo, modifier)
  }
  Scheda(modifier, scorre = true) {
    Titolo("Come pulisce", "Non raggiungibile".takeIf { !r.raggiungibile })
    if (r.raggiungibile) for (s in robot.pulizia) Opzioni(s, comandi)
  }
}

/** Svuota, lava e asciuga; con più posto anche quanto svuota. */
@Composable
fun CartaBase(p: Posto, r: Dispositivo, robot: Robot, comandi: Comandi, modifier: Modifier) {
  val prima = robot.base.firstOrNull() ?: return Essenziale(p, R.drawable.ic_casa, "Base", null, modifier)
  @Composable
  fun Azione(a: AzioneBase, lato: Dp) {
    val (fondo, colore) = if (a.inCorso) Colori.tondoSuVetro(Tipo.ROBOT) else Colori.vetroForte to Colori.testo
    Box(Modifier.size(lato), Alignment.Center) {
      Icona(a.cosa.icona, fondo, colore, lato)
      if (comandi.inCorso(a.id)) Caricamento(colore, Modifier.matchParentSize())
    }
  }
  @Composable
  fun Tondo(a: AzioneBase, lato: Dp) =
    Box(Modifier.toccabile(lato / 2, a.verbo) { comandi.lavora(a, r) }.semantics { contentDescription = if (a.inCorso) "Ferma: ${a.cosa.nome}" else a.cosa.nome }.alpha(if (a.pronta) 1f else FERMO)) { Azione(a, lato) }
  when {
    p.larga == 1 && p.alta == 1 ->
      Essenziale(p, prima.cosa.icona, prima.verbo, robot.avvisi.firstOrNull() ?: "Base", modifier, tinte = if (prima.inCorso) Colori.tondoSuVetro(Tipo.ROBOT) else Colori.vetroForte to Colori.testo, onClick = { comandi.lavora(prima, r) })
    p.alta == 1 ->
      Row(modifier.vetro(28.dp).fillMaxSize().padding(horizontal = 16.dp), Arrangement.SpaceEvenly, Alignment.CenterVertically) { for (a in robot.base) Tondo(a, 56.dp) }
    p.larga == 1 ->
      Column(modifier.vetro(28.dp).fillMaxSize().padding(vertical = 12.dp), Arrangement.SpaceEvenly, Alignment.CenterHorizontally) { for (a in robot.base.take(p.alta * 3 / 2)) Tondo(a, 48.dp) }
    else ->
      Scheda(modifier, scorre = true, spazio = 10.dp) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
          BasicText("Base del robot", Modifier.weight(1f), style = testo(18.sp, peso = FontWeight.SemiBold), maxLines = 1)
          val avviso = robot.avvisi.firstOrNull()
          if (avviso != null) BasicText(avviso, Modifier.widthIn(max = 180.dp), style = testo(15.sp, Colori.rossoTesto), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(Modifier.fillMaxWidth()) {
          for (a in robot.base) {
            Column(
              Modifier.weight(1f).toccabile(24.dp, a.verbo) { comandi.lavora(a, r) }.semantics { stateDescription = if (a.inCorso) "${a.cosa.nome}, in corso" else "fermo" }.padding(vertical = 8.dp).alpha(if (a.pronta) 1f else FERMO),
              Arrangement.spacedBy(8.dp),
              Alignment.CenterHorizontally,
            ) {
              Azione(a, 56.dp)
              BasicText(a.verbo, style = testo(15.sp, peso = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
        if (p.alta > 2 && r.raggiungibile) robot.scelta(Regolazione.SVUOTAMENTO)?.let { Opzioni(it, comandi) }
      }
  }
}

/** Voce, non disturbare e blocco bambini. */
@Composable
fun CartaOpzioni(p: Posto, r: Dispositivo, robot: Robot, comandi: Comandi, modifier: Modifier) {
  if (p.alta == 1 || p.larga == 1) {
    val i = robot.interruttori.firstOrNull()
    return if (i != null) Essenziale(p, R.drawable.ic_notte, i.nome, if (i.acceso == null) "Non risponde" else if (i.acceso) "Attivo" else "Spento", modifier, tinte = if (i.acceso == true) Colori.tondoSuVetro(Tipo.ROBOT) else Colori.vetroForte to Colori.testo, onClick = { comandi.cambia(i) })
    else Essenziale(p, R.drawable.ic_volume_piu, "Volume", robot.volume?.let { "${it.ora}%" }, modifier)
  }
  Scheda(modifier, scorre = true, spazio = 10.dp) {
    Titolo("Opzioni del robot", "Non raggiungibile".takeIf { !r.raggiungibile })
    robot.volume?.let { v ->
      Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        BasicText("Volume", Modifier.weight(1f), style = testo(17.sp))
        Tondo(R.drawable.ic_volume_meno, "Abbassa la voce del robot", lato = 44.dp) { comandi.volume(v, v.ora - PASSO_VOLUME) }
        BasicText("${v.ora}%", style = numeri(16.sp))
        Tondo(R.drawable.ic_volume_piu, "Alza la voce del robot", lato = 44.dp) { comandi.volume(v, v.ora + PASSO_VOLUME) }
      }
    }
    for (i in robot.interruttori) {
      Row(Modifier.fillMaxWidth().alpha(if (i.acceso == null) FERMO else 1f), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        BasicText(i.nome, Modifier.weight(1f), style = testo(17.sp))
        Interruttore(i.acceso == true, i.nome) { comandi.cambia(i) }
      }
    }
  }
}

/** Una regolazione con le sue opzioni, quella di adesso piena. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Opzioni(s: SceltaRobot, comandi: Comandi) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    BasicText(s.regolazione.titolo, style = testo(15.sp, Colori.tenue))
    FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
      for (o in s.opzioni) Tasto(s.regolazione.nome(o), scelto = o == s.ora) { comandi.regola(s, o) }
    }
  }
}

/** Un pulsante basso con la sola scritta; [descrizione] la completa per TalkBack. */
@Composable
private fun Tasto(nome: String, modifier: Modifier = Modifier, inCorso: Boolean = false, pronto: Boolean = true, scelto: Boolean? = null, descrizione: String = nome, onClick: () -> Unit) {
  val colore = if (scelto == true) Colori.suPieno else Colori.testo
  Box(
    modifier
      .toccabile(24.dp, descrizione, onClick = onClick)
      .vetro(24.dp, if (scelto == true) Colori.pieno else Colori.vetroForte)
      .height(48.dp)
      .padding(horizontal = 14.dp)
      .alpha(if (pronto) 1f else FERMO)
      .semantics {
        contentDescription = descrizione
        if (scelto != null) selected = scelto
      },
    Alignment.Center,
  ) {
    BasicText(nome, Modifier.alpha(if (inCorso) 0f else 1f), style = testo(16.sp, colore, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
    if (inCorso) Caricamento(colore, Modifier.size(24.dp))
  }
}

private fun SceltaRobot.valore(r: Dispositivo) = if (r.raggiungibile) ora?.let { regolazione.nome(it) } else "Non raggiungibile"

private val AzioneBase.verbo
  get() = if (inCorso) "Ferma" else cosa.nome

private val Routine.icona
  @DrawableRes get() = if (lavoro == LavoroStanza.LAVA) R.drawable.ic_lava else R.drawable.ic_robot

private val LavoroBase.icona
  @DrawableRes
  get() =
    when (this) {
      LavoroBase.SVUOTA -> R.drawable.ic_svuota
      LavoroBase.LAVA -> R.drawable.ic_lava
      LavoroBase.ASCIUGA -> R.drawable.ic_meteo_vento
    }
