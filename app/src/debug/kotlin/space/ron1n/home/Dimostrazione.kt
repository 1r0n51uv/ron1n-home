package space.ron1n.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import space.ron1n.home.casa.Automazione
import space.ron1n.home.casa.Avviso
import space.ron1n.home.casa.AzioneBase
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.ComandoPs5
import space.ron1n.home.casa.Console
import space.ron1n.home.casa.ConsolePc
import space.ron1n.home.casa.Consumo
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.GIORNI
import space.ron1n.home.casa.GiocoPc
import space.ron1n.home.casa.GiocoPs5
import space.ron1n.home.casa.Giorno
import space.ron1n.home.casa.Ingrediente
import space.ron1n.home.casa.InterruttoreRobot
import space.ron1n.home.casa.LavoroBase
import space.ron1n.home.casa.Lettore
import space.ron1n.home.casa.LucePs5
import space.ron1n.home.casa.Meteo
import space.ron1n.home.casa.Pasti
import space.ron1n.home.casa.Pasto
import space.ron1n.home.casa.Piatto
import space.ron1n.home.casa.Previsione
import space.ron1n.home.casa.Ps5
import space.ron1n.home.casa.Punto
import space.ron1n.home.casa.Regola
import space.ron1n.home.casa.Regolazione
import space.ron1n.home.casa.Rifiuto
import space.ron1n.home.casa.Ritiro
import space.ron1n.home.casa.Robot
import space.ron1n.home.casa.Routine
import space.ron1n.home.casa.SceltaRobot
import space.ron1n.home.casa.Scena
import space.ron1n.home.casa.Storico
import space.ron1n.home.casa.Tempo
import space.ron1n.home.casa.Tipo
import space.ron1n.home.casa.Trofeo
import space.ron1n.home.casa.UltimoGioco
import space.ron1n.home.casa.VolumeRobot
import space.ron1n.home.nuvio.StatoNuvio
import space.ron1n.home.nuvio.Titolo

/** Il pannello con una casa inventata: i comandi cambiano solo lei. */
class Dimostrazione : MainActivity() {
  private val casa = MutableStateFlow(CASA)

  override val finta =
    Finta(casa, ::storico, ::locandina, StatoNuvio.Collegato(TITOLI)) { _, servizio, id, dati ->
      // Il tempo che ci mette un dispositivo vero a rispondere.
      delay(1200)
      casa.update { c ->
        c.copy(
          console =
            when (id) {
              c.accendePs5 -> c.console?.copy(stato = "on", ps5 = PS5)
              in PS5.comandi.values -> c.console?.copy(stato = "off", ps5 = null)
              else -> c.console
            },
          pc = if (id == c.accendePc) c.pc?.copy(stato = "aperta") else if (id == c.spegnePc) c.pc?.copy(stato = "spenta") else c.pc,
          lettori =
            c.lettori.map { l ->
              when {
                l.id != id -> l
                servizio == "media_pause" -> l.copy(stato = "paused", tempo = l.tempo?.run { copy(secondi = a(Instant.now(), true)) })
                servizio == "media_play" -> l.copy(stato = "playing", tempo = l.tempo?.copy(visto = Instant.now()))
                else -> l
              }
            },
          robot = c.robot.map { it.con(servizio, id, dati?.values?.firstOrNull()?.toString()?.trim('"')) },
          dispositivi =
            c.dispositivi.map { d ->
              when {
                d.id != id -> d
                d.tipo == Tipo.ROBOT ->
                  when (servizio) {
                    "start" -> d.copy(stato = "cleaning")
                    "pause" -> d.copy(stato = "paused")
                    "return_to_base" -> d.copy(stato = "docked")
                    else -> d
                  }
                else -> d.copy(stato = if (servizio == "turn_on") "on" else "off")
              }
            }
        )
      }
    }
}

/** Il robot dopo un comando su una sua entità. */
private fun Robot.con(servizio: String, id: String, valore: String?) =
  copy(
    scelte = scelte.map { if (it.id == id && servizio in setOf("select_option", "set_fan_speed")) it.copy(ora = valore) else it },
    base = base.map { if (it.id == id) it.copy(inCorso = servizio == "turn_on") else it },
    interruttori = interruttori.map { if (it.id == id) it.copy(acceso = servizio == "turn_on") else it },
    volume = volume?.let { if (it.id == id) it.copy(ora = valore?.toIntOrNull() ?: it.ora) else it },
  )

/** Una locandina inventata: un cielo e un sole, con i colori che dipendono dal nome. */
private fun locandina(nome: String): ByteArray {
  val tinta = (nome.hashCode() and 0xFFFF) % 360f
  fun colore(gradi: Float, luce: Float) = Color.HSVToColor(floatArrayOf((tinta + gradi) % 360f, 0.7f, luce))
  val disegno = createBitmap(200, 300)
  Canvas(disegno).run {
    drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 0f, 300f, colore(0f, 0.35f), colore(60f, 0.95f), Shader.TileMode.CLAMP) })
    drawCircle(130f, 170f, 45f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colore(90f, 1f) })
  }
  return ByteArrayOutputStream().also { disegno.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
}

private fun storico(prese: List<Consumo>): Map<String, Storico> {
  val adesso = System.currentTimeMillis()
  return prese.associate { p ->
    val base = p.watt ?: 0.0
    val punti = List(288) { i -> Punto(adesso - (288 - i) * 300_000L, base * (0.4 + 0.6 * abs(sin(i / 40.0 + base)))) }
    p.potenza to Storico(punti, List(GIORNI) { Giorno(LocalDate.now().minusDays(GIORNI - 1L - it), base * (12 + it) / 1000) })
  }
}

private val TITOLI =
  listOf(
    Titolo("tt0000001", "Serie di prova", "S1 E2 · mancano 26 min", "serie", 49),
    Titolo("tt0000002", "Film inventato", "mancano 1 h 12 min", "film", 35),
    Titolo("tt0000003", "Altra serie", "S3 E1 · mancano 8 min", "altra", 80),
    Titolo("tt0000004", "Documentario", "mancano 40 min", "documentario", 20),
  )

private val PS5 =
  Ps5(
    gradi = 58,
    ventola = 32,
    watt = 74,
    libero = 412,
    trofeo = Trofeo("Primo passo", "argento"),
    giochi = listOf("Gioco di prova", "Corsa inventata", "Avventura finta").map { GiocoPs5(it, it) },
    luci = LucePs5.entries,
    luce = LucePs5.BLU,
    comandi = ComandoPs5.entries.associateWith { "button.${it.fine}" },
  )

private val ROBOT =
  Robot(
    "vacuum.robot",
    listOf("Bagno", "Camera", "Cucina", "Soggiorno", "Studio").flatMap { s -> listOf("asp", "lav").map { Routine("button.${s}_$it", "$s $it", pronta = true) } },
    listOf(
      SceltaRobot("select.modo", Regolazione.MODO, listOf("vacuum", "mop", "vac_and_mop", "custom"), "vac_and_mop"),
      SceltaRobot("vacuum.robot", Regolazione.ASPIRAZIONE, listOf("quiet", "balanced", "turbo", "max", "max_plus"), "balanced"),
      SceltaRobot("select.acqua", Regolazione.ACQUA, listOf("off", "low", "medium", "high"), "medium"),
      SceltaRobot("select.percorso", Regolazione.PERCORSO, listOf("standard", "deep", "fast"), "standard"),
      SceltaRobot("select.svuotamento", Regolazione.SVUOTAMENTO, listOf("smart", "light", "balanced", "max"), "smart"),
    ),
    LavoroBase.entries.map { AzioneBase("switch.${it.name.lowercase()}", it, inCorso = it == LavoroBase.ASCIUGA, pronta = true) },
    trova = true,
    interruttori = listOf(InterruttoreRobot("switch.silenzio", "Non disturbare", true), InterruttoreRobot("switch.bambini", "Blocco bambini", false)),
    volume = VolumeRobot("number.volume", 60),
  )

private val CASA =
  Casa(
    scene = listOf("Esco", "Rientro", "Notte").map { Scena("scene.${it.lowercase()}", it, listOf("light.divano")) },
    dispositivi =
      listOf(
        Dispositivo("light.divano", "Luce divano", "Soggiorno", Tipo.LUCE, "on", 60, Regola(bianchi = true, colori = true)),
        Dispositivo("media_player.tv", "TV", "Soggiorno", Tipo.TV, "playing"),
        Dispositivo("light.piantana", "Piantana", "Soggiorno", Tipo.LUCE, "off"),
        Dispositivo("light.lampada", "Lampada", "Studio", Tipo.LUCE, "on"),
        Dispositivo("switch.scrivania", "Scrivania", "Studio", Tipo.PRESA, "on", watt = 82),
        Dispositivo("light.letto", "Luce letto", "Camera", Tipo.LUCE, "off"),
        Dispositivo("switch.stufetta", "Stufetta", "Bagno", Tipo.PRESA, "unavailable"),
        Dispositivo("vacuum.robot", "Robot", "Corridoio", Tipo.ROBOT, "docked", 100),
      ),
    lettori =
      listOf(
        Lettore("media_player.tv", "TV", "playing", "Serie di prova", "S1 E2", "serie", null, 16385, "remote.tv", Tempo(1520, 3100, Instant.now()))
      ),
    // Spenti tutti e due: Accendi li accende, e "Riposo" spegne la console.
    console =
      Console(
        "PlayStation",
        "off",
        null,
        null,
        212,
        40,
        listOf(3, 21, 88, 340),
        listOf(
          UltimoGioco("Gioco di prova", "gioco", 150, LocalDate.now().minusDays(1)),
          UltimoGioco("Corsa inventata", "corsa", 45, LocalDate.now().minusDays(3)),
          UltimoGioco("Avventura finta", "avventura", 210, LocalDate.now().minusDays(9)),
        ),
      ),
    pc =
      ConsolePc(
        "spenta",
        9200,
        listOf(
          GiocoPc("Regno di carta", 7260, Instant.now().minusSeconds(86_400), "regno"),
          GiocoPc("Stazione zero", 1310, Instant.now().minusSeconds(4 * 86_400), "stazione"),
          GiocoPc("Piccola fattoria", 630, Instant.now().minusSeconds(12 * 86_400), "fattoria"),
        ),
      ),
    robot = listOf(ROBOT),
    accendePs5 = "script.accendi_ps5",
    accendePc = "script.accendi_pc",
    spegnePc = "input_button.c0n50le_spegni_pc",
    riproduceSu = "media_player.tv",
    consumi =
      listOf(
        Consumo("Scrivania", "Studio", "sensor.scrivania", null, 82.0),
        Consumo("Frigorifero", "Cucina", "sensor.frigorifero", null, 46.0),
        Consumo("Lavatrice", "Bagno", "sensor.lavatrice", null, 310.0),
      ),
    automazioni = listOf(Automazione("automation.sera", "Luci la sera", attiva = true, raggiungibile = true)),
    meteo = Meteo("partlycloudy", 9, List(12) { Previsione(Instant.now().plusSeconds(3600L * it), "cloudy", 9 - it / 2) }, 4, 11),
    rifiuti =
      List(8) { i ->
        Ritiro(LocalDate.now().plusDays(i.toLong()), listOf(listOf(Rifiuto.PLASTICA, Rifiuto.UMIDO), listOf(Rifiuto.INDIFFERENZIATO), emptyList(), listOf(Rifiuto.UMIDO), listOf(Rifiuto.CARTA, Rifiuto.UMIDO), listOf(Rifiuto.VETRO), listOf(Rifiuto.LATTINE), listOf(Rifiuto.PLASTICA))[i])
      },
    pasti =
      Pasti(
        LocalDate.now(),
        listOf(
          Piatto(Pasto.COLAZIONE, LocalTime.of(8, 0), "Porridge ai mirtilli", 380, fatto = true, immagine = "porridge"),
          Piatto(Pasto.PRANZO, LocalTime.of(13, 0), "Insalata di farro", 540, fatto = true, immagine = "farro"),
          Piatto(
            Pasto.CENA,
            LocalTime.of(20, 30),
            "Pasta al pomodoro e basilico",
            620,
            immagine = "pasta",
            ingredienti = listOf(Ingrediente("Pasta", 90), Ingrediente("Passata di pomodoro", 150), Ingrediente("Basilico", 5), Ingrediente("Olio d'oliva", 10)),
            passi = listOf("Scalda l'olio e cuoci la passata per dieci minuti.", "Cuoci la pasta al dente e scolala.", "Salta tutto in padella e aggiungi il basilico."),
          ),
        ),
        listOf(Avviso("a", "Scongela il pesce", LocalDate.now().atTime(21, 0), LocalDate.now().plusDays(1), Pasto.PRANZO, "Merluzzo al forno")),
      ),
  )
