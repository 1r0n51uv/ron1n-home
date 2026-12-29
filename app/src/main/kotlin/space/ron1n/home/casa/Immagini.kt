package space.ron1n.home.casa

import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * L'indirizzo di Home Assistant [this] è l'immagine di [contenuto]: quegli indirizzi
 * scadono, e per salvarla serve un nome che resti. Dopo il `#` non parte con la richiesta.
 */
internal fun String.di(contenuto: String) = if (startsWith("/")) "$this#$contenuto" else this

/** Il nome con cui si salva un'immagine, null se non si può salvare. */
internal fun nomeImmagine(percorso: String): String? =
  if (percorso.startsWith("https://")) percorso else percorso.substringAfter('#', "").ifEmpty { null }

private const val TENTATIVI = 4

/** Copie delle copertine sul tablet, che così restano senza internet e a dispositivi spenti. */
class Immagini(private val cartella: File, private val massimo: Int = 60, private val attesa: Duration = 5.seconds) {
  suspend fun leggi(percorso: String, scarica: suspend (String) -> ByteArray?): ByteArray? {
    val nome = nomeImmagine(percorso) ?: return scarica(percorso)
    val file = File(cartella, MessageDigest.getInstance("SHA-256").digest(nome.toByteArray()).joinToString("") { "%02x".format(it) })
    return withContext(Dispatchers.IO) {
      salvata(file) ?: insisti { scarica(percorso) }?.also { salva(file, it) }
    }
  }

  /** Il gioco della PlayStation a volte si vede per un minuto solo: un intoppo non deve far perdere la copertina. */
  private suspend fun insisti(scarica: suspend () -> ByteArray?): ByteArray? {
    repeat(TENTATIVI - 1) {
      scarica()?.let { return it }
      delay(attesa)
    }
    return scarica()
  }

  private fun salvata(file: File): ByteArray? =
    try {
      file.takeIf { it.isFile }?.readBytes()?.also { file.setLastModified(System.currentTimeMillis()) }
    } catch (_: IOException) {
      null
    }

  /** Senza spazio si continua a scaricarle ogni volta. */
  private fun salva(file: File, byte: ByteArray) {
    try {
      cartella.mkdirs()
      val parte = File.createTempFile("parte", null, cartella)
      parte.writeBytes(byte)
      if (!parte.renameTo(file)) parte.delete()
      // Le usate da più tempo lasciano il posto.
      cartella.listFiles().orEmpty().sortedByDescending { it.lastModified() }.drop(massimo).forEach { it.delete() }
    } catch (_: IOException) {}
  }
}
