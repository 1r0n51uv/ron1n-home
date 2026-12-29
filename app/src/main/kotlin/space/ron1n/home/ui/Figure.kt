package space.ron1n.home.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/*
 * Persone e animali del salvaschermo. Le figure guardano a destra e hanno i
 * piedi nell'origine: è [figura] che le mette al loro posto. Corpo e testa
 * sono sagome; zampe, gambe e code si piegano a ogni fotogramma.
 */

private const val PIENO = 2 * PI.toFloat()

private fun Offset.verso(altro: Offset): Offset = (altro - this).let { d -> d.getDistance().let { if (it < 0.001f) Offset.Zero else d / it } }

private fun Offset.fianco() = Offset(-y, x)

internal fun Offset.girato(gradi: Float): Offset = (gradi * PI.toFloat() / 180).let { Offset(x * cos(it) - y * sin(it), x * sin(it) + y * cos(it)) }

/** Una curva che passa per tutti i [punti]; un punto ripetuto fa uno spigolo. */
internal fun curva(punti: List<Offset>, chiusa: Boolean = true): Path =
  Path().apply {
    val n = punti.size
    fun p(i: Int) = if (chiusa) punti[i.mod(n)] else punti[i.coerceIn(0, n - 1)]
    moveTo(punti[0].x, punti[0].y)
    for (i in 0 until if (chiusa) n else n - 1) {
      val da = p(i)
      val a = p(i + 1)
      val lungo = (a - da).getDistance() * 0.36f
      val esce = da + p(i - 1).verso(a) * lungo
      val entra = a - da.verso(p(i + 2)) * lungo
      cubicTo(esce.x, esce.y, entra.x, entra.y, a.x, a.y)
    }
    if (chiusa) close()
  }

internal fun forma(vararg xy: Float) = curva(List(xy.size / 2) { Offset(xy[it * 2], xy[it * 2 + 1]) })

internal fun tratto(vararg xy: Float) = curva(List(xy.size / 2) { Offset(xy[it * 2], xy[it * 2 + 1]) }, chiusa = false)

/** Un arto, un collo o una coda: segue i [punti] ed è largo due volte [mezzi] in ognuno. */
internal fun fusto(punti: List<Offset>, vararg mezzi: Float): Path {
  val ultimo = punti.lastIndex
  val lati = List(punti.size) { i -> punti[maxOf(0, i - 1)].verso(punti[minOf(ultimo, i + 1)]).fianco() * mezzi[i] }
  val inizio = punti[0] - punti[0].verso(punti[1]) * mezzi[0]
  val fine = punti[ultimo] + punti[ultimo - 1].verso(punti[ultimo]) * mezzi[ultimo]
  return curva(listOf(inizio) + punti.indices.map { punti[it] + lati[it] } + fine + punti.indices.reversed().map { punti[it] - lati[it] })
}

/** Dove sta il ginocchio tra [da] e [a], con le ossa lunghe [primo] e [secondo]; [verso] dice da che parte si piega. */
internal fun piega(da: Offset, a: Offset, primo: Float, secondo: Float, verso: Float): Offset {
  val d = (a - da).getDistance().coerceIn(abs(primo - secondo) + 0.1f, primo + secondo - 0.1f)
  val apre = acos(((primo * primo + d * d - secondo * secondo) / (2 * primo * d)).coerceIn(-1f, 1f))
  val angolo = atan2(a.y - da.y, a.x - da.x) + verso * apre
  return da + Offset(cos(angolo), sin(angolo)) * primo
}

/** Il piede in un punto del passo: a terra per [appoggio] del tempo, poi si alza e torna avanti. */
private fun passo(fase: Float, appoggio: Float, falcata: Float, alzata: Float): Offset {
  val f = fase.mod(1f)
  if (f < appoggio) return Offset(falcata * (0.5f - f / appoggio), 0f)
  val q = (f - appoggio) / (1 - appoggio)
  return Offset(falcata * (dolce(q) - 0.5f), -alzata * sin(q * PI.toFloat()))
}

/** Mette una figura con i piedi in ([x], [y]), girata dalla parte in cui va. */
internal fun DrawScope.figura(x: Float, y: Float, destra: Boolean, s: Float = 1f, disegna: () -> Unit) =
  withTransform({
    translate(x, y)
    scale(if (destra) s else -s, s, Offset.Zero)
  }) {
    disegna()
  }

internal fun pelle(m: Momento) = lerp(lerp(m.c.neve, Colori.finestra, 0.32f), m.c.terre[1], 0.08f + 0.06f * m.c.stelle)

/** Il pelo fulvo di volpi, cervi e tigri di casa. */
internal fun fulvo(m: Momento) = lerp(m.viva, Colori.finestra, 0.3f).let { lerp(it, m.c.terre[2], 0.12f + 0.2f * m.c.stelle) }

internal fun chiaro(m: Momento) = lerp(m.c.neve, m.c.terre[1], 0.08f + 0.12f * m.c.stelle)

// Quattro zampe

/** Le misure di un animale a quattro zampe: attacchi, ossa e passo. */
internal class Quadrupede(
  val spalla: Offset,
  val anca: Offset,
  val davanti: Pair<Float, Float>,
  val dietro: Triple<Float, Float, Float>,
  val largheDavanti: FloatArray,
  val larghePosteriori: FloatArray,
  val falcata: Float,
  val alzata: Float,
  val appoggio: Float,
  /** A che punto del passo sono: dietro e davanti, prima il lato lontano. */
  val fasi: List<Float>,
)

private val CAMMINA = listOf(0.5f, 0.75f, 0f, 0.25f)
private val TROTTA = listOf(0.5f, 0f, 0f, 0.5f)

internal val CERVO = Quadrupede(Offset(34f, -66f), Offset(-40f, -76f), 34f to 33f, Triple(27f, 29f, 31f), floatArrayOf(10f, 4.2f, 2.4f, 2.6f), floatArrayOf(14f, 8f, 3.4f, 2.6f), 44f, 9f, 0.64f, CAMMINA)
internal val VOLPE = Quadrupede(Offset(19f, -30f), Offset(-21f, -34f), 15.5f to 15.5f, Triple(13f, 14f, 13f), floatArrayOf(5.2f, 2.9f, 2.2f, 2.4f), floatArrayOf(7.5f, 4.4f, 2.4f, 2.3f), 34f, 7f, 0.5f, TROTTA)
internal val GATTO = Quadrupede(Offset(18f, -24f), Offset(-20f, -26f), 12.5f to 12.5f, Triple(11f, 12f, 9f), floatArrayOf(5f, 3f, 2.4f, 2.8f), floatArrayOf(7f, 4.4f, 2.6f, 2.8f), 24f, 5f, 0.62f, CAMMINA)

/** Le due zampe di un lato. [strada] è quanta ne ha fatta: così il piede a terra non scivola; ferma se [cammina] è 0. */
internal fun DrawScope.zampe(q: Quadrupede, strada: Float, vicine: Boolean, colore: Color, piede: Color, cammina: Float = 1f, basso: Color = colore) {
  val giro = strada * q.appoggio / q.falcata
  val lato = if (vicine) 2 else 0
  // La coscia è del colore del corpo, la zampa può essere più scura.
  val tinta = Brush.verticalGradient(listOf(colore, basso), q.spalla.y * 0.75f, q.spalla.y * 0.35f)
  val scosta = if (vicine) 0f else 5f
  fun a(fase: Float, x: Float) = passo(giro + fase, q.appoggio, q.falcata, q.alzata).let { Offset(x + scosta * 0.8f + it.x * cammina, it.y * cammina) }

  val dietro = a(q.fasi[lato], q.anca.x)
  val anca = q.anca + Offset(scosta, 0f)
  val tallone = dietro + Offset(-q.dietro.third * (0.16f - dietro.y * 0.02f), -q.dietro.third * 0.97f)
  val ginocchio = piega(anca, tallone, q.dietro.first, q.dietro.second, -1f)
  drawPath(fusto(listOf(anca, ginocchio, tallone, dietro - Offset(0f, q.larghePosteriori[3])), *q.larghePosteriori), tinta)
  zoccolo(dietro, q.larghePosteriori[3], piede)

  val avanti = a(q.fasi[lato + 1], q.spalla.x)
  val spalla = q.spalla + Offset(scosta, 0f)
  val polso = piega(spalla, avanti, q.davanti.first, q.davanti.second, -1f)
  val pastoia = avanti - Offset(0f, q.largheDavanti[3])
  drawPath(fusto(listOf(spalla, polso, lerp2(polso, pastoia, 0.6f), pastoia), *q.largheDavanti), tinta)
  zoccolo(avanti, q.largheDavanti[3], piede)
}

private fun lerp2(a: Offset, b: Offset, q: Float) = a + (b - a) * q

private fun DrawScope.zoccolo(dove: Offset, mezza: Float, colore: Color) =
  drawPath(forma(dove.x - mezza, dove.y - mezza * 2.2f, dove.x + mezza, dove.y - mezza * 2.2f, dove.x + mezza * 2f, dove.y, dove.x + mezza * 2f, dove.y, dove.x - mezza, dove.y, dove.x - mezza, dove.y), colore)

/** Ciuffi di pelo lungo un bordo: trattini che seguono [da] - [a]. */
private fun DrawScope.ciuffi(colore: Color, largo: Float, lungo: Float, giro: Float, quanti: Int, da: Offset, a: Offset, alpha: Float = 1f) {
  for (i in 0 until quanti) {
    val dove = lerp2(da, a, (i + 0.5f) / quanti) + Offset((sorte(i, 501) - 0.5f) * lungo * 0.4f, (sorte(i, 502) - 0.5f) * lungo * 0.4f)
    drawLine(colore, dove, dove + Offset(lungo, 0f).girato(giro + (sorte(i, 503) - 0.5f) * 24), largo, StrokeCap.Round, alpha = alpha)
  }
}

// Il cervo sika, con le macchie sul dorso

internal val SAGOME_CERVO =
  mapOf(
    "cervo" to
      Sagoma(130, 70, 1.4f) { m ->
        // L'origine della figura è in (62, 112).
        val pelo = fulvo(m)
        val corpo = forma(8f, 22f, 26f, 9f, 60f, 14f, 94f, 6f, 112f, 14f, 116f, 32f, 108f, 50f, 84f, 58f, 58f, 56f, 36f, 52f, 14f, 50f, 5f, 36f)
        drawPath(corpo, Brush.verticalGradient(listOf(lerp(pelo, m.c.terre[3], 0.35f), pelo, lerp(pelo, chiaro(m), 0.55f)), 8f, 60f))
        clipPath(corpo) {
          drawOval(chiaro(m), Offset(-10f, 16f), Size(22f, 32f), alpha = 0.9f)
          drawOval(lerp(pelo, m.c.terre[3], 0.4f), Offset(84f, 26f), Size(34f, 40f), alpha = 0.18f)
          for (i in 0 until 26) drawOval(chiaro(m), Offset(24f + i % 9 * 9.4f + sorte(i, 511) * 4, 15f + i / 9 * 9f + sorte(i, 512) * 3), Size(4.4f, 3.2f), alpha = 0.75f)
        }
        drawPath(forma(10f, 20f, 2f, 26f, 1f, 38f, 6f, 36f, 11f, 28f), lerp(pelo, m.c.terre[3], 0.3f))
      },
    "cervo-testa" to
      Sagoma(120, 130, 1.4f) { m -> testaCervo(m, corna = true) },
    "cerva-testa" to
      Sagoma(120, 130, 1.4f) { m -> testaCervo(m, corna = false) },
  )

private fun DrawScope.testaCervo(m: Momento, corna: Boolean) {
  val pelo = fulvo(m)
  val scuro = lerp(pelo, m.c.terre[3], 0.55f)
  if (corna) {
    val osso = lerp(m.c.neve, m.c.terre[2], 0.35f)
    for ((dx, tinta) in listOf(7f to lerp(osso, m.c.terre[3], 0.35f), 0f to osso)) {
      drawPath(fusto(listOf(Offset(44f + dx, 82f), Offset(34f + dx, 62f), Offset(30f + dx, 40f), Offset(40f + dx, 18f), Offset(50f + dx, 6f)), 3.2f, 2.8f, 2.5f, 1.9f, 0.7f), tinta)
      drawPath(fusto(listOf(Offset(40f + dx, 73f), Offset(52f + dx, 62f), Offset(58f + dx, 50f)), 2.3f, 1.8f, 0.6f), tinta)
      drawPath(fusto(listOf(Offset(30f + dx, 46f), Offset(44f + dx, 40f), Offset(54f + dx, 28f)), 2.1f, 1.7f, 0.6f), tinta)
      drawPath(fusto(listOf(Offset(35f + dx, 27f), Offset(26f + dx, 17f), Offset(24f + dx, 6f)), 1.8f, 1.4f, 0.5f), tinta)
    }
  }
  fun orecchio(dx: Float, tinta: Color) {
    drawPath(forma(40f + dx, 88f, 40f + dx, 88f, 28f + dx, 82f, 14f + dx, 70f, 12f + dx, 68f, 16f + dx, 82f, 30f + dx, 94f), tinta)
    drawPath(forma(36f + dx, 87f, 26f + dx, 82f, 17f + dx, 73f, 20f + dx, 83f, 30f + dx, 90f), chiaro(m), alpha = 0.6f)
  }
  orecchio(8f, scuro)
  drawPath(forma(34f, 92f, 42f, 82f, 56f, 80f, 72f, 90f, 86f, 97f, 91f, 104f, 87f, 110f, 72f, 111f, 56f, 113f, 40f, 112f, 32f, 104f), Brush.verticalGradient(listOf(lerp(pelo, scuro, 0.4f), pelo), 80f, 112f))
  drawPath(forma(87f, 104f, 86f, 110f, 72f, 111f, 56f, 113f, 48f, 111f, 62f, 106f, 76f, 105f), chiaro(m), alpha = 0.85f)
  drawPath(forma(84f, 97f, 91f, 100f, 91f, 105f, 85f, 104f), m.c.terre[3])
  drawPath(tratto(89f, 107f, 80f, 107.5f, 74f, 105.5f), scuro, style = Stroke(1.2f, cap = StrokeCap.Round))
  drawOval(chiaro(m), Offset(54f, 88f), Size(12f, 9f), alpha = 0.55f)
  drawOval(m.c.terre[3], Offset(56f, 89f), Size(8f, 6.5f))
  drawCircle(Colori.stella, 1.2f, Offset(61f, 91f))
  orecchio(0f, lerp(pelo, scuro, 0.25f))
}

/** [bruca] da 0, a testa alta, a 1, con il muso nell'erba. */
internal fun Palco.cervo(x: Float, y: Float, strada: Float, destra: Boolean, s: Float, bruca: Float, corna: Boolean, cammina: Float = 1f, seme: Int = 0) =
  figura(x, y, destra, s) {
    val pelo = fulvo(m)
    val lontano = lerp(pelo, c.terre[3], 0.5f)
    zampe(CERVO, strada, vicine = false, lontano, c.terre[3], cammina)
    val su = sin(strada * CERVO.appoggio / CERVO.falcata * PIENO * 2) * 1.4f * cammina
    val nuca = lerp2(Offset(64f, -136f), Offset(82f, -44f), bruca) + Offset(sin(bruca * PI.toFloat()) * 22, su)
    val mezzo = lerp2(Offset(54f, -112f), Offset(68f, -66f), bruca)
    drawPath(fusto(listOf(Offset(34f, -88f + su), mezzo, nuca), 19f, 12f, 9f), Brush.linearGradient(listOf(lerp(pelo, c.terre[3], 0.25f), pelo, lerp(pelo, chiaro(m), 0.4f)), mezzo + Offset(-14f, -6f), mezzo + Offset(14f, 6f)))
    sagoma("cervo", -62f, -112f + su)
    zampe(CERVO, strada, vicine = true, pelo, c.terre[3], cammina)
    // Un orecchio che scatta: la testa ha un fremito.
    val fremito = evento(t, 5.3f, 0.5f, seme * 1.7f)?.let { sin(it * 25) * 3 * (1 - it) } ?: 0f
    val mastica = if (bruca > 0.9f) sin(t * 6) * 1.6f else 0f
    sagoma(if (corna) "cervo-testa" else "cerva-testa", nuca.x - 42, nuca.y - 98, giro = 2 + bruca * 58 + fremito + mastica, perno = Offset(42f, 98f))
  }

// La volpe

internal val SAGOME_VOLPE =
  mapOf(
    "volpe" to
      Sagoma(74, 38, 1.4f) { m ->
        // L'origine della figura è in (36, 56).
        val pelo = fulvo(m)
        val corpo = forma(6f, 14f, 16f, 8f, 36f, 10f, 56f, 6f, 68f, 12f, 71f, 22f, 64f, 32f, 50f, 33f, 34f, 30f, 18f, 30f, 7f, 24f)
        drawPath(corpo, Brush.verticalGradient(listOf(lerp(pelo, m.c.terre[3], 0.25f), pelo, lerp(pelo, chiaro(m), 0.3f)), 6f, 34f))
        clipPath(corpo) { drawOval(chiaro(m), Offset(52f, 20f), Size(26f, 18f), alpha = 0.9f) }
        ciuffi(lerp(pelo, m.c.terre[3], 0.3f), 1f, 5f, 160f, 22, Offset(12f, 14f), Offset(62f, 13f), 0.5f)
      },
    "volpe-testa" to
      Sagoma(56, 46, 1.4f) { m ->
        // Il collo si attacca in (14, 32).
        val pelo = fulvo(m)
        val nero = m.c.terre[3]
        drawPath(forma(26f, 20f, 27f, 4f, 27f, 4f, 35f, 10f, 37f, 22f), lerp(pelo, nero, 0.45f))
        drawPath(forma(5f, 33f, 10f, 20f, 22f, 14f, 34f, 18f, 44f, 27f, 53f, 31f, 53f, 34f, 42f, 37f, 28f, 42f, 14f, 43f), Brush.verticalGradient(listOf(lerp(pelo, nero, 0.15f), pelo), 14f, 42f))
        // La guancia e la gola bianche, sfrangiate.
        drawPath(forma(51f, 34f, 42f, 37f, 28f, 42f, 14f, 44f, 14f, 44f, 17f, 38f, 13f, 36f, 13f, 36f, 21f, 34f, 30f, 32f, 40f, 32f), chiaro(m))
        drawPath(forma(16f, 20f, 15f, 1f, 15f, 1f, 26f, 8f, 29f, 19f, 29f, 19f, 22f, 16f), pelo)
        drawPath(forma(18.5f, 18f, 18f, 7f, 18f, 7f, 24f, 11f, 25.5f, 17f), nero, alpha = 0.75f)
        drawPath(forma(30f, 24.5f, 35f, 23f, 38f, 26f, 33f, 27f), nero)
        drawCircle(Colori.stella, 0.7f, Offset(34.5f, 24.6f))
        drawCircle(nero, 2.1f, Offset(53f, 31.5f))
        drawPath(tratto(51f, 34.5f, 44f, 35.5f, 39f, 34f), nero, style = Stroke(0.9f, cap = StrokeCap.Round))
      },
  )

internal fun Palco.volpe(x: Float, y: Float, strada: Float, destra: Boolean, s: Float, corre: Float) =
  figura(x, y, destra, s) {
    val pelo = fulvo(m)
    val calza = lerp(pelo, c.terre[3], 0.75f)
    val giro = strada * VOLPE.appoggio / VOLPE.falcata * PIENO
    val su = -abs(sin(giro)) * 3 * corre
    zampe(VOLPE, strada, vicine = false, lerp(calza, c.terre[3], 0.4f), c.terre[3], corre)
    // La coda resta indietro e ondeggia.
    val coda = List(5) { i -> Offset(-26f - i * 11.5f, -38 + su + i * 1.5f + sin(giro * 0.5f + t * 1.6f - i * 0.8f) * i * 1.7f + (1 - corre) * i * 3f) }
    val folta = fusto(coda, 3f, 6.5f, 8.5f, 7f, 1.2f)
    drawPath(folta, pelo)
    drawPath(Path.combine(PathOperation.Intersect, folta, Path().apply { addOval(Rect(coda[4] + Offset(1f, 0f), 15f)) }), chiaro(m))
    sagoma("volpe", -36f, -56f + su)
    zampe(VOLPE, strada, vicine = true, pelo, c.terre[3], corre, basso = calza)
    // Da ferma alza la testa e ascolta, di qua e di là.
    sagoma("volpe-testa", 13f + (1 - corre) * 2, -78f + su * 0.6f - (1 - corre) * 7, giro = corre * 8 - (1 - corre) * (8 + 7 * sin(t * 1.7f)), perno = Offset(14f, 32f))
  }

// Il gatto

internal val SAGOME_GATTO =
  mapOf(
    "gatto" to
      Sagoma(74, 34, 1.4f) { m ->
        // L'origine della figura è in (36, 46).
        val pelo = nerofumo(m)
        val corpo = forma(5f, 14f, 16f, 7f, 36f, 10f, 54f, 7f, 66f, 11f, 70f, 20f, 62f, 28f, 44f, 28f, 26f, 27f, 10f, 27f)
        drawPath(corpo, Brush.verticalGradient(listOf(lerp(pelo, m.c.aria[1], 0.35f), pelo, m.c.terre[3]), 6f, 26f))
        clipPath(corpo) { for (i in 0..7) drawPath(tratto(14f + i * 6.4f, 5f, 11f + i * 6.4f, 12f, 13f + i * 6.4f, 19f), m.c.terre[3], alpha = 0.7f, style = Stroke(2f, cap = StrokeCap.Round)) }
      },
    "gatto-testa" to
      Sagoma(46, 40, 1.4f) { m -> a(3f, 0f) { musoGatto(m) } },
    "seduto" to
      Sagoma(80, 100) { m ->
        val pelo = nerofumo(m)
        val corpo = forma(38f, 36f, 52f, 36f, 60f, 52f, 60f, 74f, 62f, 98f, 62f, 98f, 22f, 98f, 12f, 88f, 14f, 70f, 26f, 52f)
        drawPath(corpo, Brush.horizontalGradient(listOf(m.c.terre[3], pelo, lerp(pelo, m.c.aria[1], 0.3f)), 14f, 62f))
        clipPath(corpo) {
          for (i in 0..5) drawPath(tratto(10f, 60f + i * 6.5f, 22f, 58f + i * 6.5f, 32f, 63f + i * 6f), m.c.terre[3], alpha = 0.6f, style = Stroke(2.2f, cap = StrokeCap.Round))
          drawPath(forma(46f, 44f, 58f, 46f, 58f, 66f, 50f, 70f, 45f, 58f), chiaro(m), alpha = 0.5f)
        }
        // La coscia e le zampe davanti.
        drawPath(tratto(20f, 96f, 18f, 80f, 30f, 74f, 40f, 84f, 40f, 96f), m.c.terre[3], style = Stroke(1.6f, cap = StrokeCap.Round))
        drawPath(tratto(51f, 72f, 51f, 96f), m.c.terre[3], style = Stroke(1.4f, cap = StrokeCap.Round))
        for (x in listOf(43f, 53f)) drawPath(forma(x, 98f, x + 1, 93f, x + 10, 93f, x + 11, 98f, x + 11, 98f), lerp(pelo, chiaro(m), 0.5f))
        drawLine(m.viva, Offset(37f, 41f), Offset(56f, 42f), 3.6f, StrokeCap.Round)
        drawCircle(Colori.finestra, 2.6f, Offset(49f, 45f))
        a(28f, 4f) { musoGatto(m) }
      },
  )

private fun nerofumo(m: Momento) = lerp(m.c.terre[3], m.c.terre[1], 0.35f)

/** Di tre quarti: guarda verso chi guarda. Il collo è in (16, 30). */
private fun DrawScope.musoGatto(m: Momento) {
  val pelo = nerofumo(m)
  for ((x, v) in listOf(6f to 1f, 34f to -1f)) {
    drawPath(forma(x - v * 2, 17f, x - v, 0f, x - v, 0f, x + v * 11, 9f, x + v * 9, 16f), pelo)
    drawPath(forma(x, 13f, x + v * 0.6f, 4f, x + v * 0.6f, 4f, x + v * 7, 10f), lerp(m.viva, m.c.neve, 0.35f), alpha = 0.55f)
  }
  drawPath(forma(2f, 20f, 8f, 10f, 20f, 8f, 32f, 10f, 38f, 20f, 33f, 30f, 20f, 35f, 7f, 30f), Brush.radialGradient(listOf(lerp(pelo, m.c.aria[1], 0.3f), pelo), Offset(20f, 14f), 24f))
  for (i in -1..1) drawLine(m.c.terre[3], Offset(20f + i * 4, 9f), Offset(20f + i * 3, 14f), 1.6f, StrokeCap.Round)
  drawPath(forma(14f, 26f, 20f, 23f, 26f, 26f, 25f, 32f, 20f, 34f, 15f, 32f), chiaro(m), alpha = 0.75f)
  for (x in listOf(12f, 28f)) {
    drawOval(Colori.finestra, Offset(x - 4, 17f), Size(8f, 7f))
    drawOval(m.c.terre[3], Offset(x - 1.2f, 17.3f), Size(2.4f, 6.4f))
    drawCircle(Colori.stella, 0.8f, Offset(x + 1, 19f))
  }
  drawPath(triangolo(Offset(18f, 25.5f), Offset(22f, 25.5f), Offset(20f, 28f)), m.viva)
  drawPath(tratto(16.5f, 30f, 18.5f, 31f, 20f, 28.5f, 21.5f, 31f, 23.5f, 30f), m.c.terre[3], style = Stroke(1f, cap = StrokeCap.Round))
  for (v in listOf(-1f, 1f)) for (k in 0..1) drawLine(m.c.neve, Offset(20 + v * 6, 28f + k * 2), Offset(20 + v * 20, 26f + k * 5), 0.7f, alpha = 0.7f)
}

internal fun Palco.gatto(x: Float, y: Float, strada: Float, destra: Boolean, s: Float) =
  figura(x, y, destra, s) {
    val pelo = nerofumo(m)
    val giro = strada * GATTO.appoggio / GATTO.falcata * PIENO
    zampe(GATTO, strada, vicine = false, c.terre[3], c.terre[3])
    drawPath(fusto(List(5) { i -> Offset(-27f - sin(i * 0.75f) * 15f + sin(t * 1.8f - i * 0.6f) * i * 1.2f, -34f - i * i * 1.9f) }, 3.2f, 3.2f, 3f, 2.8f, 2.4f), pelo)
    sagoma("gatto", -36f, -46f + sin(giro * 2) * 0.7f)
    zampe(GATTO, strada, vicine = true, pelo, lerp(pelo, chiaro(m), 0.4f))
    drawPath(fusto(listOf(Offset(18f, -36f), Offset(30f, -42f)), 8f, 7f), pelo)
    sagoma("gatto-testa", 11f, -69f + sin(giro * 2 + 1) * 0.9f, scala = 0.78f, perno = Offset(23f, 26f))
  }

/** Seduto, con i piedi in ([x], [y]): muove la coda e sbatte gli occhi. */
internal fun Palco.gattoSeduto(x: Float, y: Float, s: Float, sfasa: Float = 0f) =
  a(x, y, s) {
    codaSeduta(0f, 0f)
    sagoma("seduto", -40f, -98f)
    if (evento(t, 4.1f, 0.2f, sfasa) != null) for (o in listOf(3f, 19f)) drawOval(nerofumo(m), Offset(o - 4.6f, -77.6f), Size(9.2f, 8.2f))
  }

/** La coda di chi sta seduto: gira attorno alle zampe e la punta si muove. */
internal fun Palco.codaSeduta(x: Float, y: Float) {
  val punta = sin(t * 2.1f) * 6
  drawPath(fusto(listOf(Offset(x - 22, y - 10), Offset(x - 36, y - 5), Offset(x - 48, y - 12 - punta * 0.4f), Offset(x - 56, y - 24 - punta)), 4.4f, 4.4f, 4f, 3f), nerofumo(m))
}

/** Il passo del ronin, in radianti, dopo [strada] pixel a grandezza [s]. */
internal fun passoRonin(strada: Float, s: Float) = strada / (s * 9.02f)

// Le persone

internal enum class Capo { PAGLIA, CHIGNON, CORTO, CAPPUCCIO }

internal enum class Porta { NIENTE, OMBRELLO, LANTERNA, BASTONE, FAGOTTO }

/** Un passante: di che colore è vestito, cosa ha in testa e cosa porta. */
internal class Persona(val abito: Color, val fascia: Color, val capo: Capo, val porta: Porta = Porta.NIENTE, val sopra: Color = abito, val lungo: Boolean = true)

/** Alta 100, con i piedi nell'origine. Le gambe si piegano davvero e la veste segue le ginocchia. */
internal fun Palco.persona(x: Float, y: Float, strada: Float, destra: Boolean, s: Float, p: Persona, cammina: Float = 1f) =
  figura(x, y, destra, s) {
    val falcata = if (p.lungo) 26f else 34f
    val appoggio = 0.6f
    val fase = strada * appoggio / falcata
    val scarpa = lerp(c.terre[3], c.terre[2], 0.5f)
    val buio = lerp(p.abito, c.terre[3], 0.45f)
    val su = abs(sin(fase * PIENO)) * -1.6f * cammina
    val anca = Offset(0f, -47f + su)
    val piedi = List(2) { i -> passo(fase + i * 0.5f, appoggio, falcata * cammina, 6f * cammina).let { Offset(it.x + (if (cammina < 0.5f) (i * 6 - 3f) else 0f), it.y) } }
    val ginocchia = piedi.map { piega(anca, it - Offset(0f, 4f), 22f, 21.5f, -1f) }
    fun gamba(i: Int, tinta: Color) {
      drawPath(fusto(listOf(anca, ginocchia[i], piedi[i] - Offset(0f, 3f)), 6f, 4.6f, 3f), tinta)
      // Il piede, con il calzino bianco e il sandalo.
      val f = piedi[i]
      drawPath(forma(f.x - 4, f.y - 6, f.x + 2, f.y - 6, f.x + 9, f.y - 2, f.x + 9, f.y - 1, f.x - 4, f.y - 1), chiaro(m))
      drawRect(scarpa, Offset(f.x - 5, f.y - 1.6f), Size(15f, 2.2f))
    }
    val oscilla = sin(fase * PIENO) * 9 * cammina
    // Il braccio lontano, che va al contrario del vicino.
    braccio(Offset(1f, -76f + su), -oscilla, lerp(p.sopra, c.terre[3], 0.5f), 0.9f)
    gamba(1, buio)
    gamba(0, p.abito)
    if (p.lungo) {
      val avanti = maxOf(piedi[0].x, piedi[1].x, 2f)
      val indietro = minOf(piedi[0].x, piedi[1].x, -2f)
      val orlo = -9f
      val veste = forma(-8f, -58f + su, 8f, -58f + su, 9f, -44f + su, maxOf(8f, ginocchia.maxOf { it.x } + 2), -26f, avanti + 6, orlo, avanti + 6, orlo, (avanti + indietro) / 2, orlo + 2.5f, indietro - 5, orlo - 1, indietro - 5, orlo - 1, minOf(-9f, ginocchia.minOf { it.x } - 5), -27f, -10f, -46f + su)
      drawPath(veste, Brush.horizontalGradient(listOf(buio, p.abito, lerp(p.abito, chiaro(m), 0.14f)), -14f, 14f))
      drawPath(tratto(5f, -56f + su, 6f, -34f, avanti - 1, orlo), buio, style = Stroke(1.3f, cap = StrokeCap.Round))
    }
    // Il busto, il collo della veste e la fascia.
    drawPath(forma(-8f, -56f + su, -10f, -68f + su, -7f, -79f + su, 1f, -82f + su, 7f, -78f + su, 9f, -67f + su, 8f, -55f + su, 8f, -55f + su, -8f, -55f + su), Brush.horizontalGradient(listOf(lerp(p.sopra, c.terre[3], 0.4f), p.sopra), -10f, 6f))
    drawPath(tratto(0f, -82f + su, 6f, -74f + su, 6f, -62f + su), chiaro(m), style = Stroke(1.8f, cap = StrokeCap.Round))
    drawRoundRect(p.fascia, Offset(-9f, -62f + su), Size(18f, if (p.capo == Capo.CHIGNON) 11f else 5f), CornerRadius(2f))
    if (p.capo == Capo.CHIGNON) drawRoundRect(lerp(p.fascia, c.terre[3], 0.2f), Offset(-13f, -64f + su), Size(7f, 14f), CornerRadius(2f))
    testa(p, Offset(2f, -90f + su))
    when (p.porta) {
      Porta.OMBRELLO -> {
        val mano = Offset(9f, -66f + su)
        ombrello(mano, p.fascia, su)
        braccioA(Offset(-1f, -76f + su), mano, p.sopra)
      }
      Porta.LANTERNA -> {
        val mano = Offset(16f, -58f + su)
        val dondola = sin(t * 2.2f + strada * 0.05f) * 7
        drawLine(c.terre[3], mano, mano + Offset(0f, 7f).girato(dondola), 1f)
        a(mano.x, mano.y, giro = dondola) {
          drawCircle(Brush.radialGradient(listOf(Colori.finestra.copy(alpha = 0.55f), Colori.finestra.copy(alpha = 0f)), Offset(0f, 15f), 42f), 42f, Offset(0f, 15f))
          drawRoundRect(lerp(Colori.finestra, m.viva, 0.25f), Offset(-6.5f, 7f), Size(13f, 17f), CornerRadius(5f))
          for (k in 0..2) drawLine(m.viva, Offset(-6f, 11f + k * 4), Offset(6f, 11f + k * 4), 0.7f, alpha = 0.6f)
          for (yy in listOf(6f, 23.5f)) drawRect(c.terre[3], Offset(-4f, yy), Size(8f, 2f))
        }
        braccioA(Offset(-1f, -76f + su), mano, p.sopra)
      }
      Porta.BASTONE -> {
        val mano = Offset(13f + oscilla * 0.5f, -58f + su)
        drawLine(lerp(c.terre[2], c.terre[1], 0.5f), mano + Offset(-1f, -30f), Offset(mano.x + 3 + oscilla * 0.4f, 0f), 2.4f, StrokeCap.Round)
        braccioA(Offset(-1f, -76f + su), mano, p.sopra)
      }
      Porta.FAGOTTO -> {
        drawPath(forma(-10f, -80f + su, -20f, -78f + su, -23f, -64f + su, -17f, -54f + su, -9f, -58f + su), p.fascia)
        drawPath(tratto(-12f, -78f + su, -3f, -82f + su, 7f, -72f + su), p.fascia, style = Stroke(2.6f, cap = StrokeCap.Round))
        braccio(Offset(-1f, -76f + su), oscilla, p.sopra)
      }
      Porta.NIENTE -> braccio(Offset(-1f, -76f + su), oscilla, p.sopra)
    }
  }

private fun Palco.braccio(spalla: Offset, oscilla: Float, tinta: Color, s: Float = 1f) = braccioA(spalla, spalla + Offset(3f + oscilla, 27.3f - abs(oscilla) * 0.3f) * s, tinta)

/** Il braccio con la manica larga, che pende dal polso. */
internal fun Palco.braccioA(spalla: Offset, mano: Offset, tinta: Color) {
  val gomito = piega(spalla, mano, 14f, 14f, 1f)
  drawCircle(pelle(m), 2.7f, mano)
  val polso = mano + mano.verso(gomito) * 3f
  drawPath(curva(listOf(spalla + Offset(-5f, 0f), spalla + Offset(4f, -2f), polso + Offset(2f, -3f), polso + Offset(2f, -3f), polso + Offset(-1f, 11f), polso + Offset(-1f, 11f), gomito + Offset(-5f, 9f), gomito + Offset(-6f, 0f))), tinta)
  drawPath(curva(listOf(spalla + Offset(-5f, 2f), gomito + Offset(-6f, 1f), gomito + Offset(-5f, 9f), polso + Offset(-1f, 11f)), chiusa = false), lerp(tinta, c.terre[3], 0.5f), style = Stroke(1.1f, cap = StrokeCap.Round))
}

internal fun Palco.testa(p: Persona, o: Offset) {
  val pelle = pelle(m)
  val capelli = lerp(c.terre[3], c.terre[2], 0.25f)
  drawPath(fusto(listOf(o + Offset(-2f, 4f), o + Offset(-1.5f, 11f)), 2.8f, 3.2f), lerp(pelle, c.terre[3], 0.2f))
  // Il profilo: fronte, naso, labbra e mento.
  drawPath(curva(listOf(-6f to -3f, -2f to -8f, 4f to -7f, 6f to -3f, 6.2f to -0.6f, 8.6f to 1.8f, 6.6f to 2.6f, 7f to 4.4f, 6f to 5f, 5f to 7.6f, 1f to 7.8f, -3f to 5f).map { o + Offset(it.first, it.second) }), pelle)
  if (p.capo == Capo.PAGLIA) {
    cappelloDiPaglia(o + Offset(1f, -4f), 0.55f)
    return
  }
  if (p.capo == Capo.CAPPUCCIO) {
    drawPath(curva(listOf(5f to -8f, 0f to -11f, -7f to -8f, -10f to 0f, -9f to 9f, -2f to 10f, 0f to 6f, -1f to 0f, 1f to -5f).map { o + Offset(it.first, it.second) }), p.sopra)
    return
  }
  drawPath(curva(listOf(5.6f to -5.4f, 3f to -9f, -3f to -9.6f, -7.6f to -5f, -7.4f to 1f, -4.4f to 5f, -2.6f to 2f, -1.4f to 1.4f, -0.8f to -2.4f).map { o + Offset(it.first, it.second) }), capelli)
  if (p.capo == Capo.CHIGNON) {
    drawOval(capelli, o + Offset(-10.5f, -12.5f), Size(10f, 9f))
    drawLine(Colori.finestra, o + Offset(-12f, -13f), o + Offset(-1f, -6f), 1.3f, StrokeCap.Round)
    for (k in 0..2) drawCircle(m.viva, 1.6f, o + Offset(-1.5f + k * 1.8f, -9.5f + (k % 2) * 1.6f))
  }
  drawLine(c.terre[3], o + Offset(3.6f, -1f), o + Offset(5.6f, -0.8f), 1.1f, StrokeCap.Round)
  drawLine(m.viva, o + Offset(5.4f, 4.2f), o + Offset(6.8f, 4.2f), 1.2f, StrokeCap.Round)
}

private fun Palco.ombrello(mano: Offset, tinta: Color, su: Float) {
  val cima = Offset(5f, -122f + su)
  drawLine(lerp(c.terre[1], c.neve, 0.3f), mano + Offset(0f, 5f), cima, 1.6f, StrokeCap.Round)
  val orlo = List(7) { i -> Offset(cima.x + (i - 3) * 12.4f, -101f + su + (if (i % 2 == 0) 0f else -1.6f) - (3 - abs(i - 3)) * 0.9f) }
  val carta =
    Path().apply {
      moveTo(cima.x, cima.y)
      quadraticTo(cima.x - 26, cima.y + 5, orlo[0].x, orlo[0].y)
      for (i in 1..6) quadraticTo((orlo[i - 1].x + orlo[i].x) / 2, orlo[i].y - 3, orlo[i].x, orlo[i].y)
      quadraticTo(cima.x + 26, cima.y + 5, cima.x, cima.y)
      close()
    }
  drawPath(carta, Brush.horizontalGradient(listOf(lerp(tinta, c.terre[3], 0.4f), tinta, lerp(tinta, chiaro(m), 0.25f)), orlo[0].x, orlo[6].x))
  for (i in 1..5) drawLine(c.terre[3], cima, orlo[i], 0.9f, alpha = 0.45f)
  drawPath(curva(List(5) { i -> cima + Offset((i - 2) * 9f, 11f - (2 - abs(i - 2)) * 2.6f) }, chiusa = false), chiaro(m), alpha = 0.7f, style = Stroke(2.6f))
  drawLine(c.terre[3], cima, cima - Offset(0f, 4f), 2.4f, StrokeCap.Round)
}

/** Il cappello di paglia, con l'intreccio: [o] è il centro della tesa. */
private fun DrawScope.cappello(m: Momento, o: Offset, s: Float) {
  val paglia = lerp(lerp(m.c.neve, Colori.finestra, 0.5f), m.c.terre[2], 0.3f + 0.25f * m.c.stelle)
  val cima = o + Offset(2f, -27f) * s
  fun p(x: Float, y: Float) = o + Offset(x, y) * s
  val falda = curva(listOf(p(-39f, 4f), p(-39f, 4f), p(-20f, -9f), cima, cima, p(24f, -9f), p(41f, 4f), p(41f, 4f), p(20f, 7.5f), p(0f, 8.5f), p(-20f, 7.5f)))
  drawPath(falda, Brush.horizontalGradient(listOf(lerp(paglia, m.c.terre[3], 0.6f), lerp(paglia, m.c.terre[3], 0.15f), paglia), o.x - 36 * s, o.x + 34 * s))
  for (i in -3..3) drawLine(m.c.terre[3], cima, p(i * 11f + 1, 7f - abs(i) * 0.9f), 0.8f * s, alpha = 0.35f)
  for (k in listOf(0.35f, 0.6f, 0.82f)) drawPath(curva(listOf(p(2 - 39 * k, -27 + 31 * k), p(2f, -27 + 35.5f * k), p(2 + 38 * k, -27 + 31 * k)), chiusa = false), m.c.terre[3], alpha = 0.3f, style = Stroke(1f * s))
}

private fun Palco.cappelloDiPaglia(o: Offset, s: Float) = cappello(m, o, s)

// Il ronin

internal const val RONIN = "ronin"

/** Il cappello, le spalle, la fascia e le due spade: l'origine della figura è in (60, 126). */
internal val SAGOMA_RONIN =
  Sagoma(124, 130, 1.5f) { m ->
    val nero = m.c.terre[3]
    val stoffa = lerp(nero, m.c.terre[1], 0.4f)
    val luce = lerp(stoffa, m.c.aria[2], 0.22f)
    // Le spade alla cintura, dietro: foderi, guardie e manici.
    for ((da, a, manico) in listOf(Triple(Offset(10f, 92f), Offset(76f, 68f), Offset(95f, 61f)), Triple(Offset(26f, 94f), Offset(74f, 75f), Offset(87f, 70f)))) {
      drawLine(lerp(nero, m.viva, 0.18f), da, a, 4.2f, StrokeCap.Round)
      drawLine(m.viva, a, manico, 4f, StrokeCap.Round)
      for (k in 1..4) lerp2(a, manico, k / 5f).let { drawLine(nero, it + Offset(-1.4f, -2f), it + Offset(1.4f, 2f), 1f) }
      drawLine(Colori.finestra, a + Offset(-1.4f, -4.6f), a + Offset(1.4f, 4.6f), 2.6f, StrokeCap.Round)
    }
    // Il busto, con la giacca incrociata.
    val busto = forma(46f, 84f, 42f, 64f, 46f, 46f, 60f, 42f, 72f, 47f, 76f, 62f, 73f, 84f, 73f, 84f, 46f, 84f)
    drawPath(busto, Brush.horizontalGradient(listOf(nero, stoffa, luce), 42f, 76f))
    drawPath(tratto(60f, 44f, 70f, 54f, 71f, 72f), chiaro(m), alpha = 0.8f, style = Stroke(2.2f, cap = StrokeCap.Round))
    drawPath(tratto(66f, 45f, 63f, 60f, 56f, 74f), nero, style = Stroke(1.6f, cap = StrokeCap.Round))
    drawRect(m.viva, Offset(45f, 74f), Size(29f, 6.5f))
    drawPath(forma(44f, 76f, 36f, 86f, 31f, 98f, 35f, 98f, 42f, 88f, 48f, 80f), m.viva)
    // La testa in ombra sotto il cappello, con la sciarpa.
    drawPath(forma(54f, 30f, 66f, 29f, 69f, 35f, 71.5f, 38f, 69f, 40f, 67f, 45f, 58f, 45f, 53f, 38f), lerp(pelle(m), nero, 0.45f))
    drawPath(forma(50f, 41f, 60f, 46f, 71f, 42f, 74f, 48f, 62f, 54f, 48f, 49f), lerp(m.viva, nero, 0.25f))
    cappello(m, Offset(60f, 33f), 0.84f)
    drawPath(tratto(54f, 37f, 60f, 47f, 67f, 38f), nero, style = Stroke(1.2f, cap = StrokeCap.Round))
  }

/** Con i piedi in ([x], [y]); [passo] è il cammino fatto, fermo se non cambia. [mano] è dove tiene quella vicina, se non pende. */
internal fun Palco.ronin(x: Float, y: Float, passo: Float, versoDestra: Boolean, s: Float = 1f, alpha: Float = 1f, mano: Offset? = null) {
  if (alpha <= 0f) return
  figura(x, y, versoDestra, s) {
    val fase = passo / PIENO
    val stoffa = lerp(c.terre[3], c.terre[1], 0.4f)
    val anca = Offset(0f, -46f)
    val su = -abs(sin(passo)) * 1.8f
    // Le gambe nei calzoni larghi, stretti alla caviglia.
    for (i in 1 downTo 0) {
      val f = passo(fase + i * 0.5f, 0.6f, 34f, 7f)
      val ginocchio = piega(anca + Offset(0f, su), f - Offset(0f, 5f), 21.5f, 20.5f, -1f)
      val tinta = if (i == 1) c.terre[3] else stoffa
      drawPath(fusto(listOf(ginocchio, f - Offset(0f, 4f)), 3.4f, 2.8f), lerp(chiaro(m), c.terre[3], if (i == 1) 0.6f else 0.35f), alpha)
      drawPath(fusto(listOf(anca + Offset(0f, su), ginocchio, lerp2(ginocchio, f, 0.55f)), 9f, 9.5f, 8f), tinta, alpha)
      if (i == 0) drawPath(curva(listOf(anca + Offset(3f, su), ginocchio + Offset(3f, 0f), lerp2(ginocchio, f, 0.55f) + Offset(3f, 0f)), chiusa = false), lerp(tinta, c.aria[2], 0.3f), alpha, Stroke(1.1f, cap = StrokeCap.Round))
      drawPath(forma(f.x - 4, f.y - 5, f.x + 3, f.y - 5, f.x + 9, f.y - 1.5f, f.x + 9, f.y, f.x + 9, f.y, f.x - 5, f.y, f.x - 5, f.y), c.terre[3], alpha)
    }
    // Il mantello, che il vento gonfia all'indietro.
    val onda = List(4) { i -> sin(t * 3.1f - i * 1.1f) * (1.5f + i * 1.6f) }
    drawPath(
      curva(listOf(Offset(-10f, -82f + su), Offset(4f, -84f + su), Offset(-2f, -62f + su), Offset(-6f, -40f + su + onda[1]), Offset(-12f, -24f + onda[2]), Offset(-12f, -24f + onda[2]), Offset(-24f, -22f + onda[3]), Offset(-34f, -30f + onda[3]), Offset(-34f, -30f + onda[3]), Offset(-24f, -50f + onda[1]), Offset(-17f, -68f + onda[0]))),
      Brush.linearGradient(listOf(lerp(stoffa, c.aria[2], 0.12f), c.terre[3]), Offset(-4f, -80f), Offset(-30f, -26f)),
      alpha,
    )
    sagoma(RONIN, -60f, -126f + su, alpha = alpha)
    // Il braccio vicino; di solito tiene il manico.
    val dove = mano ?: Offset(18f, -62f + su + sin(passo) * 1.5f)
    val spalla = Offset(-1f, -76f + su)
    val gomito = piega(spalla, dove, 17f, 17f, 1f)
    drawCircle(lerp(pelle(m), c.terre[3], 0.2f), 3.4f, dove, alpha)
    val polso = lerp2(dove, gomito, 0.25f)
    drawPath(curva(listOf(spalla + Offset(-6f, 1f), spalla + Offset(5f, -3f), polso + Offset(2f, -4f), polso + Offset(2f, -4f), polso + Offset(-1f, 10f), polso + Offset(-1f, 10f), gomito + Offset(-4f, 9f), gomito + Offset(-7f, 0f))), Brush.horizontalGradient(listOf(c.terre[3], stoffa, lerp(stoffa, c.aria[2], 0.25f)), -14f, 20f), alpha)
  }
}

internal fun DrawScope.pennello(p: Path, colore: Color, largo: Float, alpha: Float = 1f) = drawPath(p, colore, alpha, Stroke(largo, cap = StrokeCap.Round, join = StrokeJoin.Round))
