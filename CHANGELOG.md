# CHANGELOG

## 2026-12-31

- Versione 0.14.3. L'ultimo gioco della PlayStation ha il suo nome anche a console
  spenta: lo prende dall'elenco dei giochi installati, che Home Assistant conserva
  ([#23](https://github.com/1r0n51uv/ron1n-home/pull/23))
- Le carte PlayStation e PC hanno il pulsante per spegnere, accanto a quello per
  accendere. Chiedono conferma, e quello del PC compare quando in Home Assistant
  c'è il pulsante di c0n50le ([#23](https://github.com/1r0n51uv/ron1n-home/pull/23))
- Versione 0.14.2. La carta PlayStation non mostra più il codice PPSA al posto del
  nome: usa l'elenco dei giochi della console o il nome già visto, e se non c'è
  ancora scrive "Gioco senza nome" ([#21](https://github.com/1r0n51uv/ron1n-home/pull/21))
- Cinque carte nuove con i comandi della PlayStation, in "Aggiungi": giochi da avviare,
  misure, riposo, spegnimento e luce. Spegnimento e riposo chiedono conferma
  ([#21](https://github.com/1r0n51uv/ron1n-home/pull/21))
- Quattro carte per i comandi del robot, in "Aggiungi": "Pulizie", con aspira e lava
  per ogni stanza, "Come pulisce", con modo, potenza, acqua e percorso, "Base", che
  svuota, lava e asciuga i panni e dice cosa le manca, e "Opzioni", con volume, non
  disturbare e blocco bambini. La carta del robot lo fa suonare per trovarlo e legge
  la carica dal suo sensore ([#22](https://github.com/1r0n51uv/ron1n-home/pull/22))
- Versione 0.14.1. Un titolo di "Continua a guardare" premuto a TV spenta: l'avviso "accendo la TV"
  resta finché si accende, e se non si accende lo dice. Un secondo tocco intanto non
  fa ricominciare da capo ([#20](https://github.com/1r0n51uv/ron1n-home/pull/20))

## 2026-12-30

- Versione 0.14.0. Le carte PlayStation e PC mostrano sempre gli ultimi giochi con
  ore e giorno, anche da spenti, con la copertina meno sfocata sullo sfondo. Da
  spenti hanno "Accendi", se Home Assistant ha lo script; a console accesa un gioco
  di prima riparte con un tocco. Se la console tace non risulta più in gioco
  ([#19](https://github.com/1r0n51uv/ron1n-home/pull/19))
- Due carte nuove: "Raccolta rifiuti", con cosa mettere fuori stasera e le
  prossime sere, e "Pasti", con il prossimo piatto, la foto, il resto di oggi e
  quello che va scongelato o preparato prima. Un tocco apre la ricetta
  ([#18](https://github.com/1r0n51uv/ron1n-home/pull/18))
- Versione 0.13.0. "In riproduzione" e "Continua a guardare" sono una carta sola:
  in alto quello che va, con i comandi, e sotto gli altri titoli, fino a sei. La
  PlayStation mostra da quanto si gioca, temperatura, consumo, fotogrammi, ventola,
  spazio libero e ultimo trofeo, e dal pannello si avvia un gioco, si cambia la luce
  e si mette a riposo ([#17](https://github.com/1r0n51uv/ron1n-home/pull/17))

## 2026-12-29

- Versione 0.12.1, con il gioco della PS5 letto dalla console
  ([#16](https://github.com/1r0n51uv/ron1n-home/pull/16))
- Il gioco della PS5 e la sua copertina arrivano dalla console stessa, anche con
  il profilo non in linea; PlayStation Network resta di riserva, e per livello e
  trofei. I watt della console non finiscono tra i consumi delle prese
  ([#15](https://github.com/1r0n51uv/ron1n-home/pull/15))
- "Aggiungi un riquadro" mostra le carte in anteprima, con i dati di casa, divise
  in sezioni che si aprono e si chiudono
  ([#14](https://github.com/1r0n51uv/ron1n-home/pull/14))
- Se una copertina non si scarica subito, l'app riprova: il gioco della
  PlayStation a volte si vede per un minuto solo
  ([#13](https://github.com/1r0n51uv/ron1n-home/pull/13))
- Salvaschermo con venti paesaggi, sette nuovi: cervi nel bosco, vicolo sotto la
  pioggia, fondale, drago tra le nuvole, bivacco, banco del ramen e gufo.
  Persone, animali, case e alberi ridisegnati con più dettagli; niente passa più
  sotto le scritte e il prato d'erba pesa meno
  ([#10](https://github.com/1r0n51uv/ron1n-home/pull/10))
- Dietro le carte di TV, Nuvio, PlayStation e PC c'è l'immagine sfocata del film,
  della serie o del gioco. Le immagini restano sul tablet: a dispositivi spenti,
  e dopo un riavvio, si vedono ancora l'ultima riproduzione, i titoli di Nuvio e
  l'ultimo gioco
  ([#12](https://github.com/1r0n51uv/ron1n-home/pull/12))
- Cosa va in onda sulla TV, con copertina, tempo e comandi: pausa, 10 secondi
  indietro o avanti e volume. I titoli di "Continua a guardare" ripartono sulla TV
  con un tocco, anche se è spenta
  ([#11](https://github.com/1r0n51uv/ron1n-home/pull/11))
- Bentō come home, con carte da spostare e ridimensionare che più sono grandi e
  più mostrano, e salvaschermo con tredici paesaggi animati. Tolte la pagina
  Widget e le home Ensō e Marea. Una TV spenta da tanto si accende con uno
  script di Home Assistant
  ([#9](https://github.com/1r0n51uv/ron1n-home/pull/9))
- Quattro home alternative da scegliere in Opzioni (Ensō, Orizzonte con uno
  scenario al minuto, Marea con i consumi e Bentō con i widget), PIN che si può
  disattivare e robot che nei buchi brevi tiene l'ultimo stato con l'ora
  ([#8](https://github.com/1r0n51uv/ron1n-home/pull/8))

## 2026-12-28

- Percentuali e watt sempre leggibili nei riquadri, logo con la katana, trofei
  interi nel widget PlayStation, scatti trascinando i widget e tema Vetro più
  fluido ([#7](https://github.com/1r0n51uv/ron1n-home/pull/7))
- Giochi del PC con le ore di ognuno, da c0n50le, nella pagina Casa e tra i
  widget. A console spente o irraggiungibili restano ultimo gioco, copertina,
  trofei e ore, anche dopo un riavvio del tablet
  ([#6](https://github.com/1r0n51uv/ron1n-home/pull/6))

## 2026-12-25

- Pagine Casa e Stanze come nei bozzetti, griglia di widget da spostare e
  ridimensionare, Opzioni, tema Vetro chiaro e scuro, scene e automazioni con
  cosa fanno e quando partono, previsioni a ore, consumi di oggi, tablet dedicato
  e aggiornamenti dal mini PC ([#5](https://github.com/1r0n51uv/ron1n-home/pull/5))

## 2026-12-24

- Niente più schermata di blocco: la casa si vede sempre e, dopo 2 minuti senza
  tocchi, il primo tocco apre il PIN. Una TV spenta da tanto risulta spenta e non
  in errore, la PlayStation "Spenta o a riposo"
  anche quando il suo servizio non risponde
  ([#4](https://github.com/1r0n51uv/ron1n-home/pull/4))

## 2026-12-23

- Conferma prima di spegnere i dispositivi con l'etichetta "conferma" in Home Assistant
  ([#3](https://github.com/1r0n51uv/ron1n-home/pull/3))
- Pagina Consumi: potenza delle ultime 24 ore ed energia degli ultimi 7 giorni di
  ogni presa che misura, e i watt sul suo riquadro
  ([#3](https://github.com/1r0n51uv/ron1n-home/pull/3))
- Schermata bloccata e PIN con la home sfocata dietro, aggiornata dal vivo
  ([#3](https://github.com/1r0n51uv/ron1n-home/pull/3))
- Widget ron1nOS: calorie del giorno, download e stato del server, letti da Home
  Assistant ([#3](https://github.com/1r0n51uv/ron1n-home/pull/3))
- Widget "Continua a guardare" di Nuvio: i titoli lasciati a metà, collegando
  l'account con un codice dal telefono
  ([#3](https://github.com/1r0n51uv/ron1n-home/pull/3))
- Menu laterale con Casa, Stanze e Automazioni, e una colonna di widget a destra:
  cosa suona o va in onda, la PlayStation con gioco e trofei, e il robot con avvia, pausa e ritorno alla base.
  Il meteo di Home Assistant in testata e sulla schermata bloccata
  ([#3](https://github.com/1r0n51uv/ron1n-home/pull/3))
- Luminosità e colore delle luci: si aprono dal pulsante sul riquadro o tenendolo
  premuto ([#3](https://github.com/1r0n51uv/ron1n-home/pull/3))
- Collegamento a Home Assistant: accesso con l'utente del pannello, scene, luci,
  prese, TV e robot in tempo reale, un tocco per accendere e spegnere,
  con un'animazione finché il nuovo stato non è confermato.
  I tocchi vibrano anche se il tablet ha la vibrazione spenta, e la tastiera
  non copre più i pulsanti ([#2](https://github.com/1r0n51uv/ron1n-home/pull/2))
- Prima versione dell'app per provare il tablet: schermata bloccata, PIN a 4
  cifre, blocco automatico e dati del tablet
  ([#1](https://github.com/1r0n51uv/ron1n-home/pull/1)). La versione di prova
  si installa accanto e non chiede il PIN. Ogni tocco vibra e si vede.
