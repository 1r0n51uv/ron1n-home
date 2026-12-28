package space.ron1n.home

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.Request
import space.ron1n.home.casa.http
import space.ron1n.home.casa.testo

data class Versione(val codice: Int, val nome: String, val file: String)

sealed interface Aggiornamento {
  data object Nessuno : Aggiornamento

  data class Disponibile(val versione: Versione, val problema: String? = null) : Aggiornamento

  /** Si scarica, poi tocca ad Android. */
  data class InCorso(val versione: Versione) : Aggiornamento
}

/** Legge l'avviso pubblicato accanto a Home Assistant; null se non è più nuovo di [codice]. */
internal fun versione(testo: String, codice: Int): Versione? {
  val o = runCatching { Json.parseToJsonElement(testo).jsonObject }.getOrNull() ?: return null
  val nuovo = o.testo("codice")?.toIntOrNull() ?: return null
  // Solo un nome di file: l'indirizzo lo decide l'app.
  val file = o.testo("file")?.takeIf { Regex("[A-Za-z0-9][A-Za-z0-9._-]*\\.apk").matches(it) } ?: return null
  return Versione(nuovo, o.testo("nome") ?: return null, file).takeIf { nuovo > codice }
}

/**
 * Gli aggiornamenti stanno sul mini PC, nella cartella `www` di Home Assistant
 * (HOME-008). Android installa solo un APK firmato con la stessa chiave.
 */
object Aggiornamenti {
  private const val CARTELLA = "/local/ron1n-casa"
  private val _stato = MutableStateFlow<Aggiornamento>(Aggiornamento.Nessuno)
  val stato: StateFlow<Aggiornamento> = _stato.asStateFlow()

  suspend fun controlla(indirizzo: String) {
    if (_stato.value is Aggiornamento.InCorso) return
    val testo =
      withContext(Dispatchers.IO) {
        try {
          http.newCall(richiesta("$indirizzo$CARTELLA/${BuildConfig.APPLICATION_ID}.json")).execute().use { if (it.isSuccessful) it.body.string() else "" }
        } catch (_: IOException) {
          null
        }
      }
    // Se il mini PC non risponde resta quello che si sapeva.
    if (testo != null) _stato.value = versione(testo, BuildConfig.VERSION_CODE)?.let { Aggiornamento.Disponibile(it) } ?: Aggiornamento.Nessuno
  }

  suspend fun installa(contesto: Context, indirizzo: String) {
    val nuova = (_stato.value as? Aggiornamento.Disponibile)?.versione ?: return
    _stato.value = Aggiornamento.InCorso(nuova)
    try {
      withContext(Dispatchers.IO) { consegna(contesto.applicationContext, "$indirizzo$CARTELLA/${nuova.file}") }
    } catch (_: IOException) {
      fallito("Non riesco a scaricarlo")
    }
  }

  private fun consegna(contesto: Context, url: String) {
    val installatore = contesto.packageManager.packageInstaller
    // Un tentativo interrotto non deve occupare spazio.
    installatore.mySessions.forEach { runCatching { installatore.abandonSession(it.sessionId) } }
    val opzioni = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply { setAppPackageName(contesto.packageName) }
    val id = installatore.createSession(opzioni)
    installatore.openSession(id).use { sessione ->
      http.newCall(richiesta(url)).execute().use { risposta ->
        if (!risposta.isSuccessful) throw IOException("risposta ${risposta.code}")
        sessione.openWrite("app", 0, -1).use { uscita ->
          risposta.body.byteStream().use { it.copyTo(uscita) }
          sessione.fsync(uscita)
        }
      }
      val mutabile = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
      val esito = PendingIntent.getBroadcast(contesto, id, Intent(contesto, EsitoInstallazione::class.java), PendingIntent.FLAG_UPDATE_CURRENT or mutabile)
      sessione.commit(esito.intentSender)
    }
  }

  private fun richiesta(url: String) = Request.Builder().url(url).header("Cache-Control", "no-cache").build()

  internal fun fallito(motivo: String) {
    val v = (_stato.value as? Aggiornamento.InCorso)?.versione ?: return
    _stato.value = Aggiornamento.Disponibile(v, motivo)
  }
}

/** Android risponde qui: chiede la conferma di chi usa il tablet, o dice perché non ha installato. */
class EsitoInstallazione : BroadcastReceiver() {
  override fun onReceive(contesto: Context, intent: Intent) {
    when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
      PackageInstaller.STATUS_PENDING_USER_ACTION -> {
        @Suppress("DEPRECATION") val conferma = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
        contesto.startActivity(conferma.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      }
      PackageInstaller.STATUS_SUCCESS -> {}
      PackageInstaller.STATUS_FAILURE_ABORTED -> Aggiornamenti.fallito("Installazione annullata")
      PackageInstaller.STATUS_FAILURE_CONFLICT,
      PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> Aggiornamenti.fallito("Questa versione non è compatibile")
      PackageInstaller.STATUS_FAILURE_STORAGE -> Aggiornamenti.fallito("Spazio insufficiente")
      else -> Aggiornamenti.fallito("Installazione non riuscita")
    }
  }
}
