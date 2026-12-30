package space.ron1n.home.casa

import java.time.LocalDate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/** Le raccolte, nell'ordine in cui si leggono. [chiave] è quella del sensore `rifiuti` di Home Assistant. */
enum class Rifiuto(val nome: String) {
  PLASTICA("Plastica"),
  CARTA("Carta"),
  UMIDO("Umido"),
  VETRO("Vetro"),
  LATTINE("Lattine"),
  INDIFFERENZIATO("Indifferenziato");

  val chiave
    get() = name.lowercase()
}

/** Quello che si mette fuori la sera di [data]; vuoto se quella sera non passa nessuno. */
data class Ritiro(val data: LocalDate, val tipi: List<Rifiuto>)

/**
 * Le prossime sere, dal calendario che sta in Home Assistant. Il giorno lo
 * sceglie chi le mostra: così a mezzanotte cambia anche senza collegamento.
 */
internal fun rifiuti(entita: Map<String, Entita>): List<Ritiro> =
  (entita["sensor.rifiuti"]?.attributi?.get("giorni") as? JsonArray)
    .orEmpty()
    .filterIsInstance<JsonObject>()
    .mapNotNull { g ->
      val data = g.testo("data")?.data() ?: return@mapNotNull null
      val tipi = (g["tipi"] as? JsonArray).orEmpty().mapNotNull { it.testo() }
      Ritiro(data, Rifiuto.entries.filter { it.chiave in tipi })
    }
    .sortedBy { it.data }

internal fun String.data(): LocalDate? = runCatching { LocalDate.parse(this) }.getOrNull()

/** "Plastica e umido". */
fun List<Rifiuto>.inParole(): String = mapIndexed { i, r -> if (i == 0) r.nome else r.nome.lowercase() }.joinToString(" e ")

/** Le raccolte dopo stasera, senza le sere vuote. */
fun List<Ritiro>.dopo(oggi: LocalDate): List<Ritiro> = filter { it.data > oggi && it.tipi.isNotEmpty() }
