package space.ron1n.home.casa

import java.io.File
import java.nio.file.Files
import java.time.Instant
import java.time.LocalDate
import kotlin.time.Duration
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GiochiTest {
  private fun con(stati: String) = casa(applica(emptyMap(), Json.parseToJsonElement("""{"a":{$stati}}""").jsonObject), Registro())

  private val inGioco =
    con(
      """"sensor.console_pc":{"s":"in_gioco","a":{"minuti_totali":815,"giochi":[
      {"titolo":"Uno","minuti":215,"ultima":"2026-12-28T10:00:00Z","copertina":"https://esempio.it/uno.jpg"},
      {"titolo":"Due","minuti":600,"ultima":null,"copertina":"http://192.0.2.1/due.jpg"},{"minuti":3}]}}""",
    )

  private val accesa = Console("PS5", "playing", "Gioco", "https://esempio.it/g.png", 10, 25, listOf(1, 2, 3, 4))
  private val spenta = Console("PS5", "off", null, null, null, null, emptyList())
  private val muta = spenta.copy(stato = "unavailable")

  @Test
  fun `i giochi del PC con le ore`() {
    val pc = inGioco.pc!!
    assertTrue(pc.inGioco)
    assertEquals("In gioco · 3,5 h", pc.descrizione())
    assertEquals(815, pc.minutiTotali)
    assertEquals(GiocoPc("Uno", 215, Instant.parse("2026-12-28T10:00:00Z"), "https://esempio.it/uno.jpg"), pc.giochi[0])
    assertEquals(GiocoPc("Due", 600, null, null), pc.giochi[1])
    assertEquals(2, pc.giochi.size)
    assertNull(con("").pc)
    assertNull(con(""""sensor.console_pc":{"s":"unknown","a":{}}""").pc)
  }

  @Test
  fun `le ore si arrotondano per difetto`() {
    assertEquals(
      listOf(null, "1 min", "59 min", "1 h", "1,9 h", "9,9 h", "10 h", "120 h"),
      listOf(0, 1, 59, 60, 119, 599, 600, 7200).map(::ore),
    )
  }

  @Test
  fun `a PC spento o muto restano giochi, ore e copertine`() {
    val spento = con(""""sensor.console_pc":{"s":"spenta","a":{}}""").ricordando(inGioco).pc!!
    assertEquals(inGioco.pc!!.giochi, spento.giochi)
    assertEquals("Spento · 3,5 h", spento.descrizione())
    val muto = con(""""sensor.console_pc":{"s":"unavailable","a":{}}""").ricordando(inGioco).pc!!
    assertEquals(inGioco.pc!!.giochi, muto.giochi)
    assertFalse(muto.inGioco)
  }

  @Test
  fun `a PlayStation spenta o muta restano l'ultimo gioco, la copertina e i trofei`() {
    val prima = Casa(console = accesa).ricordando(Casa(), ADESSO)
    for (dopo in listOf(spenta, muta)) {
      val c = Casa(console = dopo).ricordando(prima, ADESSO).console!!
      assertNull(c.gioco)
      assertEquals(UltimoGioco("Gioco", "https://esempio.it/g.png", 0, OGGI), c.ultimo)
      assertEquals(listOf(1, 2, 3, 4), c.trofei)
      assertEquals(10, c.livello)
      assertEquals(dopo.stato, c.stato)
    }
    // Muta dopo essere stata spenta: è ancora spenta.
    val eraSpenta = Casa(console = spenta).ricordando(prima, ADESSO)
    assertEquals("off", Casa(console = muta).ricordando(eraSpenta).console!!.stato)
    // Un altro gioco senza copertina non prende quella di prima.
    val altro = Casa(console = accesa.copy(gioco = "Altro", copertina = null)).ricordando(prima, ADESSO).console!!
    assertEquals(UltimoGioco("Altro", null, 0, OGGI), altro.ultimo)
  }

  @Test
  fun `gli ultimi giochi restano con la durata della partita e il giorno`() {
    fun gioca(titolo: String, codice: String, minuti: Long) = Casa(console = accesa.copy(gioco = titolo, ps5 = Ps5(codice = codice, da = ADESSO.minusSeconds(minuti * 60))))
    // Il titolo arriva un attimo dopo il codice, ma il gioco è uno.
    val giocati = listOf(gioca(SENZA_NOME, "PPSA00001", 0), gioca("Uno", "PPSA00001", 90), gioca("Due", "PPSA00002", 30)).fold(Casa()) { prima, c -> c.ricordando(prima, ADESSO) }
    val c = Casa(console = spenta).ricordando(giocati, ADESSO.plusSeconds(3 * 86_400)).console!!
    assertFalse(c.accesa)
    assertEquals(listOf("Due" to 30, "Uno" to 90), c.recenti.map { it.titolo to it.minuti })
    assertEquals("1,5 h · oggi", c.recenti[1].giocato(OGGI))
    assertEquals("1,5 h · ieri", c.recenti[1].giocato(OGGI.plusDays(1)))
    assertEquals("30 min · 28 dic", c.ultimo!!.giocato(OGGI.plusDays(5)))
    assertNull(UltimoGioco("Tre", null).giocato(OGGI))
    // Anche se Home Assistant smette di conoscerla.
    assertEquals(c.recenti, Casa().ricordando(Casa(console = c), ADESSO).console!!.recenti)
    val tanti = (1..9).fold(Casa()) { prima, n -> gioca("Gioco $n", "PPSA0000$n", 1).ricordando(prima, ADESSO) }
    assertEquals(6, tanti.console!!.recenti.size)
  }

  @Test
  fun `un gioco di cui arriva solo il codice tiene il nome che aveva o lo prende dopo`() {
    fun gioca(titolo: String, codice: String) = Casa(console = accesa.copy(gioco = titolo, ps5 = Ps5(codice = codice)))
    val uno = gioca("Uno", "PPSA00001").ricordando(Casa(), ADESSO)
    // Dopo una riconnessione la console per un attimo non sa più il nome.
    val dopo = gioca(SENZA_NOME, "PPSA00001").ricordando(uno, ADESSO).console!!
    assertEquals("Uno", dopo.gioco)
    assertEquals(listOf("Uno"), dopo.recenti.map { it.titolo })
    // Due giochi mai visti restano due.
    val ignoti = gioca(SENZA_NOME, "PPSA00003").ricordando(gioca(SENZA_NOME, "PPSA00002").ricordando(uno, ADESSO), ADESSO)
    assertEquals(listOf("PPSA00003", "PPSA00002", "PPSA00001"), ignoti.console!!.recenti.map { it.codice })
    // Il nome arriva poi dall'elenco della console, anche a gioco chiuso.
    val chiuso = Casa(console = spenta.copy(stato = "on", nomi = mapOf("PPSA00002" to "Due"))).ricordando(ignoti, ADESSO).console!!
    assertNull(chiuso.gioco)
    assertEquals(listOf(SENZA_NOME, "Due", "Uno"), chiuso.recenti.map { it.titolo })
  }

  @Test
  fun `un gioco salvato senza nome lo ritrova anche a console spenta`() {
    val ricordo = leggiRicordo("""{"console":{"nome":"PS5","trofei":[],"recenti":[{"titolo":"PPSA00001","minuti":3,"codice":"PPSA00001"}]}}""")
    val spenta =
      con(
        """"binary_sensor.ps5_ps5_exporter":{"s":"unavailable","a":{}},"sensor.ps5_game":{"s":"unavailable","a":{}},"button.ps5_start_game":{"s":"unavailable","a":{}},
        "select.ps5_game_to_start":{"s":"unavailable","a":{"options":["Uno (Remake) (PPSA00001)","PPSA00002 (PPSA00002)"]}}""",
      )
    assertEquals(mapOf("PPSA00001" to "Uno (Remake)"), spenta.console!!.nomi)
    assertNull(spenta.console.ps5)
    assertEquals("Uno (Remake)", spenta.ricordando(ricordo, ADESSO).console!!.ultimo!!.titolo)
  }

  @Test
  fun `un codice salvato come titolo non si mostra più`() {
    val letto = leggiRicordo("""{"console":{"nome":"PS5","trofei":[],"recenti":[{"titolo":"PPSA00001","minuti":5,"codice":"PPSA00001"},{"titolo":"CUSA00002"},{"titolo":"Uno"}]}}""").console!!
    assertEquals(listOf(SENZA_NOME, SENZA_NOME, "Uno"), letto.recenti.map { it.titolo })
    assertEquals(listOf("PPSA00001", "CUSA00002", null), letto.recenti.map { it.codice })
  }

  @Test
  fun `il ricordo della versione di prima si legge ancora`() {
    val vecchio = leggiRicordo("""{"console":{"nome":"PS5","livello":10,"titolo":"Gioco","copertina":"https://esempio.it/g.png"}}""")
    assertEquals(listOf(UltimoGioco("Gioco", "https://esempio.it/g.png")), vecchio.console!!.recenti)
  }

  @Test
  fun `si accendono solo se Home Assistant ha lo script`() {
    val con = con(""""script.accendi_ps5":{"s":"off","a":{}},"script.accendi_pc":{"s":"unavailable","a":{}}""")
    assertEquals("script.accendi_ps5", con.accendePs5)
    assertNull(con.accendePc)
    assertNull(con.spegnePc)
    // Un pulsante mai premuto è `unknown`.
    assertEquals("input_button.c0n50le_spegni_pc", con(""""input_button.c0n50le_spegni_pc":{"s":"unknown","a":{}}""").spegnePc)
    assertTrue(inGioco.pc!!.acceso)
    assertFalse(inGioco.pc.copy(stato = "spenta").acceso)
  }

  @Test
  fun `il ricordo sopravvive al riavvio`() {
    val prima = Casa(console = accesa, pc = inGioco.pc).ricordando(Casa(), ADESSO)
    val dopo = leggiRicordo(prima.scriviRicordo())
    assertEquals(prima.console!!.recenti, dopo.console!!.recenti)
    assertEquals(prima.console.trofei, dopo.console.trofei)
    assertEquals("Stato non disponibile", dopo.console.descrizione())
    assertEquals(prima.pc!!.copy(stato = "spenta"), dopo.pc)
    assertEquals(Casa(), leggiRicordo(null))
    assertEquals(Casa(), leggiRicordo("rotto"))
    val senza = leggiRicordo(Casa(console = spenta).scriviRicordo()).console!!
    assertNull(senza.ultimo)
    assertNull(senza.livello)
  }

  @Test
  fun `le copertine restano sul tablet se si sa di cosa sono`() = runBlocking {
    val cartella: File = Files.createTempDirectory("immagini").toFile()
    val immagini = Immagini(cartella, massimo = 2, attesa = Duration.ZERO)
    var scaricate = 0
    val scarica: suspend (String) -> ByteArray? = { scaricate++; byteArrayOf(1, 2) }
    assertNull(immagini.leggi("https://esempio.it/a") { null })
    repeat(2) { assertArrayEquals(byteArrayOf(1, 2), immagini.leggi("https://esempio.it/a", scarica)) }
    assertEquals(1, scaricate)
    assertArrayEquals(byteArrayOf(1, 2), immagini.leggi("https://esempio.it/a") { null })
    repeat(2) { immagini.leggi("/api/image_proxy/x?token=1", scarica) }
    assertEquals(3, scaricate)
    for (n in 1..4) immagini.leggi("https://esempio.it/$n", scarica)
    assertEquals(2, cartella.listFiles()!!.size)
    // Un intoppo passeggero non fa perdere la copertina.
    var intoppi = 2
    assertArrayEquals(byteArrayOf(3), immagini.leggi("https://esempio.it/intoppo") { if (intoppi-- > 0) null else byteArrayOf(3) })
    // Quelle di Home Assistant cambiano chiave, ma il contenuto è lo stesso.
    val copertina = "/api/image_proxy/x?token=1".di("console · Gioco")
    immagini.leggi(copertina, scarica)
    assertArrayEquals(byteArrayOf(1, 2), immagini.leggi("/api/image_proxy/x?token=2".di("console · Gioco")) { null })
    assertNull(immagini.leggi("/api/image_proxy/x?token=1".di("console · Altro")) { null })
    assertEquals("https://esempio.it/a", "https://esempio.it/a".di("Gioco"))
    cartella.deleteRecursively()
    Unit
  }

  @Test
  fun `a TV spenta resta l'ultima cosa vista, anche dopo un riavvio`() {
    val tv = Lettore("media_player.tv", "TV", "playing", "Serie", "S1 E2", "https://esempio.it/s.jpg", null, 0)
    val visto = UltimoVisto("media_player.tv", "TV", "Serie", "S1 E2", "https://esempio.it/s.jpg")
    val accesa = Casa(lettori = listOf(tv)).ricordando(Casa(), ADESSO)
    assertEquals(visto, accesa.ultimoVisto)
    assertEquals(visto, Casa().ricordando(accesa).ultimoVisto)
    assertEquals(visto, leggiRicordo(accesa.scriviRicordo()).ultimoVisto)
    assertEquals(listOf("https://esempio.it/s.jpg"), accesa.copertine())
    // Un'app senza copertina non prende il posto dell'ultima cosa vista.
    assertEquals(visto, Casa(lettori = listOf(tv.copy(titolo = "App", copertina = null))).ricordando(accesa).ultimoVisto)
    assertEquals(visto, Casa(lettori = listOf(tv.copy(titolo = "App", copertina = "/api/x?token=1"))).ricordando(accesa).ultimoVisto)
  }

  @Test
  fun `una copertina di Home Assistant porta il nome del contenuto`() {
    fun copertina(altro: String) =
      con(""""media_player.cassa":{"s":"playing","a":{"friendly_name":"Cassa","entity_picture":"/api/p?token=1"$altro}}""").lettori.single().copertina
    assertEquals("/api/p?token=1#media_player.cassa · Brano · Artista", copertina(""","media_title":"Brano","media_artist":"Artista""""))
    assertEquals("/api/p?token=1", copertina(""","app_name":"App""""))
  }
}

private val ADESSO = Instant.parse("2026-12-28T12:00:00Z")
private val OGGI = LocalDate.of(2026, 12, 28)
