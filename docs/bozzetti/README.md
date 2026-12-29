# Bozzetti del pannello di casa

Le cinque schermate dell'app per il tablet a muro, in tre temi con la stessa
disposizione. Sono il riferimento per lo sviluppo: nomi, stanze e valori sono
di esempio.

Per ogni schermata ci sono due file: `.svg`, il sorgente modificabile
(1280 × 800), e `.webp`, l'anteprima (2560 × 1600). Gli SVG usano i font
indicati sotto: se non sono installati, il testo appare diverso
dall'anteprima.

Le icone vengono dal design system di ron1nOS e, dove mancano, da
[Lucide](https://lucide.dev) con tratto 1,8.

## ron1n

Approvato. Fondo nero con riflessi rossi, rosso solo per i problemi e per il pulsante principale. Font Chakra Petch, IBM Plex Sans e JetBrains Mono; Shippori Mincho per i kanji.

### ron1n · Bloccato

![ron1n, schermata Bloccato](ron1n/1-bloccato.webp)

[Sorgente SVG](ron1n/1-bloccato.svg)

### ron1n · PIN

![ron1n, schermata PIN](ron1n/2-pin.webp)

[Sorgente SVG](ron1n/2-pin.svg)

### ron1n · Casa

![ron1n, schermata Casa](ron1n/3-scene-e-stato.webp)

[Sorgente SVG](ron1n/3-scene-e-stato.svg)

### ron1n · Stanza

![ron1n, schermata Stanza](ron1n/4-stanza.webp)

[Sorgente SVG](ron1n/4-stanza.svg)

### ron1n · Widget

![ron1n, schermata Widget](ron1n/5-griglia-widget.webp)

[Sorgente SVG](ron1n/5-griglia-widget.svg)

## Vetro chiaro

Da approvare. Superfici in vetro su sfondo chiaro, con giallo per le luci, verde per le prese e azzurro per il robot. Font Inter.

### Vetro chiaro · Bloccato

![Vetro chiaro, schermata Bloccato](vetro-chiaro/1-bloccato.webp)

[Sorgente SVG](vetro-chiaro/1-bloccato.svg)

### Vetro chiaro · PIN

![Vetro chiaro, schermata PIN](vetro-chiaro/2-pin.webp)

[Sorgente SVG](vetro-chiaro/2-pin.svg)

### Vetro chiaro · Casa

![Vetro chiaro, schermata Casa](vetro-chiaro/3-scene-e-stato.webp)

[Sorgente SVG](vetro-chiaro/3-scene-e-stato.svg)

### Vetro chiaro · Stanza

![Vetro chiaro, schermata Stanza](vetro-chiaro/4-stanza.webp)

[Sorgente SVG](vetro-chiaro/4-stanza.svg)

### Vetro chiaro · Widget

![Vetro chiaro, schermata Widget](vetro-chiaro/5-griglia-widget.webp)

[Sorgente SVG](vetro-chiaro/5-griglia-widget.svg)

## Vetro scuro

Da approvare. Come Vetro chiaro, su sfondo scuro.

### Vetro scuro · Bloccato

![Vetro scuro, schermata Bloccato](vetro-scuro/1-bloccato.webp)

[Sorgente SVG](vetro-scuro/1-bloccato.svg)

### Vetro scuro · PIN

![Vetro scuro, schermata PIN](vetro-scuro/2-pin.webp)

[Sorgente SVG](vetro-scuro/2-pin.svg)

### Vetro scuro · Casa

![Vetro scuro, schermata Casa](vetro-scuro/3-scene-e-stato.webp)

[Sorgente SVG](vetro-scuro/3-scene-e-stato.svg)

### Vetro scuro · Stanza

![Vetro scuro, schermata Stanza](vetro-scuro/4-stanza.webp)

[Sorgente SVG](vetro-scuro/4-stanza.svg)

### Vetro scuro · Widget

![Vetro scuro, schermata Widget](vetro-scuro/5-griglia-widget.webp)

[Sorgente SVG](vetro-scuro/5-griglia-widget.svg)

## Bentō

La home, dalla 0.9.0: carte da spostare e ridimensionare. In una casella ognuna
mostra l'essenziale, allargandola compaiono i dettagli: l'ora diventa anche
meteo e riassunto, i consumi aggiungono le ore di oggi e il peso di ogni presa,
una luce il cursore e i colori. "Aggiungi" mostra le carte che mancano in
anteprima, con i dati veri, in quattro sezioni che si chiudono. Fa fede il
codice: `ui/PaginaBento.kt`, `ui/CarteBento.kt` e `ui/AggiungiCarta.kt`.

## Salvaschermo

Dopo 2 minuti senza tocchi: venti paesaggi animati, uno al minuto. Colori,
sole e luna seguono alba e tramonto veri, pioggia e neve il meteo, e le finestre
accese sono le stanze. In ognuno succede qualcosa: passa un treno, salta una
balena, due ronin si sfidano nell'erba alta. Fa fede il codice: `ui/Palco.kt` è
il motore, `ui/PaesaggiNatura.kt`, `ui/PaesaggiAbitati.kt` e
`ui/PaesaggiVita.kt` i luoghi, `ui/Figure.kt` e `ui/Creature.kt` persone e
animali.

![Il salvaschermo di giorno, tema ron1n](salvaschermo/giorno-ron1n.webp)

![Il salvaschermo di notte, tema Vetro](salvaschermo/notte-vetro.webp)
