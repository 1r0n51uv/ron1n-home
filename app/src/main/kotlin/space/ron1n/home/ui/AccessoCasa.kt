package space.ron1n.home.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import space.ron1n.home.casa.ErroreCasa

/** Accesso a Home Assistant, da fare una volta sola. La password non si conserva. */
@Composable
fun AccessoCasa(indirizzoNoto: String, onEntra: suspend (String, String, String) -> Unit, onBlocca: () -> Unit) {
  val indirizzo = rememberTextFieldState(indirizzoNoto)
  val nome = rememberTextFieldState()
  // Non salvata nemmeno nello stato dell'app.
  val password = remember { TextFieldState() }
  var errore by remember { mutableStateOf<String?>(null) }
  var inCorso by remember { mutableStateOf(false) }
  val ambito = rememberCoroutineScope()

  fun prova() {
    if (inCorso) return
    inCorso = true
    errore = null
    ambito.launch {
      try {
        onEntra(indirizzo.text.toString(), nome.text.toString(), password.text.toString())
      } catch (e: ErroreCasa) {
        errore = e.message
      } finally {
        inCorso = false
      }
    }
  }

  // Compatta: con la tastiera aperta restano circa 420 dp.
  Column(
    Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 56.dp, vertical = 24.dp),
    Arrangement.spacedBy(14.dp),
  ) {
    BasicText("Collega la casa", style = titolo(40.sp))
    BasicText(
      errore ?: "Entra in Home Assistant con l'utente del pannello",
      style = testo(20.sp, if (errore == null) Colori.tenue else Colori.rossoTesto),
    )
    Campo("Indirizzo", indirizzo, tipo = KeyboardType.Uri)
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
      Campo("Nome utente", nome, Modifier.weight(1f))
      Campo("Password", password, Modifier.weight(1f), KeyboardType.Password, onInvio = ::prova)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
      Pulsante(if (inCorso) "Mi collego" else "Entra", ::prova, primario = true)
      Pulsante("Blocca", onBlocca)
    }
  }
}

@Composable
private fun Campo(
  etichetta: String,
  stato: TextFieldState,
  modifier: Modifier = Modifier,
  tipo: KeyboardType = KeyboardType.Text,
  onInvio: (() -> Unit)? = null,
) {
  var attivo by remember { mutableStateOf(false) }
  val attivita = LocalActivity.current
  // I tasti della tastiera non passano dall'app: contano come tocchi,
  // altrimenti il pannello si blocca mentre si scrive.
  LaunchedEffect(stato) { snapshotFlow { stato.text.toString() }.drop(1).collect { attivita?.onUserInteraction() } }

  val campoModifier =
    Modifier.fillMaxWidth().semantics { contentDescription = etichetta }.onFocusChanged { attivo = it.isFocused }.rispondeAlTocco(20.dp)
  val opzioni =
    KeyboardOptions(
      autoCorrectEnabled = false,
      keyboardType = tipo,
      imeAction = if (onInvio == null) ImeAction.Next else ImeAction.Go,
    )
  val invio = onInvio?.let { KeyboardActionHandler { _ -> it() } }
  val cornice = TextFieldDecorator { campo ->
    Box(
      Modifier.vetro(20.dp, if (attivo) Colori.vetroAttivo else Colori.vetro)
        .heightIn(min = 60.dp)
        .padding(horizontal = 20.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      campo()
    }
  }
  Column(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    BasicText(etichetta, style = testo(16.sp, Colori.tenue))
    if (tipo == KeyboardType.Password) {
      BasicSecureTextField(
        stato,
        campoModifier,
        keyboardOptions = opzioni,
        onKeyboardAction = invio,
        textStyle = testo(22.sp),
        cursorBrush = SolidColor(Colori.chiaro),
        decorator = cornice,
      )
    } else {
      BasicTextField(
        stato,
        campoModifier,
        keyboardOptions = opzioni,
        onKeyboardAction = invio,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = testo(22.sp),
        cursorBrush = SolidColor(Colori.chiaro),
        decorator = cornice,
      )
    }
  }
}
