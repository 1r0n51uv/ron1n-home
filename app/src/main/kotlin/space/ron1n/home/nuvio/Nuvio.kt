package space.ron1n.home.nuvio

import java.io.IOException
import java.util.UUID
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import space.ron1n.home.casa.http

/** Dove sta il servizio di Nuvio e la chiave pubblica dell'app: da `local.properties`, mai nel repo. */
data class ServizioNuvio(val indirizzo: String, val chiave: String)

/** Quello che resta sul tablet: il token di rinnovo e il profilo scelto. */
data class AccessoNuvio(val token: String, val profilo: Int?)

sealed interface StatoNuvio {
  /** Da collegare; [problema] dice perché l'ultimo tentativo non è riuscito. */
  data class Scollegato(val problema: String? = null) : StatoNuvio

  /** In attesa che il [codice] venga scritto su nuvio.tv/link. Null mentre lo si chiede. */
  data class InAttesa(val codice: String?) : StatoNuvio

  /** L'account ha più profili: si sceglie di chi mostrare i titoli. */
  data class Scelta(val profili: List<Profilo>) : StatoNuvio

  /** [titoli] è null finché non arriva la prima risposta. */
  data class Collegato(val titoli: List<Titolo>?) : StatoNuvio
}

private class ErroreNuvio(val codice: Int, corpo: String) : IOException("Nuvio: risposta $codice") {
  // Solo un rifiuto esplicito del token scollega: una chiave sbagliata o un 500 no.
  val tokenRifiutato = codice in 400..403 && RIFIUTI.any { it in corpo }

  private companion object {
    val RIFIUTI = listOf("refresh_token_not_found", "refresh_token_already_used", "session_not_found", "session_expired", "invalid_grant")
  }
}

/** L'account Nuvio, in sola lettura: si collega con un codice e dà "Continua a guardare" (HOME-015). */
class Nuvio(
  private val servizio: ServizioNuvio,
  iniziale: AccessoNuvio?,
  /** Quelli dell'ultima volta, da mostrare finché Nuvio non risponde. */
  ricordati: List<Titolo>? = null,
  private val onTitoli: (List<Titolo>?) -> Unit = {},
  private val onAccesso: (AccessoNuvio?) -> Unit,
) {
  private var accesso = iniziale
  private var tokenBreve: String? = null
  private var scade = 0L
  // Due rinnovi insieme userebbero lo stesso token, e Nuvio chiuderebbe la sessione.
  private val rinnovi = Mutex()

  // Nomi e locandine non cambiano: si chiedono una volta sola.
  private val schede =
    ricordati.orEmpty().filter { it.locandina != null }.associateTo(mutableMapOf()) { it.id to Scheda(it.nome, it.locandina) }

  private val _stato = MutableStateFlow(if (iniziale == null) StatoNuvio.Scollegato() else StatoNuvio.Collegato(ricordati))
  val stato: StateFlow<StatoNuvio> = _stato.asStateFlow()

  /** Chiede un codice e aspetta che venga approvato dal telefono. */
  suspend fun collega() {
    _stato.value = StatoNuvio.InAttesa(null)
    try {
      val chiave = UUID.randomUUID().toString()
      val codice =
        codice(
          chiama("/rest/v1/rpc/start_device_login_session") {
            put("p_device_nonce", chiave)
            put("p_redirect_base_url", PAGINA)
            put("p_device_type", "tv")
            put("p_device_name", "ron1n casa")
          },
        ) ?: throw IOException("Nuvio: codice assente")
      _stato.value = StatoNuvio.InAttesa(codice.daScrivere)

      val esito =
        withTimeoutOrNull(10.minutes) {
          var esito = "pending"
          while (esito == "pending") {
            delay(codice.ogniSecondi.seconds)
            esito =
              try {
                esitoCodice(
                  chiama("/rest/v1/rpc/poll_tv_login_session") {
                    put("p_code", codice.dispositivo)
                    put("p_device_nonce", chiave)
                  },
                )
              } catch (_: IOException) {
                "pending"
              }
          }
          esito
        }
      if (esito != "approved") {
        _stato.value = StatoNuvio.Scollegato("Il codice è scaduto")
        return
      }
      conserva(
        chiama("/functions/v1/tv-logins-exchange") {
          put("code", codice.dispositivo)
          put("device_nonce", chiave)
        },
      )
      _stato.value = StatoNuvio.Collegato(null)
      aggiorna()
    } catch (_: IOException) {
      _stato.value = StatoNuvio.Scollegato("Nuvio non risponde, riprova")
    } finally {
      // Annullato a metà: si torna da capo, senza un codice che nessuno controlla più.
      if (_stato.value is StatoNuvio.InAttesa) _stato.value = StatoNuvio.Scollegato()
    }
  }

  suspend fun scegli(profilo: Profilo) {
    cambia(accesso?.copy(profilo = profilo.numero))
    onTitoli(null)
    _stato.value = StatoNuvio.Collegato(null)
    aggiorna()
  }

  fun scollega() {
    tokenBreve = null
    cambia(null)
    onTitoli(null)
    _stato.value = StatoNuvio.Scollegato()
  }

  /** Rilegge i titoli; se la rete manca restano quelli di prima. */
  suspend fun aggiorna() {
    if (accesso == null) return
    try {
      val profilo = accesso?.profilo ?: unicoProfilo() ?: return
      val inCorso =
        inCorso(
          conToken("/rest/v1/rpc/sync_pull_watch_progress") {
            put("p_profile_id", profilo)
            put("p_limit", 200)
          },
        )
      val nuovi = coroutineScope { inCorso.map { async { it to scheda(it) } }.awaitAll() }
      // Nel frattempo può essere stato scollegato.
      if (accesso != null) {
        val titoli = daMostrare(nuovi)
        onTitoli(titoli)
        _stato.value = StatoNuvio.Collegato(titoli)
      }
    } catch (e: ErroreNuvio) {
      if (e.tokenRifiutato) {
        scollega()
        _stato.value = StatoNuvio.Scollegato("Il collegamento è scaduto")
      }
    } catch (_: IOException) {
      // Si riprova al prossimo giro.
    }
  }

  /** Con un profilo solo non c'è niente da chiedere; con più d'uno si passa alla scelta. */
  private suspend fun unicoProfilo(): Int? {
    val profili = profili(conToken("/rest/v1/rpc/sync_pull_profiles") {})
    if (profili.size > 1) {
      _stato.value = StatoNuvio.Scelta(profili)
      return null
    }
    return (profili.firstOrNull()?.numero ?: 1).also { cambia(accesso?.copy(profilo = it)) }
  }

  /** Nuvio conserva solo gli id: nome e locandina vengono dal catalogo che usa anche la sua app. */
  private suspend fun scheda(visione: Visione): Scheda? {
    schede[visione.id]?.let { return it }
    if (!visione.id.startsWith("tt")) return null
    val url = CATALOGO.toHttpUrl().newBuilder().addPathSegment(visione.tipo).addPathSegment("${visione.id}.json").build()
    return try {
      scheda(esegui(Request.Builder().url(url).build()))?.also { schede[visione.id] = it }
    } catch (_: IOException) {
      null
    }
  }

  private fun cambia(nuovo: AccessoNuvio?) {
    accesso = nuovo
    onAccesso(nuovo)
  }

  // Ogni rinnovo dà un token nuovo e annulla il precedente: va salvato subito.
  private fun conserva(risposta: JsonElement) {
    val s = sessione(risposta) ?: throw IOException("Nuvio: sessione incompleta")
    tokenBreve = s.token
    scade = System.currentTimeMillis() + (s.durata - 60) * 1000
    cambia(AccessoNuvio(s.rinnovo, accesso?.profilo))
  }

  private suspend fun conToken(percorso: String, corpo: JsonObjectBuilder.() -> Unit): JsonElement {
    rinnovi.withLock {
      if (tokenBreve == null || System.currentTimeMillis() >= scade) {
        val rinnovo = accesso?.token ?: throw IOException("Nuvio: scollegato")
        conserva(chiama("/auth/v1/token?grant_type=refresh_token") { put("refresh_token", rinnovo) })
      }
    }
    return chiama(percorso, tokenBreve, corpo)
  }

  private suspend fun chiama(percorso: String, token: String? = null, corpo: JsonObjectBuilder.() -> Unit): JsonElement =
    esegui(
      Request.Builder()
        .url(servizio.indirizzo.trimEnd('/') + percorso)
        .header("apikey", servizio.chiave)
        .header("Authorization", "Bearer ${token ?: servizio.chiave}")
        .post(buildJsonObject(corpo).toString().toRequestBody(JSON))
        .build(),
    )

  private suspend fun esegui(richiesta: Request): JsonElement {
    val risposta =
      withContext(Dispatchers.IO) {
        http.newCall(richiesta).execute().use {
          val testo = it.body.string()
          if (!it.isSuccessful) throw ErroreNuvio(it.code, testo)
          runCatching { Json.parseToJsonElement(testo) }.getOrDefault(JsonNull)
        }
      }
    currentCoroutineContext().ensureActive()
    return risposta
  }

  private companion object {
    const val PAGINA = "https://nuvio.tv/link"
    const val CATALOGO = "https://v3-cinemeta.strem.io/meta"
    val JSON = "application/json".toMediaType()
  }
}
