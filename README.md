# ron1n casa

App Android per il tablet all'ingresso di casa: da lì si comandano scene,
luci, prese e robot tramite Home Assistant. Fa parte di
[ron1n](https://github.com/1r0n51uv/ron1n).

La home è un Bentō: carte da tenere premute per spostarle e ridimensionarle, che
più sono grandi e più mostrano. Da lì si comandano scene, luci, prese e robot di
Home Assistant in tempo reale; le altre pagine sono stanze, consumi, automazioni
e opzioni.

Dopo 2 minuti senza tocchi parte il salvaschermo: paesaggi animati che seguono il
sole e il tempo veri, con l'ora e le stanze accese. Un tocco riapre la home e, se
è attivo, chiede prima il PIN a 4 cifre. Al primo avvio l'app chiede indirizzo,
nome e password di un utente di Home Assistant non amministratore; conserva solo
un token, che si revoca dal profilo di quell'utente.

La home (Bentō o classica), il salvaschermo, il tema (ron1n o Vetro), il PIN e la
luminosità di notte si scelgono in Opzioni.

- Kotlin e Jetpack Compose, da Android 8 in su.
- Bozzetti dei temi: [`docs/bozzetti`](docs/bozzetti/README.md).

## Compilare

Servono JDK 21 e l'SDK Android (piattaforma 37.2).

```sh
./gradlew testDebugUnitTest lintRelease assembleRelease
```

`./gradlew assembleDebug` crea "ron1n casa prova", che si installa accanto a
quella vera e parte con il PIN spento: serve solo per le prove. Le schermate si
provano anche senza accesso, con una casa inventata:

```sh
adb shell am start -n space.ron1n.home.prova/space.ron1n.home.Dimostrazione
```

La release viene firmata se c'è `keystore.properties` (non versionato) con
`storeFile`, `storePassword`, `keyAlias` e `keyPassword`. Senza, l'APK esce
non firmato e Android non lo installa.

La carta "Continua a guardare" tiene insieme quello che è in riproduzione, in alto con i
suoi comandi, e i titoli di Nuvio lasciati a metà. Per questi servono in `local.properties` (non
versionato) `NUVIO_URL` e `NUVIO_CHIAVE`, l'indirizzo e la chiave pubblica del
servizio di Nuvio. Senza, l'app funziona e la carta mostra solo la riproduzione. L'account si
collega dal tablet con un codice; nomi e locandine vengono da Cinemeta.

Per far chiedere conferma prima di spegnere un dispositivo, per esempio la presa
di un computer, dai alla sua entità in Home Assistant l'etichetta `conferma`.

Una TV che da spenta esce dalla rete si accende dal pannello solo se in Home
Assistant c'è uno script che sa svegliarla, chiamato `script.accendi_` e il nome
della sua entità. Con una TV sola va bene anche `script.accendi_tv`.

Il titolo di quello che va in onda e il tasto per far ripartire "Continua a
guardare" sulla TV vengono da [ron1n tvOS](https://github.com/1r0n51uv/ron1n-tvOS),
attraverso `sensor.tv_in_onda` e `script.tv_riproduci` di Home Assistant: si
installano dal repo `ron1n`, in `infra/homeassistant`. Delle altre app della TV si
vede solo il nome.

"Raccolta rifiuti" e "Pasti" vengono da `sensor.rifiuti` e `sensor.ron1nos_pasti`,
che si installano allo stesso modo da `infra/homeassistant`. Il calendario delle
raccolte si cambia lì. I pasti sono il piano di ron1nOS, e quello che va
scongelato o preparato prima sono le azioni scritte nelle sue ricette.

Misure e comandi della PlayStation vengono da ps5-homeassistant, che gira sulla
console (nel repo `ron1n`, `infra/mqtt`): si vede e si comanda solo quello che la
console offre. "Avvia un gioco" vuole ShadowMountPlus e nessun gioco in corso, la luce
vuole ps5-signal, "Riposo" e "Spegni" vogliono `power_actions` a `true`.

Gli ultimi sei giochi della PlayStation li ricorda il tablet: le ore sono quelle
dell'ultima partita, perché la console non dice il totale. Quelle del PC sono in tutto.

"Accendi" compare sulle carte di PlayStation e PC quando sono spenti e in Home
Assistant ci sono `script.accendi_ps5` e `script.accendi_pc`, dal repo `ron1n`, in
`infra/homeassistant`. La PlayStation si sveglia dal riposo, non da spenta.

Copertine e locandine si salvano nella memoria privata dell'app e fanno da sfondo
sfocato alle loro carte, anche quando il dispositivo è spento.

## Aggiornamenti

L'app controlla ogni giorno la cartella `www/ron1n-casa` della configurazione di
Home Assistant e, se c'è una versione più nuova, mostra un pulsante. Per
pubblicarne una, dalla macchina che ha la chiave di firma:

```sh
scripts/pubblica.sh /percorso/della/configurazione/www
```

La cartella `www` è leggibile da tutta la rete di casa: ci va solo l'APK, che
Android installa solo se è firmato con la stessa chiave. Home Assistant la
serve se esisteva già al suo avvio.

## Tablet dedicato

In Opzioni, "Tablet dedicato" rende l'app la schermata iniziale: parte
all'accensione e il tasto Home torna lì. Per impedire anche di uscirne, l'app
va resa proprietaria del tablet, una volta sola e senza account configurati:

```sh
adb shell dpm set-device-owner space.ron1n.home/.Amministratore
```

Per tornare indietro si spegne l'opzione, che sta dietro il PIN; per togliere
del tutto la proprietà serve il ripristino del tablet.

## Prove con Home Assistant

I test non usano mai quello di casa. Con un'istanza di prova che ha `demo:` nella
configurazione si provano anche accesso e comandi veri:

```sh
HA_PROVA="127.0.0.1:8123 nome password" ./gradlew testDebugUnitTest
```
