package space.ron1n.home.casa

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** Un gioco visto sulla PlayStation: resta quando è spenta o non risponde. */
data class UltimoGioco(
  val titolo: String,
  val copertina: String?,
  /** Quanto è durata l'ultima partita: le ore in tutto la console non le dice. */
  val minuti: Int = 0,
  /** L'ultimo giorno in cui è stato visto in corso. */
  val giorno: LocalDate? = null,
  val codice: String? = null,
)

private const val RECENTI = 6

/** Il titolo di un gioco di cui si sa solo il codice, che non si mostra mai. */
internal const val SENZA_NOME = "Gioco senza nome"

private val CODICE = Regex("[A-Z]{4}[0-9]{5}")

data class GiocoPc(val titolo: String, val minuti: Int, val ultima: Instant?, val copertina: String?)

/** I giochi del PC, che c0n50le manda a Home Assistant (INFRA-017 nel repo `ron1n`). Il primo è quello in corso o l'ultimo. */
data class ConsolePc(val stato: String, val minutiTotali: Int, val giochi: List<GiocoPc>) {
  val inGioco
    get() = stato == "in_gioco"
}

private const val SENSORE_PC = "sensor.console_pc"

/** Null se il PC non si è mai fatto vivo: il widget non occupa spazio. */
internal fun consolePc(entita: Map<String, Entita>): ConsolePc? {
  val e = entita[SENSORE_PC] ?: return null
  return pc(e.stato, JsonObject(e.attributi))
}

private fun pc(stato: String, dati: JsonObject): ConsolePc? {
  val giochi =
    (dati["giochi"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>().mapNotNull { g ->
      GiocoPc(
        g.testo("titolo")?.ifBlank { null } ?: return@mapNotNull null,
        g.intero("minuti") ?: 0,
        g.testo("ultima")?.let { runCatching { Instant.parse(it) }.getOrNull() },
        g.testo("copertina")?.takeIf { it.startsWith("https://") },
      )
    }
  if (giochi.isEmpty() && stato !in setOf("in_gioco", "aperta", "spenta")) return null
  return ConsolePc(stato, dati.intero("minuti_totali") ?: 0, giochi)
}

private fun JsonObject.intero(chiave: String) = testo(chiave)?.toDoubleOrNull()?.roundToInt()

/** "45 min", "3,5 h", "120 h", sempre per difetto come sulla console; null sotto il minuto. */
fun ore(minuti: Int): String? =
  when {
    minuti < 1 -> null
    minuti < 60 -> "$minuti min"
    minuti < 600 -> "%.1f".format(Locale.ITALIAN, floor(minuti / 6.0) / 10).removeSuffix(",0") + " h"
    else -> "${minuti / 60} h"
  }

private val GIORNO = DateTimeFormatter.ofPattern("d MMM", Locale.ITALIAN)

private fun quando(giorno: LocalDate, oggi: LocalDate) =
  when (giorno) {
    oggi -> "oggi"
    oggi.minusDays(1) -> "ieri"
    else -> giorno.format(GIORNO)
  }

private fun giocato(minuti: Int, giorno: LocalDate?, oggi: LocalDate) = listOfNotNull(ore(minuti), giorno?.let { quando(it, oggi) }).joinToString(" · ").ifEmpty { null }

/** "2,5 h · ieri": quanto è durata l'ultima partita e quando; null se non si sa. */
fun UltimoGioco.giocato(oggi: LocalDate): String? = giocato(minuti, giorno, oggi)

/** "120 h · 28 dic": le ore in tutto e l'ultima volta. */
fun GiocoPc.giocato(oggi: LocalDate): String? = giocato(minuti, ultima?.atZone(ZoneId.systemDefault())?.toLocalDate(), oggi)

val ConsolePc.acceso
  get() = stato == "in_gioco" || stato == "aperta"

fun ConsolePc.statoBreve(): String =
  when (stato) {
    "in_gioco" -> "In gioco"
    "aperta" -> "Acceso"
    else -> "Spento"
  }

fun ConsolePc.descrizione(): String = listOfNotNull(statoBreve(), giochi.firstOrNull()?.let { ore(it.minuti) }).joinToString(" · ")

/**
 * Console e PC spenti o irraggiungibili tengono le ultime notizie di [prima]:
 * gioco, copertina, livello, trofei e ore. PlayStation Network spesso non
 * risponde per decine di minuti, e a console spenta non dice più il gioco.
 */
fun Casa.ricordando(prima: Casa, adesso: Instant = Instant.now()): Casa =
  copy(
    console = console?.ricordando(prima.console, adesso) ?: prima.console?.copy(stato = "unavailable", gioco = null, ps5 = null),
    pc = pc?.ricordando(prima.pc) ?: prima.pc?.spento(),
    ultimoVisto = lettori.firstNotNullOfOrNull { it.daRicordare() } ?: prima.ultimoVisto,
  )

/** Null se manca il titolo o un'immagine che si possa salvare. */
private fun Lettore.daRicordare(): UltimoVisto? {
  return UltimoVisto(id, nome, titolo ?: return null, sotto, copertina?.takeIf { nomeImmagine(it) != null } ?: return null)
}

/** Le immagini da tenere sul tablet, anche se nessuno sta guardando la carta che le mostra. */
fun Casa.copertine(): List<String> = listOfNotNull(ultimoVisto?.copertina) + console?.recenti.orEmpty().mapNotNull { it.copertina } + pc?.giochi.orEmpty().mapNotNull { it.copertina } + pasti?.foto().orEmpty()

private fun Console.ricordando(prima: Console?, adesso: Instant): Console {
  // Un gioco visto senza nome lo prende dall'elenco della console, anche spenta.
  val visti = prima?.recenti.orEmpty().map { g -> if (g.titolo == SENZA_NOME) g.copy(titolo = nomi[g.codice] ?: SENZA_NOME) else g }
  // Il gioco di adesso, con quello che si sapeva se per un attimo manca.
  val ora = gioco?.let { detto ->
    val gia = visti.firstOrNull { it.codice != null && it.codice == ps5?.codice } ?: visti.firstOrNull { it.titolo == detto && detto != SENZA_NOME }
    val titolo = if (detto == SENZA_NOME) gia?.titolo ?: detto else detto
    UltimoGioco(
      titolo,
      copertina ?: gia?.copertina,
      ps5?.da?.let { Duration.between(it, adesso).toMinutes().toInt().coerceAtLeast(0) } ?: gia?.minuti ?: 0,
      adesso.atZone(ZoneId.systemDefault()).toLocalDate(),
      ps5?.codice ?: gia?.codice,
    )
  }
  if (prima == null) return if (ora != null) copy(recenti = listOf(ora)) else this
  // Lo stesso gioco può arrivare prima con il codice e poi con il titolo.
  val altri = visti.filter { (it.titolo != ora?.titolo || it.titolo == SENZA_NOME) && (it.codice == null || it.codice != ora?.codice) }
  return copy(
    gioco = ora?.titolo,
    // Uno stato di prima vale ancora, tranne un gioco, che potrebbe essere finito.
    stato = if (!raggiungibile && prima.gioco == null) prima.stato else stato,
    copertina = ora?.copertina,
    livello = livello ?: prima.livello,
    progresso = progresso ?: prima.progresso,
    trofei = trofei.ifEmpty { prima.trofei },
    recenti = (listOfNotNull(ora) + altri).take(RECENTI).ifEmpty { recenti },
  )
}

private fun ConsolePc.ricordando(prima: ConsolePc?): ConsolePc =
  if (giochi.isEmpty() && prima != null) copy(giochi = prima.giochi, minutiTotali = prima.minutiTotali) else this

private fun ConsolePc.spento() = copy(stato = "spenta")

/** Quello che resta sul tablet anche se si riavvia con Home Assistant spento. */
fun Casa.scriviRicordo(): String =
  buildJsonObject {
      console?.let { c ->
        putJsonObject("console") {
          put("nome", c.nome)
          put("livello", c.livello)
          put("progresso", c.progresso)
          putJsonArray("trofei") { c.trofei.forEach { add(it) } }
          putJsonArray("recenti") {
            for (g in c.recenti) addJsonObject {
              put("titolo", g.titolo)
              put("copertina", g.copertina)
              put("minuti", g.minuti)
              put("giorno", g.giorno?.toString())
              put("codice", g.codice)
            }
          }
        }
      }
      pc?.let { p ->
        putJsonObject("pc") {
          put("minuti_totali", p.minutiTotali)
          putJsonArray("giochi") {
            for (g in p.giochi) addJsonObject {
              put("titolo", g.titolo)
              put("minuti", g.minuti)
              put("ultima", g.ultima?.toString())
              put("copertina", g.copertina)
            }
          }
        }
      }
      ultimoVisto?.let { v ->
        putJsonObject("visto") {
          put("id", v.id)
          put("nome", v.nome)
          put("titolo", v.titolo)
          put("sotto", v.sotto)
          put("copertina", v.copertina)
        }
      }
    }
    .toString()

fun leggiRicordo(testo: String?): Casa {
  val dati = testo?.let { runCatching { Json.parseToJsonElement(it).jsonObject }.getOrNull() } ?: return Casa()
  return Casa(
    console =
      dati.oggetto("console")?.let { c ->
        Console(
          c.testo("nome") ?: "PlayStation",
          "unavailable",
          null,
          null,
          c.intero("livello"),
          c.intero("progresso"),
          (c["trofei"] as? JsonArray).orEmpty().mapNotNull { it.testo()?.toIntOrNull() },
          // Fino alla 0.13 se ne ricordava uno solo, senza l'elenco.
          (c["recenti"] as? JsonArray)?.mapNotNull { (it as? JsonObject)?.let(::recente) } ?: listOfNotNull(recente(c)),
        )
      },
    pc = dati.oggetto("pc")?.let { pc("spenta", it) },
    ultimoVisto = dati.oggetto("visto")?.let(::visto),
  )
}

private fun recente(g: JsonObject): UltimoGioco? {
  val titolo = g.testo("titolo") ?: return null
  // Fino alla 0.14.1 il codice poteva restare come titolo.
  val soloCodice = CODICE.matches(titolo)
  return UltimoGioco(
    if (soloCodice) SENZA_NOME else titolo,
    g.testo("copertina"),
    g.intero("minuti") ?: 0,
    g.testo("giorno")?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    g.testo("codice") ?: titolo.takeIf { soloCodice },
  )
}

private fun visto(v: JsonObject): UltimoVisto? {
  return UltimoVisto(v.testo("id") ?: return null, v.testo("nome") ?: return null, v.testo("titolo") ?: return null, v.testo("sotto"), v.testo("copertina") ?: return null)
}
