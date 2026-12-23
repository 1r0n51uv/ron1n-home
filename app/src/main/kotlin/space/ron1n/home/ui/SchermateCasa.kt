package space.ron1n.home.ui

import androidx.activity.compose.LocalActivity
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import space.ron1n.home.R
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.ErroreCasa
import space.ron1n.home.casa.Rete
import space.ron1n.home.casa.Scena
import space.ron1n.home.casa.Tipo
import space.ron1n.home.casa.attesa
import space.ron1n.home.casa.descrizione
import space.ron1n.home.casa.haRisposto
import space.ron1n.home.casa.riassunto

private const val COLONNE = 4
private const val AVVISO_MS = 5000L
// La TV viene interrogata ogni 10 secondi circa, e per accendersi ci mette.
private const val ATTESA_MS = 25_000L
private const val GIRO_MS = 900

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

/** Scene in alto, poi i dispositivi stanza per stanza (HOME-005, HOME-006). */
@Composable
fun SchermataCasa(
  casa: Casa,
  rete: Rete,
  onScena: suspend (Scena) -> Unit,
  onDispositivo: suspend (Dispositivo) -> Unit,
  onRegola: suspend (Dispositivo, JsonObject) -> Unit,
  onCambiaAccesso: () -> Unit,
  onBlocca: () -> Unit,
) {
  var avviso by remember { mutableStateOf<String?>(null) }
  val ambito = rememberCoroutineScope()
  LaunchedEffect(avviso) {
    if (avviso != null) {
      delay(AVVISO_MS)
      avviso = null
    }
  }
  // I dispositivi toccati, com'erano al tocco, finché Home Assistant non
  // conferma il nuovo stato; le scene finché il comando non è arrivato.
  val attese = remember { mutableStateMapOf<String, Dispositivo>() }
  val sceneInCorso = remember { mutableStateListOf<String>() }
  LaunchedEffect(casa) {
    for (d in casa.dispositivi) attese[d.id]?.let { if (d.haRisposto(it)) attese -= d.id }
  }
  fun tocca(d: Dispositivo) {
    if (!d.raggiungibile) avviso = "${d.nome}: non raggiungibile"
    if (!d.raggiungibile || d.id in attese) return
    attese[d.id] = d
    ambito.launch {
      try {
        onDispositivo(d)
        withTimeoutOrNull(ATTESA_MS) { snapshotFlow { d.id in attese }.first { !it } }
          ?: run { avviso = "${d.nome}: non ha ancora risposto" }
      } catch (e: ErroreCasa) {
        avviso = "${d.nome}: ${e.message}"
      } finally {
        attese -= d.id
      }
    }
  }
  fun regola(d: Dispositivo, dati: JsonObject) {
    ambito.launch {
      try {
        onRegola(d, dati)
      } catch (e: ErroreCasa) {
        avviso = "${d.nome}: ${e.message}"
      }
    }
  }
  // La luce aperta, per id: il pannello segue lo stato in tempo reale.
  var aperta by remember { mutableStateOf<String?>(null) }
  fun tocca(scena: Scena) {
    if (scena.id in sceneInCorso) return
    sceneInCorso += scena.id
    ambito.launch {
      try {
        onScena(scena)
      } catch (e: ErroreCasa) {
        avviso = "${scena.nome}: ${e.message}"
      } finally {
        sceneInCorso -= scena.id
      }
    }
  }

  Column(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 32.dp), Arrangement.spacedBy(20.dp)) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
      Sigillo(56.dp)
      Column(Modifier.weight(1f)) {
        BasicText("Casa", style = titolo(36.sp))
        val problema = avviso ?: "Collegamento perso, riprovo da solo".takeIf { rete == Rete.PERSA }
        BasicText(
          problema ?: if (rete == Rete.IN_CORSO) "Mi collego" else casa.riassunto(),
          style = testo(18.sp, if (problema == null) Colori.tenue else Colori.rossoTesto),
        )
      }
      BasicText(oraAdesso(), style = numeri(36.sp))
      if (rete == Rete.PERSA) Pulsante("Cambia accesso", onCambiaAccesso)
      Pulsante("Blocca", onBlocca)
    }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp)) {
      Griglia(casa.scene) { scena ->
        Riquadro(
          iconaScena(scena.nome),
          scena.nome,
          "Scena",
          Modifier.weight(1f),
          inCorso = scena.id in sceneInCorso,
          onClick = { tocca(scena) },
        )
      }
      for ((stanza, dispositivi) in casa.dispositivi.groupBy { it.stanza }) {
        BasicText(stanza ?: "Senza stanza", Modifier.padding(top = 8.dp), style = titolo(20.sp))
        Griglia(dispositivi) { d ->
          Riquadro(
            icona(d),
            d.nome,
            attese[d.id]?.attesa() ?: d.copy(stanza = null).descrizione(),
            Modifier.weight(1f),
            aspetto =
              when {
                !d.raggiungibile -> Aspetto.PROBLEMA
                d.acceso -> Aspetto.ACCESO
                else -> Aspetto.SPENTO
              },
            inCorso = d.id in attese,
            onRegola = { aperta = d.id }.takeIf { d.regola != null && d.raggiungibile },
            onClick = { tocca(d) },
          )
        }
      }
      if (rete == Rete.COLLEGATO && casa.dispositivi.isEmpty()) {
        BasicText(
          "Nessun dispositivo: aggiungili in Home Assistant e compaiono qui",
          style = testo(20.sp, Colori.tenue),
        )
      }
    }
  }
  casa.dispositivi.firstOrNull { it.id == aperta && it.raggiungibile }?.let { luce ->
    PannelloLuce(
      luce,
      stato = avviso ?: attese[luce.id]?.attesa() ?: luce.copy(stanza = null).descrizione(),
      problema = avviso != null,
      onInterruttore = { tocca(luce) },
      onRegola = { regola(luce, it) },
      onChiudi = { aperta = null },
    )
  }
}

@Composable
private fun <T> Griglia(voci: List<T>, voce: @Composable RowScope.(T) -> Unit) {
  for (riga in voci.chunked(COLONNE)) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
      for (v in riga) voce(v)
      repeat(COLONNE - riga.size) { Spacer(Modifier.weight(1f)) }
    }
  }
}

private enum class Aspetto(val fondo: Color, val testo: Color, val tondo: Color, val icona: Color, val stato: String) {
  SPENTO(Colori.vetro, Colori.chiaro, Colori.vetroForte, Colori.chiaro, "spento"),
  ACCESO(Colori.chiaro, Colori.suRosso, Colori.suRosso, Colori.chiaro, "acceso"),
  PROBLEMA(Colori.bagliore.copy(alpha = 0.45f), Colori.chiaro, Colori.rosso, Colori.suRosso, "problema"),
}

@Composable
private fun Riquadro(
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
      .padding(horizontal = 16.dp, vertical = 14.dp),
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
        Modifier.toccabile(24.dp, "Regola $nome", onClick = onRegola).size(48.dp).semantics { contentDescription = "Regola $nome" },
        Alignment.Center,
      ) {
        Image(painterResource(R.drawable.ic_regola), null, Modifier.size(24.dp), colorFilter = ColorFilter.tint(a.testo))
      }
    }
  }
}

/** Un arco che gira intorno all'icona. */
@Composable
private fun Caricamento(colore: Color, modifier: Modifier = Modifier) {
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

private fun icona(d: Dispositivo) =
  when {
    !d.raggiungibile -> R.drawable.ic_problema
    d.tipo == Tipo.LUCE -> R.drawable.ic_luce
    d.tipo == Tipo.PRESA -> R.drawable.ic_presa
    d.tipo == Tipo.TV -> R.drawable.ic_tv
    else -> R.drawable.ic_robot
  }

private fun iconaScena(nome: String) =
  when (nome.lowercase()) {
    "esco" -> R.drawable.ic_esco
    "rientro" -> R.drawable.ic_rientro
    "notte" -> R.drawable.ic_notte
    else -> R.drawable.ic_scena
  }
