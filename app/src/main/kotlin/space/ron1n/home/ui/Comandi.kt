package space.ron1n.home.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import space.ron1n.home.casa.Automazione
import space.ron1n.home.casa.AzioneBase
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.ComandoPs5
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.ErroreCasa
import space.ron1n.home.casa.GiocoPs5
import space.ron1n.home.casa.InterruttoreRobot
import space.ron1n.home.casa.Lettore
import space.ron1n.home.casa.LucePs5
import space.ron1n.home.casa.PS5_AVVIA
import space.ron1n.home.casa.PS5_GIOCO
import space.ron1n.home.casa.PS5_LUCE
import space.ron1n.home.casa.RIPRODUCI
import space.ron1n.home.casa.Regolazione
import space.ron1n.home.casa.Routine
import space.ron1n.home.casa.Scena
import space.ron1n.home.casa.SceltaRobot
import space.ron1n.home.casa.Tasto
import space.ron1n.home.casa.Tipo
import space.ron1n.home.casa.VolumeRobot
import space.ron1n.home.casa.acceso
import space.ron1n.home.casa.attesa
import space.ron1n.home.casa.coinvolti
import space.ron1n.home.casa.comando
import space.ron1n.home.casa.haRisposto
import space.ron1n.home.casa.problema
import space.ron1n.home.nuvio.Titolo

private const val AVVISO_MS = 5000L

// La TV viene interrogata ogni 10 secondi circa, e per accendersi ci mette.
private const val ATTESA_MS = 25_000L

// Una TV che dorme prima torna in rete e poi Home Assistant se ne accorge.
private const val RISVEGLIO_MS = 90_000L

// Una PlayStation a riposo o un PC spento devono anche farsi vivi con Home Assistant. Il PC, se è stato spento da
// poco, aspetta prima che la sua presa si spenga: 3 minuti e poco più.
private const val ACCENSIONE_MS = 330_000L

// c0n50le aspetta 30 secondi prima di spegnere, e il suo silenzio si nota dopo 3 minuti.
private const val SPEGNIMENTO_MS = 270_000L

// Lo script chiama la TV per un minuto e mezzo e poi l'aspetta ancora (INFRA-019 nel repo `ron1n`), poi le dà qualche secondo e apre il titolo.
private const val TV_SPENTA_MS = 180_000L
private const val APERTURA_MS = 15_000L

/** Chiama un servizio di Home Assistant: dominio, servizio, entità e dati. */
typealias Chiama = suspend (String, String, String, JsonObject?) -> Unit

/** I comandi mandati e non ancora confermati, uguali per tutte le pagine. */
@Stable
class Comandi(private val ambito: CoroutineScope, private val chiama: Chiama) {
  // I dispositivi toccati, com'erano al tocco, finché Home Assistant non
  // conferma il nuovo stato; il resto finché il comando non è arrivato.
  private val attese = mutableStateMapOf<String, Dispositivo>()
  private val inCorso = mutableStateListOf<String>()
  var avviso by mutableStateOf<String?>(null)
    private set

  /** Cosa si sta aspettando dalla TV: resta finché non si accende, e non è un problema come può esserlo un [avviso]. */
  var annuncio by mutableStateOf<String?>(null)
    private set

  private var tvAccese by mutableStateOf(emptySet<String>())

  fun attesa(d: Dispositivo): String? = attese[d.id]?.attesa()

  fun inCorso(id: String) = id in attese || id in inCorso

  fun aggiorna(casa: Casa) {
    tvAccese = casa.dispositivi.filter { it.tipo == Tipo.TV && it.acceso }.map { it.id }.toSet()
    for (d in casa.dispositivi) attese[d.id]?.let { if (d.haRisposto(it)) attese -= d.id }
    if (casa.console?.accesa == true) casa.accendePs5?.let { inCorso -= it }
    if (casa.pc?.acceso == true) casa.accendePc?.let { inCorso -= it }
    if (casa.pc?.acceso == false) casa.spegnePc?.let { inCorso -= it }
  }

  suspend fun scadenzaAvviso() {
    if (avviso == null) return
    delay(AVVISO_MS)
    avviso = null
  }

  /** Il dispositivo che si sta per spegnere, finché non si risponde. */
  var daConfermare by mutableStateOf<Dispositivo?>(null)

  fun tocca(d: Dispositivo) {
    if (d.conferma && d.acceso && d.raggiungibile) daConfermare = d else esegui(d)
  }

  fun conferma() {
    daConfermare?.let(::esegui)
    daConfermare = null
  }

  /** Avvia una scena e dice per nome chi non può rispondere (HOME-005). */
  fun avvia(scena: Scena, casa: Casa) {
    manda(scena.nome, scena.id, "scene", "turn_on")
    val muti = casa.coinvolti(scena).filter { it.problema }
    if (muti.isNotEmpty()) avviso = "${scena.nome}: ${muti.joinToString(", ") { it.nome }} non risponde".let { if (muti.size > 1) it.replace("risponde", "rispondono") else it }
  }

  fun sospendi(a: Automazione) = manda(a.nome, a.id, "automation", if (a.attiva) "turn_off" else "turn_on")

  private fun esegui(d: Dispositivo) {
    if (d.dorme && d.risveglio != null) return comanda(d, "script", "turn_on", d.risveglio, RISVEGLIO_MS)
    val (dominio, servizio) = d.comando()
    comanda(d, dominio, servizio)
  }

  /** Un comando che cambia lo stato del dispositivo: aspetta la conferma. [id] è un'altra entità solo per il risveglio. */
  fun comanda(d: Dispositivo, dominio: String, servizio: String, id: String = d.id, attesa: Long = ATTESA_MS) {
    val puo = d.raggiungibile || id != d.id
    if (!puo) avviso = if (d.dorme) "${d.nome}: spenta da tanto, accendila dal telecomando" else "${d.nome}: non raggiungibile"
    if (!puo || d.id in attese) return
    attese[d.id] = d
    ambito.launch {
      try {
        chiama(dominio, servizio, id, null)
        withTimeoutOrNull(attesa) { snapshotFlow { d.id in attese }.first { !it } }
          ?: run { avviso = "${d.nome}: non ha ancora risposto" }
      } catch (e: ErroreCasa) {
        avviso = "${d.nome}: ${e.message}"
      } finally {
        attese -= d.id
      }
    }
  }

  /** Accende la PlayStation o il PC con il suo [script] e aspetta che si faccia vivo ([aggiorna]). */
  fun accendi(nome: String, script: String) = finche(nome, script, "script", "turn_on", ACCENSIONE_MS, "non ha ancora risposto")

  /** Se si sta chiedendo conferma prima di spegnere il PC. */
  var pcDaSpegnere by mutableStateOf(false)

  /** Il PC lo spegne c0n50le, quando vede premuto [pulsante]. */
  fun spegniPc(pulsante: String) {
    pcDaSpegnere = false
    finche("PC", pulsante, "input_button", "press", SPEGNIMENTO_MS, "è ancora acceso, spegnilo da lì")
  }

  /** Un comando in corso finché [aggiorna] non ne vede l'effetto; se non arriva in tempo si dice [altrimenti]. */
  private fun finche(nome: String, id: String, dominio: String, servizio: String, attesa: Long, altrimenti: String) {
    if (id in inCorso) return
    inCorso += id
    ambito.launch {
      try {
        chiama(dominio, servizio, id, null)
        withTimeoutOrNull(attesa) { snapshotFlow { id in inCorso }.first { !it } } ?: run { avviso = "$nome: $altrimenti" }
      } catch (e: ErroreCasa) {
        avviso = "$nome: ${e.message}"
      } finally {
        inCorso -= id
      }
    }
  }

  /** Un tasto del telecomando della TV. */
  fun premi(l: Lettore, tasto: Tasto) {
    if (l.telecomando != null) manda(l.nome, l.telecomando, "remote", "send_command", buildJsonObject { put("command", tasto.comando) })
  }

  /**
   * Riprende un titolo sulla [tv] (HOME-018). Se è spenta la accende lo script, e può volerci un minuto: intanto lo si dice, e un
   * altro tocco non fa ripartire tutto da capo.
   */
  fun riproduci(t: Titolo, tv: String) {
    if (RIPRODUCI in inCorso) return
    val dati = buildJsonObject {
      putJsonObject("variables") {
        put("tv", tv)
        put("titolo", t.id)
      }
    }
    if (tv in tvAccese) {
      avviso = "${t.nome}: si apre sulla TV"
      return manda(t.nome, RIPRODUCI, "script", "turn_on", dati)
    }
    avviso = null
    annuncio = "${t.nome}: accendo la TV"
    esegui(t.nome, RIPRODUCI) {
      try {
        chiama("script", "turn_on", RIPRODUCI, dati)
        withTimeoutOrNull(TV_SPENTA_MS) { snapshotFlow { tv in tvAccese }.first { it } } ?: throw ErroreCasa("la TV non si è accesa")
      } finally {
        annuncio = null
      }
      avviso = "${t.nome}: si apre sulla TV"
      delay(APERTURA_MS)
    }
  }

  /** Prima si sceglie il gioco, poi si preme "avvia": la console li vuole in quest'ordine. */
  fun avviaGioco(g: GiocoPs5) {
    if (PS5_AVVIA in inCorso) return
    avviso = "${g.nome}: si apre sulla PlayStation"
    esegui(g.nome, PS5_AVVIA) {
      chiama("select", "select_option", PS5_GIOCO, opzione(g.opzione))
      chiama("button", "press", PS5_AVVIA, null)
    }
  }

  fun cambiaLuce(l: LucePs5) = manda("Luce della PlayStation", PS5_LUCE, "select", "select_option", opzione(l.opzione))

  /** Il comando della PlayStation che si sta per mandare, finché non si risponde. */
  var ps5DaConfermare by mutableStateOf<ComandoPs5?>(null)

  fun confermaPs5(id: String) {
    ps5DaConfermare = null
    manda("PlayStation", id, "button", "press")
  }

  /** Fa suonare il robot. */
  fun trova(d: Dispositivo) {
    esegui(d.nome, d.id) {
      chiama("vacuum", "locate", d.id, null)
      avviso = "${d.nome}: si fa sentire"
    }
  }

  /** Una pulizia preparata nell'app. Home Assistant non dice niente se il pulsante manca, quindi lo si dice qui. */
  fun avvia(r: Routine) {
    if (!r.pronta) {
      avviso = "${r.nome}: ora non disponibile, il cloud del robot non risponde"
      return
    }
    esegui(r.nome, r.id) {
      chiama("button", "press", r.id, null)
      avviso = "${r.nome}: pulizia avviata"
    }
  }

  fun regola(s: SceltaRobot, voce: String) {
    val nome = s.regolazione.titolo
    if (s.regolazione == Regolazione.ASPIRAZIONE) manda(nome, s.id, "vacuum", "set_fan_speed", buildJsonObject { put("fan_speed", voce) })
    else manda(nome, s.id, "select", "select_option", opzione(voce))
  }

  fun cambia(i: InterruttoreRobot) {
    if (i.acceso == null) avviso = "${i.nome}: il robot non risponde"
    else manda(i.nome, i.id, "switch", if (i.acceso) "turn_off" else "turn_on")
  }

  fun volume(v: VolumeRobot, a: Int) = manda("Volume del robot", v.id, "number", "set_value", buildJsonObject { put("value", a.coerceIn(0, 100)) })

  /** Avvia o ferma un lavoro della base: per avviarlo il robot deve esserci sopra. */
  fun lavora(a: AzioneBase, robot: Dispositivo) {
    when {
      !a.pronta -> avviso = "${a.cosa.nome}: la base non risponde"
      !a.inCorso && robot.stato != "docked" -> avviso = "${a.cosa.nome}: prima il robot deve tornare alla base"
      else -> manda(a.cosa.nome, a.id, "switch", if (a.inCorso) "turn_off" else "turn_on")
    }
  }

  private fun opzione(voce: String) = buildJsonObject { put("option", voce) }

  /** Un comando che finisce quando Home Assistant lo ha eseguito. */
  fun manda(nome: String, id: String, dominio: String, servizio: String, dati: JsonObject? = null) = esegui(nome, id) { chiama(dominio, servizio, id, dati) }

  private fun esegui(nome: String, id: String, comando: suspend () -> Unit) {
    if (id in inCorso) return
    inCorso += id
    ambito.launch {
      try {
        comando()
      } catch (e: ErroreCasa) {
        avviso = "$nome: ${e.message}"
      } finally {
        inCorso -= id
      }
    }
  }
}

@Composable
fun rememberComandi(casa: Casa, chiama: Chiama): Comandi {
  val ambito = rememberCoroutineScope()
  val comandi = remember(chiama) { Comandi(ambito, chiama) }
  LaunchedEffect(casa) { comandi.aggiorna(casa) }
  LaunchedEffect(comandi.avviso) { comandi.scadenzaAvviso() }
  return comandi
}
