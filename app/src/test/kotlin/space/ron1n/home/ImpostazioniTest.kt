package space.ron1n.home

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import space.ron1n.home.ui.RON1N
import space.ron1n.home.ui.VETRO_CHIARO
import space.ron1n.home.ui.VETRO_SCURO

class ImpostazioniTest {
  @Test
  fun `ron1n è sempre scuro, Vetro segue il sole`() {
    assertSame(RON1N, tavolozza(Tema.RON1N, Aspetti.CHIARO, true))
    assertSame(VETRO_CHIARO, tavolozza(Tema.VETRO, Aspetti.AUTOMATICO, true))
    assertSame(VETRO_SCURO, tavolozza(Tema.VETRO, Aspetti.AUTOMATICO, false))
    assertSame(VETRO_CHIARO, tavolozza(Tema.VETRO, Aspetti.CHIARO, false))
    assertSame(VETRO_SCURO, tavolozza(Tema.VETRO, Aspetti.SCURO, true))
  }

  @Test
  fun `senza notizie del sole vale l'orologio`() {
    assertTrue(eGiorno(null, LocalTime.of(12, 0)))
    assertFalse(eGiorno(null, LocalTime.of(21, 0)))
    assertFalse(eGiorno(false, LocalTime.of(12, 0)))
  }

  @Test
  fun `la notte va dalle 23 alle 7`() {
    assertEquals(listOf(true, true, false, false), listOf(23, 6, 7, 22).map { eNotte(LocalTime.of(it, 0)) })
  }

  @Test
  fun `un aggiornamento vale solo se è più nuovo e il file ha un nome sicuro`() {
    fun json(codice: Int, file: String) = """{"codice":$codice,"nome":"0.7.0","file":"$file"}"""
    assertEquals(Versione(8, "0.7.0", "ron1n-casa-8.apk"), versione(json(8, "ron1n-casa-8.apk"), 7))
    assertNull(versione(json(7, "ron1n-casa-7.apk"), 7))
    assertNull(versione(json(8, "../altro.apk"), 7))
    assertNull(versione(json(8, "http://altrove/a.apk"), 7))
    assertNull(versione("<html>", 7))
  }
}
