package space.ron1n.home.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.ron1n.home.R
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.Tipo

private const val GIRO_MS = 900

@Composable
fun <T> Griglia(voci: List<T>, colonne: Int, voce: @Composable RowScope.(T) -> Unit) {
  for (riga in voci.chunked(colonne)) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
      for (v in riga) voce(v)
      repeat(colonne - riga.size) { Spacer(Modifier.weight(1f)) }
    }
  }
}

enum class Aspetto(val fondo: Color, val testo: Color, val tondo: Color, val icona: Color, val stato: String) {
  SPENTO(Colori.vetro, Colori.chiaro, Colori.vetroForte, Colori.chiaro, "spento"),
  ACCESO(Colori.chiaro, Colori.suRosso, Colori.suRosso, Colori.chiaro, "acceso"),
  PROBLEMA(Colori.bagliore.copy(alpha = 0.45f), Colori.chiaro, Colori.rosso, Colori.suRosso, "problema"),
}

@Composable
fun Riquadro(
  @DrawableRes icona: Int,
  nome: String,
  sotto: String,
  modifier: Modifier = Modifier,
  aspetto: Aspetto? = null,
  inCorso: Boolean = false,
  onRegola: (() -> Unit)? = null,
  onClick: () -> Unit,
) {
  val a = aspetto ?: Aspetto.SPENTO
  Row(
    modifier
      .toccabile(onLungo = onRegola, onClick = onClick)
      .vetro(28.dp, a.fondo)
      .semantics { aspetto?.let { stateDescription = it.stato } }
      .heightIn(min = 92.dp)
      .padding(horizontal = 14.dp, vertical = 14.dp),
    Arrangement.spacedBy(12.dp),
    Alignment.CenterVertically,
  ) {
    Box(Modifier.size(44.dp), Alignment.Center) {
      Box(Modifier.matchParentSize().clip(CircleShape).background(a.tondo))
      Image(painterResource(icona), null, Modifier.size(24.dp), colorFilter = ColorFilter.tint(a.icona))
      if (inCorso) Caricamento(a.icona, Modifier.matchParentSize())
    }
    Column(Modifier.weight(1f)) {
      BasicText(
        nome,
        style = testo(18.sp, a.testo, FontWeight.SemiBold),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      BasicText(
        sotto,
        style = testo(15.sp, a.testo.copy(alpha = 0.75f)),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (onRegola != null) {
      Box(
        Modifier.toccabile(24.dp, "Regola $nome", onClick = onRegola).size(44.dp).semantics { contentDescription = "Regola $nome" },
        Alignment.Center,
      ) {
        Image(painterResource(R.drawable.ic_regola), null, Modifier.size(24.dp), colorFilter = ColorFilter.tint(a.testo))
      }
    }
  }
}

/** Un arco che gira intorno all'icona. */
@Composable
fun Caricamento(colore: Color, modifier: Modifier = Modifier) {
  val giro =
    rememberInfiniteTransition(label = "caricamento")
      .animateFloat(0f, 360f, infiniteRepeatable(tween(GIRO_MS, easing = LinearEasing)), label = "giro")
  Canvas(modifier) {
    val spessore = 3.dp.toPx()
    drawArc(
      colore,
      startAngle = giro.value - 90f,
      sweepAngle = 100f,
      useCenter = false,
      topLeft = Offset(spessore, spessore),
      size = Size(size.width - spessore * 2, size.height - spessore * 2),
      style = Stroke(spessore, cap = StrokeCap.Round),
    )
  }
}

/** Un pulsante tondo con la sola icona; [nome] lo legge TalkBack. */
@Composable
fun Tondo(
  @DrawableRes icona: Int,
  nome: String,
  modifier: Modifier = Modifier,
  lato: Dp = 56.dp,
  primario: Boolean = false,
  onClick: () -> Unit,
) {
  Box(
    modifier
      .toccabile(lato / 2, nome, onClick = onClick)
      .size(lato)
      .clip(CircleShape)
      .background(if (primario) Colori.chiaro else Colori.vetroForte)
      .semantics { contentDescription = nome },
    Alignment.Center,
  ) {
    Image(
      painterResource(icona),
      null,
      Modifier.size(lato * 0.42f),
      colorFilter = ColorFilter.tint(if (primario) Colori.suRosso else Colori.chiaro),
    )
  }
}

fun icona(d: Dispositivo) =
  when {
    !d.raggiungibile && !d.dorme -> R.drawable.ic_problema
    d.tipo == Tipo.LUCE -> R.drawable.ic_luce
    d.tipo == Tipo.PRESA -> R.drawable.ic_presa
    d.tipo == Tipo.TV -> R.drawable.ic_tv
    else -> R.drawable.ic_robot
  }

fun iconaScena(nome: String) =
  when (nome.lowercase()) {
    "esco" -> R.drawable.ic_esco
    "rientro" -> R.drawable.ic_rientro
    "notte" -> R.drawable.ic_notte
    else -> R.drawable.ic_scena
  }
