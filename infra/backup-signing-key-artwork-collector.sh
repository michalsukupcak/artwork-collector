#!/usr/bin/env bash
# Backs up the signing key of the Android app, or checks an existing backup.
#
# Only the owner runs this, in Cloud Shell:
#   bash backup-signing-key-artwork-collector.sh                 make a backup
#   bash backup-signing-key-artwork-collector.sh check FILE.p12  check a backup
#
# It only reads from Google Cloud. Never send its password to anyone or paste it into a chat.
set -euo pipefail
umask 077

PROJECT_ID="artwork-collector"
FILE="signing-key-$PROJECT_ID.p12"

secret() { gcloud secrets versions access latest --project="$PROJECT_ID" --secret="$1" "${@:2}"; }
fingerprint() { # fingerprint FILE, with the password in KEY_PASSWORD
  keytool -list -v -keystore "$1" -storetype PKCS12 -storepass:env KEY_PASSWORD 2>/dev/null |
    awk '/SHA256:/ { print $2; exit }'
}
stop() { echo "STOP: $*" >&2; exit 1; }

dir="$(mktemp -d)"
trap 'rm -rf "$dir"' EXIT

secret android-release-keystore --out-file="$dir/$FILE"
KEY_PASSWORD="$(secret android-release-keystore-password)"
export KEY_PASSWORD
current="$(fingerprint "$dir/$FILE")" || true
[[ -n "$current" ]] || stop "the key in Secret Manager can't be opened."

case "${1:-backup}" in
  backup)
    echo "Key fingerprint (not secret): $current"
    echo
    echo "1. Your browser downloads $FILE. Allow it if it asks."
    cloudshell download "$dir/$FILE"
    read -rp "   Press Enter when the file is saved on your computer. "
    echo
    echo "2. Next, the password is shown. Copy it into your password manager."
    read -rp "   Press Enter to show it. "
    echo
    echo "   $KEY_PASSWORD"
    echo
    read -rp "   Press Enter when it is saved. The screen is then cleared. "
    printf '\033[2J\033[3J\033[H'
    echo "3. Now check the backup: upload $FILE to Cloud Shell and run"
    echo "   bash $(basename "$0") check $FILE"
    ;;
  check)
    file="${2:-}"
    [[ -f "$file" ]] || stop "file not found: ${file:-no file given}"
    read -rsp "Paste the password from your password manager (it stays hidden): " KEY_PASSWORD
    echo
    export KEY_PASSWORD
    saved="$(fingerprint "$file")" || true
    [[ -n "$saved" ]] || stop "the password doesn't open this file. The backup is NOT usable."
    [[ "$saved" == "$current" ]] || stop "this is a different key. The backup is NOT usable."
    rm -f "$file"
    echo "The backup works. Its fingerprint matches: $saved"
    echo "The uploaded copy was deleted from Cloud Shell."
    ;;
  *) stop "unknown command: $1" ;;
esac
