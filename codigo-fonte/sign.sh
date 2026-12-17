#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${KEYSTORE:?Informe o caminho da chave privada, fora do projeto}"
: "${KEYPASS:?Informe a senha privada no ambiente}"
BT="${BT:-$PWD/sdk/build-tools/android-15}"
mkdir -p release
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias escala-jbs-offline --ks-pass env:KEYPASS --key-pass env:KEYPASS --out release/"Escala JBS.apk" build/aligned.apk
"$BT/apksigner" verify --verbose --print-certs release/"Escala JBS.apk"
"$BT/zipalign" -c 4 release/"Escala JBS.apk"
