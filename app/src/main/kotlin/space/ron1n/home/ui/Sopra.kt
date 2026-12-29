package space.ron1n.home.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Un pannello sopra la schermata: lo chiudono Indietro e un tocco fuori. */
@Composable
fun Sopra(onChiudi: () -> Unit, larga: Dp = 600.dp, contenuto: @Composable ColumnScope.() -> Unit) {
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
      Modifier.width(larga)
        // I tocchi tra un comando e l'altro non chiudono il pannello.
        .pointerInput(Unit) { detectTapGestures {} }
        .vetro(32.dp, Colori.sopra)
        .padding(28.dp),
      Arrangement.spacedBy(24.dp),
      content = contenuto,
    )
  }
}
