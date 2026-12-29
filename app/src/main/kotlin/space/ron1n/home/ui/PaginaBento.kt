package space.ron1n.home.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import space.ron1n.home.R
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Tipo

private val SPAZIO = 16.dp
private val RIGA = 92.dp
private val MANIGLIA = 60.dp

private enum class Presa {
  SPOSTA,
  MISURA,
  TOGLI,
}

/** La carta sotto il dito: quanto si è mosso e cosa gli si sta facendo. */
private data class Trascinato(val chiave: String, val presa: Presa, val dito: Offset)

/**
 * Il Bentō (HOME-011): una griglia di carte. Tenere premuto apre la modifica e con lo
 * stesso dito si sposta già; dall'angolo in basso a destra si ridimensiona.
 */
@Composable
fun PaginaBento(
  posti: List<Posto>,
  modifica: Boolean,
  onModifica: (Boolean) -> Unit,
  onPosti: (List<Posto>) -> Unit,
  widget: @Composable (Posto, Modifier) -> Unit,
) {
  if (modifica) BackHandler { onModifica(false) }
  var trascinato by remember { mutableStateOf<Trascinato?>(null) }

  BoxWithConstraints(Modifier.fillMaxSize()) {
    val colonna = (maxWidth - SPAZIO * (COLONNE - 1)) / COLONNE
    val passo = with(LocalDensity.current) { Offset((colonna + SPAZIO).toPx(), (RIGA + SPAZIO).toPx()) }
    // Come resterebbe lasciando adesso: gli altri si spostano mentre si trascina.
    val anteprima = trascinato?.let { posti.muovi(it, passo) } ?: posti
    // In modifica due righe in più: una per spostarci le carte, una che resta sotto la barra.
    val righe = maxOf(anteprima.righe, posti.righe) + if (modifica) 2 else 0

    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
      Box(Modifier.fillMaxWidth().height((RIGA + SPAZIO) * righe)) {
        if (posti.isEmpty()) BasicText("Nessun riquadro: tocca Modifica in Opzioni per aggiungerne", style = testo(20.sp, Colori.tenue))
        val mosso = trascinato
        if (mosso != null && mosso.presa != Presa.TOGLI) {
          // Dove finirà il widget che si sta muovendo.
          val p = anteprima.first { it.chiave == mosso.chiave }
          Box(
            Modifier.offset((colonna + SPAZIO) * p.x, (RIGA + SPAZIO) * p.y)
              .size(lato(p.larga, colonna), lato(p.alta, RIGA))
              .border(2.dp, Colori.tenue, RoundedCornerShape(28.dp)),
          )
        }
        for (p in posti) {
          key(p.chiave) {
            val suo = mosso?.takeIf { it.chiave == p.chiave }
            Casella(
              // Chi si sta trascinando resta al suo posto e segue il dito solo nel disegno.
              posto = if (suo != null) p else anteprima.first { it.chiave == p.chiave },
              // Allargandola si vede subito cosa mostrerà.
              mostrato = anteprima.first { it.chiave == p.chiave },
              dito = suo?.dito ?: Offset.Zero,
              presa = suo?.presa,
              colonna = colonna,
              passo = passo,
              modifica = modifica,
              onModifica = { onModifica(true) },
              onTrascina = { presa, dito -> trascinato = Trascinato(p.chiave, presa, dito) },
              onLascia = { annullato ->
                trascinato?.takeIf { !annullato }?.let { t ->
                  if (t.presa == Presa.TOGLI) onPosti(posti.togli(t.chiave)) else posti.muovi(t, passo).takeIf { it != posti }?.let(onPosti)
                }
                trascinato = null
              },
              onTogli = { onPosti(posti.togli(p.chiave)) },
              widget = widget,
            )
          }
        }
      }
    }
  }
}

private fun lato(caselle: Int, una: Dp) = una * caselle + SPAZIO * (caselle - 1)

private fun List<Posto>.muovi(t: Trascinato, passo: Offset): List<Posto> {
  val p = firstOrNull { it.chiave == t.chiave } ?: return this
  val dx = (t.dito.x / passo.x).roundToInt()
  val dy = (t.dito.y / passo.y).roundToInt()
  return when {
    t.presa == Presa.TOGLI || (dx == 0 && dy == 0) -> this
    t.presa == Presa.SPOSTA -> sposta(p.chiave, p.x + dx, p.y + dy)
    else -> ridimensiona(p.chiave, p.larga + dx, p.alta + dy)
  }
}

@Composable
private fun Casella(
  posto: Posto,
  mostrato: Posto,
  dito: Offset,
  presa: Presa?,
  colonna: Dp,
  passo: Offset,
  modifica: Boolean,
  onModifica: () -> Unit,
  onTrascina: (Presa, Offset) -> Unit,
  onLascia: (annullato: Boolean) -> Unit,
  onTogli: () -> Unit,
  widget: @Composable (Posto, Modifier) -> Unit,
) {
  val vista = LocalView.current
  val inModifica by rememberUpdatedState(modifica)
  val modificaOra by rememberUpdatedState(onModifica)
  val trascina by rememberUpdatedState(onTrascina)
  val lascia by rememberUpdatedState(onLascia)
  val passoOra by rememberUpdatedState(passo)
  val qui by animateIntOffsetAsState(IntOffset((passo.x * posto.x).roundToInt(), (passo.y * posto.y).roundToInt()), label = "posto")
  val misura = presa == Presa.MISURA
  val larga = lato(posto.larga, colonna)
  val alta = lato(posto.alta, RIGA)

  Box(
    Modifier.zIndex(if (presa != null) 1f else 0f)
      .offset { qui }
      .size(larga, alta)
      .semantics {
        if (modifica) customActions = listOf(CustomAccessibilityAction("Togli ${posto.tipo.nome}") { onTogli(); true })
      }
      .pointerInput(posto.chiave) {
        awaitEachGesture {
          val giu = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
          val maniglia = MANIGLIA.toPx()
          var cosa = Presa.SPOSTA
          if (inModifica) {
            // In modifica il widget sotto non riceve tocchi: si muove soltanto.
            giu.consume()
            vista.vibra()
            if (giu.position.x > size.width - maniglia && giu.position.y > size.height - maniglia) cosa = Presa.MISURA
            if (giu.position.x < maniglia && giu.position.y < maniglia) cosa = Presa.TOGLI
          } else {
            val finito =
              withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (true) {
                  val c = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == giu.id } ?: break
                  if (!c.pressed || c.isConsumed || (c.position - giu.position).getDistance() > viewConfiguration.touchSlop) break
                }
              }
            if (finito != null) return@awaitEachGesture
            vista.vibra(HapticFeedbackConstants.LONG_PRESS)
            modificaOra()
          }

          var mosso = Offset.Zero
          var casella = IntOffset.Zero
          var alzato = false
          trascina(cosa, mosso)
          try {
            while (true) {
              val c = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == giu.id } ?: break
              mosso = c.position - giu.position
              c.consume()
              if (!c.pressed) {
                alzato = true
                break
              }
              // Uno scatto a ogni casella attraversata.
              val ora = IntOffset((mosso.x / passoOra.x).roundToInt(), (mosso.y / passoOra.y).roundToInt())
              if (ora != casella) vista.vibra()
              casella = ora
              trascina(cosa, mosso)
            }
          } finally {
            // "Togli" vale solo se il dito si alza dov'era sceso.
            lascia(!alzato || (cosa == Presa.TOGLI && mosso.getDistance() > maniglia))
          }
        }
      }
      .graphicsLayer {
        if (presa == Presa.SPOSTA) {
          translationX = dito.x
          translationY = dito.y
          scaleX = 1.03f
          scaleY = 1.03f
        }
      },
  ) {
    val density = LocalDensity.current
    val conDito =
      if (!misura) Modifier.fillMaxSize()
      else
        with(density) {
          Modifier.wrapContentSize(Alignment.TopStart, unbounded = true)
            .requiredSize((larga + dito.x.toDp()).coerceAtLeast(colonna), (alta + dito.y.toDp()).coerceAtLeast(RIGA))
        }
    Box(conDito) {
      widget(mostrato, Modifier.fillMaxSize())
      if (modifica) {
        Box(Modifier.fillMaxSize().border(2.dp, Colori.tenue, RoundedCornerShape(28.dp)))
        Box(Modifier.align(Alignment.TopStart).padding(4.dp)) { Icona(R.drawable.ic_togli, Colori.rosso, Colori.suRosso, 36.dp) }
        Box(Modifier.align(Alignment.BottomEnd).padding(4.dp)) { Box(Modifier.border(2.dp, Colori.fondo, CircleShape)) { Icona(R.drawable.ic_misura, Colori.testo, Colori.fondo, 36.dp) } }
      }
    }
  }
}

/** Quello che si può ancora mettere nella griglia. */
@Composable
fun AggiungiCarta(posti: List<Posto>, casa: Casa, conNuvio: Boolean, onAggiungi: (TipoWidget, String?) -> Unit, onChiudi: () -> Unit) {
  val presenti = posti.map { it.chiave }.toSet()
  val possibili =
    TipoWidget.entries.flatMap { t ->
      when (t) {
        TipoWidget.DISPOSITIVO -> casa.dispositivi.filter { it.tipo != Tipo.ROBOT }.map { Triple(t, it.id, it.nome) }
        TipoWidget.ROBOT -> casa.dispositivi.filter { it.tipo == Tipo.ROBOT }.map { Triple(t, it.id, it.nome) }
        TipoWidget.CONSOLE -> if (casa.console != null) listOf(Triple(t, null, t.nome)) else emptyList()
        TipoWidget.PC -> if (casa.pc != null) listOf(Triple(t, null, t.nome)) else emptyList()
        TipoWidget.RON1NOS -> if (casa.ron1nos != null) listOf(Triple(t, null, t.nome)) else emptyList()
        TipoWidget.NUVIO -> if (conNuvio) listOf(Triple(t, null, t.nome)) else emptyList()
        else -> listOf(Triple(t, null, t.nome))
      }
    }.filter { (t, cosa, _) -> "$t ${cosa.orEmpty()}" !in presenti }

  Sopra(onChiudi) {
    BasicText("Aggiungi un riquadro", style = titolo(26.sp))
    if (possibili.isEmpty()) BasicText("Sono già tutti nella griglia", style = testo(17.sp, Colori.tenue))
    Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
      for ((t, cosa, nome) in possibili) Pulsante(nome, { onAggiungi(t, cosa) }, Modifier.fillMaxWidth())
    }
    Pulsante("Chiudi", onChiudi, Modifier.fillMaxWidth())
  }
}
