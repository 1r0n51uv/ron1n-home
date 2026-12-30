package space.ron1n.home.casa

import java.time.Instant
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

/** L'ultimo gioco visto sulla PlayStation: resta quando è spenta o non risponde. */
data class UltimoGioco(val titolo: String, val copertina: String?)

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

fun ConsolePc.descrizione(): String =
  listOfNotNull(
      when (stato) {
        "in_gioco" -> "In gioco"
        "aperta" -> "Acceso"
        else -> "Spento"
      },
      giochi.firstOrNull()?.let { ore(it.minuti) },
    )
    .joinToString(" · ")

/**
 * Console e PC spenti o irraggiungibili tengono le ultime notizie di [prima]:
 * gioco, copertina, livello, trofei e ore. PlayStation Network spesso non
 * risponde per decine di minuti, e a console spenta non dice più il gioco.
 */
fun Casa.ricordando(prima: Casa): Casa =
  copy(
    console = console?.ricordando(prima.console),
    pc = pc?.ricordando(prima.pc) ?: prima.pc?.spento(),
    ultimoVisto = lettori.firstNotNullOfOrNull { it.daRicordare() } ?: prima.ultimoVisto,
  )

/** Null se manca il titolo o un'immagine che si possa salvare. */
private fun Lettore.daRicordare(): UltimoVisto? {
  return UltimoVisto(id, nome, titolo ?: return null, sotto, copertina?.takeIf { nomeImmagine(it) != null } ?: return null)
}

/** Le immagini da tenere sul tablet, anche se nessuno sta guardando la carta che le mostra. */
fun Casa.copertine(): List<String> = listOfNotNull(ultimoVisto?.copertina, console?.ultimo?.copertina) + pc?.giochi.orEmpty().mapNotNull { it.copertina } + pasti?.foto().orEmpty()

private fun Console.ricordando(prima: Console?): Console {
  // Il gioco di adesso, con la copertina di prima se per un attimo manca.
  val ora = gioco?.let { UltimoGioco(it, copertina ?: prima?.ultimo?.takeIf { p -> p.titolo == it }?.copertina) }
  if (prima == null) return copy(ultimo = ora)
  return copy(
    // Uno stato di prima vale ancora, tranne un gioco, che potrebbe essere finito.
    stato = if (!raggiungibile && prima.gioco == null) prima.stato else stato,
    copertina = ora?.copertina,
    livello = livello ?: prima.livello,
    progresso = progresso ?: prima.progresso,
    trofei = trofei.ifEmpty { prima.trofei },
    ultimo = ora ?: prima.ultimo,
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
          put("titolo", c.ultimo?.titolo)
          put("copertina", c.ultimo?.copertina)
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
          c.testo("titolo")?.let { UltimoGioco(it, c.testo("copertina")) },
        )
      },
    pc = dati.oggetto("pc")?.let { pc("spenta", it) },
    ultimoVisto = dati.oggetto("visto")?.let(::visto),
  )
}

private fun visto(v: JsonObject): UltimoVisto? {
  return UltimoVisto(v.testo("id") ?: return null, v.testo("nome") ?: return null, v.testo("titolo") ?: return null, v.testo("sotto"), v.testo("copertina") ?: return null)
}
