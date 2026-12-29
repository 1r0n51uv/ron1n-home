package space.ron1n.home

import android.content.SharedPreferences
import androidx.core.content.edit
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

const val CIFRE_PIN = 4

/** Il PIN del pannello (HOME-004): del codice si conserva solo l'hash. */
object Pin {
  private const val GIRI = 120_000
  private const val BIT = 256
  private const val BYTE_SALE = 16

  fun valido(pin: String) = pin.length == CIFRE_PIN && pin.all { it in '0'..'9' }

  /** `sale:hash` in esadecimale, con un sale nuovo ogni volta. */
  fun cifra(pin: String, sale: ByteArray = ByteArray(BYTE_SALE).also(SecureRandom()::nextBytes)): String {
    require(valido(pin)) { "Il PIN ha $CIFRE_PIN cifre" }
    return "${sale.esadecimale()}:${deriva(pin, sale).esadecimale()}"
  }

  fun corrisponde(pin: String, salvato: String): Boolean {
    val parti = salvato.split(':')
    if (!valido(pin) || parti.size != 2) return false
    val sale = parti[0].chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    return MessageDigest.isEqual(deriva(pin, sale).esadecimale().toByteArray(), parti[1].toByteArray())
  }

  private fun deriva(pin: String, sale: ByteArray): ByteArray =
    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
      .generateSecret(PBEKeySpec(pin.toCharArray(), sale, GIRI, BIT))
      .encoded

  private fun ByteArray.esadecimale() = joinToString("") { "%02x".format(it) }
}

/** Dove sta l'hash del PIN sul tablet. */
class ArchivioPin(private val preferenze: SharedPreferences) {
  val presente get() = preferenze.contains(CHIAVE)

  fun salva(pin: String) = preferenze.edit { putString(CHIAVE, Pin.cifra(pin)) }

  fun togli() = preferenze.edit { remove(CHIAVE) }

  fun verifica(pin: String) = preferenze.getString(CHIAVE, null)?.let { Pin.corrisponde(pin, it) } ?: false

  private companion object {
    const val CHIAVE = "pin"
  }
}
