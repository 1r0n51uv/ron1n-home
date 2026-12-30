package space.ron1n.home.nuvio

import kotlin.math.roundToInt
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.put
import space.ron1n.home.casa.Lettore
import space.ron1n.home.casa.oggetto
import space.ron1n.home.casa.testo

/** Quanti titoli si mostrano, e quindi per quanti si chiedono nome e locandina. */
const val MAX_TITOLI = 6

/** Oltre il 90% un titolo è finito, come in Nuvio. */
private const val FINITO = 0.9

data class Profilo(val numero: Int, val nome: String)

/** Un titolo da riprendere, pronto da mostrare. */
data class Titolo(val id: String, val nome: String, val dettaglio: String, val locandina: String?, val percento: Int) {
  /** La TV riconosce i titoli solo dall'id IMDb. */
  val riproducibile
    get() = IMDB.matches(id)
}

private val IMDB = Regex("tt[0-9]{5,12}")

/** Dove si è arrivati, in millisecondi: Nuvio non conserva il nome. */
internal data class Visione(
  val id: String,
  val tipo: String,
  val stagione: Int?,
  val episodio: Int?,
  val posizione: Long,
  val durata: Long,
)

internal data class Scheda(val nome: String, val locandina: String?)

internal data class Codice(val dispositivo: String, val daScrivere: String, val ogniSecondi: Int)

internal data class Sessione(val token: String, val rinnovo: String, val durata: Long)

private fun JsonElement.righe() = (this as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()

private fun JsonObject.numero(chiave: String) = testo(chiave)?.toDoubleOrNull()?.toLong()

private fun JsonObject.pieno(chiave: String) = testo(chiave)?.takeIf { it.isNotBlank() }

internal fun codice(risposta: JsonElement): Codice? {
  val riga = risposta.righe().firstOrNull() ?: return null
  val dispositivo = riga.pieno("device_code") ?: riga.pieno("code") ?: return null
  return Codice(
    dispositivo,
    riga.pieno("user_code") ?: dispositivo,
    riga.numero("poll_interval_seconds")?.toInt()?.coerceIn(2, 30) ?: 3,
  )
}

/** `pending` anche se la risposta non si capisce: si richiede tra poco. */
internal fun esitoCodice(risposta: JsonElement) =
  risposta.righe().firstOrNull()?.pieno("status")?.lowercase() ?: "pending"

internal fun sessione(risposta: JsonElement): Sessione? {
  val o = risposta as? JsonObject ?: return null
  return Sessione(o.pieno("access_token") ?: return null, o.pieno("refresh_token") ?: return null, o.numero("expires_in") ?: 3600)
}

internal fun profili(risposta: JsonElement) =
  risposta
    .righe()
    .mapNotNull { r -> r.numero("profile_index")?.toInt()?.let { Profilo(it, r.pieno("name") ?: "Profilo $it") } }
    .sortedBy { it.numero }

/** I titoli lasciati a metà, dal più recente. Di una serie conta solo l'ultima puntata vista. */
internal fun inCorso(risposta: JsonElement): List<Visione> =
  risposta
    .righe()
    .sortedByDescending { it.numero("last_watched") ?: 0 }
    .mapNotNull { r ->
      Visione(
        r.pieno("content_id") ?: return@mapNotNull null,
        if (r.testo("content_type") == "movie") "movie" else "series",
        r.numero("season")?.toInt(),
        r.numero("episode")?.toInt(),
        r.numero("position") ?: 0,
        r.numero("duration") ?: 0,
      )
    }
    .distinctBy { it.id }
    .filter { it.posizione > 0 && it.durata > 0 && it.posizione < it.durata * FINITO }
    // Qualcuno in più: di certi titoli il catalogo non sa il nome.
    .take(MAX_TITOLI * 2)

internal fun scheda(risposta: JsonElement): Scheda? {
  val meta = (risposta as? JsonObject)?.oggetto("meta") ?: return null
  return Scheda(meta.pieno("name") ?: return null, meta.pieno("poster")?.takeIf { it.startsWith("https://") })
}

/** Un titolo senza nome non dice niente: compare solo se di nessuno si sa il nome, per esempio senza il catalogo. */
internal fun daMostrare(visioni: List<Pair<Visione, Scheda?>>): List<Titolo> =
  visioni.filter { it.second != null }.ifEmpty { visioni }.take(MAX_TITOLI).map { (v, s) -> titolo(v, s) }

internal fun titolo(v: Visione, scheda: Scheda?): Titolo {
  val puntata = if (v.stagione != null && v.episodio != null) "S${v.stagione} E${v.episodio}" else null
  val minuti = ((v.durata - v.posizione) / 60_000.0).roundToInt().coerceAtLeast(1)
  val manca = if (minuti < 60) "$minuti min" else "${minuti / 60} h ${minuti % 60} min"
  return Titolo(
    v.id,
    scheda?.nome ?: if (v.tipo == "movie") "Film" else "Serie",
    listOfNotNull(puntata, "mancano $manca").joinToString(" · "),
    scheda?.locandina,
    (v.posizione * 100 / v.durata).toInt(),
  )
}

/** Quello che è già in riproduzione sta in alto, con i suoi comandi: qui sarebbe un doppione. */
fun List<Titolo>.senza(l: Lettore?): List<Titolo> = filterNot { it.nome.equals(l?.titolo, ignoreCase = true) }

/** I titoli che restano sul tablet, da mostrare finché Nuvio non risponde. */
fun List<Titolo>.scrivi(): String =
  buildJsonArray {
      for (t in this@scrivi) addJsonObject {
        put("id", t.id)
        put("nome", t.nome)
        put("dettaglio", t.dettaglio)
        put("locandina", t.locandina)
        put("percento", t.percento)
      }
    }
    .toString()

/** Null se non c'è niente di salvato o non si capisce. */
fun leggiTitoli(testo: String?): List<Titolo>? =
  testo
    ?.let { runCatching { Json.parseToJsonElement(it) }.getOrNull() as? JsonArray }
    ?.righe()
    ?.mapNotNull { r ->
      Titolo(r.pieno("id") ?: return@mapNotNull null, r.pieno("nome") ?: return@mapNotNull null, r.testo("dettaglio").orEmpty(), r.pieno("locandina"), r.numero("percento")?.toInt() ?: 0)
    }
