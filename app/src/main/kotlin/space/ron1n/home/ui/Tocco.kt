package space.ron1n.home.ui

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private const val RIDUZIONE = 0.06f
private const val SCHIARITA = 0.22f
private const val RILASCIO_MS = 250

/**
 * Vibra anche se nelle impostazioni del tablet la vibrazione al tocco è
 * spenta: il pannello risponde sempre (HOME-013). Da Android 13 il sistema
 * ignora questa richiesta e vale la sua impostazione.
 */
@Suppress("DEPRECATION")
fun View.vibra(tipo: Int = HapticFeedbackConstants.VIRTUAL_KEY) {
  performHapticFeedback(tipo, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING)
}

/**
 * L'unico modo per rendere toccabile qualcosa (HOME-013): appena il dito
 * scende il tablet vibra e la superficie si stringe e si schiarisce, poi
 * torna com'era. [raggio] è quello del [vetro] che segue. Con [onLungo] una
 * seconda vibrazione, più forte, dice che la pressione lunga è arrivata.
 */
fun Modifier.toccabile(
  raggio: Dp = 28.dp,
  descrizione: String? = null,
  onLungo: (() -> Unit)? = null,
  onClick: () -> Unit,
): Modifier = composed {
  val interazioni = remember { MutableInteractionSource() }
  val forza = remember { Animatable(0f) }
  val vista = LocalView.current

  // Dagli eventi, non dallo stato "premuto": così conta anche un tocco che
  // comincia e finisce tra un fotogramma e l'altro.
  LaunchedEffect(interazioni) {
    interazioni.interactions.collect {
      when (it) {
        is PressInteraction.Press -> {
          vista.vibra()
          launch { forza.snapTo(1f) }
        }
        is PressInteraction.Release,
        is PressInteraction.Cancel -> launch { forza.animateTo(0f, tween(RILASCIO_MS)) }
      }
    }
  }

  graphicsLayer {
      scaleX = 1f - RIDUZIONE * forza.value
      scaleY = scaleX
      shape = RoundedCornerShape(raggio)
      clip = true
    }
    .drawWithContent {
      drawContent()
      drawRect(Color.White, alpha = SCHIARITA * forza.value)
    }
    .combinedClickable(
      interazioni,
      indication = null,
      role = Role.Button,
      onClickLabel = descrizione,
      onLongClick =
        onLungo?.let {
          {
            vista.vibra(HapticFeedbackConstants.LONG_PRESS)
            it()
          }
        },
      hapticFeedbackEnabled = false,
      onClick = onClick,
    )
}

/**
 * Lo stesso segnale di [toccabile] per ciò che gestisce da sé il tocco, come
 * i campi di testo: guarda il dito senza togliere l'evento a chi sta sotto.
 */
fun Modifier.rispondeAlTocco(raggio: Dp): Modifier = composed {
  val forza = remember { Animatable(0f) }
  val vista = LocalView.current
  val ambito = rememberCoroutineScope()

  pointerInput(Unit) {
      awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        vista.vibra()
        ambito.launch { forza.snapTo(1f) }
        try {
          do {
            val evento = awaitPointerEvent(PointerEventPass.Final)
          } while (evento.changes.any { it.pressed })
        } finally {
          ambito.launch { forza.animateTo(0f, tween(RILASCIO_MS)) }
        }
      }
    }
    .drawWithContent {
      drawContent()
      drawRoundRect(Color.White, cornerRadius = CornerRadius(raggio.toPx()), alpha = SCHIARITA * forza.value)
    }
}
