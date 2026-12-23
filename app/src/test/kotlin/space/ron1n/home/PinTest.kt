package space.ron1n.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PinTest {
  @Test
  fun `riconosce il PIN giusto e rifiuta gli altri`() {
    val salvato = Pin.cifra("4821")
    assertTrue(Pin.corrisponde("4821", salvato))
    assertFalse(Pin.corrisponde("4822", salvato))
    assertFalse(Pin.corrisponde("", salvato))
  }

  @Test
  fun `non conserva il PIN in chiaro e usa un sale diverso ogni volta`() {
    assertFalse(Pin.cifra("4821").endsWith("4821"))
    assertNotEquals(Pin.cifra("4821"), Pin.cifra("4821"))
  }

  @Test
  fun `accetta solo quattro cifre`() {
    for (pin in listOf("123", "12345", "12a4", "")) {
      assertFalse(Pin.valido(pin))
      assertThrows(IllegalArgumentException::class.java) { Pin.cifra(pin) }
    }
  }

  @Test
  fun `un valore salvato rovinato non apre`() {
    assertFalse(Pin.corrisponde("4821", "rovinato"))
  }
}

class BloccoTest {
  @Test
  fun `il blocco arriva dopo due minuti dall'ultimo tocco`() {
    assertEquals(ATTESA_BLOCCO_MS, mancaAlBlocco(ultimoTocco = 1_000, adesso = 1_000))
    assertEquals(30_000, mancaAlBlocco(ultimoTocco = 0, adesso = 90_000))
    assertEquals(0, mancaAlBlocco(ultimoTocco = 0, adesso = 500_000))
  }
}
