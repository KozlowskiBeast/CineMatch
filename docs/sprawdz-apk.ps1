param(
    [Parameter(Mandatory)][string]$Apk,
    [string]$Sdk = $env:ANDROID_HOME,
    [string]$ApplicationId,
    [string]$CertificateSha256,
    [switch]$Release
)
$ErrorActionPreference = 'Stop'
if (!$Sdk) { $Sdk = "$env:LOCALAPPDATA\Android\Sdk" }
$tools = Get-ChildItem "$Sdk\build-tools" -Directory |
    Where-Object { $_.Name -match '^\d+\.\d+\.\d+$' } |
    Sort-Object { [version]$_.Name } -Descending | Select-Object -First 1
if (!$tools) { throw 'Brak Android SDK Build Tools' }
$path = (Get-Item -LiteralPath $Apk).FullName
$meta = & "$tools\aapt.exe" dump badging $path
if ($LASTEXITCODE) { throw 'Nie mozna odczytac APK' }
$meta | Select-String '^(package:|sdkVersion:|targetSdkVersion:|application-debuggable|launchable-activity:)'
$signer = & "$tools\apksigner.bat" verify --print-certs $path
if ($LASTEXITCODE) { throw 'Niepoprawny podpis APK' }
$signer | Select-String 'certificate DN:|certificate SHA-256 digest:'
Get-FileHash -LiteralPath $path | Select-Object -ExpandProperty Hash
if ($ApplicationId -and !($meta -match ("^package: name='" + [regex]::Escape($ApplicationId) + "'"))) {
    throw 'Inny identyfikator aplikacji'
}
if ($CertificateSha256) {
    $expected = $CertificateSha256 -replace '[:\s]', ''
    $digests = @($signer -match '^Signer #\d+ certificate SHA-256 digest:')
    if ($expected -notmatch '^[a-f0-9]{64}$' -or $digests.Count -ne 1 -or
        $digests[0] -notmatch "digest: $expected$") {
        throw 'Nieoczekiwany certyfikat podpisu'
    }
}
if ($Release) {
    if (!$ApplicationId -or !$CertificateSha256) {
        throw 'Do kontroli wydania podaj ApplicationId i CertificateSha256'
    }
    $issues = @()
    if ($meta -match '^application-debuggable') { $issues += 'Wlaczony tryb debug' }
    if ($signer -match 'CN=Android Debug') { $issues += 'Testowy certyfikat Androida' }
    if ($meta -match "^package: name='com\.example\.") { $issues += 'Przykladowy identyfikator aplikacji' }
    if ($issues) { throw ($issues -join ', ') }
}
