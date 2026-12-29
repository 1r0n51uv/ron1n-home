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

## Home alternative

Si scelgono in Opzioni e prendono il posto della pagina Casa, in ogni tema. Fa
fede il codice: `ui/Home.kt`, `ui/Orizzonte.kt`, `ui/Scenari.kt` e
`ui/HomeWidget.kt`.

### Ensō

Il cerchio a pennello si chiude da mezzanotte a mezzanotte.

![Home Ensō](home-alternative/enso.webp)

### Orizzonte

Cinque scenari, uno al minuto tra quelli adatti all'ora: monte, mare, bambù,
città e pagoda. Sole, luna e colori seguono alba e tramonto veri; le finestre
sono le stanze.

![Orizzonte in ron1n: alba, giorno, tramonto e notte](home-alternative/orizzonte-ron1n.webp)

![Orizzonte in Vetro chiaro e scuro](home-alternative/orizzonte-vetro.webp)

### Marea

L'onda è il consumo delle ultime 24 ore, la barca è adesso. Sopra stanno ora,
meteo e scene, in basso le prese che consumano di più e il robot.

![Il mare di Marea](home-alternative/marea.webp)

### Bentō

Caselle con ora, meteo, scene, consumi, dispositivi e gli altri widget.
