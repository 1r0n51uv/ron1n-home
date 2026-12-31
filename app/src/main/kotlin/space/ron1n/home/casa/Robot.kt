package space.ron1n.home.casa

import kotlin.math.roundToInt
import kotlinx.serialization.json.JsonArray

/** I comandi di un robot oltre ad avvio, pausa e base. Quello che il robot non sa fare non c'è. */
data class Robot(
  /** L'entità `vacuum`, la stessa del [Dispositivo]. */
  val id: String,
  val routine: List<Routine> = emptyList(),
  val scelte: List<SceltaRobot> = emptyList(),
  val base: List<AzioneBase> = emptyList(),
  /** Cosa manca alla base, da dire: "Acqua finita". */
  val avvisi: List<String> = emptyList(),
  /** Se sa farsi sentire. */
  val trova: Boolean = false,
  val interruttori: List<InterruttoreRobot> = emptyList(),
  val volume: VolumeRobot? = null,
) {
  fun scelta(regolazione: Regolazione) = scelte.firstOrNull { it.regolazione == regolazione }

  /** Quelle che valgono per la pulizia; lo svuotamento è della base. */
  val pulizia
    get() = scelte.filter { it.regolazione != Regolazione.SVUOTAMENTO }
}

/** Una pulizia preparata nell'app del robot. Passa dal cloud, che a volte manca: allora non è [pronta]. */
data class Routine(val id: String, val nome: String, val pronta: Boolean) {
  /** "Studio asp" aspira lo studio, "Studio lav" lo lava; null se il nome non finisce così. */
  val lavoro
    get() = LavoroStanza.entries.firstOrNull { nome.lowercase().endsWith(" ${it.sigla}") }

  val stanza
    get() = lavoro?.let { nome.dropLast(it.sigla.length + 1).trim() }
}

enum class LavoroStanza(val nome: String, internal val sigla: String) {
  ASPIRA("Aspira", "asp"),
  LAVA("Lava", "lav"),
}

/** Le routine di ogni stanza insieme, e sotto null quelle che non dicono la stanza. */
fun List<Routine>.perStanza(): Map<String?, List<Routine>> =
  groupBy { it.stanza }.mapValues { (_, sue) -> sue.sortedBy { it.lavoro } }.toSortedMap(nullsLast(String.CASE_INSENSITIVE_ORDER))

/** Un'impostazione che si accende e si spegne; [acceso] è null se non risponde. */
data class InterruttoreRobot(val id: String, val nome: String, val acceso: Boolean?)

/** Quanto parla forte, in percento. */
data class VolumeRobot(val id: String, val ora: Int)

/** [opzioni] e [ora] sono come li vuole Home Assistant; per leggerli c'è [Regolazione.nome]. */
data class SceltaRobot(val id: String, val regolazione: Regolazione, val opzioni: List<String>, val ora: String?)

data class AzioneBase(val id: String, val cosa: LavoroBase, val inCorso: Boolean, val pronta: Boolean)

/** Cosa si può regolare; [chiave] è il nome interno in Home Assistant, null per la potenza, che è del robot stesso. */
enum class Regolazione(val titolo: String, internal val chiave: String?, private val nomi: Map<String, String>) {
  MODO(
    "Modo",
    "cleaning_mode",
    mapOf("vacuum" to "Aspira", "mop" to "Lava", "vac_and_mop" to "Aspira e lava", "vac_then_mop" to "Aspira, poi lava", "custom" to "Personalizzato"),
  ),
  ASPIRAZIONE(
    "Aspirazione",
    null,
    mapOf(
      "off" to "Spenta",
      "off_raise_main_brush" to "Spenta, spazzola su",
      "gentle" to "Delicata",
      "quiet" to "Silenziosa",
      "balanced" to "Equilibrata",
      "max" to "Massima",
      "max_plus" to "Massima+",
      "custom" to "Personalizzata",
    ),
  ),
  ACQUA(
    "Acqua",
    "mop_intensity",
    mapOf(
      "off" to "Niente",
      "min" to "Minima",
      "slight" to "Leggera",
      "low" to "Bassa",
      "mild" to "Lieve",
      "gentle" to "Delicata",
      "medium" to "Media",
      "moderate" to "Moderata",
      "high" to "Alta",
      "intense" to "Intensa",
      "max" to "Massima",
      "extreme" to "Estrema",
      "custom" to "Personalizzata",
      "custom_water_flow" to "Su misura",
    ),
  ),
  PERCORSO("Percorso", "mop_mode", mapOf("fast" to "Rapido", "deep" to "Profondo", "deep_plus" to "Profondo+", "custom" to "Personalizzato")),
  SVUOTAMENTO("Svuotamento", "dust_collection_mode", mapOf("light" to "Leggero", "balanced" to "Equilibrato", "max" to "Massimo"));

  /** Un'opzione nuova, che qui non c'è ancora, resta leggibile: `super_deep` diventa "Super deep". */
  fun nome(opzione: String): String =
    nomi[opzione] ?: if (opzione == "smart_mode") "Smart" else opzione.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

/** I lavori che la base fa a comando, con il robot sopra. */
enum class LavoroBase(val nome: String, internal val chiave: String) {
  SVUOTA("Svuota", "dust_emptying"),
  LAVA("Lava i panni", "mop_washing"),
  ASCIUGA("Asciuga", "mop_drying"),
}

/** Un'entità dell'integrazione del robot, dal registro: [chiave] manca per batteria e routine, che non ne hanno. */
data class VoceRobot(val id: String, val apparecchio: String?, val chiave: String?, val nome: String?)

private val PROBLEMI_BASE =
  mapOf(
    "water_empty" to "Acqua finita",
    "waste_water_tank_full" to "Acqua sporca da svuotare",
    "dirty_tank_latch_open" to "Vasca dell'acqua sporca aperta",
    "no_dustbin" to "Manca il contenitore della polvere",
    "duct_blockage" to "Condotto ostruito",
    "cleaning_tank_full_or_blocked" to "Vasca di lavaggio piena o bloccata",
  )

/** I problemi che la base dice con un sensore ciascuno. */
private val SPIE = mapOf("clean_box_empty" to "Acqua finita", "dirty_box_full" to "Acqua sporca da svuotare", "clean_fluid_empty" to "Detergente finito")

private val INTERRUTTORI = mapOf("dnd_switch" to "Non disturbare", "child_lock" to "Blocco bambini")

/** Bit di `supported_features` di un robot: risponde quando lo si cerca. */
private const val SA_FARSI_TROVARE = 512

/** Le entità di questo robot. La base è un dispositivo a parte: con un robot solo è sua, con due non si sa di chi sia. */
private fun Registro.del(id: String): List<VoceRobot> {
  val sua = robot.firstOrNull { it.id == id } ?: return emptyList()
  return if (robot.count { it.id.startsWith("vacuum.") } == 1) robot else robot.filter { it.apparecchio == sua.apparecchio }
}

internal fun robot(id: String, entita: Map<String, Entita>, registro: Registro): Robot? {
  val e = entita[id] ?: return null
  // Una voce del registro senza stato è di un'entità che non c'è più.
  val voci = registro.del(id).filter { it.id in entita }
  fun voce(dominio: String, chiave: String?) = voci.firstOrNull { it.id.startsWith("$dominio.") && it.chiave == chiave }
  fun opzioni(e: Entita, attributo: String) = (e.attributi[attributo] as? JsonArray).orEmpty().mapNotNull { it.testo() }

  val prefisso = e.attributi["friendly_name"]?.testo()?.let { "$it " }.orEmpty()
  val problema = voce("sensor", "dock_error")?.let { PROBLEMI_BASE[entita.getValue(it.id).stato] }
  val spie = SPIE.mapNotNull { (chiave, testo) -> testo.takeIf { voce("binary_sensor", chiave)?.let { entita.getValue(it.id).stato } == "on" } }
  return Robot(
    id,
    // Gli altri pulsanti, come azzerare un filtro, hanno un nome interno: le routine no, il nome gliel'ha dato chi le ha fatte.
    voci
      .filter { it.id.startsWith("button.") && it.chiave == null }
      .map { v ->
        val stato = entita.getValue(v.id)
        Routine(v.id, v.nome ?: stato.attributi["friendly_name"]?.testo()?.removePrefix(prefisso) ?: v.id.substringAfter('.'), stato.stato != "unavailable")
      }
      .sortedBy { it.nome.lowercase() },
    Regolazione.entries.mapNotNull { r ->
      if (r.chiave == null) SceltaRobot(id, r, opzioni(e, "fan_speed_list"), e.attributi["fan_speed"]?.testo())
      else voce("select", r.chiave)?.let { v -> entita.getValue(v.id).let { SceltaRobot(v.id, r, opzioni(it, "options"), it.stato.takeIf { s -> s !in ASSENTI }) } }
    }
      .filter { it.opzioni.size > 1 },
    LavoroBase.entries.mapNotNull { l ->
      voce("switch", l.chiave)?.let { v -> entita.getValue(v.id).stato.let { AzioneBase(v.id, l, it == "on", it != "unavailable") } }
    },
    (listOfNotNull(problema) + spie).distinct(),
    trova = (e.attributi.numero("supported_features")?.toInt() ?: 0) and SA_FARSI_TROVARE != 0,
    INTERRUTTORI.mapNotNull { (chiave, nome) ->
      voce("switch", chiave)?.let { v -> entita.getValue(v.id).stato.let { InterruttoreRobot(v.id, nome, if (it in ASSENTI) null else it == "on") } }
    },
    voce("number", "volume")?.let { v -> entita.getValue(v.id).stato.toDoubleOrNull()?.let { VolumeRobot(v.id, it.roundToInt()) } },
  )
}

/** La carica: Home Assistant non la dà più con il robot, ma con un sensore suo. */
internal fun carica(id: String, entita: Map<String, Entita>, registro: Registro): Int? =
  entita[id]?.attributi?.numero("battery_level")?.roundToInt()
    ?: registro.del(id).firstNotNullOfOrNull { v ->
      entita[v.id]?.takeIf { v.id.startsWith("sensor.") && it.attributi["device_class"]?.testo() == "battery" }?.stato?.toDoubleOrNull()?.roundToInt()
    }
