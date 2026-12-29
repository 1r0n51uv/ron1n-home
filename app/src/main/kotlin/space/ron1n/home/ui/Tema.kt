@file:OptIn(ExperimentalTextApi::class)

package space.ron1n.home.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import space.ron1n.home.R
import space.ron1n.home.casa.Tinta
import space.ron1n.home.casa.Tipo

/** Un bagliore dello sfondo: centro e raggio in proporzione alla larghezza e all'altezza. */
class Bagliore(val x: Float, val y: Float, val raggio: Float, val colore: Color)

/** Tutti i colori di un tema. I nomi dicono a cosa servono, non che colore sono. */
class Tavolozza(
  val fondo: Color,
  val bagliori: List<Bagliore>,
  val testo: Color,
  /** La superficie di ciò che è acceso o scelto, e quello che ci sta sopra. */
  val pieno: Color,
  val suPieno: Color,
  val rosso: Color,
  val rossoTesto: Color,
  val problema: Color,
  val vetro: Color,
  val vetroForte: Color,
  val vetroAttivo: Color,
  /** Dall'angolo in alto a sinistra a quello in basso a destra. */
  val bordo: List<Color>,
  /** La luce in cima ai riquadri, trasparente se non c'è. */
  val riflesso: Color,
  /** Il pannello sopra le schermate: pieno, qui la sfocatura non c'è. */
  val sopra: Color,
  val velo: Color,
  /** Sulla home sfocata, perché ora e pulsanti si leggano anche sopra i riquadri chiari. */
  val veloBlocco: Color,
  /** Il lampo di un tocco. */
  val lampo: Color,
  val barra: Color,
  val barraScelta: Color,
  val interruttore: Color,
  val pomello: Color,
  val pomelloSpento: Color,
  val luce: Color,
  /** Il tondo dietro l'icona di ciò che è acceso, per tipo; null se è sempre [suPieno]. */
  val accenti: Accenti? = null,
  /** Il sigillo: null se è quello rosso, altrimenti fondo e segno. */
  val sigillo: Pair<Color, Color>? = null,
  val kanji: Boolean = false,
  /** Il paesaggio della home Orizzonte, di giorno e di notte. */
  val giorno: Paesaggio,
  val notte: Paesaggio = giorno,
  val palette: Palette,
)

/** Cielo dall'alto in basso, montagne dalla più lontana alla casa. */
class Paesaggio(val cielo: List<Color>, val monti: List<Color>, val neve: Color, val astro: Color, val alone: Color, val stelle: Boolean, val finestra: Color)

/** Le palette del Tabellone. */
class Palette(val alto: Color, val basso: Color, val piega: Color, val testo: Color, val tenue: Color, val acceso: Color)

/** I colori per tipo; [velo] è quanto tingono un riquadro intero. */
class Accenti(val luci: Color, val prese: Color, val robot: Color, val velo: Float)

private val bianco = Color.White

private val paletteScure =
  Palette(Color(0xFF1E1B1C), Color(0xFF272324), Color.Black.copy(alpha = 0.75f), Color(0xFFF2F2F2), Color(0xFFA8A2A2), Color(0xFFFFC27A))
private val notteVetro =
  Paesaggio(
    cielo = listOf(Color(0xFF0B1030), Color(0xFF2C2A63), Color(0xFF8A4D74)),
    monti = listOf(Color(0xFF3D3A72), Color(0xFF2A2A58), Color(0xFF1A1C40), Color(0xFF0D1028)),
    neve = Color(0xFFB2AFC9),
    astro = Color(0xFFF4F4FF),
    alone = bianco.copy(alpha = 0.18f),
    stelle = true,
    finestra = bianco.copy(alpha = 0.14f),
  )

/** Il tema ron1n, con gli stessi token di ron1nOS (HOME-009). */
val RON1N =
  Tavolozza(
    fondo = Color(0xFF070707),
    bagliori =
      listOf(
        Bagliore(0.06f, 0f, 0.48f, Color(0xFF8A1414).copy(alpha = 0.75f)),
        Bagliore(1f, 0.8f, 0.42f, Color(0xFF8A1414).copy(alpha = 0.45f)),
      ),
    testo = Color(0xFFF2F2F2),
    pieno = Color(0xFFF2F2F2),
    suPieno = Color(0xFF0A0A0A),
    rosso = Color(0xFFFF2A2A),
    rossoTesto = Color(0xFFFF8A8A),
    problema = Color(0xFF8A1414).copy(alpha = 0.45f),
    vetro = bianco.copy(alpha = 0.09f),
    vetroForte = bianco.copy(alpha = 0.14f),
    vetroAttivo = bianco.copy(alpha = 0.24f),
    bordo = listOf(bianco.copy(alpha = 0.12f), bianco.copy(alpha = 0.12f)),
    riflesso = Color.Transparent,
    sopra = Color(0xFF1B1616),
    velo = Color.Black.copy(alpha = 0.6f),
    veloBlocco = Color.Black.copy(alpha = 0.5f),
    lampo = bianco,
    barra = bianco.copy(alpha = 0.45f),
    barraScelta = Color(0xFFF2F2F2),
    interruttore = Color(0xFFF2F2F2),
    pomello = Color(0xFF0A0A0A),
    pomelloSpento = Color(0xFFF2F2F2),
    luce = Color(0xFFFFC27A),
    kanji = true,
    giorno =
      Paesaggio(
        cielo = listOf(Color(0xFF1A0505), Color(0xFF5E0F0F), Color(0xFFC4231C)),
        monti = listOf(Color(0xFF3A0D0E), Color(0xFF220809), Color(0xFF100506), Color(0xFF050303)),
        neve = Color(0xFFDFD3D3),
        astro = Color(0xFFFF2A2A),
        alone = Color(0xFFFF5A3C).copy(alpha = 0.55f),
        stelle = false,
        finestra = Color(0xFF241314),
      ),
    notte =
      Paesaggio(
        cielo = listOf(Color(0xFF050505), Color(0xFF150607), Color(0xFF4A0D0F)),
        monti = listOf(Color(0xFF3A0D0E), Color(0xFF220809), Color(0xFF100506), Color(0xFF050303)),
        neve = Color(0xFFA38A8B),
        astro = Color(0xFFF2F2F2),
        alone = bianco.copy(alpha = 0.18f),
        stelle = true,
        finestra = Color(0xFF241314),
      ),
    palette = paletteScure,
  )

/** Vetro, chiaro e scuro (HOME-012). */
val VETRO_CHIARO =
  Tavolozza(
    fondo = Color(0xFFE6EBF5),
    bagliori =
      listOf(
        Bagliore(0.906f, 0.025f, 0.594f, Color(0xFF7FB0FF).copy(alpha = 0.95f)),
        Bagliore(0.094f, 1.025f, 0.5625f, Color(0xFFFFB489).copy(alpha = 0.95f)),
        Bagliore(0.4375f, 0.3125f, 0.406f, Color(0xFFC9B8FF).copy(alpha = 0.7f)),
        Bagliore(0.9375f, 1.025f, 0.4375f, Color(0xFF8FE0C4).copy(alpha = 0.7f)),
      ),
    testo = Color(0xFF14161C),
    pieno = bianco.copy(alpha = 0.96f),
    suPieno = Color(0xFF14161C),
    rosso = Color(0xFFFF6259),
    rossoTesto = Color(0xFFA3140F),
    problema = Color(0xFFFF6259).copy(alpha = 0.2f),
    vetro = bianco.copy(alpha = 0.42f),
    vetroForte = Color(0xFF14161C).copy(alpha = 0.1f),
    vetroAttivo = Color(0xFF14161C).copy(alpha = 0.18f),
    bordo = listOf(bianco, bianco.copy(alpha = 0.45f), bianco.copy(alpha = 0.9f)),
    riflesso = bianco.copy(alpha = 0.35f),
    sopra = Color(0xFFF1F4FA),
    velo = Color(0xFF14161C).copy(alpha = 0.4f),
    veloBlocco = bianco.copy(alpha = 0.55f),
    lampo = Color(0xFF14161C),
    barra = Color(0xFF35B872).copy(alpha = 0.45f),
    barraScelta = Color(0xFF35B872),
    interruttore = Color(0xFF35B872),
    pomello = bianco,
    pomelloSpento = bianco,
    luce = Color(0xFFFFC24A),
    accenti = Accenti(Color(0xFFFFC24A), Color(0xFF35B872), Color(0xFF6EA6FF), velo = 0.42f),
    sigillo = Color(0xFF14161C) to Color(0xFFEEF2FA),
    giorno =
      Paesaggio(
        cielo = listOf(Color(0xFF6FA8FF), Color(0xFFB9D3FF), Color(0xFFFFE3CC)),
        monti = listOf(Color(0xFF9DB7E0), Color(0xFF6F8FC0), Color(0xFF4A6A93), Color(0xFF27405C)),
        neve = bianco,
        astro = Color(0xFFFFF3D6),
        alone = Color(0xFFFFF0CD).copy(alpha = 0.7f),
        stelle = false,
        finestra = bianco.copy(alpha = 0.14f),
      ),
    palette = Palette(Color(0xFFFDFDFE), Color(0xFFEFF2F8), Color(0xFF14161C).copy(alpha = 0.25f), Color(0xFF14161C), Color(0xFF565B68), Color(0xFF8F5A00)),
  )

val VETRO_SCURO =
  Tavolozza(
    fondo = Color(0xFF0B0D15),
    bagliori =
      listOf(
        Bagliore(0.89f, 0.025f, 0.609f, Color(0xFF3D63C4).copy(alpha = 0.7f)),
        Bagliore(0.094f, 1.05f, 0.5625f, Color(0xFFA4552F).copy(alpha = 0.85f)),
        Bagliore(0.406f, 0.3f, 0.406f, Color(0xFF5A3F9C).copy(alpha = 0.5f)),
        Bagliore(0.953f, 1.05f, 0.422f, Color(0xFF1F7A68).copy(alpha = 0.6f)),
      ),
    testo = bianco,
    pieno = bianco.copy(alpha = 0.94f),
    suPieno = Color(0xFF14161C),
    rosso = Color(0xFFFF5A52),
    rossoTesto = Color(0xFFFF9A94),
    problema = Color(0xFFFF5A52).copy(alpha = 0.2f),
    vetro = bianco.copy(alpha = 0.12f),
    vetroForte = bianco.copy(alpha = 0.14f),
    vetroAttivo = bianco.copy(alpha = 0.24f),
    bordo = listOf(bianco.copy(alpha = 0.55f), bianco.copy(alpha = 0.1f), bianco.copy(alpha = 0.32f)),
    riflesso = bianco.copy(alpha = 0.1f),
    sopra = Color(0xFF1C1F2B),
    velo = Color.Black.copy(alpha = 0.6f),
    veloBlocco = Color.Black.copy(alpha = 0.5f),
    lampo = bianco,
    barra = Color(0xFF4FD08A).copy(alpha = 0.45f),
    barraScelta = Color(0xFF4FD08A),
    interruttore = Color(0xFF4FD08A),
    pomello = bianco,
    pomelloSpento = bianco,
    luce = Color(0xFFFFC24A),
    accenti = Accenti(Color(0xFFFFC24A), Color(0xFF4FD08A), Color(0xFF7FB2FF), velo = 0.24f),
    sigillo = bianco to Color(0xFF14161C),
    giorno = notteVetro,
    palette = paletteScure,
  )

/** I colori del tema scelto. Chi li legge mentre si disegna si aggiorna quando il tema cambia. */
object Colori {
  var tema by mutableStateOf(RON1N)

  val fondo get() = tema.fondo
  val testo get() = tema.testo
  val tenue get() = tema.testo.copy(alpha = 0.75f)
  val pieno get() = tema.pieno
  val suPieno get() = tema.suPieno
  val rosso get() = tema.rosso
  val rossoTesto get() = tema.rossoTesto
  val suRosso get() = tema.suPieno
  val vetro get() = tema.vetro
  val vetroForte get() = tema.vetroForte
  val vetroAttivo get() = tema.vetroAttivo
  /** Le barre di un grafico non in evidenza. */
  val barra get() = tema.barra
  val barraScelta get() = tema.barraScelta
  /** Le finestre accese, e quello che sta sul terreno di Orizzonte: scuro in ogni tema. */
  val finestra = Color(0xFFFFC27A)
  val suScuro = Color(0xFFF2F2F2)
  val scuro = Color(0xFF0A0A0A)
  val vetroSuScuro = Color(0xFFF2F2F2).copy(alpha = 0.14f)

  /** Il filo della katana e la metà di sotto della Lama. */
  val filo = Color.White
  val sangue get() = if (tema === RON1N) Color(0xFFC4161A) else tema.rosso
  val suSangue get() = if (tema === RON1N) scuro else Color.White
  val linea get() = tema.testo.copy(alpha = 0.12f)
  val sopra get() = tema.sopra
  val velo get() = tema.velo
  val veloBlocco get() = tema.veloBlocco
  val luce get() = tema.luce

  /** Il tondo di un dispositivo acceso su una superficie piena, e la sua icona. */
  fun tondo(tipo: Tipo?): Pair<Color, Color> =
    accento(tipo)?.let { it to suPieno } ?: (suPieno to pieno)

  /** Lo stesso sul vetro, dove il tema ron1n usa il chiaro. */
  fun tondoSuVetro(tipo: Tipo?): Pair<Color, Color> = (accento(tipo) ?: pieno) to suPieno

  /** Il tondo di una scena: Esco, Rientro e Notte hanno ognuna la sua tinta, dove il tema le usa. */
  fun scena(nome: String): Color =
    when (nome.lowercase()) {
      "esco" -> accento(Tipo.LUCE)
      "rientro" -> accento(Tipo.PRESA)
      "notte" -> accento(Tipo.ROBOT)
      else -> null
    } ?: pieno

  /** Sul chiaro il giallo delle luci non si leggerebbe. */
  val meteo: Color
    get() = if (tema === VETRO_CHIARO) Color(0xFFA86A00) else accento(Tipo.LUCE) ?: testo

  private fun accento(tipo: Tipo?): Color? =
    tema.accenti?.let {
      when (tipo) {
        Tipo.LUCE -> it.luci
        Tipo.ROBOT -> it.robot
        Tipo.PRESA,
        Tipo.TV -> it.prese
        null -> null
      }
    }
}

/** Il colore del pulsante: più chiaro di quello mandato alla luce, come appare acceso. */
val Tinta.campione: Color
  get() =
    when (this) {
      Tinta.CALDO -> Color(0xFFFFC27A)
      Tinta.NEUTRO -> Color(0xFFFFE3B8)
      Tinta.FREDDO -> Color(0xFFF4F6FF)
      Tinta.AZZURRO -> Color(0xFF8FC0FF)
      Tinta.VIOLA -> Color(0xFFB79CFF)
      Tinta.ROSA -> Color(0xFFFF9CC8)
      Tinta.VERDE -> Color(0xFF7FE3B0)
    }

private fun variabile(id: Int, peso: FontWeight) =
  Font(id, peso, variationSettings = FontVariation.Settings(FontVariation.weight(peso.weight)))

object Caratteri {
  private val chakra =
    FontFamily(Font(R.font.chakra_petch_semibold, FontWeight.SemiBold), Font(R.font.chakra_petch_bold, FontWeight.Bold))
  private val plex =
    FontFamily(
      variabile(R.font.ibm_plex_sans, FontWeight.Medium),
      variabile(R.font.ibm_plex_sans, FontWeight.SemiBold),
    )
  private val jetbrains =
    FontFamily(
      variabile(R.font.jetbrains_mono, FontWeight.Medium),
      variabile(R.font.jetbrains_mono, FontWeight.SemiBold),
    )
  private val inter =
    FontFamily(
      variabile(R.font.inter, FontWeight.Medium),
      variabile(R.font.inter, FontWeight.SemiBold),
      variabile(R.font.inter, FontWeight.Bold),
    )

  /** Cifre e lettere larghe uguali, per il Tabellone in ogni tema. */
  val palette get() = jetbrains

  private val ron1n get() = Colori.tema === RON1N
  val titoli get() = if (ron1n) chakra else inter
  val testi get() = if (ron1n) plex else inter
  val numeri get() = if (ron1n) jetbrains else inter
}

fun titolo(misura: TextUnit) =
  TextStyle(fontFamily = Caratteri.titoli, fontWeight = FontWeight.Bold, fontSize = misura, color = Colori.testo)

fun testo(misura: TextUnit, colore: Color = Colori.testo, peso: FontWeight = FontWeight.Medium) =
  TextStyle(fontFamily = Caratteri.testi, fontWeight = peso, fontSize = misura, color = colore)

/** Cifre tutte larghe uguali, così l'ora non si sposta. */
fun numeri(misura: TextUnit) =
  TextStyle(
    fontFamily = Caratteri.numeri,
    fontWeight = FontWeight.SemiBold,
    fontSize = misura,
    color = Colori.testo,
    fontFeatureSettings = "tnum",
  )
