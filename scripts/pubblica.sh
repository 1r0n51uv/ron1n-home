#!/usr/bin/env bash
# Compila la release firmata e la mette dove il tablet cerca gli aggiornamenti:
# la cartella www della configurazione di Home Assistant.
set -euo pipefail

www=${1:?uso: scripts/pubblica.sh /percorso/della/configurazione/www}
cd "$(dirname "$0")/.."
[ -f keystore.properties ] || { echo "Manca keystore.properties: senza chiave la release non si installa." >&2; exit 1; }

./gradlew testDebugUnitTest lintRelease assembleRelease --console=plain

uscita=app/build/outputs/apk/release
leggi() { sed -n "s/.*\"$1\": *\"\{0,1\}\([^\",]*\).*/\1/p" "$uscita/output-metadata.json" | head -n 1; }
pacchetto=$(leggi applicationId)
codice=$(leggi versionCode)
nome=$(leggi versionName)
file=ron1n-casa-$codice.apk

mkdir -p "$www/ron1n-casa"
cp "$uscita/app-release.apk" "$www/ron1n-casa/$file"
# L'avviso per ultimo, così il tablet non cerca un file a metà.
printf '{"codice":%s,"nome":"%s","file":"%s"}\n' "$codice" "$nome" "$file" >"$www/ron1n-casa/$pacchetto.json"
echo "Pubblicata la $nome ($codice)."
