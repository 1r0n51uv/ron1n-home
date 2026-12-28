package space.ron1n.home.casa

import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.roundToInt
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/** Che tempo farà a una certa ora. */
data class Previsione(val quando: Instant, val condizione: String, val gradi: Int)

data class Meteo(
  val condizione: String,
  val gradi: Int?,
  val ore: List<Previsione> = emptyList(),
  val minima: Int? = null,
  val massima: Int? = null,
)

/** Le previsioni ricevute finora, a ore e a giorni. */
internal data class Previsioni(val ore: List<Previsione> = emptyList(), val giorni: List<Giornata> = emptyList())

internal data class Giornata(val quando: Instant, val minima: Int?, val massima: Int?)

/** Aggiunge un evento di `weather/subscribe_forecast`. */
internal fun Previsioni.con(evento: JsonObject): Previsioni {
  val voci = (evento["forecast"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
  fun JsonObject.quando() = testo("datetime")?.let { runCatching { OffsetDateTime.parse(it).toInstant() }.getOrNull() }
  fun JsonObject.gradi(nome: String) = testo(nome)?.toDoubleOrNull()?.roundToInt()
  return when (evento.testo("type")) {
    "hourly" ->
      copy(ore = voci.mapNotNull { v -> Previsione(v.quando() ?: return@mapNotNull null, v.testo("condition").orEmpty(), v.gradi("temperature") ?: return@mapNotNull null) })
    "daily" -> copy(giorni = voci.mapNotNull { v -> v.quando()?.let { Giornata(it, v.gradi("templow"), v.gradi("temperature")) } })
    else -> this
  }
}

internal fun Meteo.con(previsioni: Previsioni, zona: ZoneId = ZoneId.systemDefault()): Meteo {
  val oggi = Instant.now().atZone(zona).toLocalDate()
  val giorno = previsioni.giorni.firstOrNull { it.quando.atZone(zona).toLocalDate() == oggi }
  return copy(ore = previsioni.ore, minima = giorno?.minima, massima = giorno?.massima)
}

/** Quattro ore a distanza di due, dalla prossima: "18", "20", "22", "00". */
fun Meteo.prossime(adesso: ZonedDateTime, quante: Int = 4): List<Previsione> =
  ore.filter { it.quando > adesso.toInstant() }.filterIndexed { i, _ -> i % 2 == 1 }.take(quante)
