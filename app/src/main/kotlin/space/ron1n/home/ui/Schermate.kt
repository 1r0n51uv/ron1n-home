package space.ron1n.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay
import space.ron1n.home.CIFRE_PIN

private val ORA = DateTimeFormatter.ofPattern("HH:mm")
private val DATA = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALIAN)

@Composable
private fun adesso(): LocalDateTime {
  val ora by produceState(LocalDateTime.now()) {
    while (true) {
      delay(1000)
      value = LocalDateTime.now()
    }
  }
  return ora
}

@Composable fun oraAdesso(): String = adesso().format(ORA)

private fun LocalDateTime.data() = format(DATA).replaceFirstChar { it.titlecase(Locale.ITALIAN) }

@Composable
fun Bloccato(stato: String, meteo: String?, onSblocca: () -> Unit) {
  val ora = adesso()
  Column(Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 40.dp)) {
    Sigillo(64.dp)
    Spacer(Modifier.weight(1f))
    BasicText(ora.format(ORA), style = numeri(148.sp))
    BasicText(listOfNotNull(ora.data(), meteo).joinToString(" · "), style = testo(28.sp, Colori.tenue))
    Spacer(Modifier.weight(1f))
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
      BasicText(stato, style = testo(18.sp, Colori.tenue))
      Pulsante("Sblocca", onSblocca, primario = true)
    }
  }
}

/**
 * Tastierino del PIN. [onPin] riceve le cifre e risponde con il messaggio di
 * errore, o null se il codice va bene.
 */
@Composable
fun InserisciPin(titolo: String, aiuto: String, onPin: suspend (String) -> String?, onIndietro: () -> Unit) {
  var cifre by remember { mutableStateOf("") }
  var errore by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(cifre) {
    if (cifre.length == CIFRE_PIN) {
      errore = onPin(cifre)
      cifre = ""
    }
  }

  Row(
    Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 32.dp),
    Arrangement.SpaceBetween,
    Alignment.CenterVertically,
  ) {
    Column(Modifier.weight(1f), Arrangement.spacedBy(16.dp)) {
      Sigillo(64.dp)
      BasicText(titolo, style = titolo(40.sp))
      BasicText(errore ?: aiuto, style = testo(20.sp, if (errore == null) Colori.tenue else Colori.rossoTesto))
      Row(
        Modifier.padding(vertical = 12.dp).semantics { contentDescription = "${cifre.length} cifre su $CIFRE_PIN" },
        Arrangement.spacedBy(22.dp),
      ) {
        repeat(CIFRE_PIN) { i ->
          Box(
            Modifier.size(22.dp)
              .clip(CircleShape)
              .background(if (i < cifre.length) Colori.chiaro else Colori.vetro)
              .border(2.dp, Colori.tenue, CircleShape),
          )
        }
      }
      Pulsante("Indietro", onIndietro)
    }
    Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp)) {
      for (riga in listOf("123", "456", "789", " 0<")) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          for (tasto in riga) {
            Tasto(tasto) {
              if (tasto == '<') {
                cifre = cifre.dropLast(1)
              } else if (cifre.length < CIFRE_PIN) {
                errore = null
                cifre += tasto
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun Tasto(tasto: Char, onClick: () -> Unit) {
  if (tasto == ' ') {
    Spacer(Modifier.size(112.dp))
    return
  }
  val cancella = tasto == '<'
  Box(
    Modifier.size(112.dp)
      .toccabile(56.dp, descrizione = if (cancella) "Cancella" else null, onClick = onClick)
      .vetro(56.dp),
    contentAlignment = Alignment.Center,
  ) {
    if (cancella) {
      BasicText("Canc", style = testo(20.sp))
    } else {
      BasicText(tasto.toString(), style = numeri(40.sp))
    }
  }
}
