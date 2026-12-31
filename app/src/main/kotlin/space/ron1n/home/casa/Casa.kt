package space.ron1n.home.casa

import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

enum class Tipo {
  LUCE,
  PRESA,
  TV,
  ROBOT,
}

data class Dispositivo(
  val id: String,
  val nome: String,
  val stanza: String?,
  val tipo: Tipo,
  /** Lo stato di Home Assistant: `on`, `docked`, `unavailable`… */
  val stato: String,
  /** Luminosità di una luce o carica del robot, in percento. */
  val percento: Int? = null,
  /** Cosa si può regolare, solo per le luci. */
  val regola: Regola? = null,
  /** Quanto assorbe adesso una presa che misura. */
  val watt: Int? = null,
  /** Prima di spegnerlo si chiede conferma: in Home Assistant ha l'etichetta "conferma". */
  val conferma: Boolean = false,
  /** Da quando non risponde, se lo stato è l'ultimo che si conosce ([trattieni]). */
  val fermoDa: Instant? = null,
  /** Lo script di Home Assistant che accende una TV uscita dalla rete ([risveglio]). */
  val risveglio: String? = null,
) {
  /** Un dispositivo che non risponde non è "spento" (HOME-006). */
  val raggiungibile
    get() = stato != "unavailable" && stato != "unknown"

  /** Una TV spenta da tanto si stacca dalla rete: non è un guasto, e si accende solo con il [risveglio]. */
  val dorme
    get() = tipo == Tipo.TV && !raggiungibile

  val acceso
    get() =
      when (tipo) {
        Tipo.ROBOT -> stato == "cleaning"
        // Una TV accesa dice anche cosa fa: `idle`, `playing`, `paused`…
        Tipo.TV -> raggiungibile && stato != "off" && stato != "standby"
        else -> stato == "on"
      }
}

/** Le regolazioni di una luce e i valori di adesso. */
data class Regola(val bianchi: Boolean, val colori: Boolean, val kelvin: Int? = null, val rgb: List<Int>? = null)

/** I colori proposti dal pannello: tre bianchi e quattro tinte. */
enum class Tinta(val nome: String, val kelvin: Int?, val rgb: List<Int>) {
  CALDO("Bianco caldo", 2700, listOf(255, 169, 87)),
  NEUTRO("Bianco neutro", 4000, listOf(255, 209, 163)),
  FREDDO("Bianco freddo", 6500, listOf(255, 249, 253)),
  AZZURRO("Azzurro", null, listOf(60, 140, 255)),
  VIOLA("Viola", null, listOf(140, 80, 255)),
  ROSA("Rosa", null, listOf(255, 70, 150)),
  VERDE("Verde", null, listOf(40, 220, 120)),
}

data class Scena(
  val id: String,
  val nome: String,
  /** Le entità che cambia. */
  val entita: List<String> = emptyList(),
)

/** Una fonte che suona o trasmette: Spotify, la TV (HOME-015). */
data class Lettore(
  val id: String,
  val nome: String,
  val stato: String,
  val titolo: String?,
  val sotto: String?,
  /** Indirizzo dell'immagine, relativo a Home Assistant o completo. */
  val copertina: String?,
  val volume: Int?,
  private val funzioni: Int,
  /** Solo per la TV: il telecomando di Home Assistant, per volume e salti ([Tasto]). */
  val telecomando: String? = null,
  /** Solo quando lo dice ron1n tvOS (HOME-018). */
  val tempo: Tempo? = null,
) {
  val suona
    get() = stato == "playing" || stato == "buffering"

  fun sa(funzione: Funzione) = funzioni and funzione.bit != 0
}

/** L'ultima cosa vista o ascoltata: resta quando la TV o l'altra fonte si spegne. */
data class UltimoVisto(val id: String, val nome: String, val titolo: String, val sotto: String?, val copertina: String)

/** A che punto è un video: [secondi] all'istante [visto], su una [durata]. */
data class Tempo(val secondi: Int, val durata: Int, val visto: Instant) {
  /** Dove è arrivato adesso: tra una notizia e l'altra il tempo lo conta il tablet, se il video [scorre]. */
  fun a(adesso: Instant, scorre: Boolean): Int =
    (secondi + if (scorre) Duration.between(visto, adesso).seconds.coerceIn(0, PAZIENZA_TV) else 0).coerceIn(0, durata.toLong()).toInt()
}

/** Dopo tanto senza notizie Home Assistant dà la TV per ferma: oltre non si conta. */
private const val PAZIENZA_TV = 120L

/** I tasti del telecomando che Home Assistant sa premere sulla TV. */
enum class Tasto(val comando: String) {
  INDIETRO("REWIND"),
  AVANTI("FAST_FORWARD"),
  VOLUME_MENO("VOLUME_DOWN"),
  VOLUME_PIU("VOLUME_UP"),
}

/** I bit di `supported_features` dei lettori. */
enum class Funzione(val bit: Int) {
  PAUSA(1),
  VOLUME(4),
  INDIETRO(16),
  AVANTI(32),
  RIPRENDI(16384),
}

/**
 * La PlayStation. Il gioco, le misure e i comandi li dà la console stessa
 * (INFRA-020 nel repo `ron1n`); se tace restano il gioco, il livello e i trofei
 * di PlayStation Network, solo da guardare.
 */
data class Console(
  val nome: String,
  val stato: String,
  val gioco: String?,
  val copertina: String?,
  val livello: Int?,
  /** Verso il livello successivo, in percento. */
  val progresso: Int?,
  /** Platino, oro, argento e bronzo. */
  val trofei: List<Int>,
  /** Dal più recente. Il primo è quello di adesso o, a console spenta, l'ultimo visto. */
  val recenti: List<UltimoGioco> = emptyList(),
  /** Null se la console non parla. */
  val ps5: Ps5? = null,
  /** I giochi installati, per codice. */
  val nomi: Map<String, String> = emptyMap(),
) {
  val raggiungibile
    get() = stato !in ASSENTI

  val ultimo
    get() = recenti.firstOrNull()

  val accesa
    get() = ps5 != null || gioco != null || (raggiungibile && stato != "off")
}

/** I numeri di ron1nOS, che Home Assistant legge per noi (INFRA-011 nel repo `ron1n`). */
data class Ron1nos(
  val calorie: Int?,
  val obiettivo: Int?,
  val download: Int?,
  /** In byte al secondo. */
  val velocita: Double?,
  /** Uso del server in percento. */
  val cpu: Int?,
  val ram: Int?,
  val disco: Int?,
)

data class Casa(
  val scene: List<Scena> = emptyList(),
  val dispositivi: List<Dispositivo> = emptyList(),
  val lettori: List<Lettore> = emptyList(),
  val console: Console? = null,
  val pc: ConsolePc? = null,
  val ron1nos: Ron1nos? = null,
  val consumi: List<Consumo> = emptyList(),
  val automazioni: List<Automazione> = emptyList(),
  val meteo: Meteo? = null,
  val sole: Sole? = null,
  /** La TV su cui si può far partire un titolo, se Home Assistant ha lo script (HOME-018). */
  val riproduceSu: String? = null,
  val ultimoVisto: UltimoVisto? = null,
  val rifiuti: List<Ritiro> = emptyList(),
  val pasti: Pasti? = null,
  /** Gli script di Home Assistant che accendono la PlayStation e il PC, se ci sono. */
  val accendePs5: String? = null,
  val accendePc: String? = null,
  /** Il pulsante con cui c0n50le spegne il PC, se Home Assistant ce l'ha. */
  val spegnePc: String? = null,
  /** I comandi di ogni robot. */
  val robot: List<Robot> = emptyList(),
) {
  val stanze
    get() = dispositivi.mapNotNull { it.stanza }.distinct()
}

/** Un'entità come la manda `subscribe_entities`. */
data class Entita(
  val stato: String,
  val attributi: Map<String, JsonElement>,
  /** Da quando lo stato è questo. */
  val da: Instant? = null,
)

/** Stanza di ogni entità e quelle da non mostrare, dai registri di Home Assistant. */
data class Registro(
  val stanze: Map<String, String> = emptyMap(),
  val nascoste: Set<String> = emptySet(),
  /** I lettori che sono PlayStation. */
  val console: Set<String> = emptySet(),
  /** I sensori dell'account PlayStation, per nome interno (`trophy_level`…). */
  val account: Map<String, String> = emptyMap(),
  /** Le entità da spegnere solo dopo una conferma. */
  val confermate: Set<String> = emptySet(),
  /** Il dispositivo di ogni entità, e il nome di ogni dispositivo. */
  val apparecchi: Map<String, String> = emptyMap(),
  val nomi: Map<String?, String> = emptyMap(),
  /** Il telecomando di ogni dispositivo che ne ha uno. */
  val telecomandi: Map<String, String> = emptyMap(),
  /** Tutto quello che viene dall'integrazione del robot, tranne ciò che si è nascosto in Home Assistant. */
  val robot: List<VoceRobot> = emptyList(),
)

/**
 * Applica un evento di `subscribe_entities`: `a` entità nuove, `c` cambiate
 * (`+` valori nuovi, `-` attributi tolti), `r` rimosse.
 */
fun applica(entita: Map<String, Entita>, evento: JsonObject): Map<String, Entita> {
  val nuove = entita.toMutableMap()
  evento.oggetto("a")?.forEach { (id, v) ->
    val o = v.jsonObject
    nuove[id] = Entita(o.testo("s").orEmpty(), o.oggetto("a").orEmpty(), o.cambiato())
  }
  evento.oggetto("c")?.forEach { (id, v) ->
    val vecchia = nuove[id] ?: return@forEach
    val piu = v.jsonObject.oggetto("+")
    val tolti = (v.jsonObject.oggetto("-")?.get("a") as? JsonArray).orEmpty().mapNotNull { it.testo() }.toSet()
    nuove[id] =
      Entita(piu?.testo("s") ?: vecchia.stato, (vecchia.attributi - tolti) + piu?.oggetto("a").orEmpty(), piu?.cambiato() ?: vecchia.da)
  }
  (evento["r"] as? JsonArray)?.forEach { nuove.remove(it.testo()) }
  return nuove
}

/** `lc`, in secondi: Home Assistant lo manda solo quando cambia lo stato. */
private fun JsonObject.cambiato(): Instant? = numero("lc")?.let { Instant.ofEpochSecond(it.toLong()) }

/** Legge i tre elenchi dei registri: la stanza di un'entità, se manca, è quella del suo dispositivo. */
fun registro(aree: JsonArray, dispositivi: JsonArray, entita: JsonObject): Registro {
  val nomi = aree.associate { it.jsonObject.testo("area_id") to it.jsonObject.testo("name") }
  val aree = dispositivi.associate { it.jsonObject.testo("id") to it.jsonObject.testo("area_id") }
  val stanze = mutableMapOf<String, String>()
  val nascoste = mutableSetOf<String>()
  val apparecchi = mutableMapOf<String, String>()
  val confermate = mutableSetOf<String>()
  val playstation = mutableMapOf<String?, MutableMap<String, String>>()
  val robot = mutableListOf<VoceRobot>()
  for (voce in (entita["entities"] as? JsonArray).orEmpty()) {
    val e = voce.jsonObject
    val id = e.testo("ei") ?: continue
    e.testo("di")?.let { apparecchi[id] = it }
    if ((e["lb"] as? JsonArray).orEmpty().any { it.testo() == "conferma" }) confermate += id
    if (e.testo("pl") == "playstation_network") {
      e.testo("tk")?.let { playstation.getOrPut(e.testo("di")) { mutableMapOf() }[it] = id }
    }
    // "ec": impostazioni e diagnostica, per esempio il LED di una presa.
    // Gli interruttori del robot avviano la base (lavaggio, svuotamento): non
    // sono prese, e un tocco per sbaglio li farebbe partire.
    val delRobot = e.testo("pl") in INTEGRAZIONI_ROBOT
    if (delRobot && "hb" !in e) robot += VoceRobot(id, e.testo("di"), e.testo("tk"), e.testo("en"))
    val baseRobot = delRobot && id.startsWith("switch.")
    // I consumi della PS5 li misura lei: non sono una presa, e si conterebbero due volte.
    val ps5 = e.testo("pl") == "mqtt" && id.substringAfter('.').startsWith("ps5_")
    if ("ec" in e || "hb" in e || baseRobot || ps5) nascoste += id
    nomi[e.testo("ai") ?: aree[e.testo("di")]]?.let { stanze[id] = it }
  }
  // Anche gli amici aggiunti hanno livello e trofei: solo l'account ha l'abbonamento.
  val account = playstation.values.firstOrNull { "ps_plus_status" in it }.orEmpty()
  val console = playstation.values.flatMap { it.values }.filter { it.startsWith("media_player.") }.toSet()
  val nomiApparecchi =
    dispositivi.mapNotNull { d -> d.jsonObject.run { (testo("name_by_user") ?: testo("name"))?.let { testo("id") to it } } }.toMap()
  val telecomandi = apparecchi.filterKeys { it.startsWith("remote.") }.entries.associate { (id, apparecchio) -> apparecchio to id }
  return Registro(stanze, nascoste, console, account, confermate, apparecchi, nomiApparecchi, telecomandi, robot)
}

private val INTEGRAZIONI_ROBOT = setOf("roborock")

private val TIPI = mapOf("light" to Tipo.LUCE, "switch" to Tipo.PRESA, "media_player" to Tipo.TV, "vacuum" to Tipo.ROBOT)

/** Le scene in primo piano, in quest'ordine; le altre seguono per nome (HOME-005). */
private val PRIME = listOf("esco", "rientro", "notte")

/** `script.accendi_` e il nome dell'entità; con una TV sola basta `script.accendi_tv`. */
private fun risveglio(id: String, entita: Map<String, Entita>, tv: Int): String? =
  listOfNotNull("script.accendi_${id.substringAfter('.')}", "script.accendi_tv".takeIf { tv == 1 }).firstOrNull { it in entita }

fun casa(entita: Map<String, Entita>, registro: Registro): Casa {
  val visibili = entita.filterKeys { it !in registro.nascoste }
  fun nome(id: String, e: Entita) = e.attributi["friendly_name"]?.testo() ?: id.substringAfter('.')

  val consumi = consumi(visibili, registro)
  val scene = visibili.filterKeys { it.startsWith("scene.") }.map { (id, e) ->
    Scena(id, nome(id, e), (e.attributi["entity_id"] as? JsonArray).orEmpty().mapNotNull { it.testo() })
  }
  // Una ciabatta misura tutte le sue prese insieme: il dato va solo nella pagina Consumi.
  val prese = visibili.keys.filter { it.startsWith("switch.") }.groupingBy { registro.apparecchi[it] }.eachCount()
  fun watt(id: String, tipo: Tipo): Int? {
    val apparecchio = registro.apparecchi[id]?.takeIf { tipo == Tipo.PRESA && prese[it] == 1 } ?: return null
    return consumi.firstOrNull { registro.apparecchi[it.potenza] == apparecchio }?.watt?.roundToInt()
  }
  val tv = visibili.count { (id, e) -> id.startsWith("media_player.") && e.attributi["device_class"]?.testo() == "tv" }
  val dispositivi =
    visibili.mapNotNull { (id, e) ->
      val tipo = TIPI[id.substringBefore('.')] ?: return@mapNotNull null
      // Casse e altri lettori arrivano con la musica (v3).
      if (tipo == Tipo.TV && e.attributi["device_class"]?.testo() != "tv") return@mapNotNull null
      val percento =
        when (tipo) {
          Tipo.LUCE -> e.attributi.numero("brightness")?.let { (it / 255 * 100).roundToInt().coerceAtLeast(1) }
          Tipo.ROBOT -> carica(id, entita, registro)
          Tipo.PRESA,
          Tipo.TV -> null
        }
      // Una presa sola prende il nome del dispositivo: "PC", non "PC Presa".
      val presa = registro.apparecchi[id]?.takeIf { tipo == Tipo.PRESA && prese[it] == 1 }
      Dispositivo(id, registro.nomi[presa] ?: nome(id, e), registro.stanze[id], tipo, e.stato, percento, if (tipo == Tipo.LUCE) regola(e) else null, watt(id, tipo), id in registro.confermate, risveglio = if (tipo == Tipo.TV) risveglio(id, entita, tv) else null)
    }
  return Casa(
    scene.sortedWith(compareBy({ s -> PRIME.indexOf(s.nome.lowercase()).let { if (it < 0) PRIME.size else it } }, { it.nome })),
    dispositivi.sortedWith(compareBy(nullsLast<String>()) { d: Dispositivo -> d.stanza }.thenBy { it.tipo }.thenBy { it.nome }),
    visibili.filterKeys { it.startsWith("media_player.") && it !in registro.console }.mapNotNull { (id, e) ->
        if (e.attributi["device_class"]?.testo() != "tv") lettore(id, nome(id, e), e)
        // Con due TV non si sa di quale parla ron1n tvOS.
        else televisore(id, nome(id, e), e, entita[IN_ONDA].takeIf { tv == 1 }, registro.apparecchi[id]?.let { registro.telecomandi[it] })
      }
      .sortedWith(compareBy({ !it.suona }, { it.nome })),
    console(entita, registro),
    consolePc(entita),
    ron1nos(entita),
    consumi,
    visibili
      .filterKeys { it.startsWith("automation.") }
      .map { (id, e) -> Automazione(id, nome(id, e), e.stato == "on", e.stato == "on" || e.stato == "off", ultima = e.istante("last_triggered")) }
      .sortedBy { it.nome },
    visibili.entries.firstOrNull { it.key.startsWith("weather.") && it.value.stato !in ASSENTI }?.value?.let {
      Meteo(it.stato, it.attributi.numero("temperature")?.roundToInt())
    },
    entita["sun.sun"]?.let { Sole(it.stato == "above_horizon", it.istante("next_rising"), it.istante("next_setting")) },
    dispositivi.singleOrNull { it.tipo == Tipo.TV }?.id?.takeIf { entita[RIPRODUCI]?.stato !in ASSENTI + null },
    rifiuti = rifiuti(entita),
    pasti = pasti(entita),
    accendePs5 = ACCENDI_PS5.takeIf { entita[it]?.stato !in ASSENTI + null },
    accendePc = ACCENDI_PC.takeIf { entita[it]?.stato !in ASSENTI + null },
    // Mai premuto è `unknown`, ma c'è.
    spegnePc = SPEGNI_PC.takeIf { entita[it]?.stato !in setOf(null, "unavailable") },
    robot = dispositivi.filter { it.tipo == Tipo.ROBOT }.mapNotNull { robot(it.id, entita, registro) },
  )
}

private fun Entita.istante(nome: String) =
  attributi[nome]?.testo()?.let { runCatching { OffsetDateTime.parse(it).toInstant() }.getOrNull() }

private const val ACCENDI_PS5 = "script.accendi_ps5"
private const val ACCENDI_PC = "script.accendi_pc"
private const val SPEGNI_PC = "input_button.c0n50le_spegni_pc"

internal val ASSENTI = setOf("unavailable", "unknown")

/** Null se non c'è niente da mostrare: spento, assente o fermo senza un titolo. */
private fun lettore(id: String, nome: String, e: Entita): Lettore? {
  if (e.stato in ASSENTI || e.stato == "off" || e.stato == "standby") return null
  fun attributo(chiave: String) = e.attributi[chiave]?.testo()?.ifBlank { null }
  val app = attributo("app_name")
  val titolo = attributo("media_title") ?: app ?: return null
  val sotto = (attributo("media_artist") ?: attributo("media_series_title") ?: app)?.takeIf { it != titolo }
  return Lettore(
    id,
    nome,
    e.stato,
    titolo,
    sotto,
    // Con il solo nome dell'app non si sa di cosa è l'immagine.
    attributo("entity_picture")?.let { if (attributo("media_title") != null) it.di("$id · $titolo · $sotto") else it },
    e.attributi.numero("volume_level")?.let { (it * 100).roundToInt() },
    e.attributi.numero("supported_features")?.toInt() ?: 0,
  )
}

/** Cosa c'è nel player di ron1n tvOS, e lo script che ci fa partire un titolo (INFRA-019 nel repo `ron1n`). */
private const val IN_ONDA = "sensor.tv_in_onda"
const val RIPRODUCI = "script.tv_riproduci"

/**
 * La TV: titolo e tempo li dice ron1n tvOS ([inOnda]), più pronto di Home Assistant, che la interroga ogni tanto.
 * Delle altre app si sa solo il nome, e solo se Home Assistant le conosce.
 */
private fun televisore(id: String, nome: String, e: Entita, inOnda: Entita?, telecomando: String?): Lettore? {
  if (e.stato in ASSENTI || e.stato == "off" || e.stato == "standby") return null
  val funzioni = e.attributi.numero("supported_features")?.toInt() ?: 0
  if (inOnda?.stato == "riproduzione" || inOnda?.stato == "pausa") {
    fun attributo(chiave: String) = inOnda.attributi[chiave]?.testo()?.ifBlank { null }
    val visto = inOnda.attributi.numero("visto")?.toLong()
    val durata = inOnda.attributi.numero("durata")?.toInt() ?: 0
    return Lettore(
      id,
      nome,
      if (inOnda.stato == "pausa") "paused" else "playing",
      attributo("titolo") ?: "ron1n tvOS",
      attributo("sotto") ?: "In diretta".takeIf { attributo("diretta") == "true" },
      attributo("immagine"),
      null,
      funzioni,
      telecomando,
      if (visto != null && durata > 0) Tempo(inOnda.attributi.numero("posizione")?.toInt() ?: 0, durata, Instant.ofEpochSecond(visto)) else null,
    )
  }
  lettore(id, nome, e)?.let { return it.copy(telecomando = telecomando) }
  // Un'app che Home Assistant non conosce arriva come `com.esempio.app`.
  val app = e.attributi["source"]?.testo()?.takeIf { it.isNotBlank() && '.' !in it } ?: return null
  return when (e.stato) {
    "playing" -> "In riproduzione"
    "paused" -> "In pausa"
    else -> null
  }?.let { Lettore(id, nome, e.stato, app, it, null, null, funzioni, telecomando) }
}

/** `1:02:07`, `4:05`. */
fun orologio(secondi: Int): String =
  if (secondi >= 3600) "%d:%02d:%02d".format(secondi / 3600, secondi / 60 % 60, secondi % 60) else "%d:%02d".format(secondi / 60, secondi % 60)

/** Null quando non c'è nemmeno un numero: il widget non occupa spazio. */
private fun ron1nos(entita: Map<String, Entita>): Ron1nos? {
  fun numero(nome: String) = entita["sensor.ron1nos_$nome"]?.stato?.toDoubleOrNull()
  fun intero(nome: String) = numero(nome)?.roundToInt()
  return Ron1nos(
      intero("calorie"),
      intero("calorie_obiettivo"),
      intero("download_attivi"),
      numero("download_velocita"),
      intero("server_cpu"),
      intero("server_ram"),
      intero("server_disco"),
    )
    .takeIf { it.calorie != null || it.download != null || it.cpu != null }
}

/** "Nessuno", "2 · 3,4 MB/s". */
fun Ron1nos.scaricamenti(): String? =
  when (download) {
    null -> null
    0 -> "Nessuno"
    else -> listOfNotNull("$download", velocita?.let { "%.1f MB/s".format(Locale.ITALIAN, it / 1_000_000) }).joinToString(" · ")
  }

private fun console(entita: Map<String, Entita>, registro: Registro): Console? = nomiPs5(entita).let { nomi -> console(entita, registro, nomi)?.copy(nomi = nomi) }

private fun console(entita: Map<String, Entita>, registro: Registro, nomi: Map<String, String>): Console? {
  val rete = dallaRete(entita, registro)
  val ps5 = ps5(entita) ?: return if (entita[PS5_VIVA]?.stato == "unavailable") muta(rete) else rete
  val base = rete ?: Console("PlayStation 5", "on", null, null, null, null, emptyList())
  if (ps5.codice == null) return base.copy(stato = "on", gioco = null, copertina = null, ps5 = ps5)
  val titolo = ps5.titolo ?: nomi[ps5.codice] ?: base.gioco
  val gioco = titolo ?: SENZA_NOME
  return base.copy(
    stato = "playing",
    gioco = gioco,
    copertina = ps5.copertina?.di("console · ${titolo ?: ps5.codice}") ?: base.copertina?.takeIf { base.gioco == gioco },
    ps5 = ps5,
  )
}

/**
 * La console di solito parla e adesso no: è spenta o a riposo. La rete può dare ancora il gioco di prima, che
 * vale come ultimo; solo se dice che si sta giocando ha ragione lei.
 */
private fun muta(rete: Console?): Console {
  if (rete == null) return Console("PlayStation 5", "off", null, null, null, null, emptyList())
  if (rete.stato == "playing") return rete
  return rete.copy(
    stato = if (rete.raggiungibile) rete.stato else "off",
    gioco = null,
    copertina = null,
    recenti = listOfNotNull(rete.gioco?.let { UltimoGioco(it, rete.copertina) }),
  )
}

/** La console secondo PlayStation Network. */
private fun dallaRete(entita: Map<String, Entita>, registro: Registro): Console? {
  // Se ce n'è più di una, quella su cui si sta giocando.
  val e = registro.console.mapNotNull { entita[it] }.maxByOrNull { it.stato == "playing" } ?: return null
  fun sensore(nome: String) = entita[registro.account[nome]]?.stato?.takeIf { it !in ASSENTI }
  fun numero(nome: String) = sensore(nome)?.toDoubleOrNull()?.roundToInt()
  // Con il profilo "non in linea" la console risulta spenta, ma il gioco a volte arriva lo stesso.
  val gioco = e.attributi["media_title"]?.testo()?.takeIf { e.stato == "playing" } ?: sensore("now_playing")
  val copertina =
    if (e.stato == "playing") e.attributi["entity_picture"]?.testo()
    else gioco?.let { entita[registro.account["now_playing_image"]]?.attributi?.get("entity_picture")?.testo() }
  return Console(
    e.attributi["friendly_name"]?.testo() ?: "PlayStation",
    e.stato,
    gioco,
    if (gioco != null) copertina?.di("console · $gioco") else copertina,
    numero("trophy_level"),
    numero("trophy_level_progress"),
    listOf("platinum", "gold", "silver", "bronze").mapNotNull { numero("earned_trophies_$it") },
  )
}

/** Riposo e spenta non si distinguono, e l'ultimo accesso non è affidabile con il profilo offline. */
fun Console.descrizione(): String =
  when {
    !raggiungibile -> "Stato non disponibile"
    gioco != null -> "In gioco"
    stato != "off" -> "Accesa"
    else -> "Spenta o a riposo"
  }

private val MODI_COLORE = setOf("hs", "xy", "rgb", "rgbw", "rgbww")

/** Null se la luce si può solo accendere e spegnere. */
private fun regola(e: Entita): Regola? {
  val modi = (e.attributi["supported_color_modes"] as? JsonArray).orEmpty().mapNotNull { it.testo() }.toSet()
  if ((modi - "onoff").isEmpty()) return null
  return Regola(
    bianchi = "color_temp" in modi,
    colori = modi.any { it in MODI_COLORE },
    // Fuori dai bianchi alcune luci lasciano scritto l'ultimo valore.
    kelvin = e.attributi.numero("color_temp_kelvin")?.roundToInt()?.takeIf { e.attributi["color_mode"]?.testo() == "color_temp" },
    rgb = (e.attributi["rgb_color"] as? JsonArray)?.mapNotNull { it.testo()?.toDoubleOrNull()?.roundToInt() }?.takeIf { it.size == 3 },
  )
}

/** Le tinte che questa luce sa fare: i bianchi si ottengono anche dal colore. */
fun Regola.tinte(): List<Tinta> = Tinta.entries.filter { colori || (bianchi && it.kelvin != null) }

/** La tinta di adesso, se è una di quelle proposte. */
fun Regola.tinta(): Tinta? =
  if (kelvin != null) {
    Tinta.entries.firstOrNull { it.kelvin != null && abs(it.kelvin - kelvin) <= SCARTO_KELVIN }
  } else {
    // Le luci arrotondano il colore e lo riportano al massimo della
    // luminosità: basta che ci somigli.
    rgb?.let { ora ->
      tinte().firstOrNull { t -> t.rgb.pieno().zip(ora.pieno()).all { (a, b) -> abs(a - b) <= SCARTO_RGB } }
    }
  }

private fun List<Int>.pieno() = max().coerceAtLeast(1).let { m -> map { it * 255 / m } }

private const val SCARTO_KELVIN = 150
private const val SCARTO_RGB = 25

/** I dati per `light.turn_on` con questa tinta. */
fun Regola.dati(tinta: Tinta): JsonObject = buildJsonObject {
  if (bianchi && tinta.kelvin != null) {
    put("color_temp_kelvin", tinta.kelvin)
  } else {
    putJsonArray("rgb_color") { tinta.rgb.forEach { add(it) } }
  }
}

fun luminosita(percento: Int): JsonObject = buildJsonObject { put("brightness_pct", percento.coerceIn(1, 100)) }

private fun conta(accesi: List<Dispositivo>): List<String> {
  fun quanti(tipo: Tipo) = accesi.count { it.tipo == tipo }.takeIf { it > 0 }
  return listOfNotNull(
    quanti(Tipo.LUCE)?.let { if (it == 1) "1 luce" else "$it luci" },
    quanti(Tipo.PRESA)?.let { if (it == 1) "1 presa" else "$it prese" },
    quanti(Tipo.TV)?.let { "$it TV" },
  )
}

/** Una riga: "2 luci e 1 presa accese", "Tutto spento". */
fun Casa.riassunto(): String {
  val accesi = dispositivi.filter { it.acceso && it.tipo != Tipo.ROBOT }
  val parti = conta(accesi)
  if (parti.isEmpty()) return "Tutto spento"
  val elenco = listOf(parti.dropLast(1).joinToString(", "), parti.last()).filter { it.isNotEmpty() }.joinToString(" e ")
  return "$elenco ${if (accesi.size == 1) "accesa" else "accese"}"
}

fun Dispositivo.descrizione(): String {
  val testo =
    when {
      dorme -> "Spenta"
      !raggiungibile -> "Non raggiungibile"
      tipo == Tipo.ROBOT -> STATI_ROBOT[stato] ?: stato
      !acceso -> "Spenta"
      stato == "playing" -> "In riproduzione"
      // Il numero dice già che è accesa, e nei riquadri lo spazio è poco.
      percento != null || watt != null -> null
      else -> "Accesa"
    }
  val quando = fermoDa?.atZone(ZoneId.systemDefault())?.format(ORE_MINUTI)?.let { "ultimo dato $it" }
  return listOfNotNull(stanza, testo, percento?.takeIf { raggiungibile }?.let { "$it%" }, watt?.takeIf { acceso }?.let { "$it W" }, quando).joinToString(" · ")
}

private val ORE_MINUTI = DateTimeFormatter.ofPattern("HH:mm")

/** Per quanto si tiene l'ultimo stato di un robot che non risponde. */
private val PAZIENZA: Duration = Duration.ofMinutes(10)

/**
 * Il robot può passare dal cloud, che risponde a tratti: nei buchi brevi resta
 * l'ultimo stato, con l'ora, invece di sparire e tornare ogni minuto. [visti]
 * ricorda com'era; oltre [PAZIENZA] si dice che non è raggiungibile.
 */
internal fun Casa.trattieni(visti: MutableMap<String, Dispositivo>, adesso: Instant): Casa =
  copy(
    dispositivi =
      dispositivi.map { d ->
        if (d.tipo != Tipo.ROBOT) return@map d
        if (d.raggiungibile) return@map d.also { visti[d.id] = it }
        val ultimo = visti[d.id] ?: return@map d
        val da = ultimo.fermoDa ?: adesso
        visti[d.id] = ultimo.copy(fermoDa = da)
        if (Duration.between(da, adesso) < PAZIENZA) d.copy(stato = ultimo.stato, percento = ultimo.percento, fermoDa = da) else d
      }
  )

private val STATI_ROBOT =
  mapOf(
    "cleaning" to "Sta pulendo",
    "docked" to "Alla base",
    "returning" to "Torna alla base",
    "paused" to "In pausa",
    "idle" to "Fermo",
    "error" to "Ha un problema",
  )

/** Cosa è acceso in una stanza: "2 luci e 1 presa accese". */
fun Casa.riassunto(stanza: String) = Casa(dispositivi = dispositivi.filter { it.stanza == stanza }).riassunto()

/** Un dispositivo che dovrebbe rispondere e non risponde. */
val Dispositivo.problema
  get() = !raggiungibile && !dorme

/** Quello che è acceso e quello che ha un problema; il robot ha già il suo widget (HOME-005). */
fun Casa.adesso(): List<Dispositivo> = dispositivi.filter { it.tipo != Tipo.ROBOT && (it.acceso || it.problema) }.sortedBy { it.problema }

/** Una stanza in una riga: "2 luci, 1 presa", "Tutto spento", "1 problema". */
data class Riepilogo(val nome: String, val testo: String, val problema: Boolean, val acceso: Tipo?)

fun Casa.riepiloghi(): List<Riepilogo> =
  stanze.map { stanza ->
    val qui = dispositivi.filter { it.stanza == stanza }
    val problemi = qui.count { it.problema }
    val accesi = qui.filter { it.acceso && it.tipo != Tipo.ROBOT }
    val testo =
      when {
        problemi > 0 -> if (problemi == 1) "1 problema" else "$problemi problemi"
        accesi.isEmpty() -> "Tutto spento"
        else -> conta(accesi).joinToString(", ")
      }
    Riepilogo(stanza, testo, problemi > 0, accesi.minOfOrNull { it.tipo })
  }

/** I nomi di quello che cambia una scena: "Luce TV, Albero". */
fun Casa.descrizione(scena: Scena): String = coinvolti(scena).joinToString(", ") { it.nome }.ifEmpty { "Scena" }

fun Casa.coinvolti(scena: Scena): List<Dispositivo> = dispositivi.filter { it.id in scena.entita }

internal val CONDIZIONI =
  mapOf(
    "clear-night" to "Sereno",
    "cloudy" to "Nuvoloso",
    "exceptional" to "Allerta",
    "fog" to "Nebbia",
    "hail" to "Grandine",
    "lightning" to "Temporale",
    "lightning-rainy" to "Temporale",
    "partlycloudy" to "Poco nuvoloso",
    "pouring" to "Pioggia forte",
    "rainy" to "Pioggia",
    "snowy" to "Neve",
    "snowy-rainy" to "Nevischio",
    "sunny" to "Sereno",
    "windy" to "Vento",
    "windy-variant" to "Vento",
  )

fun Meteo.descrizione(): String = CONDIZIONI[condizione].orEmpty()

/** Servizio da chiamare quando si tocca il dispositivo. */
fun Dispositivo.comando(): Pair<String, String> =
  when (tipo) {
    Tipo.LUCE -> "light" to if (acceso) "turn_off" else "turn_on"
    Tipo.PRESA -> "switch" to if (acceso) "turn_off" else "turn_on"
    Tipo.TV -> "media_player" to if (acceso) "turn_off" else "turn_on"
    Tipo.ROBOT -> "vacuum" to if (acceso) "return_to_base" else "start"
  }

/** Cosa sta succedendo, dal tocco su questo dispositivo fino al nuovo stato. */
fun Dispositivo.attesa(): String =
  when {
    tipo == Tipo.ROBOT -> if (acceso) "Torna alla base" else "Si avvia"
    acceso -> "Si spegne"
    else -> "Si accende"
  }

/** Vero quando il dispositivo, toccato mentre era [prima], è cambiato davvero. */
fun Dispositivo.haRisposto(prima: Dispositivo): Boolean =
  (!raggiungibile && prima.raggiungibile) || if (tipo == Tipo.ROBOT) stato != prima.stato else acceso != prima.acceso

internal fun JsonObject.oggetto(chiave: String) = get(chiave) as? JsonObject

internal fun JsonObject.testo(chiave: String) = get(chiave)?.testo()

internal fun JsonElement.testo() = (this as? JsonPrimitive)?.contentOrNull

internal fun Map<String, JsonElement>.numero(chiave: String) = (get(chiave) as? JsonPrimitive)?.doubleOrNull
