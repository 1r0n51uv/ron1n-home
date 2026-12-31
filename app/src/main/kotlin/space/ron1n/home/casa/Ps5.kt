package space.ron1n.home.casa

import java.time.Duration
import java.time.Instant
import kotlin.math.roundToInt
import kotlinx.serialization.json.JsonArray

/**
 * Quello che la PS5 dice di sé e i comandi che accetta, da ps5-homeassistant
 * (INFRA-020 nel repo `ron1n`). Un valore che manca è null, un comando che manca
 * non si propone.
 */
data class Ps5(
  val titolo: String? = null,
  /** Quello del gioco in corso, null se non ce n'è. */
  val codice: String? = null,
  val copertina: String? = null,
  /** Da quando il gioco è in corso. */
  val da: Instant? = null,
  val gradi: Int? = null,
  /** In percento. */
  val ventola: Int? = null,
  val watt: Int? = null,
  /** Fotogrammi al secondo. */
  val fps: Int? = null,
  /** Lo spazio libero nella memoria interna, in GB. */
  val libero: Int? = null,
  val trofeo: Trofeo? = null,
  /** Quelli che si possono avviare. */
  val giochi: List<GiocoPs5> = emptyList(),
  /** I colori della luce, solo con ps5-signal. */
  val luci: List<LucePs5> = emptyList(),
  val luce: LucePs5? = null,
  /** Quelli che la console accetta adesso, con la loro entità. Solo con `power_actions` acceso sulla console. */
  val comandi: Map<ComandoPs5, String> = emptyMap(),
) {
  val riposo
    get() = ComandoPs5.RIPOSO in comandi

  /** Con un gioco in corso la console non ne avvia un altro: va prima chiuso. */
  val puoAvviare
    get() = codice == null && giochi.isNotEmpty()

  /** Il gioco da avviare per riprendere [g], null se adesso non si può. */
  fun riprende(g: UltimoGioco): GiocoPs5? =
    if (!puoAvviare) null else giochi.firstOrNull { g.codice != null && it.opzione.endsWith(" (${g.codice})") } ?: giochi.firstOrNull { g.di(it) }
}

/** Vero se è lo stesso gioco, per codice o per nome. */
internal fun UltimoGioco.di(g: GiocoPs5) = (codice != null && g.opzione.endsWith(" ($codice)")) || titolo == g.nome

/** L'ultimo trofeo vinto da quando la console è accesa. */
data class Trofeo(val nome: String, val grado: String)

/** [opzione] è la voce come la vuole la console, `Nome (CODICE)`. */
data class GiocoPs5(val nome: String, val opzione: String)

/** I pulsanti della console. Home Assistant può mettere la stanza prima del nome dell'entità: conta come finisce. */
enum class ComandoPs5(val nome: String, val fine: String) {
  RIPOSO("Riposo", "ps5_rest_mode"),
  SPEGNI("Spegni", "ps5_power_off"),
}

/** I colori della luce della console; [rgb] è null se decide lei. */
enum class LucePs5(val nome: String, val opzione: String, val rgb: List<Int>?) {
  SISTEMA("Automatica", "System", null),
  BLU("Blu", "Blue", listOf(60, 110, 255)),
  BIANCA("Bianca", "White", listOf(245, 245, 245)),
  ARANCIO("Arancio", "Orange", listOf(255, 140, 40)),
  VIOLA("Viola", "Purple", listOf(150, 80, 255)),
  ROSA("Rosa", "Pink", listOf(255, 90, 160)),
  SPENTA("Spenta", "Off", listOf(0, 0, 0)),
}

/** Vera se la console manda le sue misure, `unavailable` se è spenta o a riposo. */
internal const val PS5_VIVA = "binary_sensor.ps5_ps5_exporter"
const val PS5_GIOCO = "select.ps5_game_to_start"
const val PS5_AVVIA = "button.ps5_start_game"
const val PS5_LUCE = "select.ps5_light_colour"

private val GRADI = mapOf("bronze" to "bronzo", "silver" to "argento", "gold" to "oro", "platinum" to "platino")
private val CODICE = Regex(" \\(([A-Z0-9]+)\\)$")

private fun opzioni(e: Entita?) = (e?.attributi?.get("options") as? JsonArray).orEmpty().mapNotNull { it.testo() }

/** I nomi dei giochi installati, per codice. Home Assistant tiene l'elenco anche a console spenta. */
internal fun nomiPs5(entita: Map<String, Entita>): Map<String, String> =
  opzioni(entita[PS5_GIOCO])
    .mapNotNull { voce -> CODICE.find(voce)?.let { it.groupValues[1] to voce.removeRange(it.range) } }
    .filter { (codice, nome) -> nome != codice }
    .toMap()

/** Null se la console non parla: spenta, a riposo o senza i suoi programmi. */
internal fun ps5(entita: Map<String, Entita>): Ps5? {
  // Senza chi legge i valori direbbe sempre che non gira niente.
  if (entita[PS5_VIVA]?.stato != "on") return null
  fun stato(id: String) = entita[id]?.stato?.takeIf { it !in ASSENTI }
  fun numero(nome: String) = stato("sensor.ps5_$nome")?.toDoubleOrNull()?.roundToInt()
  // Un pulsante mai premuto è `unknown`, ma c'è.
  fun presente(id: String) = entita[id]?.takeIf { it.stato != "unavailable" }
  fun opzioni(id: String) = opzioni(presente(id))

  val codice = stato("sensor.ps5_game_title_id")
  val evento = presente("event.ps5_trophy")?.attributi
  val colori = opzioni(PS5_LUCE)
  return Ps5(
    // Finché non lo riconosce, anche solo dopo una riconnessione, la console dà il codice come titolo.
    titolo = stato("sensor.ps5_game")?.takeIf { codice != null && it != codice },
    codice = codice,
    // La copertina arriva un attimo dopo: finché è di un altro gioco non vale.
    copertina = entita["sensor.ps5_copertina"]?.takeIf { codice != null && it.stato == codice }?.attributi?.get("immagine")?.testo()?.ifEmpty { null },
    da = codice?.let { entita["sensor.ps5_game_title_id"]?.da },
    gradi = numero("temperature"),
    ventola = numero("fan"),
    watt = numero("power"),
    fps = numero("frame_rate").takeIf { codice != null },
    libero = numero("free_space"),
    trofeo = evento?.get("trophy")?.testo()?.let { nome -> GRADI[evento["event_type"]?.testo()]?.let { Trofeo(nome, it) } },
    giochi = if (presente(PS5_AVVIA) == null) emptyList() else opzioni(PS5_GIOCO).map { GiocoPs5(it.replace(CODICE, ""), it) }.sortedBy { it.nome.lowercase() },
    luci = LucePs5.entries.filter { it.opzione in colori },
    luce = stato(PS5_LUCE)?.let { ora -> LucePs5.entries.firstOrNull { it.opzione == ora } },
    comandi =
      buildMap {
        for (c in ComandoPs5.entries) entita.keys.firstOrNull { it.startsWith("button.") && it.endsWith(c.fine) && presente(it) != null }?.let { put(c, it) }
      },
  )
}

/** Nome e valore di quello che la console misura, nell'ordine in cui interessa. */
fun Ps5.misure(): List<Pair<String, String>> =
  listOfNotNull(
    gradi?.let { "Temperatura" to "$it°" },
    watt?.let { "Consumo" to "$it W" },
    fps?.let { "Fotogrammi" to "$it fps" },
    ventola?.let { "Ventola" to "$it%" },
    libero?.let { "Spazio libero" to "$it GB" },
  )

/** "In gioco da 1,5 h"; senza l'ora, o nel primo minuto, solo "In gioco". */
fun Console.descrizione(adesso: Instant): String {
  val minuti = ps5?.da?.takeIf { gioco != null }?.let { Duration.between(it, adesso).toMinutes().toInt() } ?: 0
  return ore(minuti)?.let { "${descrizione()} da $it" } ?: descrizione()
}
