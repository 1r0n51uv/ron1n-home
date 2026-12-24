# ron1n casa

App Android per il tablet all'ingresso di casa: da lì si comandano scene,
luci, prese e robot tramite Home Assistant. Fa parte di
[ron1n](https://github.com/1r0n51uv/ron1n).

La casa si vede sempre. Dopo 2 minuti senza tocchi il primo tocco chiede il PIN a
4 cifre, e poi si comanda: scene, luci, prese e robot di Home Assistant, stanza per stanza, in tempo
reale. Al primo avvio chiede indirizzo, nome e password di un utente di Home
Assistant non amministratore; conserva solo un token, che si revoca dal profilo
di quell'utente.

- Kotlin e Jetpack Compose, da Android 8 in su.
- Bozzetti dei temi: [`docs/bozzetti`](docs/bozzetti/README.md).

## Compilare

Servono JDK 21 e l'SDK Android (piattaforma 37.2).

```sh
./gradlew testDebugUnitTest lintRelease assembleRelease
```

`./gradlew assembleDebug` crea "ron1n casa prova", che si installa accanto a
quella vera e non chiede il PIN: serve solo per le prove.

La release viene firmata se c'è `keystore.properties` (non versionato) con
`storeFile`, `storePassword`, `keyAlias` e `keyPassword`. Senza, l'APK esce
non firmato e Android non lo installa.

Per il widget "Continua a guardare" servono in `local.properties` (non
versionato) `NUVIO_URL` e `NUVIO_CHIAVE`, l'indirizzo e la chiave pubblica del
servizio di Nuvio. Senza, l'app funziona e il widget non compare. L'account si
collega dal tablet con un codice; nomi e locandine vengono da Cinemeta.

Per far chiedere conferma prima di spegnere un dispositivo, per esempio la presa
di un computer, dai alla sua entità in Home Assistant l'etichetta `conferma`.

## Prove con Home Assistant

I test non usano mai quello di casa. Con un'istanza di prova che ha `demo:` nella
configurazione si provano anche accesso e comandi veri:

```sh
HA_PROVA="127.0.0.1:8123 nome password" ./gradlew testDebugUnitTest
```
