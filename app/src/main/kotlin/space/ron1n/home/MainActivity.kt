package space.ron1n.home

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import space.ron1n.home.ui.Bloccato
import space.ron1n.home.ui.Fondo
import space.ron1n.home.ui.InserisciPin
import space.ron1n.home.ui.Tablet

private enum class Schermata {
  BLOCCATO,
  PIN,
  TABLET,
}

class MainActivity : ComponentActivity() {
  private var ultimoTocco by mutableLongStateOf(SystemClock.elapsedRealtime())

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    val pin = ArchivioPin(getSharedPreferences("pannello", MODE_PRIVATE))
    setContent { Pannello(pin, ultimoTocco) }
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

@Composable
private fun Pannello(pin: ArchivioPin, ultimoTocco: Long) {
  var schermata by remember { mutableStateOf(Schermata.BLOCCATO) }
  val blocca = { schermata = Schermata.BLOCCATO }

  LaunchedEffect(schermata, ultimoTocco) {
    if (schermata == Schermata.BLOCCATO) return@LaunchedEffect
    delay(mancaAlBlocco(ultimoTocco, SystemClock.elapsedRealtime()))
    blocca()
  }
  BackHandler { blocca() }

  Fondo {
    when (schermata) {
      Schermata.BLOCCATO -> Bloccato(onSblocca = { schermata = if (BuildConfig.CHIEDI_PIN) Schermata.PIN else Schermata.TABLET })
      Schermata.PIN -> SchermataPin(pin, onSbloccato = { schermata = Schermata.TABLET }, onIndietro = blocca)
      Schermata.TABLET -> Tablet(onBlocca = blocca)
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
