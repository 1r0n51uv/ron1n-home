package space.ron1n.home

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import java.time.LocalTime
import kotlin.reflect.KProperty
import space.ron1n.home.ui.RON1N
import space.ron1n.home.ui.Tavolozza
import space.ron1n.home.ui.VETRO_CHIARO
import space.ron1n.home.ui.VETRO_SCURO

/** La pagina con cui si apre il pannello (HOME-011). */
enum class Principale(val nome: String) {
  CASA("Casa"),
  STANZE("Stanze"),
  WIDGET("Widget"),
}

/** Come si presenta la pagina Casa (HOME-016). */
enum class Home(val nome: String, val sotto: String) {
  CLASSICA("Classica", "Scene, dispositivi accesi, stanze e widget"),
  ENSO("Ensō", "Un cerchio a pennello che si chiude durante la giornata"),
  ORIZZONTE("Orizzonte", "Un paesaggio nuovo ogni minuto, con il sole vero e le stanze alle finestre"),
  MAREA("Marea", "Il consumo delle ultime 24 ore è un'onda, la barca è adesso"),
  BENTO("Bentō", "Ora, meteo, consumi, dispositivi e widget in un solo sguardo"),
}

enum class Tema(val nome: String) {
  RON1N("ron1n"),
  VETRO("Vetro"),
}

/** Solo per Vetro: ron1n è sempre scuro (HOME-012). */
enum class Aspetti(val nome: String) {
  AUTOMATICO("Automatico"),
  CHIARO("Chiaro"),
  SCURO("Scuro"),
}

fun tavolozza(tema: Tema, aspetto: Aspetti, giorno: Boolean): Tavolozza =
  when {
    tema == Tema.RON1N -> RON1N
    aspetto == Aspetti.CHIARO || (aspetto == Aspetti.AUTOMATICO && giorno) -> VETRO_CHIARO
    else -> VETRO_SCURO
  }

/** Senza notizie del sole ci si affida all'orologio. */
fun eGiorno(sole: Boolean?, ora: LocalTime): Boolean = sole ?: (ora.hour in 7..18)

/** Quando il pannello bloccato abbassa la luminosità. */
fun eNotte(ora: LocalTime): Boolean = ora.hour >= 23 || ora.hour < 7

/** Le scelte della pagina Opzioni: valgono subito e restano sul tablet. */
class Impostazioni(private val preferenze: SharedPreferences) {
  var principale by Scelta("principale", Principale.CASA, { it.name }) { n -> Principale.entries.firstOrNull { it.name == n } }
  var home by Scelta("home", Home.CLASSICA, { it.name }) { n -> Home.entries.firstOrNull { it.name == n } }
  var tema by Scelta("tema", Tema.RON1N, { it.name }) { n -> Tema.entries.firstOrNull { it.name == n } }
  var aspetto by Scelta("aspetto", Aspetti.AUTOMATICO, { it.name }) { n -> Aspetti.entries.firstOrNull { it.name == n } }
  var notte by Scelta("notte", true, { it.toString() }) { it.toBooleanStrictOrNull() }
  /** Senza PIN chiunque sia davanti al tablet comanda la casa (HOME-004). */
  var pin by Scelta("chiediPin", BuildConfig.CHIEDI_PIN, { it.toString() }) { it.toBooleanStrictOrNull() }
  var dedicato by Scelta("dedicato", false, { it.toString() }) { it.toBooleanStrictOrNull() }

  /** La griglia di widget, vuota finché non la si cambia. */
  var griglia by Scelta("griglia", "", { it }) { it }

  private inner class Scelta<T>(private val chiave: String, iniziale: T, private val scrivi: (T) -> String, leggi: (String) -> T?) {
    private var valore by mutableStateOf(preferenze.getString(chiave, null)?.let(leggi) ?: iniziale)

    operator fun getValue(di: Any?, proprieta: KProperty<*>): T = valore

    operator fun setValue(di: Any?, proprieta: KProperty<*>, nuovo: T) {
      valore = nuovo
      preferenze.edit { putString(chiave, scrivi(nuovo)) }
    }
  }
}
