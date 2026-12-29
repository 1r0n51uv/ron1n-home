# CLAUDE.md

App Android del pannello di casa, per il tablet all'ingresso. Parla con Home
Assistant, che sta nel repo `ron1n`. Documentazione, commenti e testi
dell'interfaccia in italiano.

- Il repo è pubblico: mai indirizzi, dettagli di rete, password, token o
  elenchi dei dispositivi di casa, nemmeno negli screenshot.
- **Ogni tocco ha un feedback visivo e aptico, sempre** (HOME-013). Tutto ciò
  che si tocca usa `Modifier.toccabile` (`ui/Tocco.kt`), mai `clickable`
  direttamente. Vale anche per cursori, trascinamenti e pressioni lunghe.
- **Le prove si fanno sul tablet vero**, mai su emulatori: Samsung SM-T595,
  Android 10, 1280 × 800 dp in orizzontale. Si usa la versione di prova
  (`./gradlew assembleDebug`), che sta accanto a quella vera e parte con il
  PIN spento. La release parte con il PIN acceso; si spegne in Opzioni.
  `Dimostrazione` (solo nella prova) apre il pannello con una casa inventata:
  per provare le schermate senza accesso e senza comandare niente.
- Temi e bozzetti in `docs/bozzetti`. Colori e caratteri solo dai token in
  `ui/Tema.kt`; il rosso è un segnale, per l'azione principale e i problemi.
- Il salvaschermo (`ui/Palco.kt`) disegna a ogni fotogramma solo ciò che si
  muove: le parti ferme stanno in `fondo` e `davanti`, quelle rigide nelle
  `sagome`. Un paesaggio nuovo va in `PAESAGGI` e si misura sul tablet.
- Testi brevi e calmi, niente punti esclamativi né emoji. Separatore `·`.
- La sfocatura di Android vuole la versione 12: qui non c'è. Dietro il PIN
  c'è `Sfocata` (`ui/Sfocata.kt`), che sfoca una copia al secondo.
- Ogni PR porta i suoi test unitari e una riga in cima a `CHANGELOG.md`, con il
  link alla PR, sotto la sezione del giorno (`## AAAA-MM-GG`).
- Prima di consegnare: `./gradlew testDebugUnitTest lintRelease
  assembleRelease` pulito.
