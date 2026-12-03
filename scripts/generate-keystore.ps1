<#
.SYNOPSIS
  Membuat Release Keystore permanen untuk BlueMerry Android APK agar setiap update
  APK bisa langsung dipasang menimpa versi lama tanpa bentrok paket.
#>
param(
    [string]$KeystorePath = "keystore\bluemerry-release.jks",
    [string]$KeyAlias = "bluemerry"
)

$ErrorActionPreference = "Stop"
$dir = Split-Path -Parent $KeystorePath
if ($dir -and -not (Test-Path $dir)) {
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
}

if (Test-Path $KeystorePath) {
    Write-Host "Keystore sudah ada di $KeystorePath. Hapus dulu jika ingin membuat baru (PERHATIAN: mengganti keystore membuat APK baru tidak bisa menimpa APK lama!)." -ForegroundColor Yellow
    exit 1
}

$pass = Read-Host "Masukkan Password Keystore (minimal 6 karakter, catat baik-baik!)"
if ($pass.Length -lt 6) {
    Write-Host "Password minimal 6 karakter!" -ForegroundColor Red
    exit 1
}

& keytool -genkeypair -v `
    -keystore $KeystorePath `
    -alias $KeyAlias `
    -keyalg RSA `
    -keysize 2048 `
    -validity 10000 `
    -storepass $pass `
    -keypass $pass `
    -dname "CN=BlueMerry Messenger, OU=Mobile, O=BlueMerry, L=Jakarta, S=DKI Jakarta, C=ID"

$b64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path $KeystorePath)))
$b64File = "$dir\KEYSTORE_BASE64.txt"
Set-Content -Path $b64File -Value $b64 -NoNewline

Write-Host ""
Write-Host "============================================================" -ForegroundColor Green
Write-Host "KEYSTORE PERMANEN BERHASIL DIBUAT!" -ForegroundColor Green
Write-Host "============================================================" -ForegroundColor Green
Write-Host "File Keystore : $KeystorePath (SIMPAN BACKUP & JANGAN COMMIT KE REPO PUBLIK!)"
Write-Host "Base64 Output : $b64File"
Write-Host ""
Write-Host "Masukkan 4 Secret berikut ke GitHub Repo -> Settings -> Secrets and variables -> Actions:"
Write-Host "  1) KEYSTORE_BASE64   = isi dari file $b64File"
Write-Host "  2) KEYSTORE_PASSWORD = $pass"
Write-Host "  3) KEY_ALIAS         = $KeyAlias"
Write-Host "  4) KEY_PASSWORD      = $pass"
Write-Host ""
