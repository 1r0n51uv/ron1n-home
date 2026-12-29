package space.ron1n.home.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import space.ron1n.home.Home
import space.ron1n.home.R
import space.ron1n.home.casa.Automazione
import space.ron1n.home.casa.CONDIZIONI
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Meteo
import space.ron1n.home.casa.Oggi
import space.ron1n.home.casa.Scena
import space.ron1n.home.casa.Sole
import space.ron1n.home.casa.adesso
import space.ron1n.home.casa.dati
import space.ron1n.home.casa.descrizione
import space.ron1n.home.casa.kWh
import space.ron1n.home.casa.oggi
import space.ron1n.home.casa.ore
import space.ron1n.home.casa.problema
import space.ron1n.home.casa.prossime
import space.ron1n.home.casa.riepiloghi
import space.ron1n.home.casa.scala
import space.ron1n.home.nuvio.Titolo

internal val SOLO_ORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH")
internal val SOLO_MINUTI: DateTimeFormatter = DateTimeFormatter.ofPattern("mm")
private val DATA_ESTESA: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALIAN)

/** "Martedì 29 dicembre": alcuni tablet mettono maiuscolo anche il mese. */
internal fun ZonedDateTime.perEsteso() = format(DATA_ESTESA).lowercase(Locale.ITALIAN).replaceFirstChar { it.uppercase() }

/** "9° · Poco nuvoloso", quello che si sa. */
internal fun Meteo.inBreve() = listOfNotNull(gradi?.let { "$it°" }, descrizione().ifEmpty { null }).joinToString(" · ")

/** Un'icona in un tondo pieno. */
@Composable
fun Icona(@DrawableRes icona: Int, fondo: Color, colore: Color, lato: Dp = 44.dp) {
  Box(Modifier.size(lato).clip(CircleShape).background(fondo), Alignment.Center) {
    Image(painterResource(icona), null, Modifier.size(lato * 0.52f), colorFilter = ColorFilter.tint(colore))
  }
}

/** [quante] ore in fila; se è alto le stesse ore vanno in colonna, su [righe] righe. */
@Composable
fun WidgetMeteo(meteo: Meteo?, modifier: Modifier = Modifier, quante: Int = 4, righe: Int = 0) {
  Scheda(modifier) {
    if (meteo == null) {
      Titolo("Meteo", "Non disponibile")
      return@Scheda
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
      Column(Modifier.weight(1f)) {
        BasicText(meteo.gradi?.let { "$it°" } ?: "", style = numeri(48.sp), maxLines = 1)
        val estremi = if (meteo.minima != null && meteo.massima != null) "Min\u00A0${meteo.minima}° · Max\u00A0${meteo.massima}°" else null
        BasicText(listOfNotNull(meteo.descrizione().ifEmpty { null }, estremi).joinToString("\n"), style = testo(15.sp, Colori.tenue), maxLines = 2)
      }
      Image(painterResource(icona(meteo)), null, Modifier.size(48.dp), colorFilter = ColorFilter.tint(Colori.meteo))
    }
    if (righe >= 3) {
      for (o in meteo.prossime(adesso(), righe)) {
        Row(Modifier.fillMaxWidth().height(26.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
          BasicText(o.quando.atZone(ZoneId.systemDefault()).format(SOLO_ORA), style = numeri(16.sp).copy(color = Colori.tenue))
          Image(painterResource(iconaMeteo(o.condizione)), null, Modifier.size(22.dp), colorFilter = ColorFilter.tint(Colori.meteo))
          BasicText(CONDIZIONI[o.condizione].orEmpty(), Modifier.weight(1f), style = testo(15.sp, Colori.tenue), maxLines = 1, overflow = TextOverflow.Ellipsis)
          BasicText("${o.gradi}°", style = numeri(17.sp))
        }
      }
      return@Scheda
    }
    val ore = meteo.prossime(adesso(), quante)
    if (ore.isNotEmpty()) {
      Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        for (o in ore) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(o.quando.atZone(ZoneId.systemDefault()).format(SOLO_ORA), style = numeri(14.sp).copy(color = Colori.tenue))
            BasicText("${o.gradi}°", style = numeri(17.sp))
          }
        }
      }
    }
  }
}

/** Le scene come pulsanti tondi. */
@Composable
fun WidgetScene(scene: List<Scena>, onScena: (Scena) -> Unit, inCorso: (Scena) -> Boolean, modifier: Modifier = Modifier, scorre: Boolean = false, perRiga: Int = 3) {
  Scheda(modifier, scorre) {
    if (scene.isEmpty()) Titolo("Scene", "Creale in Home Assistant e compaiono qui")
    for (riga in scene.chunked(perRiga)) {
      Row(Modifier.fillMaxWidth()) {
        for (s in riga) {
          Column(
            Modifier.weight(1f).toccabile(24.dp, s.nome) { onScena(s) }.padding(vertical = 10.dp),
            Arrangement.spacedBy(12.dp),
            Alignment.CenterHorizontally,
          ) {
            Box(Modifier.size(72.dp), Alignment.Center) {
              Icona(iconaScena(s.nome), Colori.scena(s.nome), Colori.suPieno, 72.dp)
              if (inCorso(s)) Caricamento(Colori.suPieno, Modifier.matchParentSize())
            }
            BasicText(s.nome, style = testo(17.sp, peso = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
        repeat(perRiga - riga.size) { Spacer(Modifier.weight(1f)) }
      }
    }
  }
}

/** Una scena in grande, in cima alla casa. */
@Composable
fun RiquadroScena(scena: Scena, sotto: String, inCorso: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
  val fondo = Colori.tema.accenti?.let { Colori.scena(scena.nome).copy(alpha = it.velo) } ?: Colori.vetro
  Row(
    modifier.toccabile(28.dp, scena.nome, onClick = onClick).vetro(28.dp, fondo).heightIn(min = 108.dp).padding(horizontal = 24.dp, vertical = 16.dp),
    Arrangement.spacedBy(18.dp),
    Alignment.CenterVertically,
  ) {
    Box(Modifier.size(60.dp), Alignment.Center) {
      Icona(iconaScena(scena.nome), Colori.scena(scena.nome), Colori.suPieno, 60.dp)
      if (inCorso) Caricamento(Colori.suPieno, Modifier.matchParentSize())
    }
    Column(Modifier.weight(1f)) {
      BasicText(scena.nome, style = titolo(26.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
      BasicText(sotto, style = testo(15.sp, Colori.tenue), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
fun WidgetStanze(casa: Casa, onStanza: (String) -> Unit, modifier: Modifier = Modifier, scorre: Boolean = false, colonne: Int = 1) {
  Scheda(modifier, scorre) {
    val stanze = casa.riepiloghi()
    Titolo("Stanze", "Assegna i dispositivi alle stanze in Home Assistant".takeIf { stanze.isEmpty() })
    Griglia(stanze, colonne) { s ->
      Row(
        Modifier.weight(1f).toccabile(24.dp, s.nome) { onStanza(s.nome) }.heightIn(min = 56.dp),
        Arrangement.spacedBy(14.dp),
        Alignment.CenterVertically,
      ) {
        val (fondo, colore) =
          when {
            s.problema -> Colori.rosso to Colori.suRosso
            s.acceso != null -> Colori.tondoSuVetro(s.acceso)
            else -> Colori.vetroForte to Colori.testo
          }
        Icona(iconaStanza(s.nome), fondo, colore, 48.dp)
        Column(Modifier.weight(1f)) {
          BasicText(s.nome, style = testo(18.sp, peso = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
          BasicText(s.testo, style = testo(15.sp, Colori.tenue), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Image(painterResource(R.drawable.ic_apri), null, Modifier.size(22.dp), colorFilter = ColorFilter.tint(Colori.tenue))
      }
    }
  }
}

/** I kWh di oggi e l'energia delle ultime ore. Toccandolo si apre la pagina Consumi. */
@Composable
fun WidgetConsumi(oggi: Oggi?, problema: String?, onApri: () -> Unit, modifier: Modifier = Modifier) {
  Scheda(modifier.toccabile(28.dp, "Consumi", onClick = onApri)) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
      Image(painterResource(R.drawable.ic_consumi), null, Modifier.size(22.dp), colorFilter = ColorFilter.tint(Colori.barraScelta))
      BasicText("Consumi oggi", style = testo(18.sp, peso = FontWeight.SemiBold))
    }
    if (oggi == null) {
      BasicText(problema ?: "Carico i dati", style = testo(15.sp, if (problema == null) Colori.tenue else Colori.rossoTesto))
      return@Scheda
    }
    BasicText(kWh(oggi.kWh), style = numeri(32.sp), maxLines = 1)
    Barre(
      oggi.ore,
      scala(oggi.ore.max(), 0.01),
      oggi.ore.lastIndex,
      Modifier.fillMaxWidth().height(64.dp).semantics { contentDescription = "Energia delle ultime ${oggi.ore.size} ore" },
    )
  }
}

@Composable
fun WidgetAutomazioni(automazioni: List<Automazione>, sole: Sole?, comandi: Comandi, modifier: Modifier = Modifier, scorre: Boolean = false) {
  Scheda(modifier, scorre) {
    Titolo("Automazioni", "Creale in Home Assistant e compaiono qui".takeIf { automazioni.isEmpty() })
    val adesso = adesso()
    for (a in automazioni) {
      Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
          BasicText(a.nome, style = testo(17.sp, peso = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
          BasicText(a.descrizione(sole, adesso), style = testo(15.sp, if (a.raggiungibile) Colori.tenue else Colori.rossoTesto), maxLines = 1)
        }
        Interruttore(a.attiva, "Attiva o sospendi ${a.nome}") { comandi.sospendi(a) }
      }
    }
  }
}

/** Il titolo di un widget e, quando non c'è altro da mostrare, il perché. */
@Composable
fun Titolo(nome: String, sotto: String? = null) {
  Column {
    BasicText(nome, style = testo(18.sp, peso = FontWeight.SemiBold))
    if (sotto != null) BasicText(sotto, style = testo(15.sp, Colori.tenue))
  }
}
