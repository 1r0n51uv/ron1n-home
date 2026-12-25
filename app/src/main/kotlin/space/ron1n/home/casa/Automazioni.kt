package space.ron1n.home.casa

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/** Quando parte un'automazione, per quello che si può sapere prima. */
sealed interface Innesco {
  data class AOra(val ora: LocalTime, val giorni: Set<DayOfWeek>) : Innesco

  /** All'alba o al tramonto, con l'eventuale anticipo o ritardo. */
  data class ColSole(val tramonto: Boolean, val scarto: Duration) : Innesco
}

/** I prossimi alba e tramonto, da `sun.sun`; [su] dice se il sole adesso è alto. */
data class Sole(val su: Boolean, val alba: Instant?, val tramonto: Instant?)

data class Automazione(
  val id: String,
  val nome: String,
  val attiva: Boolean,
  val raggiungibile: Boolean,
  val inneschi: List<Innesco> = emptyList(),
  /** I giorni in cui le sue condizioni la lasciano partire. */
  val giorni: Set<DayOfWeek> = TUTTI,
  /** L'ultima volta che è partita. */
  val ultima: Instant? = null,
)

private val TUTTI = DayOfWeek.entries.toSet()
private val SIGLE = listOf("mon", "tue", "wed", "thu", "fri", "sat", "sun")

/** Null se nessun innesco ha un orario, per esempio quando parte da un sensore. */
fun Automazione.prossima(sole: Sole?, adesso: ZonedDateTime): ZonedDateTime? {
  if (!attiva) return null
  return inneschi
    .mapNotNull { i ->
      when (i) {
        is Innesco.AOra ->
          (0L..7L)
            .map { adesso.toLocalDate().plusDays(it).atTime(i.ora).atZone(adesso.zone) }
            .firstOrNull { it > adesso && it.dayOfWeek in i.giorni && it.dayOfWeek in giorni }
        is Innesco.ColSole ->
          (if (i.tramonto) sole?.tramonto else sole?.alba)?.let { quando ->
            // Home Assistant dà solo il prossimo: per i giorni dopo l'ora è quasi la stessa.
            (-1L..7L).map { quando.atZone(adesso.zone).plus(i.scarto).plusDays(it) }.firstOrNull { it > adesso && it.dayOfWeek in giorni }
          }
      }
    }
    .minOrNull()
}

private val ORA = DateTimeFormatter.ofPattern("HH:mm")
private val DATA = DateTimeFormatter.ofPattern("d MMMM", Locale.ITALIAN)
private val GIORNO_E_ORA = DateTimeFormatter.ofPattern("EEEE HH:mm", Locale.ITALIAN)

/**
 * "Oggi 16:39", "Domani 10:00", "Lunedì 10:00". Home Assistant dice quando parte
 * solo agli amministratori: agli altri resta l'ultima volta.
 */
fun Automazione.descrizione(sole: Sole?, adesso: ZonedDateTime): String {
  if (!raggiungibile) return "Non disponibile"
  if (!attiva) return "Sospesa"
  val quando = prossima(sole, adesso) ?: return ultima?.let { "Ultima volta ${relativo(it.atZone(adesso.zone), adesso)}" } ?: "Attiva"
  return relativo(quando, adesso).replaceFirstChar { it.uppercase() }
}

private fun relativo(quando: ZonedDateTime, adesso: ZonedDateTime): String =
  when (ChronoUnit.DAYS.between(adesso.toLocalDate(), quando.toLocalDate())) {
    -1L -> "ieri ${quando.format(ORA)}"
    0L -> "oggi ${quando.format(ORA)}"
    1L -> "domani ${quando.format(ORA)}"
    in 2L..7L -> quando.format(GIORNO_E_ORA)
    else -> quando.format(DATA)
  }

/** Legge la configurazione di un'automazione: Home Assistant accetta i nomi nuovi e quelli vecchi. */
internal fun Automazione.con(configurazione: JsonObject): Automazione {
  val inneschi =
    configurazione.lista("triggers", "trigger").filter { it.testo("enabled") != "false" }.flatMap { t ->
      when (t.testo("trigger") ?: t.testo("platform")) {
        "time" -> {
          val giorni = t["weekday"]?.giorni() ?: TUTTI
          t["at"].voci().mapNotNull { v -> v.testo()?.let(::orario) }.map { Innesco.AOra(it, giorni) }
        }
        "sun" -> listOf(Innesco.ColSole(t.testo("event") == "sunset", t["offset"]?.testo()?.let(::scarto) ?: Duration.ZERO))
        else -> emptyList()
      }
    }
  val giorni =
    configurazione.lista("conditions", "condition").filter { it.testo("condition") == "time" }.mapNotNull { it["weekday"]?.giorni() }
  return copy(inneschi = inneschi, giorni = giorni.fold(TUTTI) { a, b -> a intersect b })
}

/** Un elenco, o un valore solo: Home Assistant accetta entrambi. */
private fun JsonElement?.voci(): List<JsonElement> = if (this is JsonArray) this else listOfNotNull(this)

private fun JsonObject.lista(vararg nomi: String) = nomi.firstNotNullOfOrNull { get(it) }.voci().filterIsInstance<JsonObject>()

private fun JsonElement.giorni() = voci().mapNotNull { SIGLE.indexOf(it.testo()).takeIf { i -> i >= 0 }?.let { i -> DayOfWeek.of(i + 1) } }.toSet()

/** Null se è il nome di un'entità invece di un'ora. */
private fun orario(testo: String) = runCatching { LocalTime.parse(testo) }.getOrNull()

/** "-00:30:00", "01:00" o i secondi. */
private fun scarto(testo: String): Duration {
  testo.toDoubleOrNull()?.let { return Duration.ofSeconds(it.toLong()) }
  val (ore, minuti, secondi) = testo.trimStart('+', '-').split(":").map { it.toLongOrNull() ?: 0 } + listOf(0L, 0L)
  val durata = Duration.ofHours(ore).plusMinutes(minuti).plusSeconds(secondi)
  return if (testo.startsWith("-")) durata.negated() else durata
}
