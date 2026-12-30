package space.ron1n.home.ui

import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import space.ron1n.home.R
import space.ron1n.home.casa.Avviso
import space.ron1n.home.casa.Pasti
import space.ron1n.home.casa.Piatto
import space.ron1n.home.casa.descrizione
import space.ron1n.home.casa.nomeImmagine
import space.ron1n.home.casa.prossimo

/** In piccolo il prossimo piatto, o quello che c'è da preparare; più grande la foto e i piatti di oggi. */
@Composable
fun CartaPasti(p: Posto, pasti: Pasti, immagine: suspend (String) -> ByteArray?, modifier: Modifier, onApri: () -> Unit) {
  // La foto sopra le scritte vuole tre righe, di fianco quattro colonne.
  if (p.larga > 1 && p.alta > 1) return WidgetPasti(pasti, immagine, modifier, foto = if (p.alta > 2) (p.alta * 108 - 270).coerceIn(110, 260).dp else 0.dp, affiancati = p.larga > 3, scorre = true, onApri = onApri)
  val adesso = adesso().toLocalDateTime()
  val piatto = pasti.prossimo(adesso)
  val avviso = pasti.avvisi.firstOrNull()
  // In poco spazio quello da preparare conta di più: il piatto può aspettare.
  if (avviso != null) {
    Essenziale(p, R.drawable.ic_prepara, avviso.cosa, avviso.descrizione(adesso.toLocalDate()), modifier, tinte = Colori.pieno to Colori.suPieno, onClick = onApri)
  } else {
    Essenziale(
      p,
      R.drawable.ic_pasti,
      piatto?.nome ?: "Pasti",
      piatto?.let { "${it.pasto.nome} · ${it.descrizione()}" } ?: pasti.senza(adesso.toLocalDate()),
      modifier,
      sfondo = sfondoDi(piatto?.immagine, immagine),
      onClick = onApri,
      inizio = piatto?.immagine?.takeIf { p.larga > 1 || p.alta > 1 }?.let { { Copertina(it, immagine, R.drawable.ic_pasti, 60.dp, 60.dp) } },
    )
  }
}

/** Perché non c'è un piatto da mostrare. */
private fun Pasti.senza(oggi: LocalDate) = if (data != oggi) "Aspetto i pasti di oggi" else if (piatti.isEmpty()) "Niente in programma oggi" else "Per oggi hai finito"

/**
 * Il prossimo piatto, quello che va preparato e il resto di oggi. Con [foto]
 * a zero l'immagine è piccola, di fianco al nome.
 */
@Composable
fun WidgetPasti(
  pasti: Pasti,
  immagine: suspend (String) -> ByteArray?,
  modifier: Modifier = Modifier,
  foto: Dp = 140.dp,
  affiancati: Boolean = false,
  scorre: Boolean = false,
  onApri: () -> Unit,
) {
  val adesso = adesso().toLocalDateTime()
  val oggi = adesso.toLocalDate()
  val piatto = pasti.prossimo(adesso)
  val altri = pasti.piatti.filter { it != piatto && pasti.data == oggi }
  val tocca = modifier.toccabile(28.dp, "Pasti", onClick = onApri)
  @Composable
  fun Elenco() {
    for (a in pasti.avvisi) RigaAvviso(a, oggi)
    for (x in altri) RigaPiatto(x, immagine)
  }
  if (affiancati && piatto?.immagine != null) {
    Row(tocca.vetro(28.dp, sfondo = sfondoDi(piatto.immagine, immagine)).fillMaxSize().padding(16.dp), Arrangement.spacedBy(20.dp)) {
      Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(12.dp)) {
        Foto(piatto.immagine, immagine, Modifier.fillMaxWidth().weight(1f))
        Nome(piatto)
      }
      Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) { Elenco() }
    }
    return
  }
  Scheda(tocca, scorre, sfondo = sfondoDi(piatto?.immagine, immagine)) {
    when {
      piatto == null -> Titolo("Pasti", pasti.senza(oggi))
      piatto.immagine != null && foto > 0.dp -> {
        Foto(piatto.immagine, immagine, Modifier.fillMaxWidth().height(foto))
        Nome(piatto)
      }
      else ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
          Copertina(piatto.immagine, immagine, R.drawable.ic_pasti)
          Nome(piatto)
        }
    }
    Elenco()
  }
}

@Composable
private fun Nome(p: Piatto) {
  Column {
    BasicText("${p.pasto.nome} · ${p.descrizione()}", style = testo(15.sp, Colori.tenue), maxLines = 1, overflow = TextOverflow.Ellipsis)
    BasicText(p.nome, style = testo(20.sp, peso = FontWeight.SemiBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
  }
}

@Composable
private fun RigaAvviso(a: Avviso, oggi: LocalDate) {
  Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Icona(R.drawable.ic_prepara, Colori.pieno, Colori.suPieno, 40.dp)
    Column(Modifier.weight(1f)) {
      BasicText(a.cosa, style = testo(17.sp, peso = FontWeight.SemiBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
      BasicText(a.descrizione(oggi), style = testo(14.sp, Colori.tenue), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
private fun RigaPiatto(p: Piatto, immagine: suspend (String) -> ByteArray?, modifier: Modifier = Modifier) {
  Row(modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Copertina(p.immagine, immagine, R.drawable.ic_pasti, 40.dp, 40.dp)
    Column(Modifier.weight(1f)) {
      BasicText(p.nome, style = testo(16.sp, if (p.daFare) Colori.testo else Colori.tenue, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
      BasicText("${p.pasto.nome} · ${p.descrizione()}", style = testo(14.sp, Colori.tenue), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

/** I piatti di oggi a sinistra, la ricetta di quello scelto a destra. */
@Composable
fun PannelloPasti(pasti: Pasti, immagine: suspend (String) -> ByteArray?, onChiudi: () -> Unit) {
  val adesso = adesso().toLocalDateTime()
  val oggi = adesso.toLocalDate()
  val piatti = pasti.piatti.takeIf { pasti.data == oggi }.orEmpty()
  // Il pasto scelto, non il piatto: se il piano cambia si vede quello nuovo.
  var scelto by remember { mutableStateOf(pasti.prossimo(adesso)?.pasto) }
  val piatto = piatti.firstOrNull { it.pasto == scelto } ?: piatti.firstOrNull()
  Sopra(onChiudi, larga = if (piatto == null) 600.dp else 1040.dp) {
    if (piatto == null) {
      Titolo("Pasti", pasti.senza(oggi))
      for (a in pasti.avvisi) RigaAvviso(a, oggi)
      Pulsante("Chiudi", onChiudi, Modifier.fillMaxWidth())
      return@Sopra
    }
    Row(Modifier.fillMaxWidth().height(600.dp), Arrangement.spacedBy(28.dp)) {
      Column(Modifier.width(320.dp).fillMaxHeight(), Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp)) {
          BasicText("Oggi", style = titolo(26.sp))
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (x in piatti) {
              val questo = x == piatto
              RigaPiatto(
                x,
                immagine,
                Modifier.toccabile(20.dp, x.pasto.nome) { scelto = x.pasto }
                  .semantics { selected = questo }
                  .clip(RoundedCornerShape(20.dp))
                  .then(if (questo) Modifier.background(Colori.vetroForte) else Modifier)
                  .padding(12.dp),
              )
            }
          }
          if (pasti.avvisi.isNotEmpty()) {
            BasicText("Da preparare", style = testo(18.sp, peso = FontWeight.SemiBold))
            for (a in pasti.avvisi) RigaAvviso(a, oggi)
          }
        }
        Pulsante("Chiudi", onChiudi, Modifier.fillMaxWidth())
      }
      Ricetta(piatto, immagine, Modifier.weight(1f))
    }
  }
}

@Composable
private fun Ricetta(p: Piatto, immagine: suspend (String) -> ByteArray?, modifier: Modifier) {
  val scorrimento = remember(p.pasto, p.nome) { ScrollState(0) }
  Column(modifier.fillMaxHeight().clip(RoundedCornerShape(24.dp)).verticalScroll(scorrimento), Arrangement.spacedBy(18.dp)) {
    if (p.immagine != null) Foto(p.immagine, immagine, Modifier.fillMaxWidth().height(260.dp))
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      BasicText(p.nome, style = titolo(26.sp))
      BasicText("${p.pasto.nome} · ${p.descrizione()}", style = testo(17.sp, Colori.tenue))
    }
    if (p.ingredienti.isNotEmpty()) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText("Ingredienti", style = testo(18.sp, peso = FontWeight.SemiBold))
        for (i in p.ingredienti) {
          Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
            BasicText(i.nome, Modifier.weight(1f), style = testo(17.sp))
            if (i.grammi > 0) BasicText("${i.grammi} g", style = numeri(16.sp))
          }
        }
      }
    }
    if (p.passi.isNotEmpty()) {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BasicText("Preparazione", style = testo(18.sp, peso = FontWeight.SemiBold))
        p.passi.forEachIndexed { n, passo ->
          Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) {
            BasicText("${n + 1}", Modifier.width(24.dp), style = numeri(17.sp).copy(color = Colori.tenue))
            BasicText(passo, Modifier.weight(1f), style = testo(17.sp))
          }
        }
      }
    }
  }
}

/** Il lato corto delle foto grandi: [Copertina] le tiene a 160 e qui si vedrebbero sgranate. */
private const val LATO_FOTO = 400

private val foto = LruCache<String, ImageBitmap>(4)

@Composable
private fun Foto(percorso: String, immagine: suspend (String) -> ByteArray?, modifier: Modifier) {
  val nome = nomeImmagine(percorso) ?: percorso
  val disegno by
    produceState(foto[nome], nome) {
      value = foto[nome] ?: immagine(percorso)?.let { byte -> withContext(Dispatchers.Default) { rimpicciolita(byte, LATO_FOTO)?.asImageBitmap() } }?.also { foto.put(nome, it) }
    }
  Box(modifier.clip(RoundedCornerShape(20.dp)).background(Colori.vetroForte), Alignment.Center) {
    val ora = disegno
    if (ora != null) Image(ora, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop) else Icona(R.drawable.ic_pasti, Colori.vetroForte, Colori.tenue)
  }
}
