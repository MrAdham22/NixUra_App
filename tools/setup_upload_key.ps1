# Creates NixUra's Google Play upload key and tells Gradle where it is. Run it once, in your own terminal:
#   powershell -ExecutionPolicy Bypass -File tools\setup_upload_key.ps1
# You type the password; it is written only to %USERPROFILE%\.gradle\gradle.properties (outside the repo), which
# androidApp/build.gradle.kts reads (nixuraUpload*). The key file goes to %USERPROFILE%\nixura-upload.jks.
# BACK UP BOTH the .jks file and the password (password manager + a second copy). Losing them means asking Google
# support for an upload-key reset.

$ErrorActionPreference = 'Stop'
$store = Join-Path $env:USERPROFILE 'nixura-upload.jks'
$alias = 'nixura-upload'
$props = Join-Path $env:USERPROFILE '.gradle\gradle.properties'

if (Test-Path $store) { Write-Host "An upload key already exists at $store. Nothing was changed."; exit 1 }

$keytool = if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\keytool.exe")) { "$env:JAVA_HOME\bin\keytool.exe" } else { 'keytool' }

$first = Read-Host 'Choose a password for the upload key (at least 8 characters)' -AsSecureString
$second = Read-Host 'Type it again' -AsSecureString
$plain = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($first))
$again = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($second))
if ($plain -ne $again) { Write-Host 'The two passwords differ. Nothing was created.'; exit 1 }
if ($plain.Length -lt 8) { Write-Host 'The password is shorter than 8 characters. Nothing was created.'; exit 1 }
# Gradle reads gradle.properties as Latin-1: keep to plain English letters, digits and symbols.
if ($plain -match '[^\x20-\x7E]') { Write-Host 'Use only English letters, digits and symbols. Nothing was created.'; exit 1 }

# One password for the store and the key (PKCS12 keystores use one anyway). The name on the certificate is not shown to users.
& $keytool -genkeypair -keystore $store -storetype PKCS12 -alias $alias -keyalg RSA -keysize 4096 -validity 10000 `
    -dname 'CN=Adham Elgendy, O=NixUra, C=EG' -storepass $plain -keypass $plain
if ($LASTEXITCODE -ne 0) { Write-Host 'keytool failed. Nothing was saved to gradle.properties.'; exit 1 }

New-Item -ItemType Directory -Force (Split-Path $props) | Out-Null
$storePath = $store.Replace('\', '/')
# A backslash is an escape in .properties files: write each one twice.
$escaped = $plain.Replace('\', '\\')
$lines = @(
    '',
    '# NixUra Play upload key (tools/setup_upload_key.ps1). Keep this file private.',
    "nixuraUploadStore=$storePath",
    "nixuraUploadStorePassword=$escaped",
    "nixuraUploadKeyAlias=$alias",
    "nixuraUploadKeyPassword=$escaped"
)
Add-Content -Path $props -Value $lines -Encoding ASCII

Write-Host ''
Write-Host "Done. Key: $store"
Write-Host "Gradle settings added to: $props"
Write-Host 'Now back up nixura-upload.jks and the password somewhere safe.'
Write-Host 'Upload key fingerprints (add them in Firebase, see docs/PLAY_RELEASE.md, A5):'
& $keytool -list -v -keystore $store -alias $alias -storepass $plain | Select-String 'SHA1:|SHA256:'
$plain = $null; $again = $null; $escaped = $null
