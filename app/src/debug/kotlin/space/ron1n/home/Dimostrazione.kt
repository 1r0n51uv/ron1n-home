package space.ron1n.home

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import space.ron1n.home.casa.Casa
import space.ron1n.home.casa.Dispositivo
import space.ron1n.home.casa.Meteo
import space.ron1n.home.casa.Regola
import space.ron1n.home.casa.Scena
import space.ron1n.home.casa.Tipo

/** Il pannello con una casa inventata: i comandi cambiano solo lei. */
class Dimostrazione : MainActivity() {
  private val casa = MutableStateFlow(CASA)

  override val finta =
    Finta(casa) { _, servizio, id, _ ->
      // Il tempo che ci mette un dispositivo vero a rispondere.
      delay(1200)
      casa.update { c ->
        c.copy(
          dispositivi =
            c.dispositivi.map { d ->
              when {
                d.id != id -> d
                d.tipo == Tipo.ROBOT -> d.copy(stato = if (servizio == "start") "cleaning" else "docked")
                else -> d.copy(stato = if (servizio == "turn_on") "on" else "off")
              }
            }
        )
      }
    }
}

private val CASA =
  Casa(
    scene = listOf("Esco", "Rientro", "Notte").map { Scena("scene.${it.lowercase()}", it, listOf("light.divano")) },
    dispositivi =
      listOf(
        Dispositivo("light.divano", "Luce divano", "Soggiorno", Tipo.LUCE, "on", 60, Regola(bianchi = true, colori = true)),
        Dispositivo("media_player.tv", "TV", "Soggiorno", Tipo.TV, "playing"),
        Dispositivo("light.piantana", "Piantana", "Soggiorno", Tipo.LUCE, "off"),
        Dispositivo("light.lampada", "Lampada", "Studio", Tipo.LUCE, "on"),
        Dispositivo("switch.scrivania", "Scrivania", "Studio", Tipo.PRESA, "on", watt = 82),
        Dispositivo("light.letto", "Luce letto", "Camera", Tipo.LUCE, "off"),
        Dispositivo("switch.stufetta", "Stufetta", "Bagno", Tipo.PRESA, "unavailable"),
        Dispositivo("vacuum.robot", "Robot", "Corridoio", Tipo.ROBOT, "docked", 100),
      ),
    meteo = Meteo("partlycloudy", 9),
  )
