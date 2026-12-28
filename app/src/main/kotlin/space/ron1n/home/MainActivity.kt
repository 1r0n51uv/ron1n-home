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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import space.ron1n.home.casa.Accesso
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.ErroreCasa
import space.ron1n.home.casa.HomeAssistant
import space.ron1n.home.casa.Immagini
import space.ron1n.home.casa.Rete
import space.ron1n.home.casa.entra
import space.ron1n.home.casa.leggiRicordo
import space.ron1n.home.casa.scriviRicordo
import space.ron1n.home.nuvio.AccessoNuvio
import space.ron1n.home.nuvio.Nuvio
import space.ron1n.home.nuvio.ServizioNuvio
import space.ron1n.home.ui.AccessoCasa
import space.ron1n.home.ui.AzioniNuvio
import space.ron1n.home.ui.AzioniTablet
import space.ron1n.home.ui.Chiama
import space.ron1n.home.ui.Colori
import space.ron1n.home.ui.Fondo
import space.ron1n.home.ui.InserisciPin
import space.ron1n.home.ui.SchermataCasa
import space.ron1n.home.ui.Sfocata
import space.ron1n.home.ui.adesso
import space.ron1n.home.ui.toccabile

private enum class Schermata {
  /** La casa si guarda ma non si comanda. */
  BLOCCATA,
  PIN,
  CASA,
}

class MainActivity : ComponentActivity() {
  private var ultimoTocco by mutableLongStateOf(SystemClock.elapsedRealtime())

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    val preferenze = getSharedPreferences("pannello", MODE_PRIVATE)
    val opzioni = Impostazioni(preferenze)
    // Prima di disegnare, così non si vede passare l'altro tema.
    Colori.tema = tavolozza(opzioni.tema, opzioni.aspetto, eGiorno(null, LocalTime.now()))
    setContent { Pannello(preferenze, opzioni, ultimoTocco) }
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

@Composable
private fun Pannello(preferenze: SharedPreferences, opzioni: Impostazioni, ultimoTocco: Long) {
  val pin = remember { ArchivioPin(preferenze) }
  var schermata by remember { mutableStateOf(Schermata.BLOCCATA) }
  val blocca = { schermata = Schermata.BLOCCATA }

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
  val casa = ha?.casa?.collectAsState()?.value ?: Casa()
  val rete = ha?.rete?.collectAsState()?.value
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
      ?.let { Nuvio(it, preferenze.nuvio) { nuovo -> preferenze.nuvio = nuovo } }
  }
  val statoNuvio = nuvio?.stato?.collectAsState()?.value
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
  BackHandler { blocca() }

  // Anche se un comando partisse per altre vie, per esempio da una tastiera, senza PIN non arriva.
  val chiama: Chiama =
    remember(ha) {
      { dominio, servizio, id, dati ->
        if (schermata != Schermata.CASA) throw ErroreCasa("prima sblocca il pannello")
        ha?.chiama(dominio, servizio, id, dati)
      }
    }
  val home: @Composable () -> Unit = {
    if (ha == null || rete == null) {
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
        immagine = { percorso -> immagini.leggi(percorso, ha::immagine) },
        storico = ha::storico,
        nuvio = statoNuvio,
        azioniNuvio = azioniNuvio,
        opzioni = opzioni,
        aggiornamento = aggiornamento,
        azioniTablet = azioniTablet,
        bloccata = schermata != Schermata.CASA,
        onBlocca = blocca,
      )
    }
  }

  // Lo sfondo sta dentro, così si disegna una volta sola e si sfoca con il resto.
  Box(Modifier.fillMaxSize()) {
    // La casa si vede sempre; da bloccata il primo tocco non comanda, chiede il PIN.
    Sfocata(attiva = schermata == Schermata.PIN, legge = schermata == Schermata.CASA) { Fondo { home() } }
    when (schermata) {
      Schermata.BLOCCATA ->
        Box(
          Modifier.fillMaxSize().toccabile(0.dp, "Sblocca") {
            schermata = if (BuildConfig.CHIEDI_PIN) Schermata.PIN else Schermata.CASA
          }.semantics { contentDescription = "Casa bloccata" },
        )
      Schermata.PIN -> SchermataPin(pin, onSbloccato = { schermata = Schermata.CASA }, onIndietro = blocca)
      Schermata.CASA -> {}
    }
  }
}

/** La prima volta il PIN si sceglie, scrivendolo due volte; poi si inserisce. */
@Composable
private fun SchermataPin(pin: ArchivioPin, onSbloccato: () -> Unit, onIndietro: () -> Unit) {
  val nuovo = remember { !pin.presente }
  var scelto by remember { mutableStateOf<String?>(null) }

  InserisciPin(
    titolo = if (!nuovo) "Inserisci il PIN" else if (scelto == null) "Scegli il PIN" else "Ripeti il PIN",
    aiuto = "$CIFRE_PIN cifre per comandare la casa",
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
