package space.ron1n.home.nuvio

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import space.ron1n.home.casa.Lettore

class TitoliTest {
  private fun json(testo: String) = Json.parseToJsonElement(testo)

  @Test
  fun `restano i titoli a metà, dal più recente e uno per serie`() {
    val visioni =
      inCorso(
        json(
          """[
          {"content_id":"tt1","content_type":"movie","position":600000,"duration":6000000,"last_watched":10},
          {"content_id":"tt2","content_type":"series","season":1,"episode":1,"position":5,"duration":100,"last_watched":20},
          {"content_id":"tt2","content_type":"series","season":1,"episode":2,"position":1500000,"duration":3000000,"last_watched":30},
          {"content_id":"tt3","content_type":"movie","position":95,"duration":100,"last_watched":40},
          {"content_id":"tt4","content_type":"movie","position":0,"duration":100,"last_watched":50},
          {"content_id":"tt5","content_type":"movie","position":10,"duration":0,"last_watched":60},
          {"content_id":"","position":10,"duration":100,"last_watched":70}]""",
        ),
      )
    assertEquals(listOf("tt2", "tt1"), visioni.map { it.id })
    assertEquals(2, visioni.first().episodio)
  }

  @Test
  fun `una serie con l'ultima puntata finita non torna alla precedente`() {
    val visioni =
      inCorso(
        json(
          """[{"content_id":"tt2","season":1,"episode":2,"position":98,"duration":100,"last_watched":30},
          {"content_id":"tt2","season":1,"episode":1,"position":50,"duration":100,"last_watched":20}]""",
        ),
      )
    assertEquals(emptyList<Visione>(), visioni)
  }

  @Test
  fun `il titolo dice puntata e quanto manca`() {
    val scheda = scheda(json("""{"meta":{"name":"Serie di prova","poster":"https://esempio.it/a.jpg"}}"""))
    val serie = titolo(Visione("tt2", "series", 1, 2, 1_500_000, 3_000_000), scheda)
    assertEquals(Titolo("tt2", "Serie di prova", "S1 E2 · mancano 25 min", "https://esempio.it/a.jpg", 50), serie)
    assertEquals("mancano 1 h 30 min", titolo(Visione("tt1", "movie", null, null, 600_000, 6_000_000), null).dettaglio)
    assertNull(scheda(json("""{"meta":{}}""")))
    assertNull(scheda(json("""{"meta":{"name":"A","poster":"http://esempio.it/a.jpg"}}"""))!!.locandina)
  }

  @Test
  fun `sulla TV si riprende solo un titolo con l'id IMDb`() {
    fun titolo(id: String) = Titolo(id, "A", "", null, 1).riproducibile
    assertEquals(listOf(true, false, false), listOf("tt0903747", "tmdb:1396", "tt0903747; reboot").map(::titolo))
  }

  @Test
  fun `i titoli senza nome lasciano il posto agli altri`() {
    fun visione(id: String) = Visione(id, "movie", null, null, 1, 2)
    val a = visione("altro:1") to null
    val b = visione("tt1") to Scheda("B", null)
    assertEquals(listOf("B"), daMostrare(listOf(a, b)).map { it.nome })
    assertEquals(listOf("Film"), daMostrare(listOf(a)).map { it.nome })
  }

  @Test
  fun `codice, esito, sessione e profili`() {
    assertEquals(
      Codice("lungo", "AB-12", 5),
      codice(json("""[{"device_code":"lungo","user_code":"AB-12","poll_interval_seconds":5}]""")),
    )
    assertEquals(Codice("ABC", "ABC", 3), codice(json("""[{"code":"ABC"}]""")))
    assertNull(codice(json("[]")))
    assertEquals("approved", esitoCodice(json("""[{"status":"Approved"}]""")))
    assertEquals("pending", esitoCodice(json("null")))
    assertEquals(Sessione("a", "b", 3600), sessione(json("""{"access_token":"a","refresh_token":"b"}""")))
    assertNull(sessione(json("""{"access_token":"a"}""")))
    assertEquals(
      listOf(Profilo(1, "Casa"), Profilo(2, "Profilo 2")),
      profili(json("""[{"profile_index":2,"name":""},{"profile_index":1,"name":"Casa"}]""")),
    )
  }

  @Test
  fun `i titoli restano sul tablet finché Nuvio non risponde`() {
    val titoli = listOf(Titolo("tt1", "Film", "mancano 25 min", "https://esempio.it/a.jpg", 50), Titolo("tt2", "Serie", "S1 E2", null, 3))
    assertEquals(titoli, leggiTitoli(titoli.scrivi()))
    assertEquals(emptyList<Titolo>(), leggiTitoli(emptyList<Titolo>().scrivi()))
    assertNull(leggiTitoli(null))
    assertNull(leggiTitoli("rotto"))
  }

  @Test
  fun `quello che è in riproduzione non sta anche tra i titoli da riprendere`() {
    val titoli = listOf("Serie", "Film").map { Titolo("tt0000001", it, "", null, 10) }
    val tv = Lettore("media_player.tv", "TV", "playing", "serie", null, null, null, 0)
    assertEquals(listOf("Film"), titoli.senza(tv).map { it.nome })
    assertEquals(titoli, titoli.senza(null))
  }
}
