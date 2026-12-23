package space.ron1n.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.ron1n.home.R

/** Fondo nero con due bagliori rossi, uguale in tutte le schermate. */
@Composable
fun Fondo(contenuto: @Composable BoxScope.() -> Unit) {
  Box(
    Modifier.fillMaxSize().background(Colori.fondo).drawBehind {
      bagliore(Offset(size.width * 0.06f, 0f), size.width * 0.48f, 0.75f)
      bagliore(Offset(size.width, size.height * 0.8f), size.width * 0.42f, 0.45f)
    },
    content = contenuto,
  )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.bagliore(centro: Offset, raggio: Float, forza: Float) =
  drawRect(
    Brush.radialGradient(
      0f to Colori.bagliore.copy(alpha = forza),
      0.45f to Colori.bagliore.copy(alpha = forza * 0.42f),
      0.75f to Colori.bagliore.copy(alpha = forza * 0.1f),
      1f to Color.Transparent,
      center = centro,
      radius = raggio,
    ),
  )

@Composable
fun Sigillo(lato: Dp, modifier: Modifier = Modifier) {
  Image(painterResource(R.drawable.sigillo), contentDescription = "ron1n", modifier.size(lato))
}

fun Modifier.vetro(raggio: Dp = 28.dp, fondo: Color = Colori.vetro): Modifier {
  val forma = RoundedCornerShape(raggio)
  return clip(forma).background(fondo).border(1.dp, Colori.bordo, forma)
}

@Composable
fun Pulsante(etichetta: String, onClick: () -> Unit, modifier: Modifier = Modifier, primario: Boolean = false) {
  Box(
    modifier
      .vetro(28.dp, if (primario) Colori.rosso else Colori.vetroForte)
      .clickable(role = Role.Button, onClick = onClick)
      .heightIn(min = 64.dp)
      .padding(horizontal = 32.dp),
    contentAlignment = Alignment.Center,
  ) {
    BasicText(
      etichetta,
      style = testo(20.sp, if (primario) Colori.suRosso else Colori.chiaro, FontWeight.SemiBold),
    )
  }
}
