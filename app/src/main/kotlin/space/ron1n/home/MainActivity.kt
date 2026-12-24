package space.ron1n.home

import android.content.SharedPreferences
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import space.ron1n.home.casa.Accesso
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.ErroreCasa
import space.ron1n.home.casa.HomeAssistant
import space.ron1n.home.casa.Rete
import space.ron1n.home.casa.entra
import space.ron1n.home.nuvio.AccessoNuvio
import space.ron1n.home.nuvio.Nuvio
import space.ron1n.home.nuvio.ServizioNuvio
import space.ron1n.home.ui.AccessoCasa
import space.ron1n.home.ui.AzioniNuvio
import space.ron1n.home.ui.Chiama
import space.ron1n.home.ui.Fondo
import space.ron1n.home.ui.InserisciPin
import space.ron1n.home.ui.SchermataCasa
import space.ron1n.home.ui.Sfocata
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
    setContent { Pannello(preferenze, ultimoTocco) }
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

@Composable
private fun Pannello(preferenze: SharedPreferences, ultimoTocco: Long) {
  val pin = remember { ArchivioPin(preferenze) }
  var schermata by remember { mutableStateOf(Schermata.BLOCCATA) }
  val blocca = { schermata = Schermata.BLOCCATA }

  var accesso by remember { mutableStateOf(preferenze.accesso) }
  fun cambiaAccesso(nuovo: Accesso?) {
    preferenze.accesso = nuovo
    accesso = nuovo
  }
  val ha = remember(accesso) { accesso?.let(::HomeAssistant) }
  val casa = ha?.casa?.collectAsState()?.value ?: Casa()
  val rete = ha?.rete?.collectAsState()?.value
  LaunchedEffect(ha) { ha?.collega() }
  LaunchedEffect(rete) { if (rete == Rete.REVOCATA) cambiaAccesso(null) }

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
        immagine = ha::immagine,
        storico = ha::storico,
        nuvio = statoNuvio,
        azioniNuvio = azioniNuvio,
        bloccata = schermata != Schermata.CASA,
        onCambiaAccesso = { cambiaAccesso(null) },
        onBlocca = blocca,
      )
    }
  }

  Fondo {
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
