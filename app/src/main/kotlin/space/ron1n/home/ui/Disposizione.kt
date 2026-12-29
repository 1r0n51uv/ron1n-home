package space.ron1n.home.ui

import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Tipo

const val COLONNE = 6

/** Le carte del Bentō, con la misura con cui nascono: da una casella in su, più sono grandi e più mostrano. */
enum class TipoWidget(val nome: String, val larga: Int, val alta: Int) {
  ORA("Ora", 2, 2),
  METEO("Meteo", 2, 2),
  SCENE("Scene", 2, 2),
  STANZE("Stanze", 2, 3),
  ACCESI("Acceso adesso", 2, 3),
  DISPOSITIVO("Dispositivo", 1, 1),
  ROBOT("Robot", 2, 1),
  CONSUMI("Consumi", 2, 3),
  AUTOMAZIONI("Automazioni", 2, 2),
  LETTORE("In riproduzione", 2, 2),
  CONSOLE("PlayStation", 2, 3),
  PC("Giochi del PC", 2, 2),
  NUVIO("Continua a guardare", 2, 2),
  RON1NOS("ron1nOS", 2, 2),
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
      TipoWidget.LETTORE.takeIf { casa.lettori.isNotEmpty() || casa.ultimoVisto != null },
      TipoWidget.CONSOLE.takeIf { casa.console != null },
      TipoWidget.PC.takeIf { casa.pc != null },
      TipoWidget.NUVIO.takeIf { conNuvio },
      TipoWidget.AUTOMAZIONI.takeIf { casa.automazioni.isNotEmpty() },
      TipoWidget.STANZE.takeIf { casa.stanze.size > 1 },
      TipoWidget.RON1NOS.takeIf { casa.ron1nos != null },
    )
  return altri.fold(fissi) { griglia, tipo -> griglia.aggiungi(tipo) }
}

/** Una riga per carta: tipo, posizione, misura ed entità. */
fun List<Posto>.scrivi(): String = joinToString("\n") { "${it.tipo} ${it.x} ${it.y} ${it.larga} ${it.alta} ${it.cosa.orEmpty()}".trim() }

/** Le righe che non si capiscono, per esempio di una versione più nuova, si saltano. */
fun leggiGriglia(testo: String): List<Posto> =
  testo.lines().mapNotNull { riga ->
    val parti = riga.split(" ")
    val tipo = TipoWidget.entries.firstOrNull { it.name == parti[0] } ?: return@mapNotNull null
    val numeri = parti.drop(1).take(4).mapNotNull { it.toIntOrNull() }.takeIf { it.size == 4 } ?: return@mapNotNull null
    val (x, y, larga, alta) = numeri
    Posto(tipo, parti.getOrNull(5), x, y, larga, alta).takeIf { x >= 0 && y >= 0 && larga > 0 && alta > 0 && x + larga <= COLONNE }
  }
