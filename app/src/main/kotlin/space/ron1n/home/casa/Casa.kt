package space.ron1n.home.casa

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
) {
  /** Un dispositivo che non risponde non è "spento" (HOME-006). */
  val raggiungibile
    get() = stato != "unavailable" && stato != "unknown"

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

data class Scena(val id: String, val nome: String)

data class Casa(val scene: List<Scena> = emptyList(), val dispositivi: List<Dispositivo> = emptyList())

/** Un'entità come la manda `subscribe_entities`. */
data class Entita(val stato: String, val attributi: Map<String, JsonElement>)

/** Stanza di ogni entità e quelle da non mostrare, dai registri di Home Assistant. */
data class Registro(val stanze: Map<String, String> = emptyMap(), val nascoste: Set<String> = emptySet())

/**
 * Applica un evento di `subscribe_entities`: `a` entità nuove, `c` cambiate
 * (`+` valori nuovi, `-` attributi tolti), `r` rimosse.
 */
fun applica(entita: Map<String, Entita>, evento: JsonObject): Map<String, Entita> {
  val nuove = entita.toMutableMap()
  evento.oggetto("a")?.forEach { (id, v) ->
    val o = v.jsonObject
    nuove[id] = Entita(o.testo("s").orEmpty(), o.oggetto("a").orEmpty())
  }
  evento.oggetto("c")?.forEach { (id, v) ->
    val vecchia = nuove[id] ?: return@forEach
    val piu = v.jsonObject.oggetto("+")
    val tolti = (v.jsonObject.oggetto("-")?.get("a") as? JsonArray).orEmpty().mapNotNull { it.testo() }.toSet()
    nuove[id] =
      Entita(piu?.testo("s") ?: vecchia.stato, (vecchia.attributi - tolti) + piu?.oggetto("a").orEmpty())
  }
  (evento["r"] as? JsonArray)?.forEach { nuove.remove(it.testo()) }
  return nuove
}

/** Legge i tre elenchi dei registri: la stanza di un'entità, se manca, è quella del suo dispositivo. */
fun registro(aree: JsonArray, dispositivi: JsonArray, entita: JsonObject): Registro {
  val nomi = aree.associate { it.jsonObject.testo("area_id") to it.jsonObject.testo("name") }
  val aree = dispositivi.associate { it.jsonObject.testo("id") to it.jsonObject.testo("area_id") }
  val stanze = mutableMapOf<String, String>()
  val nascoste = mutableSetOf<String>()
  for (voce in (entita["entities"] as? JsonArray).orEmpty()) {
    val e = voce.jsonObject
    val id = e.testo("ei") ?: continue
    // "ec": impostazioni e diagnostica, per esempio il LED di una presa.
    // Gli interruttori del robot avviano la base (lavaggio, svuotamento): non
    // sono prese, e un tocco per sbaglio li farebbe partire.
    val baseRobot = e.testo("pl") in INTEGRAZIONI_ROBOT && id.startsWith("switch.")
    if ("ec" in e || "hb" in e || baseRobot) nascoste += id
    nomi[e.testo("ai") ?: aree[e.testo("di")]]?.let { stanze[id] = it }
  }
  return Registro(stanze, nascoste)
}

private val INTEGRAZIONI_ROBOT = setOf("roborock")

private val TIPI = mapOf("light" to Tipo.LUCE, "switch" to Tipo.PRESA, "media_player" to Tipo.TV, "vacuum" to Tipo.ROBOT)

/** Le scene in primo piano, in quest'ordine; le altre seguono per nome (HOME-005). */
private val PRIME = listOf("esco", "rientro", "notte")

fun casa(entita: Map<String, Entita>, registro: Registro): Casa {
  val visibili = entita.filterKeys { it !in registro.nascoste }
  fun nome(id: String, e: Entita) = e.attributi["friendly_name"]?.testo() ?: id.substringAfter('.')

  val scene = visibili.filterKeys { it.startsWith("scene.") }.map { (id, e) -> Scena(id, nome(id, e)) }
  val dispositivi =
    visibili.mapNotNull { (id, e) ->
      val tipo = TIPI[id.substringBefore('.')] ?: return@mapNotNull null
      // Casse e altri lettori arrivano con la musica (v3).
      if (tipo == Tipo.TV && e.attributi["device_class"]?.testo() != "tv") return@mapNotNull null
      val percento =
        when (tipo) {
          Tipo.LUCE -> e.attributi.numero("brightness")?.let { (it / 255 * 100).roundToInt().coerceAtLeast(1) }
          Tipo.ROBOT -> e.attributi.numero("battery_level")?.roundToInt()
          Tipo.PRESA,
          Tipo.TV -> null
        }
      Dispositivo(id, nome(id, e), registro.stanze[id], tipo, e.stato, percento, if (tipo == Tipo.LUCE) regola(e) else null)
    }
  return Casa(
    scene.sortedWith(compareBy({ s -> PRIME.indexOf(s.nome.lowercase()).let { if (it < 0) PRIME.size else it } }, { it.nome })),
    dispositivi.sortedWith(compareBy(nullsLast<String>()) { d: Dispositivo -> d.stanza }.thenBy { it.tipo }.thenBy { it.nome }),
  )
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
    // Le luci arrotondano il colore: basta che ci somigli.
    rgb?.let { ora -> tinte().firstOrNull { t -> t.rgb.zip(ora).all { (a, b) -> abs(a - b) <= SCARTO_RGB } } }
  }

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

/** Una riga: "2 luci e 1 presa accese", "Tutto spento". */
fun Casa.riassunto(): String {
  fun accesi(tipo: Tipo) = dispositivi.count { it.tipo == tipo && it.acceso }
  val luci = accesi(Tipo.LUCE)
  val prese = accesi(Tipo.PRESA)
  val tv = accesi(Tipo.TV)
  val parti =
    listOfNotNull(
      luci.takeIf { it > 0 }?.let { if (it == 1) "1 luce" else "$it luci" },
      prese.takeIf { it > 0 }?.let { if (it == 1) "1 presa" else "$it prese" },
      tv.takeIf { it > 0 }?.let { "$it TV" },
    )
  if (parti.isEmpty()) return "Tutto spento"
  val elenco = listOf(parti.dropLast(1).joinToString(", "), parti.last()).filter { it.isNotEmpty() }.joinToString(" e ")
  return "$elenco ${if (luci + prese + tv == 1) "accesa" else "accese"}"
}

fun Dispositivo.descrizione(): String {
  val testo =
    when {
      !raggiungibile -> "Non raggiungibile"
      tipo == Tipo.ROBOT -> STATI_ROBOT[stato] ?: stato
      !acceso -> "Spenta"
      stato == "playing" -> "In riproduzione"
      percento != null -> null
      else -> "Accesa"
    }
  return listOfNotNull(stanza, testo, percento?.takeIf { raggiungibile }?.let { "$it%" }).joinToString(" · ")
}

private val STATI_ROBOT =
  mapOf(
    "cleaning" to "Sta pulendo",
    "docked" to "Alla base",
    "returning" to "Torna alla base",
    "paused" to "In pausa",
    "idle" to "Fermo",
    "error" to "Ha un problema",
  )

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
  !raggiungibile || if (tipo == Tipo.ROBOT) stato != prima.stato else acceso != prima.acceso

internal fun JsonObject.oggetto(chiave: String) = get(chiave) as? JsonObject

internal fun JsonObject.testo(chiave: String) = get(chiave)?.testo()

internal fun JsonElement.testo() = (this as? JsonPrimitive)?.contentOrNull

private fun Map<String, JsonElement>.numero(chiave: String) = (get(chiave) as? JsonPrimitive)?.doubleOrNull
