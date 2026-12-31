package space.ron1n.home.casa

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import java.time.Instant
import org.junit.Test

private fun oggetto(testo: String) = Json.parseToJsonElement(testo).jsonObject

private fun elenco(testo: String) = Json.parseToJsonElement(testo).jsonArray

class CasaTest {
  private val inizio =
    applica(
      emptyMap(),
      oggetto(
        """{"a":{
        "light.lampada":{"s":"on","a":{"friendly_name":"Lampada","brightness":128}},
        "switch.tv":{"s":"off","a":{"friendly_name":"TV"}},
        "switch.tv_led":{"s":"on","a":{"friendly_name":"TV LED"}},
        "vacuum.robot":{"s":"docked","a":{"friendly_name":"Robot","battery_level":86}},
        "scene.cena":{"s":"unknown","a":{"friendly_name":"Cena"}},
        "scene.notte":{"s":"unknown","a":{"friendly_name":"Notte"}},
        "scene.esco":{"s":"unknown","a":{"friendly_name":"Esco"}},
        "sensor.sole":{"s":"1","a":{}}}}""",
      ),
    )
  private val registro =
    registro(
      elenco("""[{"area_id":"soggiorno","name":"Soggiorno"},{"area_id":"cucina","name":"Cucina"}]"""),
      elenco("""[{"id":"d1","area_id":"soggiorno"}]"""),
      oggetto(
        """{"entities":[{"ei":"light.lampada","ai":"cucina","di":"d1"},{"ei":"switch.tv","di":"d1"},
        {"ei":"switch.tv_led","di":"d1","ec":0}]}""",
      ),
    )

  private fun trova(id: String, casa: Casa = casa(inizio, registro)) = casa.dispositivi.first { it.id == id }

  @Test
  fun `mostra luci, prese e robot, senza sensori né impostazioni`() {
    assertEquals(
      listOf("light.lampada", "switch.tv", "vacuum.robot"),
      casa(inizio, registro).dispositivi.map { it.id },
    )
  }

  @Test
  fun `gli interruttori della base del robot non sono prese`() {
    val dopo =
      applica(inizio, oggetto("""{"a":{"switch.svuota":{"s":"off","a":{"friendly_name":"Svuotamento polvere"}}}}"""))
    val registro =
      registro(
        elenco("[]"),
        elenco("[]"),
        oggetto(
          """{"entities":[{"ei":"switch.svuota","pl":"roborock"},{"ei":"vacuum.robot","pl":"roborock"},
          {"ei":"switch.tv","pl":"tuya"}]}""",
        ),
      )
    val visibili = casa(dopo, registro).dispositivi.map { it.id }
    assertFalse("switch.svuota" in visibili)
    assertTrue("vacuum.robot" in visibili && "switch.tv" in visibili)
  }

  @Test
  fun `la stanza è quella dell'entità, o del suo dispositivo`() {
    assertEquals("Cucina", trova("light.lampada").stanza)
    assertEquals("Soggiorno", trova("switch.tv").stanza)
    assertNull(trova("vacuum.robot").stanza)
  }

  @Test
  fun `Esco, Rientro e Notte vengono prima delle altre scene`() {
    assertEquals(listOf("Esco", "Notte", "Cena"), casa(inizio, registro).scene.map { it.nome })
  }

  @Test
  fun `un cambiamento tocca solo quello che dice`() {
    val dopo =
      applica(inizio, oggetto("""{"c":{"light.lampada":{"+":{"s":"off"},"-":{"a":["brightness"]}}},"r":["switch.tv"]}"""))
    val lampada = trova("light.lampada", casa(dopo, registro))
    assertEquals("Lampada", lampada.nome)
    assertFalse(lampada.acceso)
    assertNull(lampada.percento)
    assertFalse("switch.tv" in dopo)
  }

  @Test
  fun `un dispositivo che non risponde non risulta spento`() {
    val dopo = applica(inizio, oggetto("""{"c":{"switch.tv":{"+":{"s":"unavailable"}}}}"""))
    val tv = trova("switch.tv", casa(dopo, registro))
    assertFalse(tv.raggiungibile)
    assertEquals("Soggiorno · Non raggiungibile", tv.descrizione())
  }

  @Test
  fun `descrizioni e riassunto`() {
    assertEquals("Cucina · 50%", trova("light.lampada").descrizione())
    assertEquals("Soggiorno · Spenta", trova("switch.tv").descrizione())
    assertEquals("Alla base · 86%", trova("vacuum.robot").descrizione())
    assertEquals("1 luce accesa", casa(inizio, registro).riassunto())
    assertEquals("Tutto spento", Casa().riassunto())
  }

  @Test
  fun `una TV si vede e si comanda, una cassa no`() {
    val dopo =
      applica(
        inizio,
        oggetto(
          """{"a":{"media_player.tv":{"s":"idle","a":{"friendly_name":"Televisore","device_class":"tv"}},
          "media_player.cassa":{"s":"playing","a":{"friendly_name":"Cassa","device_class":"speaker"}}},
          "c":{"switch.tv":{"+":{"s":"on"}}}}""",
        ),
      )
    val casa = casa(dopo, registro)
    val tv = trova("media_player.tv", casa)
    assertFalse(casa.dispositivi.any { it.id == "media_player.cassa" })
    assertEquals("Accesa", tv.descrizione())
    assertEquals("In riproduzione", tv.copy(stato = "playing").descrizione())
    assertEquals("Spenta", tv.copy(stato = "standby").descrizione())
    assertEquals("media_player" to "turn_off", tv.comando())
    assertEquals("media_player" to "turn_on", tv.copy(stato = "off").comando())
    assertEquals("1 luce, 1 presa e 1 TV accese", casa.riassunto())
  }

  @Test
  fun `il tocco fa il contrario dello stato`() {
    assertEquals("light" to "turn_off", trova("light.lampada").comando())
    assertEquals("switch" to "turn_on", trova("switch.tv").comando())
    assertEquals("vacuum" to "start", trova("vacuum.robot").comando())
  }

  @Test
  fun `l'attesa finisce quando lo stato è cambiato davvero`() {
    val lampada = trova("light.lampada")
    assertEquals("Si spegne", lampada.attesa())
    assertFalse(lampada.copy(percento = 80).haRisposto(lampada))
    assertTrue(lampada.copy(stato = "off").haRisposto(lampada))
    assertTrue(lampada.copy(stato = "unavailable").haRisposto(lampada))

    val tv = Dispositivo("media_player.tv", "TV", null, Tipo.TV, "idle")
    assertFalse(tv.copy(stato = "playing").haRisposto(tv))
    assertTrue(tv.copy(stato = "off").haRisposto(tv))

    val robot = trova("vacuum.robot")
    assertEquals("Si avvia", robot.attesa())
    assertFalse(robot.haRisposto(robot))
    assertTrue(robot.copy(stato = "cleaning").haRisposto(robot))
  }

  @Test
  fun `una luce dice cosa si può regolare`() {
    fun luce(attributi: String) =
      casa(applica(emptyMap(), oggetto("""{"a":{"light.x":{"s":"on","a":$attributi}}}""")), Registro()).dispositivi.first()

    assertNull(luce("""{"supported_color_modes":["onoff"]}""").regola)
    assertEquals(emptyList<Tinta>(), luce("""{"supported_color_modes":["brightness"]}""").regola!!.tinte())
    val bianca = luce("""{"supported_color_modes":["color_temp"],"color_mode":"color_temp","color_temp_kelvin":2702}""")
    assertEquals(listOf(Tinta.CALDO, Tinta.NEUTRO, Tinta.FREDDO), bianca.regola!!.tinte())
    assertEquals(Tinta.CALDO, bianca.regola.tinta())

    val striscia =
      luce("""{"supported_color_modes":["color_temp","xy"],"color_mode":"xy","color_temp_kelvin":2700,"rgb_color":[62,138,255]}""")
    assertEquals(Tinta.entries, striscia.regola!!.tinte())
    assertEquals(Tinta.AZZURRO, striscia.regola.tinta())
    // La striscia vera riporta il verde al massimo della luminosità.
    assertEquals(Tinta.VERDE, Regola(bianchi = true, colori = true, rgb = listOf(47, 255, 137)).tinta())
  }

  @Test
  fun `il colore si manda come la luce lo capisce`() {
    val tutto = Regola(bianchi = true, colori = true)
    assertEquals(oggetto("""{"color_temp_kelvin":2700}"""), tutto.dati(Tinta.CALDO))
    assertEquals(oggetto("""{"rgb_color":[60,140,255]}"""), tutto.dati(Tinta.AZZURRO))
    assertEquals(oggetto("""{"rgb_color":[255,169,87]}"""), Regola(bianchi = false, colori = true).dati(Tinta.CALDO))
    assertEquals(oggetto("""{"brightness_pct":1}"""), luminosita(0))
  }

  @Test
  fun `in riproduzione compaiono solo le fonti che hanno qualcosa`() {
    val casa =
      casa(
        applica(
          emptyMap(),
          oggetto(
            """{"a":{
            "media_player.tv":{"s":"idle","a":{"friendly_name":"TV","app_name":"ron1n tvOS","supported_features":1}},
            "media_player.spotify":{"s":"playing","a":{"friendly_name":"Spotify","media_title":"Brano",
              "media_artist":"Artista","volume_level":0.42,"supported_features":16437}},
            "media_player.cassa":{"s":"idle","a":{"friendly_name":"Cassa"}},
            "media_player.spenta":{"s":"off","a":{"friendly_name":"Spenta","media_title":"Vecchio"}}}}""",
          ),
        ),
        Registro(),
      )
    assertEquals(listOf("Spotify", "TV"), casa.lettori.map { it.nome })
    val spotify = casa.lettori.first()
    assertEquals("Artista", spotify.sotto)
    assertEquals(42, spotify.volume)
    assertTrue(spotify.sa(Funzione.PAUSA) && spotify.sa(Funzione.VOLUME) && spotify.sa(Funzione.AVANTI))
    assertFalse(casa.lettori.last().sa(Funzione.AVANTI))
    assertNull(casa.lettori.last().sotto)
  }

  private fun conTv(stato: String, altro: String = "", attributi: String = "") =
    casa(
      applica(
        emptyMap(),
        oggetto("""{"a":{"media_player.sala":{"s":"$stato","a":{"friendly_name":"TV","device_class":"tv","supported_features":16385$attributi}}$altro}}"""),
      ),
      registro(
        elenco("[]"),
        elenco("[]"),
        oggetto("""{"entities":[{"ei":"media_player.sala","di":"t"},{"ei":"remote.sala","di":"t"}]}"""),
      ),
    )

  private fun inOnda(stato: String) =
    ""","sensor.tv_in_onda":{"s":"$stato","a":{"visto":1000,"titolo":"Serie","sotto":"S1 E2","immagine":"https://esempio.it/a.jpg",
    "posizione":60,"durata":3000,"diretta":false}}"""

  @Test
  fun `della TV si vede il titolo che dice ron1n tvOS`() {
    val tv = conTv("idle", inOnda("riproduzione")).lettori.single()
    assertEquals(listOf("Serie", "S1 E2", "https://esempio.it/a.jpg", "remote.sala"), listOf(tv.titolo, tv.sotto, tv.copertina, tv.telecomando))
    assertTrue(tv.suona && tv.sa(Funzione.PAUSA))
    assertEquals(Tempo(60, 3000, Instant.ofEpochSecond(1000)), tv.tempo)
    // Lo stato di Home Assistant arriva più tardi: vale quello della TV.
    assertFalse(conTv("playing", inOnda("pausa")).lettori.single().suona)
    assertEquals(emptyList<Lettore>(), conTv("off", inOnda("riproduzione")).lettori)
    assertEquals(emptyList<Lettore>(), conTv("idle", inOnda("ferma")).lettori)
  }

  @Test
  fun `delle altre app della TV si vede il nome, se si conosce`() {
    fun app(stato: String, nome: String) = conTv(stato, attributi = ""","source":"$nome"""").lettori.singleOrNull()
    assertEquals("Netflix" to "In riproduzione", app("playing", "Netflix")!!.run { titolo to sotto })
    assertEquals("In pausa", app("paused", "Netflix")!!.sotto)
    assertNull(app("idle", "Netflix"))
    assertNull(app("playing", "it.ron1n.tvos"))
  }

  @Test
  fun `con due TV non si indovina quale va in onda`() {
    val altra = ""","media_player.camera":{"s":"idle","a":{"device_class":"tv"}},"script.tv_riproduci":{"s":"off","a":{}}"""
    val casa = conTv("idle", inOnda("riproduzione") + altra)
    assertEquals(emptyList<Lettore>(), casa.lettori)
    assertNull(casa.riproduceSu)
  }

  @Test
  fun `un titolo si fa partire solo se c'è lo script, anche a TV spenta`() {
    assertNull(conTv("idle").riproduceSu)
    assertEquals("media_player.sala", conTv("unavailable", ""","script.tv_riproduci":{"s":"off","a":{}}""").riproduceSu)
    assertNull(conTv("idle", ""","script.tv_riproduci":{"s":"unavailable","a":{}}""").riproduceSu)
  }

  @Test
  fun `tra una notizia e l'altra il tempo lo conta il tablet`() {
    val tempo = Tempo(60, 3000, Instant.ofEpochSecond(1000))
    assertEquals(75, tempo.a(Instant.ofEpochSecond(1015), scorre = true))
    assertEquals(60, tempo.a(Instant.ofEpochSecond(1015), scorre = false))
    // Orologi non allineati, notizie finite e fine del video.
    assertEquals(60, tempo.a(Instant.ofEpochSecond(900), scorre = true))
    assertEquals(180, tempo.a(Instant.ofEpochSecond(9000), scorre = true))
    assertEquals(3000, tempo.copy(secondi = 2990).a(Instant.ofEpochSecond(1060), scorre = true))
    assertEquals(listOf("4:05", "1:02:07"), listOf(orologio(245), orologio(3727)))
  }

  @Test
  fun `la PlayStation mostra il gioco e i trofei dell'account, non quelli degli amici`() {
    val registro =
      registro(
        elenco("[]"),
        elenco("[]"),
        oggetto(
          """{"entities":[
          {"ei":"media_player.ps5","pl":"playstation_network","di":"c","tk":"playstation"},
          {"ei":"sensor.amico_livello","pl":"playstation_network","di":"b","tk":"trophy_level"},
          {"ei":"sensor.livello","pl":"playstation_network","di":"a","tk":"trophy_level"},
          {"ei":"image.gioco","pl":"playstation_network","di":"a","tk":"now_playing_image"},
          {"ei":"sensor.gioco","pl":"playstation_network","di":"a","tk":"now_playing"},
          {"ei":"sensor.ultima","pl":"playstation_network","di":"a","tk":"last_online"},
          {"ei":"binary_sensor.plus","pl":"playstation_network","di":"a","tk":"ps_plus_status"}]}""",
        ),
      )
    val entita =
      applica(
        emptyMap(),
        oggetto(
          """{"a":{
          "media_player.ps5":{"s":"playing","a":{"friendly_name":"PlayStation 5","media_title":"Gioco"}},
          "sensor.amico_livello":{"s":"900","a":{}},"sensor.livello":{"s":"120","a":{}},
          "sensor.ultima":{"s":"2026-12-22T21:10:00+00:00","a":{}}}}""",
        ),
      )
    val casa = casa(entita, registro)
    assertEquals(emptyList<Lettore>(), casa.lettori)
    assertEquals("Gioco", casa.console!!.gioco)
    assertEquals(120, casa.console.livello)
    assertEquals("In gioco", casa.console.descrizione())

    val spenta = casa(applica(entita, oggetto("""{"c":{"media_player.ps5":{"+":{"s":"off"}}}}""")), registro).console!!
    assertNull(spenta.gioco)
    assertEquals("Spenta o a riposo", spenta.descrizione())
    val nascosta = applica(entita, oggetto("""{"a":{"sensor.gioco":{"s":"Altro gioco","a":{}},"image.gioco":{"s":"x","a":{"entity_picture":"/copertina"}}},"c":{"media_player.ps5":{"+":{"s":"off"}}}}"""))
    assertEquals("Altro gioco", casa(nascosta, registro).console!!.gioco)
    assertEquals("/copertina#console · Altro gioco", casa(nascosta, registro).console!!.copertina)
    assertEquals("In gioco", casa(nascosta, registro).console!!.descrizione())
    assertEquals("Stato non disponibile", spenta.copy(stato = "unavailable").descrizione())
  }

  @Test
  fun `il gioco lo dice la PS5, e PlayStation Network resta di riserva`() {
    val registro =
      registro(
        elenco("[]"),
        elenco("[]"),
        oggetto(
          """{"entities":[
          {"ei":"media_player.ps5","pl":"playstation_network","di":"c","tk":"playstation"},
          {"ei":"sensor.livello","pl":"playstation_network","di":"a","tk":"trophy_level"},
          {"ei":"sensor.gioco","pl":"playstation_network","di":"a","tk":"now_playing"},
          {"ei":"binary_sensor.plus","pl":"playstation_network","di":"a","tk":"ps_plus_status"},
          {"ei":"sensor.ps5_game","pl":"mqtt","di":"p"},{"ei":"sensor.ps5_game_title_id","pl":"mqtt","di":"p","ec":1},
          {"ei":"binary_sensor.ps5_ps5_exporter","pl":"mqtt","di":"p","ec":1},
          {"ei":"sensor.ps5_power","pl":"mqtt","di":"p"}]}""",
        ),
      )
    fun con(exporter: String, gioco: String, codice: String, copertina: String = codice, rete: String = "Vecchio") =
      casa(
        applica(
          emptyMap(),
          oggetto(
            """{"a":{"media_player.ps5":{"s":"off","a":{"friendly_name":"PS5"}},"sensor.livello":{"s":"120","a":{}},
            "sensor.gioco":{"s":"$rete","a":{}},"binary_sensor.ps5_ps5_exporter":{"s":"$exporter","a":{}},
            "sensor.ps5_game":{"s":"$gioco","a":{}},"sensor.ps5_game_title_id":{"s":"$codice","a":{}},
            "sensor.ps5_copertina":{"s":"$copertina","a":{"immagine":"/local/ps5/$copertina.png"}},
            "sensor.ps5_power":{"s":"30","a":{"device_class":"power","unit_of_measurement":"W"}}}}""",
          ),
        ),
        registro,
      )
    val inGioco = con("on", "Gioco", "PPSA00001")
    assertEquals("Gioco", inGioco.console!!.gioco)
    assertEquals("In gioco", inGioco.console.descrizione())
    assertEquals("/local/ps5/PPSA00001.png#console · Gioco", inGioco.console.copertina)
    assertEquals(120, inGioco.console.livello)
    // I watt della console non sono una presa.
    assertEquals(emptyList<Consumo>(), inGioco.consumi)
    // La copertina del gioco di prima non vale per quello nuovo.
    assertNull(con("on", "Gioco", "PPSA00001", copertina = "PPSA00002").console!!.copertina)
    // Senza titolo vale quello della rete, e il codice non si vede mai.
    assertEquals("Vecchio", con("on", "PPSA00001", "PPSA00001").console!!.gioco)
    val ignoto = con("on", "PPSA00001", "PPSA00001", rete = "unknown").console!!
    assertEquals(SENZA_NOME, ignoto.gioco)
    assertEquals("/local/ps5/PPSA00001.png#console · PPSA00001", ignoto.copertina)
    // Accesa senza giochi: quello che dice la rete è vecchio.
    val ferma = con("on", "unknown", "unknown").console!!
    assertNull(ferma.gioco)
    assertEquals("Accesa", ferma.descrizione())
    assertEquals("Vecchio", con("off", "unavailable", "unavailable").console!!.gioco)
    // Se la console tace è spenta: quel gioco è l'ultimo, non quello in corso.
    val tace = con("unavailable", "unavailable", "unavailable").console!!
    assertNull(tace.gioco)
    assertFalse(tace.accesa)
    assertEquals("Spenta o a riposo", tace.descrizione())
    assertEquals("Vecchio", tace.ultimo!!.titolo)
    // Anche senza PlayStation Network.
    val sola = applica(emptyMap(), oggetto("""{"a":{"binary_sensor.ps5_ps5_exporter":{"s":"on","a":{}},"sensor.ps5_game":{"s":"Gioco","a":{}},"sensor.ps5_game_title_id":{"s":"PPSA00001","a":{}}}}"""))
    assertEquals("Gioco", casa(sola, Registro()).console!!.gioco)
  }

  @Test
  fun `chiede conferma solo per le entità con l'etichetta`() {
    val registro =
      registro(
        elenco("[]"),
        elenco("[]"),
        oggetto("""{"entities":[{"ei":"switch.a","pl":"demo","lb":["altro","conferma"]},{"ei":"switch.b","pl":"demo","lb":[]}]}"""),
      )
    val casa = casa(applica(emptyMap(), oggetto("""{"a":{"switch.a":{"s":"on","a":{}},"switch.b":{"s":"on","a":{}}}}""")), registro)
    assertEquals(listOf("switch.a"), casa.dispositivi.filter { it.conferma }.map { it.id })
  }

  @Test
  fun `una TV staccata dalla rete è spenta, una presa no`() {
    val tv = Dispositivo("media_player.tv", "TV", null, Tipo.TV, "unavailable")
    assertTrue(tv.dorme)
    assertEquals("Spenta", tv.descrizione())
    val presa = Dispositivo("switch.a", "Presa", null, Tipo.PRESA, "unavailable")
    assertEquals("Non raggiungibile", presa.descrizione())
  }

  @Test
  fun `una TV che dorme si accende con il suo script, se c'è`() {
    fun tv(script: String) =
      casa(applica(emptyMap(), oggetto("""{"a":{"media_player.tv":{"s":"unavailable","a":{"device_class":"tv"}}$script}}""")), Registro()).dispositivi.single()
    assertNull(tv("").risveglio)
    val conScript = tv(""","script.accendi_tv":{"s":"off","a":{}}""")
    assertEquals("script.accendi_tv", conScript.risveglio)
    fun conNomi(vararg id: String) =
      casa(applica(emptyMap(), oggetto("""{"a":{"script.accendi_tv":{"s":"off","a":{}}${id.joinToString("") { ""","$it":{"s":"off","a":{"device_class":"tv"}}""" }}}}""")), Registro()).dispositivi
    assertEquals("script.accendi_tv", conNomi("media_player.sala").single().risveglio)
    // Con due TV non si sa quale delle due accenderebbe.
    assertTrue(conNomi("media_player.sala", "media_player.camera").all { it.risveglio == null })
    // Tornata in rete ma ancora spenta: si aspetta che si accenda davvero.
    assertFalse(conScript.haRisposto(conScript))
    assertFalse(conScript.copy(stato = "off").haRisposto(conScript))
    assertTrue(conScript.copy(stato = "idle").haRisposto(conScript))
  }

  @Test
  fun `i numeri di ron1nOS, e niente widget senza`() {
    fun con(stati: String) = casa(applica(emptyMap(), oggetto("""{"a":{$stati}}""")), Registro()).ron1nos
    val dati =
      con(
        """"sensor.ron1nos_calorie":{"s":"1240","a":{}},"sensor.ron1nos_calorie_obiettivo":{"s":"unknown","a":{}},
        "sensor.ron1nos_download_attivi":{"s":"2","a":{}},"sensor.ron1nos_download_velocita":{"s":"3400000","a":{}}""",
      )!!
    assertEquals(1240, dati.calorie)
    assertNull(dati.obiettivo)
    assertEquals("2 · 3,4 MB/s", dati.scaricamenti())
    assertEquals("Nessuno", dati.copy(download = 0).scaricamenti())
    assertNull(con(""""sensor.ron1nos_calorie":{"s":"unavailable","a":{}}"""))
  }

  @Test
  fun `automazioni e meteo`() {
    val casa =
      casa(
        applica(
          emptyMap(),
          oggetto(
            """{"a":{
            "automation.sera":{"s":"on","a":{"friendly_name":"Sera"}},
            "automation.alba":{"s":"unavailable","a":{"friendly_name":"Alba"}},
            "weather.casa":{"s":"partlycloudy","a":{"temperature":8.6}}}}""",
          ),
        ),
        Registro(),
      )
    assertEquals(listOf("Alba" to false, "Sera" to true), casa.automazioni.map { it.nome to it.attiva })
    assertFalse(casa.automazioni.first().raggiungibile)
    assertEquals("Poco nuvoloso", casa.meteo!!.descrizione())
    assertEquals(9, casa.meteo!!.gradi)
  }

  @Test
  fun `indirizzo scritto a mano`() {
    assertEquals("http://casa.local:8123", normalizza(" casa.local/ "))
    assertEquals("http://192.0.2.1:8124", normalizza("192.0.2.1:8124"))
    assertEquals("https://esempio.it:443", normalizza("https://esempio.it"))
    assertNull(normalizza(""))
    assertNull(normalizza("non un indirizzo"))
    assertTrue(normalizza("http://192.0.2.1:8123")!!.startsWith("http://"))
  }

  @Test
  fun `la casa mostra quello che è acceso e i problemi, e riassume le stanze`() {
    val casa = casa(applica(inizio, oggetto("""{"c":{"switch.tv":{"+":{"s":"unavailable"}}}}""")), registro)
    assertEquals(listOf("light.lampada", "switch.tv"), casa.adesso().map { it.id })
    assertEquals(
      listOf(Riepilogo("Cucina", "1 luce", false, Tipo.LUCE), Riepilogo("Soggiorno", "1 problema", true, null)),
      casa.riepiloghi(),
    )
  }

  @Test
  fun `una scena dice cosa cambia`() {
    val dopo = applica(inizio, oggetto("""{"a":{"scene.via":{"s":"unknown","a":{"friendly_name":"Via","entity_id":["light.lampada","switch.tv"]}}}}"""))
    val casa = casa(dopo, registro)
    assertEquals("Lampada, TV", casa.descrizione(casa.scene.first { it.id == "scene.via" }))
    assertEquals("Scena", casa.descrizione(casa.scene.first { it.id == "scene.esco" }))
  }

  @Test
  fun `nei buchi brevi il robot tiene l'ultimo stato`() {
    val inizio = Instant.parse("2026-12-29T09:56:00Z")
    fun casa(stato: String, percento: Int? = null) = Casa(dispositivi = listOf(Dispositivo("vacuum.r", "Robot", null, Tipo.ROBOT, stato, percento)))
    val visti = mutableMapOf<String, Dispositivo>()
    fun dopo(minuti: Long, casa: Casa) = casa.trattieni(visti, inizio.plusSeconds(minuti * 60)).dispositivi.single()

    // Mai visto: non si inventa niente.
    assertFalse(dopo(0, casa("unavailable")).raggiungibile)
    dopo(0, casa("cleaning", 45))
    val muto = dopo(1, casa("unavailable"))
    assertEquals("cleaning" to 45, muto.stato to muto.percento)
    assertTrue(muto.descrizione(), muto.descrizione().startsWith("Sta pulendo · 45% · ultimo dato "))
    assertTrue(dopo(10, casa("unavailable")).raggiungibile)
    assertFalse(dopo(11, casa("unavailable")).raggiungibile)
    // Tornato, il conto riparte.
    assertNull(dopo(12, casa("docked", 100)).fermoDa)
    assertEquals("docked", dopo(20, casa("unavailable")).stato)
  }
}
