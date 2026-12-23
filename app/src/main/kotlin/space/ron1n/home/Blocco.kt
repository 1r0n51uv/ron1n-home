package space.ron1n.home

/** Dopo quanto tempo senza tocchi il pannello si blocca (HOME-004). */
const val ATTESA_BLOCCO_MS = 2 * 60 * 1000L

/** Millisecondi che mancano al blocco, mai sotto zero. */
fun mancaAlBlocco(ultimoTocco: Long, adesso: Long): Long =
  (ATTESA_BLOCCO_MS - (adesso - ultimoTocco)).coerceIn(0, ATTESA_BLOCCO_MS)
