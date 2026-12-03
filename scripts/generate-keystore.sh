#!/usr/bin/env bash
set -euo pipefail

KEYSTORE_PATH="${1:-keystore/bluemerry-release.jks}"
KEY_ALIAS="${2:-bluemerry}"
DIR=$(dirname "$KEYSTORE_PATH")
mkdir -p "$DIR"

if [ -f "$KEYSTORE_PATH" ]; then
  echo "Keystore sudah ada di $KEYSTORE_PATH. Hapus dulu jika ingin membuat baru."
  exit 1
fi

read -rsp "Masukkan Password Keystore (min 6 karakter, catat baik-baik!): " PASS
echo ""
if [ ${#PASS} -lt 6 ]; then
  echo "Password minimal 6 karakter!"
  exit 1
fi

keytool -genkeypair -v \
  -keystore "$KEYSTORE_PATH" \
  -alias "$KEY_ALIAS" \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -storepass "$PASS" \
  -keypass "$PASS" \
  -dname "CN=BlueMerry Messenger, OU=Mobile, O=BlueMerry, L=Jakarta, S=DKI Jakarta, C=ID"

base64 "$KEYSTORE_PATH" | tr -d '\r\n' > "$DIR/KEYSTORE_BASE64.txt"

echo ""
echo "============================================================"
echo "KEYSTORE PERMANEN BERHASIL DIBUAT!"
echo "============================================================"
echo "File Keystore : $KEYSTORE_PATH (SIMPAN BACKUP & JANGAN COMMIT KE REPO PUBLIK!)"
echo "Base64 Output : $DIR/KEYSTORE_BASE64.txt"
echo ""
echo "Masukkan 4 Secret berikut ke GitHub Repo -> Settings -> Secrets and variables -> Actions:"
echo "  1) KEYSTORE_BASE64   = isi dari file $DIR/KEYSTORE_BASE64.txt"
echo "  2) KEYSTORE_PASSWORD = $PASS"
echo "  3) KEY_ALIAS         = $KEY_ALIAS"
echo "  4) KEY_PASSWORD      = $PASS"
