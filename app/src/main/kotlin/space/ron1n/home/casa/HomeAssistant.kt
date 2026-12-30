package space.ron1n.home.casa

import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

/** Indirizzo di Home Assistant e token di rinnovo, revocabile dal profilo dell'utente (HOME-002). */
data class Accesso(val indirizzo: String, val token: String)

/** Un errore da mostrare così com'è. */
class ErroreCasa(messaggio: String) : Exception(messaggio)

/** L'accesso non vale più: bisogna rientrare con nome e password. */
class AccessoRevocato : Exception()

enum class Rete {
  IN_CORSO,
  COLLEGATO,
  /** Si sta ricollegando da sola: lo stato mostrato può essere vecchio. */
  PERSA,
  REVOCATA,
}

internal val http = OkHttpClient.Builder().connectTimeout(5, TimeUnit.SECONDS).pingInterval(20, TimeUnit.SECONDS).build()

private val JSON = "application/json".toMediaType()

/** Da quello che si scrive a `http://host:8123`, o null se non è un indirizzo. */
fun normalizza(indirizzo: String): String? {
  val testo = indirizzo.trim().trimEnd('/')
  if (testo.isEmpty()) return null
  val url = (if ("://" in testo) testo else "http://$testo").toHttpUrlOrNull() ?: return null
  val porta = if ("://" in testo || Regex(":\\d+$").containsMatchIn(testo)) url.port else 8123
  return "${url.scheme}://${url.host}:$porta"
}

private suspend fun chiedi(url: String, corpo: RequestBody): Pair<Int, JsonObject> =
  withContext(Dispatchers.IO) {
    http.newCall(Request.Builder().url(url).post(corpo).build()).execute().use {
      val testo = it.body.string()
      it.code to (runCatching { Json.parseToJsonElement(testo).jsonObject }.getOrNull() ?: JsonObject(emptyMap()))
    }
  }

/** Entra con nome e password, che non si conservano: resta solo il token. */
suspend fun entra(indirizzo: String, nome: String, password: String): Accesso {
  val base = normalizza(indirizzo) ?: throw ErroreCasa("Indirizzo non valido")
  val cliente = "$base/"
  fun json(blocco: JsonObjectBuilder.() -> Unit) = buildJsonObject(blocco).toString().toRequestBody(JSON)
  try {
    val (_, inizio) =
      chiedi(
        "$base/auth/login_flow",
        json {
          put("client_id", cliente)
          put(
            "handler",
            buildJsonArray {
              add("homeassistant")
              add(JsonNull)
            },
          )
          put("redirect_uri", cliente)
        },
      )
    val flusso = inizio.testo("flow_id") ?: throw ErroreCasa("A questo indirizzo non risponde Home Assistant")
    val (_, esito) =
      chiedi(
        "$base/auth/login_flow/$flusso",
        json {
          put("client_id", cliente)
          put("username", nome.trim())
          put("password", password)
        },
      )
    if (esito.testo("type") != "create_entry") {
      throw ErroreCasa(
        if (esito.oggetto("errors")?.testo("base") == "invalid_auth") "Nome o password non validi"
        else "Questo utente chiede un passaggio in più: usa quello del pannello",
      )
    }
    val (_, token) =
      chiedi(
        "$base/auth/token",
        FormBody.Builder()
          .add("client_id", cliente)
          .add("grant_type", "authorization_code")
          .add("code", esito.testo("result").orEmpty())
          .build(),
      )
    return Accesso(base, token.testo("refresh_token") ?: throw ErroreCasa("Home Assistant non ha dato l'accesso"))
  } catch (_: IOException) {
    throw ErroreCasa("Home Assistant non risponde: controlla indirizzo e Wi-Fi")
  }
}

/** Il collegamento in tempo reale con Home Assistant: si riapre da solo quando cade (HOME-007). */
class HomeAssistant(private val accesso: Accesso, private var ricordo: Casa = Casa(), private val ricorda: (Casa) -> Unit = {}) {
  private val _rete = MutableStateFlow(Rete.IN_CORSO)
  private val _casa = MutableStateFlow(ricordo)
  val rete: StateFlow<Rete> = _rete.asStateFlow()
  val casa: StateFlow<Casa> = _casa.asStateFlow()

  private val visti = mutableMapOf<String, Dispositivo>()

  @Volatile private var sessione: Sessione? = null

  /** Resta collegato finché la coroutine non viene annullata. */
  suspend fun collega() {
    var attesa = 1
    while (true) {
      try {
        Sessione().usa { attesa = 1 }
      } catch (_: AccessoRevocato) {
        _rete.value = Rete.REVOCATA
        return
      } catch (_: Exception) {
        // Qualunque altro intoppo è passeggero: si riprova, salvo annullamento.
        currentCoroutineContext().ensureActive()
      }
      _rete.value = Rete.PERSA
      delay(attesa.seconds)
      attesa = (attesa * 2).coerceAtMost(30)
    }
  }

  /** I byte di un'immagine di Home Assistant (il percorso porta già la sua chiave) o di un altro sito. */
  suspend fun immagine(percorso: String): ByteArray? =
    withContext(Dispatchers.IO) {
      val url = if (percorso.startsWith("/")) accesso.indirizzo + percorso else percorso
      runCatching {
          http.newCall(Request.Builder().url(url).build()).execute().use {
            if (it.isSuccessful) it.body.bytes() else null
          }
        }
        .getOrNull()
    }

  /** Chiama un servizio, con i suoi [dati] se servono; se non riesce lancia [ErroreCasa] con il motivo. */
  suspend fun chiama(dominio: String, servizio: String, id: String, dati: JsonObject? = null) {
    val s = sessione ?: throw ErroreCasa("Home Assistant non è collegato")
    try {
      withTimeout(10.seconds) {
        s.chiedi("call_service") {
          put("domain", dominio)
          put("service", servizio)
          if (dati != null) put("service_data", dati)
          putJsonObject("target") { put("entity_id", id) }
        }
      }
    } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
      throw ErroreCasa("Nessuna risposta")
    } catch (_: IOException) {
      throw ErroreCasa("Collegamento perso")
    }
  }

  /** Potenza delle ultime 24 ore ed energia degli ultimi giorni, dalle statistiche di Home Assistant. */
  suspend fun storico(prese: List<Consumo>): Map<String, Storico> {
    val s = sessione ?: throw ErroreCasa("Home Assistant non è collegato")
    val zona = ZoneId.systemDefault()
    val oggi = LocalDate.now(zona)
    suspend fun statistiche(sensori: List<String>, periodo: String, campo: String, da: Instant, unita: Pair<String, String>) =
      if (sensori.isEmpty()) emptyMap()
      else
        punti(
          s.chiedi("recorder/statistics_during_period") {
              put("start_time", da.toString())
              putJsonArray("statistic_ids") { sensori.forEach { add(it) } }
              put("period", periodo)
              putJsonArray("types") { add(campo) }
              putJsonObject("units") { put(unita.first, unita.second) }
            }["result"]!!.jsonObject,
          campo,
        )
    try {
      return withTimeout(15.seconds) {
        val settimana = oggi.minusDays(GIORNI - 1L).atStartOfDay(zona).toInstant()
        val watt = statistiche(prese.map { it.potenza }, "5minute", "mean", Instant.now().minusSeconds(24 * 3600), "power" to "W")
        val energia = statistiche(prese.mapNotNull { it.energia }, "day", "change", settimana, "energy" to "kWh")
        // Senza contatore l'energia si ricava dalla potenza media di ogni ora.
        val orarie = statistiche(prese.filter { it.energia == null }.map { it.potenza }, "hour", "mean", settimana, "power" to "W")
        prese.associate { p ->
          val giorni = p.energia?.let { energia[it] } ?: orarie[p.potenza].orEmpty().map { it.copy(valore = it.valore / 1000) }
          p.potenza to Storico(watt[p.potenza].orEmpty(), giorni(giorni, oggi, zona))
        }
      }
    } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
      throw ErroreCasa("Nessuna risposta")
    } catch (_: IOException) {
      throw ErroreCasa("Collegamento perso")
    }
  }

  private suspend fun tokenBreve(): String {
    val (codice, corpo) =
      chiedi(
        "${accesso.indirizzo}/auth/token",
        FormBody.Builder()
          .add("client_id", "${accesso.indirizzo}/")
          .add("grant_type", "refresh_token")
          .add("refresh_token", accesso.token)
          .build(),
      )
    // Solo un rifiuto esplicito revoca l'accesso: un 500 o un proxy no.
    if (corpo.testo("error") in setOf("invalid_grant", "access_denied")) throw AccessoRevocato()
    return corpo.testo("access_token") ?: throw IOException("token: risposta $codice")
  }

  private inner class Sessione {
    private val arrivi = Channel<JsonObject>(Channel.UNLIMITED)
    private val attese = mutableMapOf<Int, CompletableDeferred<JsonObject>>()
    private var numero = 0
    private var chiusa: Throwable? = null
    private lateinit var presa: WebSocket

    suspend fun usa(collegato: () -> Unit) {
      val token = tokenBreve()
      val richiesta = Request.Builder().url("${accesso.indirizzo}/api/websocket").build()
      presa = http.newWebSocket(richiesta, Ascolto())
      try {
        arrivi.receive()
        presa.send(
          buildJsonObject {
              put("type", "auth")
              put("access_token", token)
            }
            .toString(),
        )
        if (arrivi.receive().testo("type") != "auth_ok") throw IOException("accesso rifiutato")
        coroutineScope {
          val stati = MutableStateFlow(emptyMap<String, Entita>())
          val registro = MutableStateFlow(Registro())
          val eventi = Channel<Pair<Int, JsonObject>>(Channel.UNLIMITED)
          launch { smista(eventi) }
          launch {
            registro.value = leggiRegistro()
            for (evento in REGISTRI) chiedi("subscribe_events") { put("event_type", evento) }
            val stream = synchronized(attese) { numero + 1 }
            chiedi("subscribe_entities") {}
            sessione = this@Sessione
            val meteo = mutableSetOf<Int>()
            var seguito: String? = null
            var previsioni = Previsioni()
            var configurazioni = emptyMap<String, JsonObject>()
            for ((id, evento) in eventi) {
              when (id) {
                stream -> {
                  stati.value = applica(stati.value, evento)
                  // Un'automazione modificata viene tolta e rimessa.
                  if (evento.oggetto("a").orEmpty().keys.any { it.startsWith("automation.") }) {
                    configurazioni = leggiAutomazioni(stati.value.keys)
                  }
                }
                in meteo -> previsioni = previsioni.con(evento)
                else -> registro.value = leggiRegistro()
              }
              val fonte = stati.value.keys.firstOrNull { it.startsWith("weather.") && it !in registro.value.nascoste }
              if (fonte != null && fonte != seguito) {
                seguito = fonte
                previsioni = Previsioni()
                meteo += seguiMeteo(fonte)
              }
              val nuova = casa(stati.value, registro.value).trattieni(visti, Instant.now()).ricordando(ricordo)
              // Senza le misure della PS5: cambiano ogni 10 secondi, e si riscriverebbe tutto ogni volta.
              val daRicordare = Casa(console = (nuova.console ?: ricordo.console)?.copy(ps5 = null), pc = nuova.pc, ultimoVisto = nuova.ultimoVisto)
              if (daRicordare != ricordo) {
                ricordo = daRicordare
                ricorda(daRicordare)
              }
              _casa.value =
                nuova.copy(
                  meteo = nuova.meteo?.con(previsioni),
                  automazioni = nuova.automazioni.map { a -> configurazioni[a.id]?.let(a::con) ?: a },
                )
              _rete.value = Rete.COLLEGATO
              collegato()
            }
          }
        }
      } finally {
        sessione = null
        chiudi(IOException("chiusa"))
        presa.cancel()
      }
    }

    /** Risposte a chi le aspetta, eventi in coda. */
    private suspend fun smista(eventi: Channel<Pair<Int, JsonObject>>) {
      for (m in arrivi) {
        val id = m["id"]?.jsonPrimitive?.int ?: continue
        when (m.testo("type")) {
          "event" -> m.oggetto("event")?.let { eventi.send(id to it) }
          "result" -> synchronized(attese) { attese.remove(id) }?.complete(m)
        }
      }
    }

    private suspend fun leggiRegistro() =
      registro(
        chiedi("config/area_registry/list") {}.elenco(),
        chiedi("config/device_registry/list") {}.elenco(),
        chiedi("config/entity_registry/list_for_display") {}["result"]!!.jsonObject,
      )

    /** Le previsioni a ore e a giorni, se questa fonte le ha. */
    private suspend fun seguiMeteo(id: String): List<Int> =
      listOf("hourly", "daily").mapNotNull { tipo ->
        try {
          chiedi("weather/subscribe_forecast") {
              put("forecast_type", tipo)
              put("entity_id", id)
            }["id"]
            ?.jsonPrimitive
            ?.int
        } catch (_: ErroreCasa) {
          null
        }
      }

    /** Serve solo a dire quando partono: se una non si legge, si vede lo stesso. */
    private suspend fun leggiAutomazioni(entita: Set<String>): Map<String, JsonObject> =
      entita
        .filter { it.startsWith("automation.") }
        .mapNotNull { id ->
          try {
            chiedi("automation/config") { put("entity_id", id) }.oggetto("result")?.oggetto("config")?.let { id to it }
          } catch (_: ErroreCasa) {
            null
          }
        }
        .toMap()

    private fun JsonObject.elenco(): JsonArray = get("result")!!.jsonArray

    suspend fun chiedi(tipo: String, campi: JsonObjectBuilder.() -> Unit): JsonObject {
      val risposta = CompletableDeferred<JsonObject>()
      // Numero e invio insieme: Home Assistant vuole gli id in ordine crescente.
      synchronized(attese) {
        chiusa?.let { throw IOException(it) }
        val id = ++numero
        attese[id] = risposta
        presa.send(
          buildJsonObject {
              put("id", id)
              put("type", tipo)
              campi()
            }
            .toString(),
        )
      }
      val m = risposta.await()
      if (m["success"]?.jsonPrimitive?.content != "true") {
        throw ErroreCasa(m.oggetto("error")?.testo("message") ?: "Comando non riuscito")
      }
      return m
    }

    private fun chiudi(motivo: Throwable) {
      synchronized(attese) {
        if (chiusa == null) chiusa = motivo
        attese.values.forEach { it.completeExceptionally(IOException(motivo)) }
        attese.clear()
      }
      arrivi.close(IOException(motivo))
    }

    private inner class Ascolto : WebSocketListener() {
      override fun onMessage(webSocket: WebSocket, text: String) {
        arrivi.trySend(Json.parseToJsonElement(text).jsonObject)
      }

      override fun onClosing(webSocket: WebSocket, code: Int, reason: String) = chiudi(IOException("chiusa $code"))

      override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = chiudi(t)
    }
  }

  private companion object {
    val REGISTRI = listOf("entity_registry_updated", "area_registry_updated", "device_registry_updated")
  }
}
