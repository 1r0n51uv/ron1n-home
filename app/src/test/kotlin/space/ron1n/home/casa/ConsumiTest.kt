package space.ron1n.home.casa

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

class ConsumiTest {
  private fun oggetto(testo: String) = Json.parseToJsonElement(testo).jsonObject

  @Test
  fun `una presa unisce potenza ed energia dello stesso dispositivo`() {
    val registro =
      Registro(
        stanze = mapOf("sensor.p" to "Studio"),
        apparecchi = mapOf("sensor.p" to "d1", "sensor.e" to "d1", "sensor.v" to "d1", "switch.p" to "d1", "sensor.altro" to "d2"),
        nomi = mapOf("d1" to "Scrivania"),
      )
    val entita =
      applica(
        emptyMap(),
        oggetto(
          """{"a":{
          "sensor.p":{"s":"42.5","a":{"device_class":"power","unit_of_measurement":"W"}},
          "sensor.e":{"s":"3","a":{"device_class":"energy","state_class":"total_increasing"}},
          "sensor.v":{"s":"230","a":{"device_class":"voltage"}},
          "switch.p":{"s":"on","a":{"friendly_name":"Scrivania Presa"}},
          "sensor.altro":{"s":"3","a":{"device_class":"energy","state_class":"total"}}}}""",
        ),
      )
    val casa = casa(entita, registro)
    assertEquals(listOf(Consumo("Scrivania", "Studio", "sensor.p", "sensor.e", 42.5)), casa.consumi)
    assertEquals("Scrivania", casa.dispositivi.single().nome)
    assertEquals("Accesa · 43 W", casa.dispositivi.single().descrizione())
  }

  @Test
  fun `le statistiche senza valore si saltano`() {
    val punti = punti(oggetto("""{"sensor.p":[{"start":1000,"end":2000,"mean":4.5},{"start":2000,"end":3000,"mean":null}]}"""), "mean")
    assertEquals(mapOf("sensor.p" to listOf(Punto(1000, 4.5))), punti)
  }

  @Test
  fun `i giorni sono sempre sette e contano nel fuso di casa`() {
    val roma = ZoneId.of("Europe/Rome")
    fun alle(testo: String, kWh: Double) = Punto(ZonedDateTime.parse(testo).toInstant().toEpochMilli(), kWh)
    val giorni =
      giorni(
        listOf(alle("2026-12-22T23:30:00Z", 0.2), alle("2026-12-23T08:00:00Z", 0.3), alle("2026-12-01T08:00:00Z", 9.0)),
        LocalDate.of(2026, 12, 23),
        roma,
      )
    assertEquals(7, giorni.size)
    assertEquals(0.5, giorni.last().kWh, 1e-9)
    assertEquals(0.0, giorni.first().kWh, 1e-9)
  }

  @Test
  fun `scala tonda e numeri in italiano`() {
    assertEquals(listOf(50.0, 100.0, 200.0, 2000.0, 10.0), listOf(43.0, 100.0, 101.0, 1800.0, 0.0).map { scala(it, 10.0) })
    assertEquals(0.5, scala(0.31, 0.1), 1e-9)
    assertEquals(listOf("0 W", "3,5 W", "1800 W"), listOf(0.0, 3.5, 1800.0).map(::watt))
    assertEquals("0,42 kWh", kWh(0.418))
  }

  @Test
  fun `le ultime ore sommano tutte le prese`() {
    val adesso = java.time.Instant.parse("2026-12-25T12:30:00Z")
    fun punti(ora: String, watt: Double) = (0 until 12).map { Punto(java.time.Instant.parse(ora).toEpochMilli() + it * 300_000, watt) }
    val giorni = listOf(Giorno(java.time.LocalDate.of(2026, 12, 25), 1.5))
    val oggi = oggi(listOf(Storico(punti("2026-12-25T11:00:00Z", 100.0), giorni), Storico(punti("2026-12-25T11:00:00Z", 50.0), giorni)), adesso)
    assertEquals(3.0, oggi.kWh, 1e-9)
    assertEquals(ORE, oggi.ore.size)
    assertEquals(0.15, oggi.ore[ORE - 2], 1e-9)
    assertEquals(0.0, oggi.ore.last(), 1e-9)
  }
}
