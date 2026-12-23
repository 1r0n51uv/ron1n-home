package space.ron1n.home.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonObject
import space.ron1n.home.R
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.dati
import space.ron1n.home.casa.luminosita
import space.ron1n.home.casa.tinta
import space.ron1n.home.casa.tinte

private const val CONFERMA_MS = 5_000L

/** Luminosità e colore di una luce, sopra la schermata (HOME-006). Un tocco fuori lo chiude. */
@Composable
fun PannelloLuce(
  luce: Dispositivo,
  stato: String,
  problema: Boolean,
  onInterruttore: () -> Unit,
  onRegola: (JsonObject) -> Unit,
  onChiudi: () -> Unit,
) {
  val regola = luce.regola ?: return
  val vista = LocalView.current
  BackHandler(onBack = onChiudi)

  Box(
    Modifier.fillMaxSize().background(Colori.velo).pointerInput(Unit) {
      detectTapGestures {
        vista.vibra()
        onChiudi()
      }
    },
    Alignment.Center,
  ) {
    Column(
      Modifier.width(600.dp)
        // I tocchi tra un comando e l'altro non chiudono il pannello.
        .pointerInput(Unit) { detectTapGestures {} }
        .vetro(32.dp, Colori.sopra)
        .padding(28.dp),
      Arrangement.spacedBy(24.dp),
    ) {
      Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Box(
          Modifier.size(56.dp).clip(CircleShape).background(if (luce.acceso) Colori.luce else Colori.vetroForte),
          Alignment.Center,
        ) {
          Image(
            painterResource(R.drawable.ic_luce),
            null,
            Modifier.size(28.dp),
            colorFilter = ColorFilter.tint(if (luce.acceso) Colori.suRosso else Colori.chiaro),
          )
        }
        Column(Modifier.weight(1f)) {
          BasicText(luce.nome, style = titolo(26.sp))
          BasicText(stato, style = testo(17.sp, if (problema) Colori.rossoTesto else Colori.tenue))
        }
        Interruttore(luce.acceso, "Accendi o spegni ${luce.nome}", onInterruttore)
      }

      Luminosita(if (luce.acceso) luce.percento ?: 100 else 0) { onRegola(luminosita(it)) }

      val tinte = regola.tinte()
      if (tinte.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          BasicText("Colore", style = testo(17.sp, peso = FontWeight.SemiBold))
          Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            val attuale = regola.tinta().takeIf { luce.acceso }
            for (t in tinte) Campione(t.campione, t.nome, t == attuale) { onRegola(regola.dati(t)) }
          }
        }
      }

      Pulsante("Chiudi", onChiudi, Modifier.fillMaxWidth())
    }
  }
}

@Composable
private fun Campione(colore: Color, nome: String, scelto: Boolean, onClick: () -> Unit) {
  Box(
    Modifier.toccabile(36.dp, nome, onClick = onClick)
      .size(72.dp)
      .then(if (scelto) Modifier.border(3.dp, Colori.chiaro, CircleShape) else Modifier)
      .padding(8.dp)
      .clip(CircleShape)
      .background(colore)
      .semantics {
        contentDescription = nome
        selected = scelto
      }
  )
}

@Composable
private fun Interruttore(acceso: Boolean, descrizione: String, onClick: () -> Unit) {
  Box(
    Modifier.toccabile(28.dp, descrizione, onClick = onClick)
      .size(88.dp, 56.dp)
      .vetro(28.dp, if (acceso) Colori.chiaro else Colori.vetroForte)
      .padding(6.dp)
      .semantics {
        contentDescription = descrizione
        stateDescription = if (acceso) "accesa" else "spenta"
      },
    if (acceso) Alignment.CenterEnd else Alignment.CenterStart,
  ) {
    Box(Modifier.size(44.dp).clip(CircleShape).background(if (acceso) Colori.suRosso else Colori.chiaro))
  }
}

/**
 * Cursore largo quanto il pannello: segue il dito, vibra ogni 10% e manda il
 * valore quando il dito si alza. Resta lì finché la luce non conferma.
 */
@Composable
private fun Luminosita(attuale: Int, onScelta: (Int) -> Unit) {
  var dito by remember { mutableStateOf<Int?>(null) }
  var inviato by remember { mutableStateOf<Int?>(null) }
  var premuto by remember { mutableStateOf(false) }
  val vista = LocalView.current
  val scegli by rememberUpdatedState(onScelta)
  val valore = dito ?: inviato ?: attuale

  LaunchedEffect(attuale) { inviato = null }
  LaunchedEffect(inviato) {
    if (inviato != null) {
      delay(CONFERMA_MS)
      inviato = null
    }
  }
  fun invia(percento: Int) {
    inviato = percento
    scegli(percento)
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
      BasicText("Luminosità", style = testo(17.sp, peso = FontWeight.SemiBold))
      BasicText("$valore%", style = numeri(17.sp))
    }
    Box(
      Modifier.fillMaxWidth()
        .height(96.dp)
        .semantics {
          contentDescription = "Luminosità"
          progressBarRangeInfo = ProgressBarRangeInfo(valore.toFloat(), 0f..100f)
          setProgress {
            invia(it.roundToInt().coerceIn(1, 100))
            true
          }
        }
        .pointerInput(Unit) {
          fun percento(x: Float) = (x / size.width * 100).roundToInt().coerceIn(1, 100)
          awaitEachGesture {
            val primo = awaitFirstDown()
            primo.consume()
            vista.vibra()
            premuto = true
            var ora = percento(primo.position.x)
            dito = ora
            try {
              while (true) {
                val tocco = awaitPointerEvent().changes.firstOrNull { it.id == primo.id } ?: break
                val nuovo = percento(tocco.position.x)
                if (nuovo / 10 != ora / 10) vista.vibra(HapticFeedbackConstants.CLOCK_TICK)
                ora = nuovo
                dito = ora
                tocco.consume()
                if (!tocco.pressed) {
                  invia(ora)
                  break
                }
              }
            } finally {
              premuto = false
              dito = null
            }
          }
        }
        .clip(RoundedCornerShape(32.dp))
        .background(if (premuto) Colori.vetroAttivo else Colori.vetroForte)
        .drawBehind {
          val fine = size.width * valore / 100
          drawRect(Colori.luce, size = Size(fine, size.height))
          if (valore > 5) {
            val largo = (if (premuto) 10 else 6).dp.toPx()
            val alto = size.height * 0.46f
            drawRoundRect(
              Colori.suRosso.copy(alpha = 0.55f),
              Offset(fine - largo - 10.dp.toPx(), (size.height - alto) / 2),
              Size(largo, alto),
              CornerRadius(largo / 2),
            )
          }
        }
        .padding(start = 24.dp),
      Alignment.CenterStart,
    ) {
      Image(
        painterResource(R.drawable.ic_sole),
        null,
        Modifier.size(28.dp),
        colorFilter = ColorFilter.tint(if (valore > 12) Colori.suRosso else Colori.chiaro),
      )
    }
  }
}
