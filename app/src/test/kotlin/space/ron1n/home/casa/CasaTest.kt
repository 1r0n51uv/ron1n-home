package space.ron1n.home.casa

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
  fun `indirizzo scritto a mano`() {
    assertEquals("http://casa.local:8123", normalizza(" casa.local/ "))
    assertEquals("http://192.0.2.1:8124", normalizza("192.0.2.1:8124"))
    assertEquals("https://esempio.it:443", normalizza("https://esempio.it"))
    assertNull(normalizza(""))
    assertNull(normalizza("non un indirizzo"))
    assertTrue(normalizza("http://192.0.2.1:8123")!!.startsWith("http://"))
  }
}
