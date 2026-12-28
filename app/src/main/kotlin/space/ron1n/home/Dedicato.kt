package space.ron1n.home

import android.app.Activity
import android.app.ActivityManager
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.provider.Settings

/** Serve a rendere l'app proprietaria del tablet: solo così non se ne esce (HOME-007). */
class Amministratore : DeviceAdminReceiver()

private val Context.regole
  get() = getSystemService(DevicePolicyManager::class.java)

private val Context.schermataIniziale
  get() = ComponentName(this, "space.ron1n.home.SchermataIniziale")

/** Vero se il tablet è stato affidato all'app con `dpm set-device-owner`. */
fun Context.proprietaria(): Boolean = regole.isDeviceOwnerApp(packageName)

/**
 * Tablet dedicato: l'app è la schermata iniziale, quindi parte all'accensione
 * e il tasto Home torna qui. Se è anche proprietaria del tablet, resta
 * bloccata sullo schermo finché non si spegne l'opzione, che sta dietro il PIN.
 */
fun Activity.dedica(attivo: Boolean) {
  packageManager.setComponentEnabledSetting(
    schermataIniziale,
    if (attivo) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
    PackageManager.DONT_KILL_APP,
  )
  if (!proprietaria()) return
  val amministratore = ComponentName(this, Amministratore::class.java)
  val bloccata = getSystemService(ActivityManager::class.java).lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
  if (attivo) {
    val filtro =
      IntentFilter(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_HOME)
        addCategory(Intent.CATEGORY_DEFAULT)
      }
    regole.addPersistentPreferredActivity(amministratore, filtro, schermataIniziale)
    regole.setLockTaskPackages(amministratore, arrayOf(packageName))
    regole.setKeyguardDisabled(amministratore, true)
    if (!bloccata) startLockTask()
  } else {
    if (bloccata) stopLockTask()
    regole.setKeyguardDisabled(amministratore, false)
    regole.clearPackagePersistentPreferredActivities(amministratore, packageName)
  }
}

/** Le impostazioni dove si sceglie la schermata iniziale: senza essere proprietaria la conferma è di chi usa il tablet. */
fun Activity.scegliSchermataIniziale() {
  try {
    startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
  } catch (_: ActivityNotFoundException) {
    // Alcuni tablet non hanno questa pagina: chiedono al prossimo tocco su Home.
  }
}
