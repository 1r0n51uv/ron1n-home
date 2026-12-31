package space.ron1n.home.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import space.ron1n.home.R
import space.ron1n.home.casa.ComandoPs5
import space.ron1n.home.casa.Console
import space.ron1n.home.casa.ConsolePc
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.Funzione
import space.ron1n.home.casa.Lettore
import space.ron1n.home.casa.Ron1nos
import space.ron1n.home.casa.Tasto
import space.ron1n.home.casa.Tempo
import space.ron1n.home.casa.Tipo
import space.ron1n.home.casa.UltimoVisto
import space.ron1n.home.casa.acceso
import space.ron1n.home.casa.descrizione
import space.ron1n.home.casa.giocato
import space.ron1n.home.casa.misure
import space.ron1n.home.casa.nomeImmagine
import space.ron1n.home.casa.orologio
import space.ron1n.home.casa.scaricamenti
import space.ron1n.home.casa.statoBreve

private const val PASSO_VOLUME = 5

/** Avvia, pausa e torna alla base (HOME-006); [disteso] mette carica e pulsanti sotto, e se il robot sa farsi sentire anche [trova]. */
@Composable
fun WidgetRobot(robot: Dispositivo, comandi: Comandi, modifier: Modifier = Modifier, superficie: Color = Colori.vetro, disteso: Boolean = false, trova: Boolean = false) {
  Scheda(modifier, superficie = superficie, verticale = Alignment.CenterVertically) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
      val (fondo, colore) = if (robot.raggiungibile) Colori.tondoSuVetro(Tipo.ROBOT) else Colori.rosso to Colori.suRosso
      Box(Modifier.size(44.dp), Alignment.Center) {
        Icona(icona(robot), fondo, colore)
        if (comandi.inCorso(robot.id)) Caricamento(colore, Modifier.matchParentSize())
      }
      Column(Modifier.weight(1f)) {
        BasicText(robot.nome, style = testo(18.sp, peso = FontWeight.SemiBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
        BasicText(
          robot.copy(stanza = null).descrizione(),
          style = testo(15.sp, if (robot.raggiungibile) Colori.tenue else Colori.rossoTesto),
          maxLines = 2,
        )
      }
      if (!robot.raggiungibile || disteso) return@Row
      if (robot.acceso) {
        Tondo(R.drawable.ic_pausa, "Metti in pausa", lato = 48.dp) { comandi.comanda(robot, "vacuum", "pause") }
      } else {
        // Con due pulsanti la scritta non ci sta.
        if (robot.stato == "docked" || robot.stato == "returning") Pillola(R.drawable.ic_riprendi, "Pulisci") { comandi.comanda(robot, "vacuum", "start") }
        else Tondo(R.drawable.ic_riprendi, "Pulisci", lato = 48.dp) { comandi.comanda(robot, "vacuum", "start") }
      }
      if (robot.stato != "docked" && robot.stato != "returning") {
        Tondo(R.drawable.ic_casa, "Torna alla base", lato = 48.dp) { comandi.comanda(robot, "vacuum", "return_to_base") }
      }
    }
    if (!disteso) return@Scheda
    if (robot.percento != null) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Voce("Carica", "${robot.percento}%")
        Avanzamento(robot.percento)
      }
    }
    if (!robot.raggiungibile) return@Scheda
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
      if (robot.acceso) Pillola(R.drawable.ic_pausa, "Pausa") { comandi.comanda(robot, "vacuum", "pause") }
      else Pillola(R.drawable.ic_riprendi, "Pulisci") { comandi.comanda(robot, "vacuum", "start") }
      if (robot.stato != "docked" && robot.stato != "returning") Pillola(R.drawable.ic_casa, "Base") { comandi.comanda(robot, "vacuum", "return_to_base") }
      if (trova) Tondo(R.drawable.ic_trova, "Trova il robot", lato = 48.dp) { comandi.trova(robot) }
    }
  }
}

/** Cosa sta suonando o andando in onda, con i comandi che la fonte capisce (HOME-015). */
@Composable
fun WidgetLettore(lettore: Lettore, comandi: Comandi, immagine: suspend (String) -> ByteArray?, modifier: Modifier = Modifier, lato: Dp = 72.dp) {
  Scheda(modifier, sfondo = sfondoDi(lettore.copertina, immagine)) { InRiproduzione(lettore, comandi, immagine, lato) }
}

/** Titolo, tempo e comandi, dentro una scheda. */
@Composable
fun InRiproduzione(lettore: Lettore, comandi: Comandi, immagine: suspend (String) -> ByteArray?, lato: Dp) {
  fun manda(servizio: String, dati: JsonObject? = null) =
    comandi.manda(lettore.nome, lettore.id, "media_player", servizio, dati)

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Riproduzione(lettore.nome, lettore.titolo.orEmpty(), lettore.sotto, lettore.copertina, immagine, lato)
    lettore.tempo?.let { TempoVideo(it, lettore.suona) }
    val puoPausa = lettore.sa(Funzione.PAUSA) || lettore.sa(Funzione.RIPRENDI)
    if (lettore.telecomando != null) return@Column ComandiTv(lettore, comandi, puoPausa) { manda(it) }
    if (puoPausa || lettore.sa(Funzione.AVANTI) || lettore.sa(Funzione.VOLUME)) {
      Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        val volume = lettore.volume?.takeIf { lettore.sa(Funzione.VOLUME) }
        fun cambia(a: Int) = manda("volume_set", buildJsonObject { put("volume_level", a.coerceIn(0, 100) / 100.0) })
        if (volume != null) Tondo(R.drawable.ic_volume_meno, "Abbassa il volume", lato = 48.dp) { cambia(volume - PASSO_VOLUME) }
        if (lettore.sa(Funzione.INDIETRO)) {
          Tondo(R.drawable.ic_indietro, "Precedente", lato = 48.dp) { manda("media_previous_track") }
        }
        if (puoPausa) {
          Tondo(
            if (lettore.suona) R.drawable.ic_pausa else R.drawable.ic_riprendi,
            if (lettore.suona) "Pausa" else "Riprendi",
            primario = true,
          ) {
            manda(if (lettore.suona) "media_pause" else "media_play")
          }
        }
        if (lettore.sa(Funzione.AVANTI)) {
          Tondo(R.drawable.ic_avanti, "Successivo", lato = 48.dp) { manda("media_next_track") }
        }
        if (volume != null) Tondo(R.drawable.ic_volume_piu, "Alza il volume", lato = 48.dp) { cambia(volume + PASSO_VOLUME) }
      }
    }
  }
}

/** L'ultima cosa vista, con tutto spento: solo da guardare. */
@Composable
fun UltimaRiproduzione(ultimo: UltimoVisto, immagine: suspend (String) -> ByteArray?, lato: Dp) =
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Riproduzione("${ultimo.nome} · Ultima riproduzione", ultimo.titolo, ultimo.sotto, ultimo.copertina, immagine, lato)
  }

/** Copertina, fonte e titolo: con la copertina grande le scritte vanno sotto. */
@Composable
private fun Riproduzione(nome: String, titolo: String, sotto: String?, copertina: String?, immagine: suspend (String) -> ByteArray?, lato: Dp) {
  if (lato > 100.dp) Copertina(copertina, immagine, larga = lato, alta = lato)
  Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
    if (lato <= 100.dp) Copertina(copertina, immagine)
    Column(Modifier.weight(1f)) {
      BasicText(nome, style = testo(14.sp, Colori.tenue), maxLines = 1, overflow = TextOverflow.Ellipsis)
      BasicText(titolo, style = testo(18.sp, peso = FontWeight.SemiBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
      if (sotto != null) BasicText(sotto, style = testo(15.sp, Colori.tenue), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

/** Dove è arrivato il video: tra una notizia e l'altra avanza da solo. */
@Composable
private fun TempoVideo(tempo: Tempo, scorre: Boolean) {
  val secondi by produceState(tempo.a(Instant.now(), scorre), tempo, scorre) {
    while (true) {
      value = tempo.a(Instant.now(), scorre)
      delay(1000)
    }
  }
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Avanzamento((secondi * 100L / tempo.durata).toInt())
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
      BasicText(orologio(secondi), style = numeri(14.sp))
      BasicText(orologio(tempo.durata), style = numeri(14.sp).copy(color = Colori.tenue))
    }
  }
}

/** La TV si comanda come dal telecomando: volume, 10 secondi indietro o avanti e pausa (HOME-018). */
@Composable
private fun ComandiTv(l: Lettore, comandi: Comandi, puoPausa: Boolean, manda: (String) -> Unit) {
  Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    Tondo(R.drawable.ic_volume_meno, "Abbassa il volume", lato = 48.dp) { comandi.premi(l, Tasto.VOLUME_MENO) }
    Tondo(R.drawable.ic_salta_indietro, "Indietro di 10 secondi", lato = 48.dp) { comandi.premi(l, Tasto.INDIETRO) }
    if (puoPausa) {
      Tondo(if (l.suona) R.drawable.ic_pausa else R.drawable.ic_riprendi, if (l.suona) "Pausa" else "Riprendi", primario = true) {
        manda(if (l.suona) "media_pause" else "media_play")
      }
    }
    Tondo(R.drawable.ic_salta_avanti, "Avanti di 10 secondi", lato = 48.dp) { comandi.premi(l, Tasto.AVANTI) }
    Tondo(R.drawable.ic_volume_piu, "Alza il volume", lato = 48.dp) { comandi.premi(l, Tasto.VOLUME_PIU) }
  }
}

/**
 * I giochi del PC con le ore di ognuno: quello in corso o l'ultimo in grande, poi i precedenti. Da spento restano,
 * e [accende] e [spegne] sono lo script e il pulsante che lo comandano. [basso] vuol dire che sotto la testa c'è poco posto.
 */
@Composable
fun WidgetPc(
  pc: ConsolePc,
  accende: String?,
  spegne: String?,
  comandi: Comandi,
  immagine: suspend (String) -> ByteArray?,
  modifier: Modifier = Modifier,
  scorre: Boolean = false,
  altri: Int = 3,
  basso: Boolean = false,
) {
  val primo = pc.giochi.firstOrNull()
  val oggi = adesso().toLocalDate()
  val script = accende?.takeIf { !pc.acceso }
  val pulsante = spegne?.takeIf { pc.acceso }
  Scheda(modifier, scorre, sfondo = sfondoDi(primo?.copertina, immagine, nitido = true), spazio = 12.dp) {
    TestaGioco("PC", pc.statoBreve(), primo?.titolo, primo?.giocato(oggi), primo?.copertina, immagine) {
      if (basso && script != null) TondoAccendi("PC", script, comandi)
      if (basso && pulsante != null) TondoSpegni("PC", comandi.inCorso(pulsante)) { comandi.pcDaSpegnere = true }
    }
    if (!basso && script != null) PillolaAccendi("PC", script, comandi)
    if (!basso && pulsante != null) Pillola(R.drawable.ic_accendi, if (comandi.inCorso(pulsante)) "Si spegne" else "Spegni") { if (!comandi.inCorso(pulsante)) comandi.pcDaSpegnere = true }
    for (g in pc.giochi.drop(1).take(altri)) RigaGioco(g.titolo, g.giocato(oggi), g.copertina, immagine)
  }
}

/**
 * Gioco, misure, comandi, ultimi giochi e trofei della PlayStation. Da spenta restano i giochi, e [accende] è lo
 * script che la accende. [basso] vuol dire che sotto la testa c'è poco posto.
 */
@Composable
fun WidgetConsole(
  console: Console,
  accende: String?,
  comandi: Comandi,
  immagine: suspend (String) -> ByteArray?,
  onApri: () -> Unit,
  modifier: Modifier = Modifier,
  scorre: Boolean = false,
  altri: Int = 2,
  misure: Int = 3,
  basso: Boolean = false,
) {
  val ps5 = console.ps5
  val oggi = adesso().toLocalDate()
  val script = accende?.takeIf { !console.accesa }
  Scheda(modifier, scorre, sfondo = sfondoDi(console.ultimo?.copertina ?: console.copertina, immagine, nitido = true), spazio = 12.dp) {
    TestaConsole(console, immagine) {
      if (ps5 != null) Tondo(R.drawable.ic_regola, "Informazioni e comandi", lato = 48.dp, onClick = onApri)
      else if (basso && script != null) TondoAccendi(console.nome, script, comandi)
    }
    if (!basso && script != null) PillolaAccendi(console.nome, script, comandi)
    if (ps5 != null) Misure(ps5.misure().take(misure))
    if (ps5 != null && (ps5.puoAvviare || ps5.comandi.isNotEmpty())) {
      Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        if (ComandoPs5.SPEGNI in ps5.comandi) Pillola(R.drawable.ic_accendi, "Spegni") { comandi.ps5DaConfermare = ComandoPs5.SPEGNI }
        if (ps5.puoAvviare && ps5.comandi.isEmpty()) Pillola(R.drawable.ic_riprendi, "Avvia un gioco", onApri)
        if (ps5.riposo) Pillola(R.drawable.ic_notte, "Riposo") { comandi.ps5DaConfermare = ComandoPs5.RIPOSO }
        // Accanto agli altri due la scritta non ci sta.
        if (ps5.puoAvviare && ps5.comandi.isNotEmpty()) Tondo(R.drawable.ic_riprendi, "Avvia un gioco", lato = 48.dp, onClick = onApri)
      }
    }
    for (g in console.recenti.drop(1).take(altri)) {
      RigaGioco(g.titolo, g.giocato(oggi), g.copertina, immagine) {
        ps5?.riprende(g)?.let { Tondo(R.drawable.ic_riprendi, "Avvia ${g.titolo}", lato = 48.dp) { comandi.avviaGioco(it) } }
      }
    }
    if (console.livello != null) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
          BasicText("Livello ${console.livello}", style = testo(15.sp, peso = FontWeight.SemiBold))
          console.progresso?.let { BasicText("$it%", style = numeri(15.sp)) }
        }
        console.progresso?.let { Avanzamento(it) }
      }
    }
    if (console.trofei.size == TROFEI.size) Misure(TROFEI.zip(console.trofei) { nome, quanti -> nome to "$quanti" })
  }
}

/** Copertina, gioco e stato della PlayStation; [azione] sta in fondo alla riga. */
@Composable
fun TestaConsole(console: Console, immagine: suspend (String) -> ByteArray?, azione: @Composable RowScope.() -> Unit) {
  val ora = adesso()
  val stato = console.descrizione(ora.toInstant())
  val copertina = console.ultimo?.copertina ?: console.copertina
  if (console.gioco != null) TestaGioco(console.nome, null, console.gioco, stato, copertina, immagine, azione)
  else TestaGioco(console.nome, stato, console.ultimo?.titolo, console.ultimo?.giocato(ora.toLocalDate())?.let { "Ultima partita $it" }, copertina, immagine, azione)
}

/** Copertina e gioco, con [nome] e [stato] sopra; senza un gioco restano solo quelli. */
@Composable
private fun TestaGioco(nome: String, stato: String?, gioco: String?, sotto: String?, copertina: String?, immagine: suspend (String) -> ByteArray?, azione: @Composable RowScope.() -> Unit) {
  Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
    Copertina(copertina, immagine, R.drawable.ic_console)
    Column(Modifier.weight(1f)) {
      if (gioco != null) BasicText(listOfNotNull(nome, stato).joinToString(" · "), style = testo(14.sp, Colori.tenue), maxLines = 1, overflow = TextOverflow.Ellipsis)
      BasicText(gioco ?: nome, style = testo(18.sp, peso = FontWeight.SemiBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
      (if (gioco != null) sotto else stato)?.let { BasicText(it, style = testo(15.sp, Colori.tenue), maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
    azione()
  }
}

/** Un gioco di prima, come i titoli di "Continua a guardare". */
@Composable
internal fun RigaGioco(titolo: String, sotto: String?, copertina: String?, immagine: suspend (String) -> ByteArray?, azione: @Composable RowScope.() -> Unit = {}) {
  Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
    Copertina(copertina, immagine, R.drawable.ic_console, larga = 48.dp, alta = 48.dp)
    Column(Modifier.weight(1f)) {
      BasicText(titolo, style = testo(16.sp, peso = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
      if (sotto != null) BasicText(sotto, style = testo(14.sp, Colori.tenue), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    azione()
  }
}

@Composable
private fun PillolaAccendi(nome: String, script: String, comandi: Comandi) =
  Pillola(R.drawable.ic_accendi, if (comandi.inCorso(script)) "Si accende" else "Accendi") { comandi.accendi(nome, script) }

@Composable
fun TondoAccendi(nome: String, script: String, comandi: Comandi) =
  Box(contentAlignment = Alignment.Center) {
    Tondo(R.drawable.ic_accendi, "Accendi $nome", lato = 48.dp) { comandi.accendi(nome, script) }
    if (comandi.inCorso(script)) Caricamento(Colori.testo, Modifier.matchParentSize())
  }

@Composable
fun TondoSpegni(nome: String, inCorso: Boolean, onClick: () -> Unit) =
  Box(contentAlignment = Alignment.Center) {
    Tondo(R.drawable.ic_accendi, "Spegni $nome", lato = 48.dp) { if (!inCorso) onClick() }
    if (inCorso) Caricamento(Colori.testo, Modifier.matchParentSize())
  }

/** Numeri in fila, ognuno con il suo nome sotto. */
@Composable
fun Misure(voci: List<Pair<String, String>>) {
  if (voci.isEmpty()) return
  Row(Modifier.fillMaxWidth()) {
    for ((nome, valore) in voci) {
      Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        BasicText(valore, style = numeri(18.sp), maxLines = 1)
        BasicText(nome, style = testo(13.sp, Colori.tenue), maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}

private val TROFEI = listOf("Platino", "Oro", "Argento", "Bronzo")

/** Calorie del giorno, download e server da ron1nOS: solo da guardare. */
@Composable
fun WidgetRon1nos(dati: Ron1nos, modifier: Modifier = Modifier, scorre: Boolean = false) {
  Scheda(modifier, scorre) {
    BasicText("ron1nOS", style = testo(18.sp, peso = FontWeight.SemiBold))
    if (dati.calorie != null) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Voce("Calorie", if (dati.obiettivo != null) "${dati.calorie} / ${dati.obiettivo}" else "${dati.calorie}")
        if (dati.obiettivo != null && dati.obiettivo > 0) Avanzamento(dati.calorie * 100 / dati.obiettivo)
      }
    }
    dati.scaricamenti()?.let { Voce("Download", it) }
    for ((nome, percento) in listOf("CPU" to dati.cpu, "RAM" to dati.ram, "Disco" to dati.disco)) {
      if (percento != null) Voce(nome, "$percento%")
    }
  }
}

@Composable
private fun Voce(nome: String, valore: String) {
  Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    BasicText(nome, style = testo(15.sp, Colori.tenue))
    BasicText(valore, style = numeri(15.sp))
  }
}

/** Una barra da 0 a 100. */
@Composable
fun Avanzamento(percento: Int, modifier: Modifier = Modifier) {
  Box(modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Colori.vetroForte)) {
    Box(Modifier.fillMaxWidth(percento.coerceIn(0, 100) / 100f).height(6.dp).background(Colori.testo))
  }
}

/** Un pulsante basso con icona e scritta. */
@Composable
private fun Pillola(@DrawableRes icona: Int, nome: String, onClick: () -> Unit) {
  Row(
    Modifier.toccabile(24.dp, nome, onClick = onClick).vetro(24.dp, Colori.vetroForte).height(48.dp).padding(horizontal = 16.dp),
    Arrangement.spacedBy(8.dp),
    Alignment.CenterVertically,
  ) {
    Image(painterResource(icona), null, Modifier.size(18.dp), colorFilter = ColorFilter.tint(Colori.testo))
    BasicText(nome, style = testo(16.sp, peso = FontWeight.SemiBold))
  }
}

/** La superficie di un widget. [scorre] serve dove l'altezza è fissa e il contenuto può essere più lungo. */
@Composable
fun Scheda(
  modifier: Modifier = Modifier,
  scorre: Boolean = false,
  superficie: Color = Colori.vetro,
  sfondo: Sfondo? = null,
  /** Dove sta il contenuto quando l'altezza è fissa e ne avanza. */
  verticale: Alignment.Vertical = Alignment.Top,
  spazio: Dp = 14.dp,
  contenuto: @Composable ColumnScope.() -> Unit,
) {
  Column(
    modifier
      .fillMaxWidth()
      .vetro(28.dp, superficie, sfondo)
      // Metà del margine resta ferma, così quello che scorre non passa sul bordo.
      .padding(vertical = 8.dp)
      .then(if (scorre) Modifier.verticalScroll(rememberScrollState()) else Modifier)
      .padding(horizontal = 16.dp, vertical = 8.dp),
    Arrangement.spacedBy(spazio, verticale),
  ) {
    contenuto()
  }
}

private val copertine = LruCache<String, ImageBitmap>(12)

@Composable
fun Copertina(
  percorso: String?,
  immagine: suspend (String) -> ByteArray?,
  @DrawableRes senza: Int = R.drawable.ic_riprendi,
  larga: Dp = 72.dp,
  alta: Dp = 72.dp,
) {
  val disegno by
    produceState(percorso?.let { copertine[nomeImmagine(it) ?: it] }, percorso) {
      value = percorso?.let { copertine[nomeImmagine(it) ?: it] ?: carica(it, immagine) }
    }
  Box(Modifier.size(larga, alta).clip(RoundedCornerShape(if (larga < 72.dp) 10.dp else 16.dp)).background(Colori.vetroForte), Alignment.Center) {
    val ora = disegno
    if (ora != null) {
      Image(ora, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
    } else {
      Image(painterResource(senza), null, Modifier.size(if (larga < 48.dp) 20.dp else 28.dp), colorFilter = ColorFilter.tint(Colori.tenue))
    }
  }
}

private suspend fun carica(percorso: String, immagine: suspend (String) -> ByteArray?): ImageBitmap? {
  val byte = immagine(percorso) ?: return null
  return withContext(Dispatchers.Default) { rimpicciolita(byte, 160)?.asImageBitmap() }?.also { copertine.put(nomeImmagine(percorso) ?: percorso, it) }
}

/** Il lato corto resta di almeno [lato] punti. Rimpicciolisce mentre legge: il tablet ha poca memoria. */
internal fun rimpicciolita(byte: ByteArray, lato: Int): Bitmap? {
  val misure = BitmapFactory.Options().apply { inJustDecodeBounds = true }
  BitmapFactory.decodeByteArray(byte, 0, byte.size, misure)
  val opzioni = BitmapFactory.Options().apply { inSampleSize = (minOf(misure.outWidth, misure.outHeight) / lato).coerceAtLeast(1) }
  return BitmapFactory.decodeByteArray(byte, 0, byte.size, opzioni)
}
