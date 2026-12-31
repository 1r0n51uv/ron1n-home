package space.ron1n.home.ui

import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.ComandoPs5
import space.ron1n.home.casa.Console
import space.ron1n.home.casa.Tipo

const val COLONNE = 6

/** Le sezioni di "Aggiungi", in ordine. */
enum class Categoria(val nome: String) {
  INFORMAZIONI("Informazioni"),
  CASA("Casa"),
  DISPOSITIVI("Dispositivi"),
  ROBOT("Comandi del robot"),
  MULTIMEDIA("Film, serie e giochi"),
  PLAYSTATION("Comandi PlayStation"),
}

/** Le carte del Bentō, con la misura con cui nascono: da una casella in su, più sono grandi e più mostrano. */
enum class TipoWidget(val nome: String, val larga: Int, val alta: Int, val categoria: Categoria) {
  ORA("Ora", 2, 2, Categoria.INFORMAZIONI),
  METEO("Meteo", 2, 2, Categoria.INFORMAZIONI),
  SCENE("Scene", 2, 2, Categoria.CASA),
  STANZE("Stanze", 2, 3, Categoria.CASA),
  ACCESI("Acceso adesso", 2, 3, Categoria.CASA),
  DISPOSITIVO("Dispositivo", 1, 1, Categoria.DISPOSITIVI),
  ROBOT("Robot", 2, 1, Categoria.DISPOSITIVI),
  ROBOT_PULIZIE("Pulizie del robot", 2, 4, Categoria.ROBOT),
  ROBOT_MODO("Come pulisce il robot", 2, 4, Categoria.ROBOT),
  ROBOT_BASE("Base del robot", 2, 2, Categoria.ROBOT),
  ROBOT_OPZIONI("Opzioni del robot", 2, 3, Categoria.ROBOT),
  CONSUMI("Consumi", 2, 3, Categoria.INFORMAZIONI),
  AUTOMAZIONI("Automazioni", 2, 2, Categoria.CASA),
  /** Quello che è in riproduzione e, sotto, i titoli da riprendere. */
  LETTORE("Continua a guardare", 2, 4, Categoria.MULTIMEDIA),
  CONSOLE("PlayStation", 2, 3, Categoria.MULTIMEDIA),
  PC("PC", 2, 3, Categoria.MULTIMEDIA),
  PS5_GIOCHI("Giochi PlayStation", 2, 3, Categoria.PLAYSTATION),
  PS5_MISURE("Misure PlayStation", 2, 2, Categoria.PLAYSTATION),
  PS5_LUCE("Luce PlayStation", 2, 2, Categoria.PLAYSTATION),
  PS5_RIPOSO("Riposo PlayStation", 1, 1, Categoria.PLAYSTATION),
  PS5_SPEGNI("Spegni PlayStation", 1, 1, Categoria.PLAYSTATION),
  RON1NOS("ron1nOS", 2, 2, Categoria.INFORMAZIONI),
  RIFIUTI("Raccolta rifiuti", 2, 2, Categoria.INFORMAZIONI),
  PASTI("Pasti", 2, 4, Categoria.INFORMAZIONI),
}

/** Una carta e le caselle che occupa. [cosa] è l'entità, per dispositivi e robot. */
data class Posto(val tipo: TipoWidget, val cosa: String?, val x: Int, val y: Int, val larga: Int, val alta: Int) {
  val chiave
    get() = "$tipo ${cosa.orEmpty()}"

  fun tocca(altro: Posto) =
    x < altro.x + altro.larga && altro.x < x + larga && y < altro.y + altro.alta && altro.y < y + alta
}

val List<Posto>.righe
  get() = maxOfOrNull { it.y + it.alta } ?: 0

/** Sposta una carta: resta dove la si lascia e chi c'era sotto scende. */
fun List<Posto>.sposta(chiave: String, x: Int, y: Int): List<Posto> = cambia(chiave) {
  it.copy(x = x.coerceIn(0, COLONNE - it.larga), y = y.coerceAtLeast(0))
}

fun List<Posto>.ridimensiona(chiave: String, larga: Int, alta: Int): List<Posto> = cambia(chiave) {
  it.copy(
    larga = larga.coerceIn(1, COLONNE - it.x),
    alta = alta.coerceIn(1, ALTEZZA_MASSIMA),
  )
}

fun List<Posto>.togli(chiave: String): List<Posto> = filter { it.chiave != chiave }

/** Nel primo spazio libero, dall'alto. */
fun List<Posto>.aggiungi(tipo: TipoWidget, cosa: String? = null): List<Posto> {
  val nuovo = Posto(tipo, cosa, 0, 0, tipo.larga, tipo.alta)
  if (any { it.chiave == nuovo.chiave }) return this
  for (y in 0..righe) {
    for (x in 0..COLONNE - nuovo.larga) {
      val qui = nuovo.copy(x = x, y = y)
      if (none { it.tocca(qui) }) return this + qui
    }
  }
  return this
}

private const val ALTEZZA_MASSIMA = 6

private fun List<Posto>.cambia(chiave: String, come: (Posto) -> Posto): List<Posto> {
  val mosso = come(firstOrNull { it.chiave == chiave } ?: return this)
  val messi = mutableListOf(mosso)
  for (p in filter { it.chiave != chiave }.sortedWith(compareBy({ it.y }, { it.x }))) {
    var qui = p
    while (messi.any { it.tocca(qui) }) qui = qui.copy(y = qui.y + 1)
    messi += qui
  }
  // Nello stesso ordine di prima, così sullo schermo nessuno viene ricreato.
  return map { p -> messi.first { it.chiave == p.chiave } }
}

/** Quella con cui si parte: ora, meteo e scene a sinistra, consumi e dispositivi in mezzo, il resto dove c'è posto. */
fun predefinita(casa: Casa, conNuvio: Boolean = false): List<Posto> {
  fun posto(tipo: TipoWidget, x: Int, y: Int, cosa: String? = null) = Posto(tipo, cosa, x, y, tipo.larga, tipo.alta)
  val robot = casa.dispositivi.firstOrNull { it.tipo == Tipo.ROBOT }
  val sotto = if (casa.consumi.isEmpty()) 0 else TipoWidget.CONSUMI.alta
  val fissi =
    listOfNotNull(
      posto(TipoWidget.ORA, 0, 0),
      posto(TipoWidget.METEO, 0, 2),
      posto(TipoWidget.SCENE, 0, 4),
      posto(TipoWidget.CONSUMI, 2, 0).takeIf { casa.consumi.isNotEmpty() },
      robot?.let { posto(TipoWidget.ROBOT, 0, 6, it.id) },
    ) + casa.dispositivi.filter { it.tipo != Tipo.ROBOT }.take(8).mapIndexed { i, d -> posto(TipoWidget.DISPOSITIVO, 2 + i % 2, sotto + i / 2, d.id) }
  val altri =
    listOfNotNull(
      TipoWidget.LETTORE.takeIf { casa.lettori.isNotEmpty() || casa.ultimoVisto != null || conNuvio },
      TipoWidget.CONSOLE.takeIf { casa.console != null },
      TipoWidget.PC.takeIf { casa.pc != null },
      TipoWidget.AUTOMAZIONI.takeIf { casa.automazioni.isNotEmpty() },
      TipoWidget.STANZE.takeIf { casa.stanze.size > 1 },
      TipoWidget.RON1NOS.takeIf { casa.ron1nos != null },
      TipoWidget.RIFIUTI.takeIf { casa.rifiuti.isNotEmpty() },
      TipoWidget.PASTI.takeIf { casa.pasti != null },
    )
  val pulizie = casa.robot.firstOrNull { it.routine.isNotEmpty() }
  return altri.fold(fissi) { griglia, tipo -> griglia.aggiungi(tipo) }.let { if (pulizie != null) it.aggiungi(TipoWidget.ROBOT_PULIZIE, pulizie.id) else it }
}

/** Quello che si può ancora mettere nella griglia, per sezione. Le sezioni vuote non ci sono. */
fun daAggiungere(posti: List<Posto>, casa: Casa): Map<Categoria, List<Posto>> {
  val presenti = posti.map { it.chiave }.toSet()
  val possibili =
    TipoWidget.entries.flatMap { t ->
      fun carta(cosa: String? = null) = Posto(t, cosa, 0, 0, t.larga, t.alta)
      when (t) {
        TipoWidget.DISPOSITIVO -> casa.dispositivi.filter { it.tipo != Tipo.ROBOT }.map { carta(it.id) }
        TipoWidget.ROBOT -> casa.dispositivi.filter { it.tipo == Tipo.ROBOT }.map { carta(it.id) }
        TipoWidget.ROBOT_PULIZIE -> casa.robot.filter { it.routine.isNotEmpty() }.map { carta(it.id) }
        TipoWidget.ROBOT_MODO -> casa.robot.filter { it.pulizia.isNotEmpty() }.map { carta(it.id) }
        TipoWidget.ROBOT_BASE -> casa.robot.filter { it.base.isNotEmpty() }.map { carta(it.id) }
        TipoWidget.ROBOT_OPZIONI -> casa.robot.filter { it.volume != null || it.interruttori.isNotEmpty() }.map { carta(it.id) }
        else -> {
          val manca =
            when (t) {
              TipoWidget.CONSOLE -> casa.console == null
              TipoWidget.PC -> casa.pc == null
              TipoWidget.PS5_GIOCHI,
              TipoWidget.PS5_MISURE,
              TipoWidget.PS5_LUCE,
              TipoWidget.PS5_RIPOSO,
              TipoWidget.PS5_SPEGNI -> casa.console?.offre(t) != true
              TipoWidget.RON1NOS -> casa.ron1nos == null
              TipoWidget.RIFIUTI -> casa.rifiuti.isEmpty()
              TipoWidget.PASTI -> casa.pasti == null
              else -> false
            }
          if (manca) emptyList() else listOf(carta())
        }
      }
    }
  return possibili.filter { it.chiave !in presenti }.groupBy { it.tipo.categoria }.toSortedMap()
}

/** Da spenta non si sa che comandi accetta: valgono tutti tranne la luce, che vuole un programma in più (ps5-signal). */
private fun Console.offre(t: TipoWidget): Boolean =
  if (t == TipoWidget.PS5_LUCE) ps5?.luci.orEmpty().isNotEmpty() else t.comando?.let { ps5 == null || it in ps5.comandi } ?: true

/** Il pulsante della PlayStation che sta su questa carta. */
val TipoWidget.comando: ComandoPs5?
  get() =
    when (this) {
      TipoWidget.PS5_RIPOSO -> ComandoPs5.RIPOSO
      TipoWidget.PS5_SPEGNI -> ComandoPs5.SPEGNI
      else -> null
    }

/** Una riga per carta: tipo, posizione, misura ed entità. */
fun List<Posto>.scrivi(): String = joinToString("\n") { "${it.tipo} ${it.x} ${it.y} ${it.larga} ${it.alta} ${it.cosa.orEmpty()}".trim() }

/** Le righe che non si capiscono, per esempio di una versione più nuova, si saltano. */
fun leggiGriglia(testo: String): List<Posto> =
  testo.lines().mapNotNull { riga ->
    val parti = riga.split(" ")
    val tipo = TipoWidget.entries.firstOrNull { it.name == parti[0] } ?: TipoWidget.LETTORE.takeIf { parti[0] == NUVIO } ?: return@mapNotNull null
    val numeri = parti.drop(1).take(4).mapNotNull { it.toIntOrNull() }.takeIf { it.size == 4 } ?: return@mapNotNull null
    val (x, y, larga, alta) = numeri
    Posto(tipo, parti.getOrNull(5), x, y, larga, alta).takeIf { x >= 0 && y >= 0 && larga > 0 && alta > 0 && x + larga <= COLONNE }
  }.unisci(TipoWidget.LETTORE)

/** Fino alla 0.12 "Continua a guardare" era una carta a sé, accanto a "In riproduzione". */
private const val NUVIO = "NUVIO"

/** Di due carte uguali resta la più grande, che scende fin dove c'è posto per prendere l'altezza di entrambe. */
private fun List<Posto>.unisci(tipo: TipoWidget): List<Posto> {
  val doppie = filter { it.tipo == tipo }.sortedWith(compareBy({ -it.larga * it.alta }, { it.y }, { it.x }))
  if (doppie.size < 2) return this
  val altre = filter { it.tipo != tipo }
  val prima = doppie.first()
  val misure = (prima.alta..maxOf(prima.alta, doppie.sumOf { it.alta }.coerceAtMost(ALTEZZA_MASSIMA))).map { prima.copy(alta = it) }
  val una = misure.takeWhile { p -> altre.none { it.tocca(p) } }.lastOrNull() ?: prima
  return mapNotNull { if (it === prima) una else it.takeIf { p -> p.tipo != tipo } }
}
