package space.ron1n.home.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import space.ron1n.home.Home
import space.ron1n.home.R
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.ComandoPs5
import space.ron1n.home.casa.Console
import space.ron1n.home.casa.ConsolePc
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.Funzione
import space.ron1n.home.casa.Lettore
import space.ron1n.home.casa.Meteo
import space.ron1n.home.casa.Oggi
import space.ron1n.home.casa.Ron1nos
import space.ron1n.home.casa.Scena
import space.ron1n.home.casa.Storico
import space.ron1n.home.casa.Tipo
import space.ron1n.home.casa.acceso
import space.ron1n.home.casa.adesso
import space.ron1n.home.casa.attesa
import space.ron1n.home.casa.dati
import space.ron1n.home.casa.descrizione
import space.ron1n.home.casa.kWh
import space.ron1n.home.casa.misure
import space.ron1n.home.casa.oggi
import space.ron1n.home.casa.ore
import space.ron1n.home.casa.problema
import space.ron1n.home.casa.riassunto
import space.ron1n.home.casa.riepiloghi
import space.ron1n.home.casa.scala
import space.ron1n.home.casa.scaricamenti
import space.ron1n.home.casa.tinte
import space.ron1n.home.casa.watt
import space.ron1n.home.nuvio.StatoNuvio
import space.ron1n.home.nuvio.Titolo

/** Quello che serve alle carte del Bentō per mostrarsi e comandare. */
class DatiBento(
  val casa: Casa,
  val comandi: Comandi,
  val immagine: suspend (String) -> ByteArray?,
  val oggi: Oggi?,
  val raccolta: Raccolta,
  val nuvio: StatoNuvio?,
  val onRegola: (Dispositivo) -> Unit,
  val onStanza: (String) -> Unit,
  val onStanze: () -> Unit,
  val onConsumi: () -> Unit,
  val onAutomazioni: () -> Unit,
  val onNuvio: () -> Unit,
  val onPasti: () -> Unit,
  val onConsole: () -> Unit,
)

/** Una carta mostra quello che ci sta: in una casella l'essenziale, allargandola i dettagli. */
@Composable
fun CartaBento(p: Posto, d: DatiBento, modifier: Modifier) {
  fun dispositivo() = d.casa.dispositivi.firstOrNull { it.id == p.cosa }
  fun robot() = d.casa.robot.firstOrNull { it.id == p.cosa }
  when (p.tipo) {
    TipoWidget.ORA -> CartaOra(p, d.casa, modifier)
    TipoWidget.METEO -> CartaMeteo(p, d.casa.meteo, modifier)
    TipoWidget.SCENE -> CartaScene(p, d, modifier)
    TipoWidget.STANZE -> CartaStanze(p, d, modifier)
    TipoWidget.ACCESI -> CartaAccesi(p, d, modifier)
    TipoWidget.DISPOSITIVO -> dispositivo()?.let { CartaDispositivo(p, it, d, modifier) } ?: Assente(p, modifier)
    TipoWidget.ROBOT -> dispositivo()?.let { CartaRobot(p, it, d.comandi, modifier, robot()?.trova == true) } ?: Assente(p, modifier)
    TipoWidget.ROBOT_PULIZIE -> robot()?.let { CartaPulizie(p, it, d.comandi, modifier) } ?: Assente(p, modifier)
    TipoWidget.ROBOT_MODO -> dispositivo()?.let { r -> robot()?.let { CartaModo(p, r, it, d.comandi, modifier) } } ?: Assente(p, modifier)
    TipoWidget.ROBOT_BASE -> dispositivo()?.let { r -> robot()?.let { CartaBase(p, r, it, d.comandi, modifier) } } ?: Assente(p, modifier)
    TipoWidget.ROBOT_OPZIONI -> dispositivo()?.let { r -> robot()?.let { CartaOpzioni(p, r, it, d.comandi, modifier) } } ?: Assente(p, modifier)
    TipoWidget.CONSUMI -> CartaConsumi(p, d, modifier)
    TipoWidget.AUTOMAZIONI -> CartaAutomazioni(p, d, modifier)
    TipoWidget.LETTORE -> CartaGuarda(p, d, modifier)
    TipoWidget.CONSOLE -> d.casa.console?.let { CartaConsole(p, it, d, modifier) } ?: Assente(p, modifier)
    TipoWidget.PC -> d.casa.pc?.let { CartaPc(p, it, d, modifier) } ?: Assente(p, modifier)
    TipoWidget.PS5_GIOCHI -> d.casa.console?.let { CartaGiochiPs5(p, it, d, modifier) } ?: Assente(p, modifier)
    TipoWidget.PS5_MISURE -> d.casa.console?.let { CartaMisurePs5(p, it, d, modifier) } ?: Assente(p, modifier)
    TipoWidget.PS5_LUCE -> d.casa.console?.let { CartaLucePs5(p, it, d, modifier) } ?: Assente(p, modifier)
    TipoWidget.PS5_RIPOSO,
    TipoWidget.PS5_SPEGNI -> d.casa.console?.let { CartaComandoPs5(p, it, d.comandi, modifier) } ?: Assente(p, modifier)
    TipoWidget.RON1NOS -> d.casa.ron1nos?.let { CartaRon1nos(p, it, modifier) } ?: Assente(p, modifier)
    TipoWidget.RIFIUTI -> if (d.casa.rifiuti.isEmpty()) Assente(p, modifier) else CartaRifiuti(p, d.casa.rifiuti, modifier)
    TipoWidget.PASTI -> d.casa.pasti?.let { CartaPasti(p, it, d.immagine, modifier, d.onPasti) } ?: Assente(p, modifier)
  }
}

/** Il dispositivo o la fonte di questa carta non c'è più. */
@Composable
private fun Assente(p: Posto, modifier: Modifier) = Essenziale(p, null, p.tipo.nome, "Non c'è più", modifier)

/**
 * La carta in una fila o in una colonna sola: icona, una cosa in evidenza e
 * una riga sotto. [azione] compare solo se c'è posto.
 */
@Composable
internal fun Essenziale(
  p: Posto,
  @DrawableRes icona: Int?,
  evidenza: String,
  sotto: String?,
  modifier: Modifier,
  numerica: Boolean = false,
  tinte: Pair<Color, Color> = Colori.vetroForte to Colori.testo,
  sfondo: Sfondo? = null,
  onClick: (() -> Unit)? = null,
  inizio: (@Composable () -> Unit)? = null,
  azione: (@Composable () -> Unit)? = null,
) {
  val carta = (if (onClick != null) modifier.toccabile(28.dp, p.tipo.nome, onClick = onClick) else modifier).vetro(28.dp, sfondo = sfondo)
  val segno: @Composable () -> Unit = { if (inizio != null) inizio() else if (icona != null) Icona(icona, tinte.first, tinte.second, if (p.larga == 1 && p.alta == 1) 40.dp else 44.dp) }
  val scritte: @Composable (Modifier) -> Unit = { m ->
    Column(m) {
      val stile = if (numerica) numeri(if (p.larga == 1 && p.alta == 1) 19.sp else 24.sp) else testo(if (p.larga == 1) 16.sp else 18.sp, peso = FontWeight.SemiBold)
      BasicText(evidenza, style = stile, maxLines = if (p.alta > 1) 3 else 1, overflow = TextOverflow.Ellipsis)
      if (sotto != null) BasicText(sotto, style = testo(if (p.larga == 1) 14.sp else 15.sp, Colori.tenue), maxLines = if (p.alta > 1) 3 else if (p.larga == 1) 2 else 1, overflow = TextOverflow.Ellipsis)
    }
  }
  if (p.alta == 1) {
    Row(carta.fillMaxSize().padding(horizontal = 14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
      segno()
      scritte(Modifier.weight(1f))
      if (p.larga > 1) azione?.invoke()
    }
  } else {
    Column(carta.fillMaxSize().padding(16.dp), Arrangement.SpaceBetween) {
      segno()
      scritte(Modifier)
    }
  }
}

private val GIORNO_BREVE = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ITALIAN)

/** L'ora su fondo pieno come la lacca, con un sole che esce dal bordo. */
@Composable
private fun CartaOra(p: Posto, casa: Casa, modifier: Modifier) {
  val ora = adesso()
  val breve = ora.format(GIORNO_BREVE).lowercase(Locale.ITALIAN)
  Column(
    modifier
      .fillMaxSize()
      .clip(RoundedCornerShape(28.dp))
      .background(Colori.lacca)
      .drawBehind { drawCircle(Colori.suLacca, minOf(size.width * 0.42f, size.height * 0.8f), Offset(size.width * 0.86f, size.height * 0.1f), alpha = 0.16f) }
      .padding(horizontal = if (p.larga == 1) 16.dp else 22.dp, vertical = if (p.alta == 1) 10.dp else 20.dp),
    if (p.alta == 1) Arrangement.Center else Arrangement.Bottom,
  ) {
    @Composable
    fun cifre(testo: String, misura: Int) = BasicText(testo, style = numeri(misura.sp).copy(color = Colori.suLacca, letterSpacing = (-misura / 30f).sp), maxLines = 1)
    @Composable
    fun riga(testo: String, misura: Int) = BasicText(testo, style = testo(misura.sp, Colori.suLacca, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
    when {
      p.larga == 1 && p.alta == 1 -> {
        cifre(oraAdesso(), 34)
        riga(breve, 14)
      }
      p.larga == 1 -> {
        cifre(ora.format(SOLO_ORA), 68)
        cifre(ora.format(SOLO_MINUTI), 68)
        if (p.alta > 2) riga(breve, 17)
      }
      p.alta == 1 -> {
        cifre(oraAdesso(), 34)
        riga(ora.perEsteso(), 15)
      }
      else -> {
        val grande = p.larga > 2
        cifre(oraAdesso(), if (grande && p.alta > 3) 148 else if (grande && p.alta > 2) 116 else if (grande) 92 else 84)
        riga(ora.perEsteso(), if (grande) 24 else 20)
        if (p.alta > 2) {
          riga(casa.riassunto(), if (grande) 19 else 16)
          if (casa.meteo != null) riga(casa.meteo.inBreve(), if (grande) 19 else 16)
        }
      }
    }
  }
}

@Composable
private fun CartaMeteo(p: Posto, meteo: Meteo?, modifier: Modifier) {
  if (meteo != null && p.larga > 1 && p.alta > 1) return WidgetMeteo(meteo, modifier, quante = if (p.larga > 3) 9 else if (p.larga > 2) 6 else 4, righe = (p.alta * 108 - 158) / 40)
  val estremi = if (meteo?.minima != null && meteo.massima != null) "${meteo.minima}° · ${meteo.massima}°" else null
  Essenziale(p, meteo?.let { icona(it) }, meteo?.gradi?.let { "$it°" } ?: "Meteo", meteo?.descrizione() ?: "Non disponibile", modifier, numerica = meteo?.gradi != null, tinte = Colori.vetroForte to Colori.meteo) {
    if (estremi != null) BasicText(estremi, style = numeri(17.sp))
  }
}

@Composable
private fun CartaScene(p: Posto, d: DatiBento, modifier: Modifier) {
  val scene = d.casa.scene
  val avvia = { s: Scena -> d.comandi.avvia(s, d.casa) }
  @Composable
  fun Bottone(s: Scena, lato: Int) =
    Box(Modifier.toccabile((lato / 2).dp, s.nome) { avvia(s) }.size(lato.dp).semantics { contentDescription = s.nome }, Alignment.Center) {
      Icona(iconaScena(s.nome), Colori.scena(s.nome), Colori.suPieno, lato.dp)
      if (d.comandi.inCorso(s.id)) Caricamento(Colori.suPieno, Modifier.matchParentSize())
    }
  val prima = scene.firstOrNull()
  when {
    prima == null -> Essenziale(p, R.drawable.ic_scena, "Scene", "Creale in Home Assistant", modifier)
    p.larga == 1 && p.alta == 1 -> Essenziale(p, iconaScena(prima.nome), prima.nome, "Scena", modifier, tinte = Colori.scena(prima.nome) to Colori.suPieno, onClick = { avvia(prima) })
    // Quante ne stanno, senza nome.
    p.alta == 1 ->
      Row(modifier.vetro(28.dp).fillMaxSize().padding(horizontal = 16.dp), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
        for (s in scene.take(p.larga * 2)) Bottone(s, 60)
      }
    p.larga == 1 ->
      Column(modifier.vetro(28.dp).fillMaxSize().padding(vertical = 12.dp), Arrangement.SpaceEvenly, Alignment.CenterHorizontally) {
        for (s in scene.take(p.alta * 3 / 2)) Bottone(s, 48)
      }
    else -> WidgetScene(scene, avvia, { d.comandi.inCorso(it.id) }, modifier, scorre = true, perRiga = p.larga * 3 / 2)
  }
}

@Composable
private fun CartaStanze(p: Posto, d: DatiBento, modifier: Modifier) {
  val stanze = d.casa.riepiloghi()
  if (p.alta == 1 || p.larga == 1) {
    val accese = stanze.count { it.acceso != null }
    val tinte = if (stanze.any { it.problema }) Colori.rosso to Colori.suRosso else if (accese > 0) Colori.tondoSuVetro(null) else Colori.vetroForte to Colori.testo
    Essenziale(p, R.drawable.ic_stanze, if (p.larga == 1) "$accese su ${stanze.size}" else "$accese stanze su ${stanze.size}", if (p.larga == 1) "Accese" else d.casa.riassunto(), modifier, tinte = tinte, onClick = d.onStanze)
  } else {
    WidgetStanze(d.casa, d.onStanza, modifier, scorre = true, colonne = if (p.larga > 3) 2 else 1)
  }
}

/** Tutto quello che è acceso adesso o ha un problema. */
@Composable
private fun CartaAccesi(p: Posto, d: DatiBento, modifier: Modifier) {
  val accesi = d.casa.adesso()
  if (p.alta == 1 || p.larga == 1) {
    val quanti = accesi.count { it.acceso }
    Essenziale(p, R.drawable.ic_luce, "$quanti", if (quanti == 1) "Acceso" else "Accesi", modifier, numerica = true, tinte = if (quanti > 0) Colori.tondoSuVetro(Tipo.LUCE) else Colori.vetroForte to Colori.testo, onClick = d.onStanze) {
      BasicText(accesi.take(p.larga - 1).joinToString(", ") { it.nome }, Modifier.widthIn(max = (p.larga * 90).dp), style = testo(15.sp, Colori.tenue), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    return
  }
  Scheda(modifier, scorre = true) {
    Titolo("Acceso adesso", "Tutto spento".takeIf { accesi.isEmpty() })
    Griglia(accesi, (p.larga + 1) / 2) { RiquadroDispositivo(it, d.comandi, null, Modifier.weight(1f).height(92.dp)) }
  }
}

@Composable
private fun CartaDispositivo(p: Posto, x: Dispositivo, d: DatiBento, modifier: Modifier) {
  val comandi = d.comandi
  if (p.alta == 1) {
    // Largo una casella non ha posto per il pulsante che regola la luce: basta allargarlo.
    return RiquadroDispositivo(x, comandi, d.onRegola.takeIf { p.larga > 1 }, modifier, conStanza = p.larga > 1, lungo = false)
  }
  val lettore = d.casa.lettori.firstOrNull { it.id == x.id }
  if (lettore != null && x.acceso && p.larga > 1) return WidgetLettore(lettore, comandi, d.immagine, modifier, lato = latoCopertina(p))
  if (x.regola != null && x.raggiungibile && p.larga > 1 && p.alta > 2) {
    return Scheda(modifier, scorre = true) { ComandiLuce(x, comandi.avviso ?: comandi.attesa(x) ?: x.descrizione(), comandi.avviso != null, { comandi.tocca(x) }) { comandi.manda(x.nome, x.id, "light", "turn_on", it) } }
  }
  val a = if (x.problema) Aspetto.problema() else if (x.acceso) Aspetto.acceso(x.tipo) else Aspetto.spento()
  val consumo = d.casa.consumi.firstOrNull { x.tipo == Tipo.PRESA && it.nome == x.nome && it.stanza == x.stanza }
  val punti = consumo?.let { d.raccolta.dati?.get(it.potenza)?.watt }.orEmpty()
  // Una TV spenta mostra l'ultima cosa vista; da accesa il fondo pieno dice che lo è.
  val visto = d.casa.ultimoVisto?.takeIf { it.id == x.id && !x.acceso && !x.problema }
  Column(
    modifier.toccabile(28.dp, x.nome) { comandi.tocca(x) }.vetro(28.dp, a.fondo, sfondoDi(visto?.copertina, d.immagine)).semantics { stateDescription = a.stato }.fillMaxSize().padding(18.dp),
    Arrangement.SpaceBetween,
  ) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
      Box(Modifier.size(56.dp), Alignment.Center) {
        Icona(icona(x), a.tondo, a.icona, 56.dp)
        if (comandi.inCorso(x.id)) Caricamento(a.icona, Modifier.matchParentSize())
      }
      if (p.larga > 1 && x.acceso) (consumo?.watt?.let(::watt) ?: x.percento?.let { "$it%" })?.let { BasicText(it, style = numeri(34.sp).copy(color = a.testo), maxLines = 1) }
    }
    // Il consumo di oggi della presa, se c'è posto.
    if (p.larga > 1 && p.alta > 2 && punti.isNotEmpty()) {
      val ore = remember(punti) { oggi(listOf(Storico(punti)), Instant.now()).ore }
      Barre(ore, scala(ore.max(), 0.01), ore.lastIndex, Modifier.fillMaxWidth().weight(1f).padding(vertical = 14.dp), if (x.acceso) a.testo else null)
    }
    Column {
      BasicText(x.nome, style = testo(if (p.larga > 1) 22.sp else 18.sp, a.testo, FontWeight.SemiBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
      BasicText(comandi.attesa(x) ?: x.copy(stanza = x.stanza.takeIf { p.larga > 1 }).descrizione(), style = testo(15.sp, a.testo.copy(alpha = 0.75f)), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
private fun CartaRobot(p: Posto, r: Dispositivo, comandi: Comandi, modifier: Modifier, trova: Boolean) =
  when {
    p.larga == 1 -> {
      val tinte = if (r.raggiungibile) Colori.tondoSuVetro(Tipo.ROBOT) else Colori.rosso to Colori.suRosso
      Essenziale(p, icona(r), r.nome, r.copy(stanza = null, percento = r.percento.takeIf { p.alta > 1 }).descrizione(), modifier, tinte = tinte, onClick = { comandi.tocca(r) })
    }
    else -> WidgetRobot(r, comandi, modifier, disteso = p.alta > 1, trova = trova)
  }

/** I watt di adesso; con più posto anche le ore di oggi e quanto pesa ogni presa. */
@Composable
private fun CartaConsumi(p: Posto, d: DatiBento, modifier: Modifier) {
  val consumi = d.casa.consumi.sortedByDescending { it.watt ?: -1.0 }
  val totale = consumi.sumOf { it.watt ?: 0.0 }
  val problema = d.raccolta.problema
  val oggi = d.oggi
  if (p.alta == 1 || p.larga == 1) {
    return Essenziale(p, R.drawable.ic_consumi, if (consumi.isEmpty()) "Consumi" else watt(totale), if (consumi.isEmpty()) "Nessuna presa misura" else "Adesso", modifier, numerica = consumi.isNotEmpty(), tinte = Colori.vetroForte to Colori.barraScelta, onClick = d.onConsumi) {
      if (oggi != null) BasicText("Oggi ${kWh(oggi.kWh)}", style = testo(16.sp, Colori.tenue))
    }
  }
  Scheda(modifier.toccabile(28.dp, "Consumi", onClick = d.onConsumi)) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
      Image(painterResource(R.drawable.ic_consumi), null, Modifier.size(22.dp), colorFilter = ColorFilter.tint(Colori.barraScelta))
      BasicText("Consumi", Modifier.weight(1f), style = testo(18.sp, peso = FontWeight.SemiBold))
      BasicText(oggi?.let { "Oggi ${kWh(it.kWh)}" } ?: problema ?: "Carico i dati", style = testo(16.sp, if (oggi == null && problema != null) Colori.rossoTesto else Colori.tenue), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    @Composable
    fun prese(quante: Int) =
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (c in consumi.take(quante)) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
              BasicText(c.nome, Modifier.weight(1f), style = testo(15.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
              BasicText(c.watt?.let(::watt) ?: "Non risponde", style = numeri(15.sp))
            }
            Avanzamento(if (totale > 0) ((c.watt ?: 0.0) / totale * 100).roundToInt() else 0)
          }
        }
      }
    val largo = p.larga > 3
    Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(28.dp)) {
      Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(10.dp)) {
        BasicText(watt(totale), style = numeri(if (p.alta > 2) 52.sp else 36.sp), maxLines = 1)
        if (oggi != null) {
          Barre(oggi.ore, scala(oggi.ore.max(), 0.01), oggi.ore.lastIndex, Modifier.fillMaxWidth().weight(1f).semantics { contentDescription = "Energia delle ultime ${oggi.ore.size} ore" })
        }
      }
      if (largo) Column(Modifier.weight(1f)) { prese(p.alta * 5 / 2 - 3) }
    }
    if (!largo && p.alta > 3) prese(p.alta - 2)
    else if (!largo && p.alta > 2) BasicText(consumi.take(p.larga).joinToString(" · ") { "${it.nome} ${it.watt?.let(::watt) ?: "non risponde"}" }, style = testo(15.sp, Colori.tenue), maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
}

@Composable
private fun CartaAutomazioni(p: Posto, d: DatiBento, modifier: Modifier) {
  val tutte = d.casa.automazioni
  if (p.alta > 1 && p.larga > 1) return WidgetAutomazioni(tutte, d.casa.sole, d.comandi, modifier, scorre = true)
  val attive = tutte.count { it.attiva }
  Essenziale(p, R.drawable.ic_automazioni, if (p.larga == 1) "$attive su ${tutte.size}" else "Automazioni", if (p.larga == 1) "Attive" else "$attive ${if (attive == 1) "attiva" else "attive"} su ${tutte.size}", modifier, onClick = d.onAutomazioni)
}

private fun latoCopertina(p: Posto) = if (p.alta > 2) minOf(p.alta * 108 - 170, 220).dp else 72.dp

/** Quello che è in riproduzione e i titoli da riprendere. In piccolo una cosa sola, nell'ordine: quella in riproduzione, il primo titolo, l'ultima vista. */
@Composable
private fun CartaGuarda(p: Posto, d: DatiBento, modifier: Modifier) {
  val l = d.casa.lettori.firstOrNull()
  val ultimo = d.casa.ultimoVisto
  if (p.alta > 1 && p.larga > 1) {
    return WidgetGuarda(
      l,
      ultimo,
      d.nuvio,
      d.comandi,
      d.immagine,
      d.onNuvio,
      modifier,
      scorre = true,
      colonne = p.larga / 2,
      lato = latoCopertina(p),
      onRiproduci = d.casa.riproduceSu?.let { tv -> { d.comandi.riproduci(it, tv) } },
    )
  }
  val primo = (d.nuvio as? StatoNuvio.Collegato)?.titoli?.firstOrNull()
  when {
    l != null -> PiccolaRiproduzione(p, l, d, modifier)
    primo != null -> PiccoloTitolo(p, primo, d, modifier)
    ultimo != null ->
      Essenziale(
        p,
        R.drawable.ic_riprendi,
        ultimo.titolo,
        if (p.larga == 1) "Ultima riproduzione" else "${ultimo.nome} · Ultima riproduzione",
        modifier,
        sfondo = sfondoDi(ultimo.copertina, d.immagine),
        inizio = if (p.larga > 1 || p.alta > 1) ({ Copertina(ultimo.copertina, d.immagine, larga = 60.dp, alta = 60.dp) }) else null,
      )
    d.nuvio != null -> Essenziale(p, R.drawable.ic_tv, "Nuvio", if (d.nuvio is StatoNuvio.Collegato) "Niente a metà" else "Tocca per collegarlo", modifier, onClick = d.onNuvio)
    else -> Essenziale(p, R.drawable.ic_riprendi, if (p.larga == 1) "Niente" else "In riproduzione", if (p.larga == 1) "In riproduzione" else "Niente per ora", modifier)
  }
}

@Composable
private fun PiccoloTitolo(p: Posto, t: Titolo, d: DatiBento, modifier: Modifier) {
  Essenziale(
    p,
    R.drawable.ic_tv,
    t.nome,
    t.dettaglio,
    modifier,
    sfondo = sfondoDi(t.locandina, d.immagine),
    onClick = d.onNuvio,
    inizio = if (p.larga > 1 || p.alta > 1) ({ Copertina(t.locandina, d.immagine, larga = 44.dp, alta = 64.dp) }) else null,
  ) {
    val tv = d.casa.riproduceSu
    if (tv != null && t.riproducibile) Tondo(R.drawable.ic_riprendi, "Riprendi ${t.nome} sulla TV", lato = 52.dp) { d.comandi.riproduci(t, tv) }
    else BasicText("${t.percento}%", style = numeri(18.sp))
  }
}

@Composable
private fun PiccolaRiproduzione(p: Posto, l: Lettore, d: DatiBento, modifier: Modifier) {
  val puoPausa = l.sa(Funzione.PAUSA) || l.sa(Funzione.RIPRENDI)
  val pausa = { d.comandi.manda(l.nome, l.id, "media_player", if (l.suona) "media_pause" else "media_play") }
  val segno = if (l.suona) R.drawable.ic_pausa else R.drawable.ic_riprendi
  Essenziale(
    p,
    segno,
    l.titolo ?: l.nome,
    l.sotto ?: l.nome,
    modifier,
    tinte = Colori.testo to Colori.fondo,
    sfondo = sfondoDi(l.copertina, d.immagine),
    // In una casella tutta la carta è il pulsante di pausa.
    onClick = pausa.takeIf { puoPausa && p.larga == 1 },
    inizio = if (p.larga > 1) ({ Copertina(l.copertina, d.immagine, larga = 60.dp, alta = 60.dp) }) else null,
  ) {
    if (puoPausa) Tondo(segno, if (l.suona) "Pausa" else "Riprendi", lato = 52.dp, primario = true) { pausa() }
  }
}

@Composable
private fun CartaConsole(p: Posto, c: Console, d: DatiBento, modifier: Modifier) {
  if (p.alta > 1 && p.larga > 1) {
    return WidgetConsole(c, d.casa.accendePs5, d.comandi, d.immagine, d.onConsole, modifier, scorre = true, altri = (p.alta - 1) * 2 - 1, misure = if (p.larga > 3) 5 else 3, basso = p.alta == 2)
  }
  val accende = d.casa.accendePs5?.takeIf { !c.accesa }
  val gioco = c.gioco ?: c.ultimo?.titolo
  val copertina = c.ultimo?.copertina ?: c.copertina
  val ore = c.ultimo?.takeIf { c.gioco == null }?.let { ore(it.minuti) }
  Essenziale(
    p,
    R.drawable.ic_console,
    gioco ?: c.nome,
    if (accende != null && d.comandi.inCorso(accende)) "Si accende" else listOfNotNull(c.descrizione(adesso().toInstant()), ore).joinToString(" · "),
    modifier,
    sfondo = sfondoDi(copertina, d.immagine, nitido = true),
    // In una colonna sola non c'è posto per il pulsante: accende tutta la carta.
    onClick = d.onConsole.takeIf { c.ps5 != null } ?: accende?.takeIf { p.larga == 1 }?.let { { d.comandi.accendi(c.nome, it) } },
    inizio = if (p.larga > 1 || p.alta > 1) ({ Copertina(copertina, d.immagine, R.drawable.ic_console, 60.dp, 60.dp) }) else null,
  ) {
    val misure = c.ps5?.misure().orEmpty().take(2)
    if (accende != null) TondoAccendi(c.nome, accende, d.comandi)
    else if (ComandoPs5.SPEGNI in c.ps5?.comandi.orEmpty()) TondoSpegni(c.nome, inCorso = false) { d.comandi.ps5DaConfermare = ComandoPs5.SPEGNI }
    else if (misure.isNotEmpty()) BasicText(misure.joinToString(" · ") { it.second }, style = numeri(16.sp))
    else if (c.livello != null && p.larga > 2) BasicText("Livello ${c.livello}", style = testo(15.sp, Colori.tenue))
  }
}

@Composable
private fun CartaPc(p: Posto, pc: ConsolePc, d: DatiBento, modifier: Modifier) {
  if (p.alta > 1 && p.larga > 1) return WidgetPc(pc, d.casa.accendePc, d.casa.spegnePc, d.comandi, d.immagine, modifier, scorre = true, altri = (p.alta - 1) * 2 - 1, basso = p.alta == 2)
  val accende = d.casa.accendePc?.takeIf { !pc.acceso }
  val spegne = d.casa.spegnePc?.takeIf { pc.acceso }
  val chiedi = { d.comandi.pcDaSpegnere = true }
  val primo = pc.giochi.firstOrNull()
  Essenziale(
    p,
    R.drawable.ic_console,
    primo?.titolo ?: "PC",
    if (accende != null && d.comandi.inCorso(accende)) "Si accende" else if (spegne != null && d.comandi.inCorso(spegne)) "Si spegne" else pc.descrizione(),
    modifier,
    sfondo = sfondoDi(primo?.copertina, d.immagine, nitido = true),
    // In una colonna sola non c'è posto per il pulsante: accende o spegne tutta la carta.
    onClick = accende?.takeIf { p.larga == 1 }?.let { { d.comandi.accendi("PC", it) } } ?: chiedi.takeIf { p.larga == 1 && spegne != null && !d.comandi.inCorso(spegne) },
    inizio = if (p.larga > 1 || p.alta > 1) ({ Copertina(primo?.copertina, d.immagine, R.drawable.ic_console, 60.dp, 60.dp) }) else null,
  ) {
    if (accende != null) TondoAccendi("PC", accende, d.comandi)
    if (spegne != null) TondoSpegni("PC", d.comandi.inCorso(spegne), chiedi)
  }
}

@Composable
private fun CartaRon1nos(p: Posto, dati: Ron1nos, modifier: Modifier) {
  if (p.alta > 1 && p.larga > 1) return WidgetRon1nos(dati, modifier, scorre = true)
  Essenziale(p, R.drawable.ic_widget, dati.calorie?.let { "$it" } ?: "ron1nOS", if (dati.calorie != null) "Calorie" else "Nessun dato", modifier, numerica = dati.calorie != null) {
    dati.scaricamenti()?.let { BasicText(it, style = testo(15.sp, Colori.tenue)) }
  }
}
