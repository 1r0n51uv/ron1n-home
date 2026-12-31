package space.ron1n.home.casa

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RobotTest {
  private fun oggetto(testo: String) = Json.parseToJsonElement(testo).jsonObject

  private val vuoto = Json.parseToJsonElement("[]").jsonArray

  private val stati =
    applica(
      emptyMap(),
      oggetto(
        """{"a":{
        "vacuum.r":{"s":"docked","a":{"friendly_name":"Robot","fan_speed_list":["quiet","max"],"fan_speed":"quiet","supported_features":13116}},
        "sensor.r_batteria":{"s":"87","a":{"device_class":"battery"}},
        "button.r_studio_lav":{"s":"unknown","a":{"friendly_name":"Robot Studio lav"}},
        "button.r_studio_asp":{"s":"unknown","a":{"friendly_name":"Robot Studio asp"}},
        "button.r_tutto":{"s":"unavailable","a":{"friendly_name":"Robot Tutto"}},
        "button.r_filtro":{"s":"unknown","a":{"friendly_name":"Robot Azzera filtro"}},
        "select.r_mocio":{"s":"medium","a":{"options":["off","medium","super_deep"]}},
        "select.base_vuota":{"s":"unavailable","a":{"options":["light","smart"]}},
        "switch.base_polvere":{"s":"off","a":{}},
        "switch.base_asciuga":{"s":"on","a":{}},
        "switch.r_silenzio":{"s":"unavailable","a":{}},
        "number.r_volume":{"s":"60.0","a":{}},
        "sensor.base_errore":{"s":"water_empty","a":{}},
        "binary_sensor.base_pulita":{"s":"on","a":{}}}}""",
      ),
    )

  private val voci =
    """{"ei":"vacuum.r","pl":"roborock","di":"d","tk":"roborock"},
    {"ei":"sensor.r_batteria","pl":"roborock","di":"d","ec":1,"en":"Batteria"},
    {"ei":"button.r_studio_lav","pl":"roborock","di":"d","en":"Studio lav"},
    {"ei":"button.r_studio_asp","pl":"roborock","di":"d"},
    {"ei":"button.r_tutto","pl":"roborock","di":"d","en":"Tutto"},
    {"ei":"button.r_filtro","pl":"roborock","di":"d","ec":0,"tk":"reset_air_filter_consumable"},
    {"ei":"select.r_mocio","pl":"roborock","di":"d","ec":0,"tk":"mop_intensity"},
    {"ei":"select.base_vuota","pl":"roborock","di":"b","ec":0,"tk":"dust_collection_mode"},
    {"ei":"switch.base_polvere","pl":"roborock","di":"b","tk":"dust_emptying"},
    {"ei":"switch.base_asciuga","pl":"roborock","di":"b","tk":"mop_drying"},
    {"ei":"switch.r_silenzio","pl":"roborock","di":"d","ec":0,"tk":"dnd_switch"},
    {"ei":"number.r_volume","pl":"roborock","di":"d","ec":0,"tk":"volume"},
    {"ei":"sensor.base_errore","pl":"roborock","di":"b","ec":1,"tk":"dock_error"},
    {"ei":"binary_sensor.base_pulita","pl":"roborock","di":"b","ec":1,"tk":"clean_box_empty"}"""

  private fun casa(altre: String = "") = casa(stati, registro(vuoto, vuoto, oggetto("""{"entities":[$voci$altre]}""")))

  private val robot = casa().robot.single()

  @Test
  fun `le routine sono i pulsanti senza nome interno, con il nome dato da chi le ha fatte`() {
    assertEquals(listOf("Studio asp", "Studio lav", "Tutto"), robot.routine.map { it.nome })
    // Mai premuta è pronta; senza cloud no.
    assertEquals(listOf(true, true, false), robot.routine.map { it.pronta })
  }

  @Test
  fun `asp e lav della stessa stanza stanno insieme, il resto in fondo`() {
    val stanze = robot.routine.perStanza()
    assertEquals(listOf("Studio", null), stanze.keys.toList())
    assertEquals(listOf(LavoroStanza.ASPIRA, LavoroStanza.LAVA), stanze.getValue("Studio").map { it.lavoro })
    assertNull(Routine("button.x", "Salotto grande", true).stanza)
  }

  @Test
  fun `le regolazioni sono quelle che il robot ha, con nomi leggibili`() {
    assertEquals(listOf(Regolazione.ASPIRAZIONE, Regolazione.ACQUA, Regolazione.SVUOTAMENTO), robot.scelte.map { it.regolazione })
    assertEquals(listOf(Regolazione.ASPIRAZIONE, Regolazione.ACQUA), robot.pulizia.map { it.regolazione })
    assertEquals("quiet", robot.scelta(Regolazione.ASPIRAZIONE)?.ora)
    assertNull(robot.scelta(Regolazione.SVUOTAMENTO)?.ora)
    assertEquals(listOf("Niente", "Media", "Super deep"), robot.scelta(Regolazione.ACQUA)?.opzioni?.map { Regolazione.ACQUA.nome(it) })
  }

  @Test
  fun `la base dice cosa fa e cosa le manca, una volta sola`() {
    assertEquals(listOf(LavoroBase.SVUOTA to false, LavoroBase.ASCIUGA to true), robot.base.map { it.cosa to it.inCorso })
    assertEquals(listOf("Acqua finita"), robot.avvisi)
  }

  @Test
  fun `volume, interruttori e ricerca`() {
    assertEquals(VolumeRobot("number.r_volume", 60), robot.volume)
    assertEquals(listOf(InterruttoreRobot("switch.r_silenzio", "Non disturbare", null)), robot.interruttori)
    assertTrue(robot.trova)
  }

  @Test
  fun `la carica arriva dal suo sensore`() = assertEquals(87, casa().dispositivi.single { it.tipo == Tipo.ROBOT }.percento)

  @Test
  fun `quello che si nasconde in Home Assistant non c'è`() {
    val casa = casa(stati, registro(vuoto, vuoto, oggetto("""{"entities":[${voci.replace(""""en":"Tutto"""", """"en":"Tutto","hb":true""")}]}""")))
    assertFalse(casa.robot.single().routine.any { it.nome == "Tutto" })
  }

  @Test
  fun `con due robot ognuno ha i suoi comandi`() {
    val due = stati + ("vacuum.s" to Entita("docked", emptyMap()))
    val casa = casa(due, registro(vuoto, vuoto, oggetto("""{"entities":[$voci,{"ei":"vacuum.s","pl":"roborock","di":"e"}]}""")))
    assertEquals(3, casa.robot.first { it.id == "vacuum.r" }.routine.size)
    assertTrue(casa.robot.first { it.id == "vacuum.s" }.routine.isEmpty())
  }

  @Test
  fun `un robot di un'altra marca ha solo la potenza`() {
    val casa = casa(mapOf("vacuum.x" to stati.getValue("vacuum.r")), Registro())
    assertEquals(listOf(Regolazione.ASPIRAZIONE), casa.robot.single().scelte.map { it.regolazione })
  }
}
