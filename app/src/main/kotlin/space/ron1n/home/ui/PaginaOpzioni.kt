package space.ron1n.home.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.ron1n.home.Aggiornamento
import space.ron1n.home.Aspetti
import space.ron1n.home.BuildConfig
import space.ron1n.home.Home
import space.ron1n.home.Impostazioni
import space.ron1n.home.Principale
import space.ron1n.home.Tema

/** Quello che la pagina Opzioni può fare fuori dalle [Impostazioni]. */
class AzioniTablet(
  /** Vero se l'app è proprietaria del tablet e può impedire di uscirne. */
  val proprietaria: Boolean,
  val dedica: (Boolean) -> Unit,
  val controlla: () -> Unit,
  val installa: () -> Unit,
  val cambiaAccesso: () -> Unit,
  /** Chiede il PIN di adesso per spegnerlo, o ne fa scegliere uno per accenderlo. */
  val chiediPin: (Boolean) -> Unit,
  val salvaschermo: () -> Unit,
)

/** Le scelte del pannello (HOME-011, HOME-012): valgono subito. */
@Composable
fun PaginaOpzioni(opzioni: Impostazioni, aggiornamento: Aggiornamento, azioni: AzioniTablet, onModifica: () -> Unit) {
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp)) {
    Voce("Schermata principale", "Quella con cui si apre il pannello") {
      for (p in Principale.entries) Scelta(p.nome, opzioni.principale == p) { opzioni.principale = p }
    }
    Voce("Home", if (opzioni.home == Home.BENTO) "Tieni premuto un riquadro per spostarlo; dall'angolo si ridimensiona" else opzioni.home.sotto) {
      if (opzioni.home == Home.BENTO) Pulsante("Modifica", onModifica)
      for (h in Home.entries) Scelta(h.nome, opzioni.home == h) { opzioni.home = h }
    }
    Voce("Salvaschermo", "Paesaggi animati dopo 2 minuti senza tocchi, con l'ora e la casa") {
      if (opzioni.salvaschermo) Pulsante("Mostra ora", azioni.salvaschermo)
      Interruttore(opzioni.salvaschermo, "Salvaschermo") { opzioni.salvaschermo = !opzioni.salvaschermo }
    }
    Voce("Tema", if (opzioni.tema == Tema.RON1N) "Nero e rosso, sempre scuro" else "Riquadri di vetro su sfondo colorato") {
      for (t in Tema.entries) Scelta(t.nome, opzioni.tema == t) { opzioni.tema = t }
    }
    if (opzioni.tema == Tema.VETRO) {
      Voce("Aspetto", if (opzioni.aspetto == Aspetti.AUTOMATICO) "Chiaro di giorno, scuro dal tramonto" else null) {
        for (a in Aspetti.entries) Scelta(a.nome, opzioni.aspetto == a) { opzioni.aspetto = a }
      }
    }
    Voce("PIN", if (opzioni.pin) "Lo chiede dopo 2 minuti senza tocchi" else "Chiunque sia davanti al tablet comanda la casa") {
      Interruttore(opzioni.pin, "PIN") { azioni.chiediPin(!opzioni.pin) }
    }
    Voce("Luminosità di notte", "Dalle 23 alle 7, dopo 2 minuti senza tocchi, lo schermo si abbassa") {
      Interruttore(opzioni.notte, "Luminosità di notte") { opzioni.notte = !opzioni.notte }
    }
    Voce(
      "Tablet dedicato",
      if (azioni.proprietaria) "Parte all'accensione e da qui non si esce"
      else "Parte all'accensione e il tasto Home torna qui, dopo averlo scelto nelle impostazioni del tablet",
    ) {
      Interruttore(opzioni.dedicato, "Tablet dedicato") { azioni.dedica(!opzioni.dedicato) }
    }
    val (sotto, problema) =
      when (aggiornamento) {
        is Aggiornamento.Nessuno -> null to null
        is Aggiornamento.Disponibile -> "La ${aggiornamento.versione.nome} è pronta" to aggiornamento.problema
        is Aggiornamento.InCorso -> "Installo la ${aggiornamento.versione.nome}" to null
      }
    Voce("Versione ${BuildConfig.VERSION_NAME}", problema ?: sotto ?: "Il controllo si ripete ogni giorno", problema != null) {
      when (aggiornamento) {
        is Aggiornamento.Nessuno -> Pulsante("Controlla", azioni.controlla)
        is Aggiornamento.Disponibile -> Pulsante("Aggiorna", azioni.installa, primario = true)
        is Aggiornamento.InCorso -> {}
      }
    }
    Voce("Home Assistant", "Entra con un altro utente o cambia indirizzo") { Pulsante("Cambia accesso", azioni.cambiaAccesso) }
  }
}

@Composable
private fun Voce(nome: String, sotto: String?, problema: Boolean = false, comandi: @Composable () -> Unit) {
  Scheda {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
      Column(Modifier.weight(1f)) {
        BasicText(nome, style = testo(19.sp, peso = FontWeight.SemiBold))
        if (sotto != null) BasicText(sotto, style = testo(16.sp, if (problema) Colori.rossoTesto else Colori.tenue))
      }
      comandi()
    }
  }
}
