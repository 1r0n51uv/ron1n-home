package space.ron1n.home

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import kotlin.math.roundToInt

data class Voce(val nome: String, val valore: String)

/** Quello che serve sapere del tablet per disegnare il pannello. */
fun infoTablet(contesto: Context): List<Voce> {
  val schermo = contesto.resources.displayMetrics
  val config = contesto.resources.configuration
  val batteria = contesto.getSystemService(BatteryManager::class.java)
  return listOf(
    Voce("Modello", "${Build.MANUFACTURER} ${Build.MODEL}"),
    Voce("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"),
    Voce("Schermo", "${schermo.widthPixels} × ${schermo.heightPixels} px"),
    Voce("Area utile", "${config.screenWidthDp} × ${config.screenHeightDp} dp"),
    Voce("Densità", "${(schermo.density * 160).roundToInt()} dpi"),
    Voce("Sfocatura del vetro", if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "disponibile" else "non disponibile"),
    Voce("Batteria", "${batteria.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}%"),
    Voce("Wi-Fi", if (suWifi(contesto)) "collegato" else "non collegato"),
    Voce("App", BuildInfo.versione(contesto)),
  )
}

private fun suWifi(contesto: Context): Boolean {
  val rete = contesto.getSystemService(ConnectivityManager::class.java)
  val capacita = rete.getNetworkCapabilities(rete.activeNetwork ?: return false) ?: return false
  return capacita.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
}

private object BuildInfo {
  fun versione(contesto: Context): String =
    contesto.packageManager.getPackageInfo(contesto.packageName, 0).versionName.orEmpty()
}
