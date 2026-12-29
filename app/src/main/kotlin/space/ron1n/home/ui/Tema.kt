@file:OptIn(ExperimentalTextApi::class)

package space.ron1n.home.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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
  /** I cieli della home Orizzonte: da 0 a 1 il giorno, da 1 a 2 la notte ([cielo]). */
  val cieli: List<Pair<Float, Cielo>>,
  val mare: Mare,
)

/** Un'ora del giorno: cielo dall'alto in basso, terre dalla più lontana alla più vicina. */
class Cielo(
  val aria: List<Color>,
  val terre: List<Color>,
  val neve: Color,
  val astro: Color,
  val alone: Color,
  /** Quanto si vedono le stelle, da 0 a 1. */
  val stelle: Float,
  /** Torii, ponti e aceri. */
  val tinta: Color,
)

/** Le onde della home Marea, da quella dietro a quella davanti. */
class Mare(val dietro: Color, val davanti: Color, val trama: Color, val schiuma: Color, val barca: Color)

/** I colori per tipo; [velo] è quanto tingono un riquadro intero. */
class Accenti(val luci: Color, val prese: Color, val robot: Color, val velo: Float)

private val bianco = Color.White

private fun colori(vararg c: Long) = c.map { Color(it) }

private val CIELI_RON1N =
  colori(0xFF050303).single().let { terra ->
    fun terre(a: Long, b: Long, c: Long) = colori(a, b, c) + terra
    val alba = Cielo(colori(0xFF14060A, 0xFF4B1018, 0xFFB5382A), terre(0xFF3A1014, 0xFF220A0D, 0xFF100507), Color(0xFFD9BFC0), Color(0xFFFF5A3C), Color(0xFFFF7A50).copy(alpha = 0.55f), 0.15f, Color(0xFFD42A24))
    listOf(
      0f to alba,
      0.5f to Cielo(colori(0xFF1F0606, 0xFF7A1410, 0xFFD8372A), terre(0xFF4A1110, 0xFF2A0A0A, 0xFF130606), Color(0xFFEFE2E2), Color(0xFFFF2A2A), Color(0xFFFF5A3C).copy(alpha = 0.55f), 0f, Color(0xFF1A0505)),
      1f to Cielo(colori(0xFF12040A, 0xFF5E0C14, 0xFFE0471E), terre(0xFF3A0D0E, 0xFF220809, 0xFF100506), Color(0xFFD8B4AC), Color(0xFFFF3A1E), Color(0xFFFF6A30).copy(alpha = 0.6f), 0.1f, Color(0xFF1A0505)),
      1.12f to Cielo(colori(0xFF070406, 0xFF24080D, 0xFF6A1414), terre(0xFF340D0F, 0xFF1E0809, 0xFF0E0506), Color(0xFFA38A8B), Color(0xFFF2F2F2), Color(0xFFF2F2F2).copy(alpha = 0.16f), 0.8f, Color(0xFFC4201E)),
      1.5f to Cielo(colori(0xFF030303, 0xFF0C0506, 0xFF2C0A0C), terre(0xFF260A0C, 0xFF170708, 0xFF0B0405), Color(0xFF857375), Color(0xFFF2F2F2), Color(0xFFF2F2F2).copy(alpha = 0.18f), 1f, Color(0xFFA81A1A)),
      2f to alba,
    )
  }

private val CIELI_CHIARI =
  listOf(
    0f to Cielo(colori(0xFF9DB4EA, 0xFFF3C6CF, 0xFFFFD9A8), colori(0xFFB49CC4, 0xFF8A7BAE, 0xFF5D5A8C, 0xFF333A63), Color(0xFFFFF1EE), Color(0xFFFFE0A8), Color(0xFFFFE3B0).copy(alpha = 0.8f), 0f, Color(0xFFD9573F)),
    0.25f to Cielo(colori(0xFF86B8FF, 0xFFC6DEFF, 0xFFFFF0DC), colori(0xFFA8C6E4, 0xFF7FA6C6, 0xFF4F7F93, 0xFF27505C), Color.White, Color(0xFFFFF6DC), Color(0xFFFFF4D8).copy(alpha = 0.7f), 0f, Color(0xFFDB4B35)),
    0.5f to Cielo(colori(0xFF5EA2FF, 0xFFA9CFFF, 0xFFE6F2FF), colori(0xFF95B8E0, 0xFF6793BE, 0xFF43708F, 0xFF234A58), Color.White, Color(0xFFFFFBEA), Color(0xFFFFFBE6).copy(alpha = 0.7f), 0f, Color(0xFFDB4B35)),
    0.8f to Cielo(colori(0xFF7DA8F0, 0xFFCBD3F2, 0xFFFFE0B4), colori(0xFFA7B0D6, 0xFF7D88B8, 0xFF515F8F, 0xFF2C3A62), Color(0xFFFFF7EA), Color(0xFFFFEDB8), Color(0xFFFFE9B4).copy(alpha = 0.8f), 0f, Color(0xFFDB4B35)),
    1f to Cielo(colori(0xFF93A2E0, 0xFFF2AFA6, 0xFFFFB770), colori(0xFFAF85AE, 0xFF835F94, 0xFF584777, 0xFF332F57), Color(0xFFFFE2D2), Color(0xFFFFD27A), Color(0xFFFFC98A).copy(alpha = 0.85f), 0f, Color(0xFFC9432F)),
  )

private val CIELI_SCURI =
  listOf(
    1f to Cielo(colori(0xFF1D1B4E, 0xFF6B3A78, 0xFFE0705A), colori(0xFF5A3F78, 0xFF3E2F60, 0xFF272248, 0xFF14142E), Color(0xFFD8B9C8), Color(0xFFFFF0E0), Color.White.copy(alpha = 0.2f), 0.4f, Color(0xFFB84138)),
    1.12f to Cielo(colori(0xFF0E1238, 0xFF35306E, 0xFF94537A), colori(0xFF433D77, 0xFF2D2B5C, 0xFF1C1D43, 0xFF0E112B), Color(0xFFB2AFC9), Color(0xFFF4F4FF), Color.White.copy(alpha = 0.18f), 0.9f, Color(0xFFA83C40)),
    1.5f to Cielo(colori(0xFF060A1E, 0xFF111C48, 0xFF27406F), colori(0xFF2A3A66, 0xFF1C2A50, 0xFF121C39, 0xFF090F22), Color(0xFF9DACC9), Color(0xFFF4F4FF), Color.White.copy(alpha = 0.18f), 1f, Color(0xFF93363C)),
    1.88f to Cielo(colori(0xFF0D1636, 0xFF34437F, 0xFF8C6B94), colori(0xFF414B80, 0xFF2B3463, 0xFF1B2347, 0xFF0D132C), Color(0xFFB4B6D2), Color(0xFFF4F4FF), Color.White.copy(alpha = 0.18f), 0.6f, Color(0xFFA83C40)),
    2f to Cielo(colori(0xFF26346E, 0xFF8A6BA0, 0xFFF0A184), colori(0xFF62588F, 0xFF453F74, 0xFF2C2B57, 0xFF161936), Color(0xFFE2CBD6), Color(0xFFFFF4E8), Color.White.copy(alpha = 0.2f), 0.2f, Color(0xFFB84138)),
  )

/** Il cielo a [quando], da 0 a 2, sfumando tra i due più vicini. */
internal fun List<Pair<Float, Cielo>>.cielo(quando: Float): Cielo {
  val dopo = indexOfFirst { it.first >= quando }
  if (dopo == 0) return first().second
  if (dopo < 0) return last().second
  val (da, a) = this[dopo - 1] to this[dopo]
  val t = (quando - da.first) / (a.first - da.first)
  fun fra(x: Color, y: Color) = lerp(x, y, t)
  fun fra(x: List<Color>, y: List<Color>) = x.zip(y, ::fra)
  val (x, y) = da.second to a.second
  return Cielo(fra(x.aria, y.aria), fra(x.terre, y.terre), fra(x.neve, y.neve), fra(x.astro, y.astro), fra(x.alone, y.alone), x.stelle + (y.stelle - x.stelle) * t, fra(x.tinta, y.tinta))
}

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
    cieli = CIELI_RON1N,
    mare = Mare(Color(0xFF4A0D0F), Color(0xFFB0161A), Color(0xFFFF6A5C).copy(alpha = 0.32f), Color(0xFFF2F2F2), Color(0xFF8A6A60)),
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
    cieli = CIELI_CHIARI,
    mare = Mare(Color(0xFF9CC3EE), Color(0xFF3C78B4), bianco.copy(alpha = 0.3f), bianco, Color(0xFF27405C)),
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
    sigillo = bianco to Color(0xFF14161C),    cieli = CIELI_SCURI,
    mare = Mare(Color(0xFF24376F), Color(0xFF2F5EA8), bianco.copy(alpha = 0.2f), Color(0xFFE8EEFF), Color(0xFF090F22)),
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
  val vetroSuScuro = Color(0xFFF2F2F2).copy(alpha = 0.14f)

  val stella = Color.White

  /** Il riquadro dell'ora nel Bentō, pieno come la lacca. */
  val lacca get() = if (tema === RON1N) Color(0xFFC4161A) else Color(0xFFC9372C)
  val suLacca = Color.White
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
