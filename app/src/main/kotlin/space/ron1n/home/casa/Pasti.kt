package space.ron1n.home.casa

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

enum class Pasto(val chiave: String, val nome: String, val a: String) {
  COLAZIONE("breakfast", "Colazione", "a colazione"),
  PRANZO("lunch", "Pranzo", "a pranzo"),
  CENA("dinner", "Cena", "a cena"),
  SPUNTINO("snack", "Spuntino", "come spuntino"),
}

data class Ingrediente(val nome: String, val grammi: Int)

/** Un pasto di oggi, come sta nel piano di ron1nOS. */
data class Piatto(
  val pasto: Pasto,
  val ora: LocalTime?,
  val nome: String,
  val kcal: Int,
  val fatto: Boolean = false,
  val saltato: Boolean = false,
  val immagine: String? = null,
  val ingredienti: List<Ingrediente> = emptyList(),
  val passi: List<String> = emptyList(),
) {
  val daFare
    get() = !fatto && !saltato
}

/** Una cosa da fare prima di un pasto, per esempio scongelare: le scrive chi crea la ricetta in ron1nOS. */
data class Avviso(val id: String, val cosa: String, val quando: LocalDateTime, val giorno: LocalDate, val pasto: Pasto?, val piatto: String)

/** Il piano di [data] e quello che va preparato, anche per i giorni dopo. */
data class Pasti(val data: LocalDate, val piatti: List<Piatto>, val avvisi: List<Avviso> = emptyList())

/** Null se ron1nOS non è collegato a Home Assistant o non risponde. */
internal fun pasti(entita: Map<String, Entita>): Pasti? {
  val dati = entita["sensor.ron1nos_pasti"]?.attributi ?: return null
  val data = dati["date"]?.testo()?.data() ?: return null
  val pronte = (entita["sensor.ron1nos_foto"]?.attributi?.get("pronte") as? JsonArray).orEmpty().mapNotNull { it.testo() }.toSet()
  fun elenco(chiave: String) = (dati[chiave] as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
  return Pasti(
    data,
    elenco("meals").mapNotNull { m ->
      val stato = m.testo("state")
      Piatto(
        pasto(m.testo("slot")) ?: return@mapNotNull null,
        m.testo("time")?.ora(),
        m.testo("name")?.ifBlank { null } ?: return@mapNotNull null,
        m.testo("kcal")?.toDoubleOrNull()?.roundToInt() ?: 0,
        fatto = stato == "eaten",
        saltato = stato == "skipped",
        immagine = m.testo("imageUrl")?.let { foto(it, pronte) },
        ingredienti =
          (m["items"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>().mapNotNull { i ->
            Ingrediente(i.testo("name") ?: return@mapNotNull null, i.testo("grams")?.toDoubleOrNull()?.roundToInt() ?: 0)
          },
        passi = (m["steps"] as? JsonArray).orEmpty().mapNotNull { it.testo()?.ifBlank { null } },
      )
    },
    elenco("tasks").mapNotNull { t ->
      val per = t.oggetto("meal") ?: return@mapNotNull null
      Avviso(
        t.testo("id") ?: return@mapNotNull null,
        t.testo("title")?.ifBlank { null } ?: return@mapNotNull null,
        (t.testo("dueDate")?.data() ?: return@mapNotNull null).atTime(t.testo("dueTime")?.ora() ?: LocalTime.MIN),
        per.testo("date")?.data() ?: return@mapNotNull null,
        pasto(per.testo("slot")),
        per.testo("name").orEmpty(),
      )
    },
  )
}

private fun pasto(chiave: String?) = Pasto.entries.firstOrNull { it.chiave == chiave }

private fun String.ora(): LocalTime? = runCatching { LocalTime.parse(this) }.getOrNull()

private val FOTO = Regex("/api/v1/nutrition/recipes/([0-9a-f-]{36})/photo(?:\\?v=(\\d+))?")

/**
 * Le foto di YAZIO si scaricano da sé. Quelle generate da ron1nOS le copia
 * Home Assistant, e finché la copia non è tra le [pronte] non c'è.
 */
private fun foto(indirizzo: String, pronte: Set<String>): String? {
  if (indirizzo.startsWith("https://")) return indirizzo
  val (id, versione) = FOTO.matchEntire(indirizzo)?.takeIf { indirizzo in pronte }?.destructured ?: return null
  return "/local/ron1nos/$id.jpg".di("pasto · $id · $versione")
}

/** Le foto da tenere sul tablet, anche se nessuno sta guardando la carta che le mostra. */
fun Pasti.foto(): List<String> = piatti.mapNotNull { it.immagine }

/** Oltre quest'attesa un pasto non segnato non è più quello che viene. */
private const val RITARDO_MINUTI = 90L

/** Il piatto da mostrare per primo: il prossimo di oggi, altrimenti l'ultimo rimasto da segnare. */
fun Pasti.prossimo(adesso: LocalDateTime): Piatto? {
  if (data != adesso.toLocalDate()) return null
  val limite = adesso.minusMinutes(RITARDO_MINUTI)
  val daFare = piatti.filter { it.daFare }
  return daFare.firstOrNull { p -> p.ora == null || !data.atTime(p.ora).isBefore(limite) } ?: daFare.lastOrNull()
}

private val ORA = DateTimeFormatter.ofPattern("HH:mm")
private val GIORNO = DateTimeFormatter.ofPattern("EEEE", Locale.ITALIAN)
private val GIORNO_E_DATA = DateTimeFormatter.ofPattern("EEEE d", Locale.ITALIAN)

/** "13:00 · 620 kcal", con lo stato al posto dell'ora quando il pasto è passato. */
fun Piatto.descrizione(): String =
  listOfNotNull(if (fatto) "Fatto" else if (saltato) "Saltato" else ora?.format(ORA), kcal.takeIf { it > 0 }?.let { "$it kcal" }).joinToString(" · ")

/** "oggi", "domani", "ieri", altrimenti il giorno della settimana. */
fun LocalDate.aVoce(oggi: LocalDate): String =
  when (ChronoUnit.DAYS.between(oggi, this)) {
    -1L -> "ieri"
    0L -> "oggi"
    1L -> "domani"
    in 2L..6L -> format(GIORNO)
    else -> format(GIORNO_E_DATA)
  }

/** "alle 21:00 · per domani a pranzo". */
fun Avviso.descrizione(oggi: LocalDate): String {
  val giorno = quando.toLocalDate()
  val ora = "alle ${quando.format(ORA)}"
  return listOf(if (giorno == oggi) ora else "${giorno.aVoce(oggi)} $ora", listOfNotNull("per", this.giorno.aVoce(oggi), pasto?.a).joinToString(" ")).joinToString(" · ")
}
