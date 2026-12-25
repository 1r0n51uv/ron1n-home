package space.ron1n.home.casa

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.log10
import kotlin.math.pow
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** Una presa che misura: [potenza] ed [energia] sono i suoi sensori in Home Assistant. */
data class Consumo(
  val nome: String,
  val stanza: String?,
  val potenza: String,
  val energia: String?,
  /** Watt adesso, null se non risponde. */
  val watt: Double?,
)

/** Il valore medio o totale di un intervallo che comincia a [inizio], in millisecondi. */
data class Punto(val inizio: Long, val valore: Double)

/** Quello che serve ai grafici di una presa. */
data class Storico(val watt: List<Punto> = emptyList(), val giorni: List<Giorno> = emptyList())

data class Giorno(val data: LocalDate, val kWh: Double)

const val GIORNI = 7

/** Le prese con un sensore di potenza, col nome del dispositivo. */
internal fun consumi(entita: Map<String, Entita>, registro: Registro): List<Consumo> {
  fun Entita.classe() = attributi["device_class"]?.testo()
  val sensori = entita.filterKeys { it.startsWith("sensor.") }
  val energia =
    sensori
      .filter { (id, e) -> e.classe() == "energy" && e.attributi["state_class"]?.testo() in TOTALI && registro.apparecchi[id] != null }
      .entries
      .associate { registro.apparecchi[it.key] to it.key }
  return sensori
    .filter { it.value.classe() == "power" }
    .map { (id, e) ->
      val apparecchio = registro.apparecchi[id]
      val fattore = if (e.attributi["unit_of_measurement"]?.testo() == "kW") 1000 else 1
      Consumo(
        registro.nomi[apparecchio] ?: e.attributi["friendly_name"]?.testo() ?: id.substringAfter('.'),
        registro.stanze[id],
        id,
        apparecchio?.let { energia[it] },
        e.stato.toDoubleOrNull()?.times(fattore),
      )
    }
    .sortedWith(compareBy(nullsLast<String>()) { c: Consumo -> c.stanza }.thenBy { it.nome })
}

private val TOTALI = setOf("total", "total_increasing")

/** La risposta di `recorder/statistics_during_period`, per sensore. */
internal fun punti(risultato: JsonObject, campo: String): Map<String, List<Punto>> =
  risultato.mapValues { (_, righe) ->
    (righe as? JsonArray).orEmpty().mapNotNull {
      val riga = it.jsonObject
      Punto(riga.testo("start")?.toDoubleOrNull()?.toLong() ?: return@mapNotNull null, riga.testo(campo)?.toDoubleOrNull() ?: return@mapNotNull null)
    }
  }

/** Gli ultimi giorni fino a [oggi]: uno senza dati resta a zero, così le barre non si spostano. */
internal fun giorni(punti: List<Punto>, oggi: LocalDate, zona: ZoneId): List<Giorno> {
  val somme = punti.groupBy { Instant.ofEpochMilli(it.inizio).atZone(zona).toLocalDate() }.mapValues { (_, p) -> p.sumOf { it.valore } }
  return (GIORNI - 1 downTo 0).map { oggi.minusDays(it.toLong()) }.map { Giorno(it, (somme[it] ?: 0.0).coerceAtLeast(0.0)) }
}

/** Quanto si è consumato in tutto oggi, e in ognuna delle ultime ore: l'ultima è quella in corso. */
data class Oggi(val kWh: Double, val ore: List<Double>)

const val ORE = 12

/** Le potenze sono medie di 5 minuti: sommate danno l'energia di ogni ora. */
fun oggi(storico: Collection<Storico>, adesso: Instant): Oggi {
  val inCorso = adesso.epochSecond / 3600
  val perOra = storico.flatMap { it.watt }.groupBy { it.inizio / 3_600_000 }.mapValues { (_, p) -> p.sumOf { it.valore } * 5 / 60 / 1000 }
  return Oggi(
    storico.sumOf { it.giorni.lastOrNull()?.kWh ?: 0.0 },
    (inCorso - ORE + 1..inCorso).map { perOra[it] ?: 0.0 },
  )
}

/** Il primo valore tondo (1, 2 o 5 per una potenza di dieci) che contiene [massimo]. */
fun scala(massimo: Double, minima: Double): Double {
  val m = maxOf(massimo, minima)
  val base = 10.0.pow(ceil(log10(m)) - 1)
  return listOf(1, 2, 5, 10).map { it * base }.first { it >= m * 0.9999 }
}

fun watt(valore: Double): String = if (valore >= 10 || valore == 0.0) "%.0f W".format(Locale.ITALIAN, valore) else "%.1f W".format(Locale.ITALIAN, valore)

fun kWh(valore: Double): String = "%.2f kWh".format(Locale.ITALIAN, valore)
