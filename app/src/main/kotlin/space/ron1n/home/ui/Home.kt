package space.ron1n.home.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import space.ron1n.home.Home
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.Meteo
import space.ron1n.home.casa.Scena
import space.ron1n.home.casa.adesso
import space.ron1n.home.casa.attesa
import space.ron1n.home.casa.descrizione
import space.ron1n.home.casa.problema
import space.ron1n.home.casa.riassunto

/** Le home si disegnano su queste misure, quelle del tablet, e si adattano al resto. */
internal const val LARGA = 1280f
internal const val ALTA = 800f

/** Dove finisce il menu. */
internal val DOPO_IL_MENU = 164.dp

private val DATA_ESTESA: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALIAN)

internal fun ZonedDateTime.perEsteso() = format(DATA_ESTESA).replaceFirstChar { it.uppercase() }

/** "9° · Poco nuvoloso", quello che si sa. */
internal fun Meteo.inBreve() = listOfNotNull(gradi?.let { "$it°" }, descrizione().ifEmpty { null }).joinToString(" · ")

/** Una home a tutto schermo al posto della pagina Casa (HOME-016); il menu le sta sopra. [ferma] nelle anteprime. */
@Composable
fun HomeAlternativa(
  quale: Home,
  casa: Casa,
  comandi: Comandi,
  onRegola: (Dispositivo) -> Unit,
  onStanza: (String) -> Unit,
  onStanze: () -> Unit,
  ferma: Boolean,
) {
  Box(Modifier.fillMaxSize()) {
    when (quale) {
      Home.CLASSICA -> Schizzo()
      Home.ENSO -> HomeEnso(casa, comandi, onRegola, onStanze)
      Home.ORIZZONTE -> HomeOrizzonte(casa, comandi, onStanza)
      Home.TABELLONE -> HomeTabellone(casa, comandi, onRegola, ferma)
      Home.LAMA -> HomeLama(casa, comandi, ferma)
    }
  }
}

/** Quello che nella pagina Casa sta nella testata: qui compare solo quando serve. */
@Composable
fun AvvisiHome(avviso: String?, installa: (() -> Unit)?) {
  Box(Modifier.fillMaxSize().padding(24.dp)) {
    if (avviso != null) {
      BasicText(
        avviso,
        Modifier.align(Alignment.TopCenter).vetro(28.dp, Colori.sopra).padding(horizontal = 28.dp, vertical = 16.dp),
        style = testo(20.sp, peso = FontWeight.SemiBold),
      )
    } else if (installa != null) {
      Box(Modifier.align(Alignment.TopEnd).clip(RoundedCornerShape(28.dp)).background(Colori.sopra)) { Pulsante("Aggiorna l'app", installa) }
    }
  }
}

/** Una home in piccolo, da scegliere in Opzioni. */
@Composable
fun AnteprimaHome(home: Home, scelta: Boolean, modifier: Modifier, onClick: () -> Unit, contenuto: @Composable () -> Unit) {
  Column(
    modifier.toccabile(20.dp, home.nome, onClick = onClick).semantics { selected = scelta },
    Arrangement.spacedBy(10.dp),
    Alignment.CenterHorizontally,
  ) {
    val forma = RoundedCornerShape(20.dp)
    BoxWithConstraints(
      Modifier.fillMaxWidth()
        .aspectRatio(LARGA / ALTA)
        .clip(forma)
        .background(Colori.fondo)
        .border(if (scelta) 3.dp else 1.dp, if (scelta) Colori.testo else Colori.linea, forma)
        .clearAndSetSemantics {},
    ) {
      val densita = LocalDensity.current
      // La stessa schermata con i dp più piccoli, così anche i testi rimpiccioliscono.
      CompositionLocalProvider(LocalDensity provides Density(densita.density * (maxWidth / LARGA.dp), densita.fontScale)) { contenuto() }
      // Il tocco sceglie la home, non comanda quello che c'è disegnato.
      Box(Modifier.matchParentSize().toccabile(20.dp, onClick = onClick))
    }
    BasicText(home.nome, Modifier.padding(bottom = 4.dp), style = testo(17.sp, if (scelta) Colori.testo else Colori.tenue, FontWeight.SemiBold))
  }
}

/** La home classica a grandi linee, solo per l'anteprima. */
@Composable
private fun Schizzo() {
  Canvas(Modifier.fillMaxSize()) {
    fun blocco(x: Int, y: Int, w: Int, h: Int, colore: Color = Colori.vetroForte) =
      drawRoundRect(colore, Offset(x.dp.toPx(), y.dp.toPx()), Size(w.dp.toPx(), h.dp.toPx()), CornerRadius(28.dp.toPx()))
    blocco(24, 24, 96, 752)
    blocco(152, 32, 300, 56)
    blocco(1090, 32, 166, 56)
    for (i in 0..2) blocco(152 + i * 373, 124, 357, 108)
    for (i in 0..2) blocco(152 + i * 247, 292, 231, 92, if (i < 2) Colori.pieno else Colori.vetroForte)
    for (i in 0..2) blocco(152 + i * 247, 452, 231, 92)
    blocco(916, 252, 340, 150)
    blocco(916, 418, 340, 220)
  }
}

/**
 * Un disegno che cambia di rado e costa: si prepara fuori dal filo della
 * schermata, su [LARGA] × [ALTA], e resta quello di prima finché non è pronto.
 */
@Composable
internal fun Dipinto(vararg chiavi: Any?, disegna: DrawScope.() -> Unit) {
  var misura by remember { mutableStateOf(IntSize.Zero) }
  val densita = LocalDensity.current
  val quadro by
    produceState<ImageBitmap?>(null, misura, *chiavi) {
      if (misura.width == 0 || misura.height == 0) return@produceState
      value =
        withContext(Dispatchers.Default) {
          ImageBitmap(misura.width, misura.height).also {
            val intera = Size(misura.width.toFloat(), misura.height.toFloat())
            CanvasDrawScope().draw(densita, LayoutDirection.Ltr, Canvas(it), intera) {
              scale(intera.width / LARGA, intera.height / ALTA, Offset.Zero) { disegna() }
            }
          }
        }
    }
  Canvas(Modifier.fillMaxSize().onSizeChanged { misura = it }) { quadro?.let { drawImage(it) } }
}

/** Numeri che sembrano a caso ma sono sempre gli stessi: il disegno non deve tremare a ogni minuto. */
internal class Caso(private var seme: Long = 7) {
  fun prossimo(): Float {
    seme = seme * 16807 % 2147483647
    return seme / 2147483647f
  }
}

/** Le prime scene come pillole, dove il fondo è scuro in ogni tema. */
@Composable
internal fun PilloleScene(casa: Casa, comandi: Comandi, modifier: Modifier = Modifier, fondo: Color = Colori.vetroSuScuro) {
  Row(modifier, Arrangement.spacedBy(14.dp)) {
    for (s in casa.scene.take(4)) PillolaScena(s, casa, comandi, fondo, Colori.suScuro)
  }
}

@Composable
internal fun PillolaScena(s: Scena, casa: Casa, comandi: Comandi, fondo: Color, colore: Color, modifier: Modifier = Modifier) {
  Row(
    modifier.toccabile(38.dp, s.nome) { comandi.avvia(s, casa) }.vetro(38.dp, fondo).height(76.dp).padding(start = 14.dp, end = 26.dp),
    Arrangement.spacedBy(14.dp),
    Alignment.CenterVertically,
  ) {
    Box(Modifier.size(48.dp), Alignment.Center) {
      Icona(iconaScena(s.nome), Colori.scena(s.nome), Colori.suPieno, 48.dp)
      if (comandi.inCorso(s.id)) Caricamento(Colori.suPieno, Modifier.matchParentSize())
    }
    BasicText(s.nome, style = testo(20.sp, colore, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
}

@Composable
internal fun RigaMeteo(meteo: Meteo?, colore: Color, modifier: Modifier = Modifier, aggiunta: String? = null) {
  Row(modifier, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
    if (meteo != null) Image(painterResource(icona(meteo)), null, Modifier.size(24.dp), colorFilter = ColorFilter.tint(colore))
    BasicText(listOfNotNull(meteo?.inBreve()?.ifEmpty { null }, aggiunta).joinToString(" · "), style = testo(20.sp, colore))
  }
}

// Ensō

private val CENTRO = Offset(520f, 400f)
private const val RAGGIO = 268f
private const val PENNELLO = 64f
private const val SETOLE = 46
private const val TRATTI = 60

/** Quanta parte del giorno è passata, da 0 a 1. */
internal fun parteDelGiorno(ora: ZonedDateTime): Float = ora.toLocalTime().toSecondOfDay() / 86_400f

@Composable
private fun BoxScope.HomeEnso(casa: Casa, comandi: Comandi, onRegola: (Dispositivo) -> Unit, onStanze: () -> Unit) {
  val ora = adesso()
  val tema = Colori.tema
  Dipinto(ora, tema) { enso(parteDelGiorno(ora), tema) }
  Column(Modifier.offset(220.dp, 0.dp).width(600.dp).align(Alignment.CenterStart), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
    BasicText(oraAdesso(), style = numeri(124.sp).copy(letterSpacing = (-4).sp), maxLines = 1)
    BasicText(ora.perEsteso(), style = testo(22.sp))
    if (casa.meteo != null) RigaMeteo(casa.meteo, Colori.tenue)
  }
  Column(Modifier.align(Alignment.CenterEnd).padding(end = 40.dp).width(356.dp), Arrangement.spacedBy(10.dp)) {
    val accesi = casa.adesso()
    BasicText("Acceso adesso", style = titolo(22.sp))
    if (accesi.isEmpty()) BasicText("Tutto spento", style = testo(20.sp, Colori.tenue))
    // Se non ci stanno tutti, l'ultima riga porta alle stanze.
    for (d in accesi.take(if (accesi.size > 5) 4 else 5)) {
      Row(
        Modifier.fillMaxWidth()
          .toccabile(24.dp, d.nome, onLungo = { onRegola(d) }.takeIf { d.regola != null && d.raggiungibile }) { comandi.tocca(d) }
          .heightIn(min = 64.dp),
        Arrangement.spacedBy(14.dp),
        Alignment.CenterVertically,
      ) {
        val (fondo, colore) = if (d.problema) Colori.rosso to Colori.suRosso else Colori.tondoSuVetro(d.tipo)
        Box(Modifier.size(48.dp), Alignment.Center) {
          Icona(icona(d), fondo, colore, 48.dp)
          if (comandi.inCorso(d.id)) Caricamento(colore, Modifier.matchParentSize())
        }
        Column {
          BasicText(d.nome, style = testo(20.sp, peso = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
          BasicText(comandi.attesa(d) ?: d.descrizione(), style = testo(16.sp, if (d.problema) Colori.rossoTesto else Colori.tenue), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
    if (accesi.size > 5) Pulsante("E altri ${accesi.size - 4}", onStanze)
    if (casa.scene.isEmpty()) return@Column
    Spacer(Modifier.padding(vertical = 14.dp).fillMaxWidth().height(1.dp).background(Colori.linea))
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
      for (s in casa.scene.take(3)) {
        Column(Modifier.width(108.dp).toccabile(24.dp, s.nome) { comandi.avvia(s, casa) }, Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
          Box(Modifier.size(84.dp).vetro(42.dp), Alignment.Center) {
            Image(painterResource(iconaScena(s.nome)), null, Modifier.size(34.dp), colorFilter = ColorFilter.tint(Colori.testo))
            if (comandi.inCorso(s.id)) Caricamento(Colori.testo, Modifier.matchParentSize())
          }
          BasicText(s.nome, style = testo(17.sp, peso = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  }
}

/** Una pennellata circolare da mezzanotte, in alto, fino a [parte] del giorno: verso la fine il pennello si asciuga. */
private fun DrawScope.enso(parte: Float, tema: Tavolozza) {
  drawCircle(tema.vetro, RAGGIO, CENTRO, style = Stroke(2f))
  for (i in 0 until 24) {
    val angolo = (i / 24f * 2 * PI - PI / 2).toFloat()
    val verso = Offset(cos(angolo), sin(angolo))
    val dentro = RAGGIO + 48f
    drawLine(tema.testo, CENTRO + verso * dentro, CENTRO + verso * (dentro + if (i % 6 == 0) 14f else 6f), 2f, alpha = if (i % 6 == 0) 0.6f else 0.25f)
  }
  val caso = Caso()
  val fine = parte * 360f
  for (i in 0 until SETOLE) {
    // Da -0,5 a 0,5: la posizione della setola nel pennello.
    val p = i / (SETOLE - 1f) - 0.5f
    val forza = 0.55f + (1 - abs(p) * 1.1f) * 0.45f
    val da = (caso.prossimo() * 0.05f + abs(p) * 0.05f) * 57.3f
    val salto = caso.prossimo().let { it * it } * 0.55f * (0.25f + abs(p) * 1.6f) * 57.3f
    // Appena dopo mezzanotte il tratto è corto: le setole non tornano indietro.
    val a = maxOf(fine - salto, da + (fine - da) * 0.5f)
    if (a <= da) continue
    val passo = (a - da) / TRATTI
    for (k in 0 until TRATTI) {
      val u = k / TRATTI.toFloat()
      val secco = ((u - 0.55f) / 0.45f).coerceAtLeast(0f)
      val raggio = RAGGIO + p * PENNELLO * (1 - 0.35f * u)
      drawArc(
        tema.rosso,
        startAngle = da + passo * k - 90f,
        sweepAngle = passo + 0.25f,
        useCenter = false,
        topLeft = CENTRO - Offset(raggio, raggio),
        size = Size(raggio * 2, raggio * 2),
        alpha = (forza * (1 - secco * (0.35f + 0.65f * (i * 37 % 11 / 11f)))).coerceIn(0f, 1f),
        style = Stroke(PENNELLO / SETOLE * 1.5f * (1 - 0.35f * u), cap = StrokeCap.Butt),
      )
    }
  }
}

// Lama

private val DA = Offset(120f, 640f)
private val A = Offset(1280f, 250f)
private const val SCOSTAMENTO = 26f
private const val TAGLIO_MS = 900

@Composable
private fun BoxScope.HomeLama(casa: Casa, comandi: Comandi, ferma: Boolean) {
  val ora = oraAdesso()
  val misura = rememberTextMeasurer()
  // A ogni minuto la lama passa e le due metà si separano.
  val taglio = remember { Animatable(1f) }
  LaunchedEffect(ora) {
    if (ferma) return@LaunchedEffect
    taglio.snapTo(0f)
    taglio.animateTo(1f, tween(TAGLIO_MS, easing = LinearEasing))
  }
  Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Sono le $ora" }) { lama(ora.replace(":", ""), taglio.value, misura) }
  Column(Modifier.padding(start = DOPO_IL_MENU, top = 40.dp), Arrangement.spacedBy(8.dp)) {
    BasicText(adesso().perEsteso(), style = titolo(34.sp))
    RigaMeteo(casa.meteo, Colori.tenue, aggiunta = casa.riassunto())
  }
  PilloleScene(casa, comandi, Modifier.align(Alignment.BottomEnd).padding(end = 26.dp, bottom = 28.dp), Colori.scuro.copy(alpha = 0.85f))
}

private fun DrawScope.lama(cifre: String, taglio: Float, misura: TextMeasurer) {
  val scala = size.width / LARGA
  fun punto(p: Offset) = Offset(p.x * scala, p.y * size.height / ALTA)
  val (a, b) = punto(DA) to punto(A)
  val pendenza = (b.y - a.y) / (b.x - a.x)
  fun y(x: Float) = a.y + (x - a.x) * pendenza
  val margine = 60 * scala
  fun meta(bordo: Float) =
    Path().apply {
      moveTo(-margine, y(-margine))
      lineTo(size.width + margine, y(size.width + margine))
      lineTo(size.width + margine, bordo)
      lineTo(-margine, bordo)
      close()
    }
  val passata = (taglio / 0.35f).coerceAtMost(1f)
  // Dopo la lama le metà scivolano e rallentano.
  val scivola = 1 - (1 - ((taglio - 0.35f) / 0.65f).coerceIn(0f, 1f)).let { it * it * it }
  val scarto = Offset(1f, pendenza) * (SCOSTAMENTO * scala * scivola / hypot(1f, pendenza))
  val testo = misura.measure(cifre, titolo((430 * scala).toSp()), maxLines = 1, softWrap = false)
  val dove = Offset(712 * scala - testo.size.width / 2f, 440 * size.height / ALTA - testo.size.height / 2f)
  val sotto = meta(size.height + margine)
  drawPath(sotto, Colori.sangue)
  clipPath(meta(-margine)) { drawText(testo, Colori.testo, dove - scarto) }
  clipPath(sotto) { drawText(testo, Colori.suSangue, dove + scarto) }
  val punta = size.width * passata
  drawLine(Colori.filo, Offset(0f, y(0f)), Offset(punta, y(punta)), 14 * scala, alpha = 0.12f)
  drawLine(Colori.filo, Offset(0f, y(0f)), Offset(punta, y(punta)), 3 * scala)
}
