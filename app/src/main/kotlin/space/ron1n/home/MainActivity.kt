package space.ron1n.home

import android.content.SharedPreferences
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.io.File
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import space.ron1n.home.casa.Accesso
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Consumo
import space.ron1n.home.casa.ErroreCasa
import space.ron1n.home.casa.HomeAssistant
import space.ron1n.home.casa.Immagini
import space.ron1n.home.casa.Rete
import space.ron1n.home.casa.Storico
import space.ron1n.home.casa.copertine
import space.ron1n.home.casa.entra
import space.ron1n.home.casa.leggiRicordo
import space.ron1n.home.casa.scriviRicordo
import space.ron1n.home.nuvio.AccessoNuvio
import space.ron1n.home.nuvio.Nuvio
import space.ron1n.home.nuvio.ServizioNuvio
import space.ron1n.home.nuvio.StatoNuvio
import space.ron1n.home.nuvio.leggiTitoli
import space.ron1n.home.nuvio.scrivi
import space.ron1n.home.ui.AccessoCasa
import space.ron1n.home.ui.AzioniNuvio
import space.ron1n.home.ui.AzioniTablet
import space.ron1n.home.ui.Chiama
import space.ron1n.home.ui.Colori
import space.ron1n.home.ui.Fondo
import space.ron1n.home.ui.InserisciPin
import space.ron1n.home.ui.Salvaschermo
import space.ron1n.home.ui.SchermataCasa
import space.ron1n.home.ui.Sfocata
import space.ron1n.home.ui.adesso
import space.ron1n.home.ui.toccabile

/** Una casa inventata, con i comandi che la cambiano: serve solo alle prove. */
class Finta(
  val casa: StateFlow<Casa>,
  val storico: suspend (List<Consumo>) -> Map<String, Storico>,
  val immagine: suspend (String) -> ByteArray?,
  val nuvio: StatoNuvio? = null,
  val chiama: Chiama,
)

/** Perché si chiede il PIN. */
private enum class Scopo(val aiuto: String) {
  SBLOCCA("$CIFRE_PIN cifre per comandare la casa"),
  DISATTIVA("Poi il pannello non lo chiede più"),
  ATTIVA("Lo chiede dopo 2 minuti senza tocchi"),
}

private enum class Schermata {
  /** Nessuno la sta usando. Con il PIN la casa si guarda ma non si comanda. */
  BLOCCATA,
  PIN,
  CASA,
}

open class MainActivity : ComponentActivity() {
  protected open val finta: Finta? = null
  private var ultimoTocco by mutableLongStateOf(SystemClock.elapsedRealtime())

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    val preferenze = getSharedPreferences("pannello", MODE_PRIVATE)
    val opzioni = Impostazioni(preferenze)
    // Prima di disegnare, così non si vede passare l'altro tema.
    Colori.tema = tavolozza(opzioni.tema, opzioni.aspetto, eGiorno(null, LocalTime.now()))
    setContent { Pannello(preferenze, opzioni, ultimoTocco, finta) }
    if (opzioni.dedicato) dedica(true)
  }

  override fun onUserInteraction() {
    ultimoTocco = SystemClock.elapsedRealtime()
  }

  // Schermo intero anche dopo che le barre sono state richiamate.
  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (!hasFocus) return
    WindowCompat.getInsetsController(window, window.decorView).apply {
      systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      hide(WindowInsetsCompat.Type.systemBars())
    }
  }
}

/** L'accesso a Home Assistant salvato sul tablet, nella memoria privata dell'app. */
private var SharedPreferences.accesso: Accesso?
  get() = getString("token", null)?.let { Accesso(getString("indirizzo", null).orEmpty(), it) }
  set(nuovo) = edit {
    // L'indirizzo resta, così per rientrare non va riscritto.
    if (nuovo != null) putString("indirizzo", nuovo.indirizzo)
    putString("token", nuovo?.token)
  }

/** Quello che serve per rientrare in Nuvio senza un altro codice. */
private var SharedPreferences.nuvio: AccessoNuvio?
  get() = getString("nuvio", null)?.let { AccessoNuvio(it, getInt("nuvioProfilo", 0).takeIf { p -> p > 0 }) }
  set(nuovo) = edit {
    putString("nuvio", nuovo?.token)
    putInt("nuvioProfilo", nuovo?.profilo ?: 0)
  }

private const val OGNI_QUANTO_NUVIO_MS = 5 * 60_000L
private const val UN_ORA_MS = 60 * 60_000L
private const val ORE_TRA_I_CONTROLLI = 24

/** Quanto resta accesa di notte la luce dello schermo bloccato, da 0 a 1. */
private const val LUCE_NOTTE = 0.04f

private const val COMPARE_MS = 900
private const val SPARISCE_MS = 350

@Composable
private fun Pannello(preferenze: SharedPreferences, opzioni: Impostazioni, ultimoTocco: Long, finta: Finta?) {
  val pin = remember { ArchivioPin(preferenze) }
  var schermata by remember { mutableStateOf(Schermata.BLOCCATA) }
  var scopo by remember { mutableStateOf(Scopo.SBLOCCA) }
  var bloccataAlle by remember { mutableLongStateOf(0L) }
  val blocca = {
    bloccataAlle = SystemClock.elapsedRealtime()
    schermata = Schermata.BLOCCATA
  }

  var accesso by remember { mutableStateOf(preferenze.accesso) }
  fun cambiaAccesso(nuovo: Accesso?) {
    preferenze.accesso = nuovo
    accesso = nuovo
  }
  val ha = remember(accesso) { accesso?.let { a ->
      HomeAssistant(a, leggiRicordo(preferenze.getString("ricordo", null))) { preferenze.edit { putString("ricordo", it.scriviRicordo()) } }
    }
  }
  val contesto = LocalContext.current
  val immagini = remember { Immagini(File(contesto.noBackupFilesDir, "immagini")) }
  val casa = (finta?.casa ?: ha?.casa)?.collectAsState()?.value ?: Casa()
  val rete = if (finta != null) Rete.COLLEGATO else ha?.rete?.collectAsState()?.value
  LaunchedEffect(ha) { ha?.collega() }
  LaunchedEffect(rete) { if (rete == Rete.REVOCATA) cambiaAccesso(null) }

  val minuto = adesso()
  val tema = tavolozza(opzioni.tema, opzioni.aspetto, eGiorno(casa.sole?.su, minuto.toLocalTime()))
  LaunchedEffect(tema) { Colori.tema = tema }

  val attivita = LocalActivity.current
  val bassa = opzioni.notte && schermata == Schermata.BLOCCATA && eNotte(minuto.toLocalTime())
  LaunchedEffect(bassa) {
    attivita?.window?.run {
      attributes = attributes.apply { screenBrightness = if (bassa) LUCE_NOTTE else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE }
    }
  }

  val aggiornamento by Aggiornamenti.stato.collectAsState()
  LaunchedEffect(accesso?.indirizzo, rete == Rete.COLLEGATO) {
    val indirizzo = accesso?.indirizzo ?: return@LaunchedEffect
    while (rete == Rete.COLLEGATO) {
      Aggiornamenti.controlla(indirizzo)
      delay(ORE_TRA_I_CONTROLLI * UN_ORA_MS)
    }
  }

  // Senza indirizzo e chiave in local.properties Nuvio non c'è e non occupa spazio.
  val nuvio = remember {
    ServizioNuvio(BuildConfig.NUVIO_URL, BuildConfig.NUVIO_CHIAVE)
      .takeIf { it.indirizzo.isNotEmpty() && it.chiave.isNotEmpty() }
      ?.let {
        Nuvio(
          it,
          preferenze.nuvio,
          ricordati = leggiTitoli(preferenze.getString("nuvioTitoli", null)),
          onTitoli = { titoli -> preferenze.edit { putString("nuvioTitoli", titoli?.scrivi()) } },
        ) { nuovo ->
          preferenze.nuvio = nuovo
        }
      }
  }
  val statoNuvio = finta?.nuvio ?: nuvio?.stato?.collectAsState()?.value
  val immagine: suspend (String) -> ByteArray? = { percorso -> finta?.immagine?.invoke(percorso) ?: ha?.let { immagini.leggi(percorso, it::immagine) } }

  // Subito, non quando si guarda la carta: a dispositivo spento il suo indirizzo potrebbe non valere più.
  val daSalvare = casa.copertine() + (statoNuvio as? StatoNuvio.Collegato)?.titoli.orEmpty().mapNotNull { it.locandina }
  LaunchedEffect(daSalvare, rete == Rete.COLLEGATO) { daSalvare.forEach { launch { immagine(it) } } }
  // Qui e non nella schermata: il codice resta valido anche se il pannello si blocca.
  val ambito = rememberCoroutineScope()
  val azioniNuvio =
    remember(nuvio) {
      var collegamento: Job? = null
      nuvio?.let {
        AzioniNuvio(
          collega = { collegamento = ambito.launch { it.collega() } },
          annulla = { collegamento?.cancel() },
          scegli = { profilo -> ambito.launch { it.scegli(profilo) } },
          scollega = it::scollega,
        )
      }
    }
  val azioniTablet =
    AzioniTablet(
      proprietaria = remember { attivita?.proprietaria() == true },
      dedica = { attivo ->
        opzioni.dedicato = attivo
        attivita?.dedica(attivo)
        if (attivo && attivita?.proprietaria() == false) attivita.scegliSchermataIniziale()
      },
      controlla = { accesso?.let { ambito.launch { Aggiornamenti.controlla(it.indirizzo) } } },
      installa = { accesso?.let { a -> attivita?.let { ambito.launch { Aggiornamenti.installa(it, a.indirizzo) } } } },
      cambiaAccesso = { cambiaAccesso(null) },
      chiediPin = { attivo ->
        scopo = if (attivo) Scopo.ATTIVA else Scopo.DISATTIVA
        schermata = Schermata.PIN
      },
      salvaschermo = blocca,
    )
  LaunchedEffect(nuvio) {
    while (nuvio != null) {
      nuvio.aggiorna()
      delay(OGNI_QUANTO_NUVIO_MS)
    }
  }

  LaunchedEffect(schermata, ultimoTocco) {
    if (schermata == Schermata.BLOCCATA) return@LaunchedEffect
    delay(mancaAlBlocco(ultimoTocco, SystemClock.elapsedRealtime()))
    blocca()
  }
  // Senza PIN basta un tocco qualsiasi; di notte, con lo schermo abbassato, quel tocco accende e basta.
  // Il tocco che ha bloccato, per esempio su "Mostra ora", non conta.
  LaunchedEffect(ultimoTocco) { if (!opzioni.pin && ultimoTocco > bloccataAlle && schermata == Schermata.BLOCCATA) schermata = Schermata.CASA }
  BackHandler { blocca() }

  // Anche se un comando partisse per altre vie, per esempio da una tastiera, senza PIN non arriva.
  val chiama: Chiama =
    remember(ha, finta) {
      { dominio, servizio, id, dati ->
        if (opzioni.pin && schermata != Schermata.CASA) throw ErroreCasa("prima sblocca il pannello")
        if (finta != null) finta.chiama(dominio, servizio, id, dati) else ha?.chiama(dominio, servizio, id, dati)
      }
    }
  val home: @Composable () -> Unit = {
    if ((ha == null && finta == null) || rete == null) {
      AccessoCasa(
        preferenze.getString("indirizzo", null).orEmpty(),
        onEntra = { indirizzo, nome, password -> cambiaAccesso(entra(indirizzo, nome, password)) },
        onBlocca = blocca,
      )
    } else {
      SchermataCasa(
        casa,
        rete,
        chiama = chiama,
        immagine = immagine,
        storico = { prese -> finta?.storico?.invoke(prese) ?: ha?.storico(prese).orEmpty() },
        nuvio = statoNuvio,
        azioniNuvio = azioniNuvio,
        opzioni = opzioni,
        aggiornamento = aggiornamento,
        azioniTablet = azioniTablet,
        bloccata = schermata == Schermata.BLOCCATA || (schermata == Schermata.PIN && scopo == Scopo.SBLOCCA),
        onBlocca = blocca,
      )
    }
  }

  // Finché non si è entrati in Home Assistant non c'è una casa da mostrare.
  val salvaschermo = schermata == Schermata.BLOCCATA && opzioni.salvaschermo && (ha != null || finta != null)
  // La casa sotto non si disegna finché il paesaggio la copre tutta.
  var coperta by remember { mutableStateOf(false) }

  // Lo sfondo sta dentro, così si disegna una volta sola e si sfoca con il resto.
  Box(Modifier.fillMaxSize()) {
    // La casa si vede sempre; da bloccata il primo tocco non comanda, chiede il PIN.
    Sfocata(attiva = schermata == Schermata.PIN, legge = schermata == Schermata.CASA || (schermata == Schermata.BLOCCATA && !opzioni.pin && !salvaschermo)) {
      Box(Modifier.drawWithContent { if (!coperta) drawContent() }) { Fondo { home() } }
    }
    AnimatedVisibility(salvaschermo, enter = fadeIn(tween(COMPARE_MS)), exit = fadeOut(tween(SPARISCE_MS))) {
      val ferma = transition.currentState == EnterExitState.Visible && transition.targetState == EnterExitState.Visible
      DisposableEffect(ferma) {
        coperta = ferma
        onDispose { coperta = false }
      }
      Salvaschermo(casa, "Collegamento perso, riprovo da solo".takeIf { rete == Rete.PERSA })
    }
    when (schermata) {
      Schermata.BLOCCATA ->
        if (opzioni.pin || bassa || salvaschermo) {
          Box(
            Modifier.fillMaxSize().toccabile(0.dp, if (opzioni.pin) "Sblocca" else if (salvaschermo) "Apri" else "Accendi") {
              scopo = Scopo.SBLOCCA
              schermata = if (opzioni.pin) Schermata.PIN else Schermata.CASA
            }.semantics { contentDescription = if (salvaschermo) "Salvaschermo" else if (opzioni.pin) "Casa bloccata" else "Schermo abbassato" },
          )
        }
      Schermata.PIN ->
        SchermataPin(
          pin,
          scopo,
          onSbloccato = {
            if (scopo == Scopo.DISATTIVA) pin.togli()
            if (scopo != Scopo.SBLOCCA) opzioni.pin = scopo == Scopo.ATTIVA
            schermata = Schermata.CASA
          },
          onIndietro = { if (scopo == Scopo.SBLOCCA) blocca() else schermata = Schermata.CASA },
        )
      Schermata.CASA -> {}
    }
  }
}

/** La prima volta il PIN si sceglie, scrivendolo due volte; poi si inserisce. */
@Composable
private fun SchermataPin(pin: ArchivioPin, scopo: Scopo, onSbloccato: () -> Unit, onIndietro: () -> Unit) {
  val nuovo = remember { !pin.presente }
  var scelto by remember { mutableStateOf<String?>(null) }

  InserisciPin(
    titolo = if (!nuovo) "Inserisci il PIN" else if (scelto == null) "Scegli il PIN" else "Ripeti il PIN",
    aiuto = scopo.aiuto,
    onIndietro = onIndietro,
    onPin = { cifre ->
      val primo = scelto
      when {
        !nuovo && withContext(Dispatchers.Default) { pin.verifica(cifre) } -> {
          onSbloccato()
          null
        }
        !nuovo -> "PIN non valido"
        primo == null -> {
          scelto = cifre
          null
        }
        primo == cifre -> {
          withContext(Dispatchers.Default) { pin.salva(cifre) }
          onSbloccato()
          null
        }
        else -> {
          scelto = null
          "I due PIN sono diversi, ricomincia"
        }
      }
    },
  )
}
