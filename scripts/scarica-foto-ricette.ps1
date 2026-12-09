<#
  Scarica le foto delle ricette da Wikimedia Commons in frontend/public/images/ricette/.

  Uso (PowerShell, dalla radice del progetto):
      powershell -ExecutionPolicy Bypass -File .\scripts\scarica-foto-ricette.ps1

  - Legge l'elenco da scripts/foto-ricette.json (file di destinazione + URL della miniatura 960 px).
  - Salta le foto gia' presenti: si puo' rilanciare senza riscaricare tutto.
  - Attende 1 secondo tra un download e l'altro e riprova fino a 3 volte (Wikimedia limita le richieste
    troppo rapide e chiede uno User-Agent descrittivo).
  - Alla fine controlla che ogni file sia davvero un JPEG o un PNG.
  Licenze e autori: CREDITI-FOTO.md (radice del progetto).
#>
param(
    [string]$Destinazione = (Join-Path $PSScriptRoot "..\frontend\public\images\ricette")
)

$ErrorActionPreference = "Stop"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$UserAgent = "IkaryRicette/1.0 (progetto didattico; https://github.com/Auticad) PowerShell"

$manifestPath = Join-Path $PSScriptRoot "foto-ricette.json"
$foto = Get-Content -Raw -Encoding UTF8 $manifestPath | ConvertFrom-Json
New-Item -ItemType Directory -Force -Path $Destinazione | Out-Null

function Test-Immagine([string]$path) {
    $bytes = [System.IO.File]::ReadAllBytes($path)
    if ($bytes.Length -lt 2000) { return $false }
    $jpeg = ($bytes[0] -eq 0xFF -and $bytes[1] -eq 0xD8)
    $png  = ($bytes[0] -eq 0x89 -and $bytes[1] -eq 0x50 -and $bytes[2] -eq 0x4E -and $bytes[3] -eq 0x47)
    return ($jpeg -or $png)
}

$scaricate = 0; $presenti = 0; $errori = @()
$i = 0
foreach ($f in $foto) {
    $i++
    $target = Join-Path $Destinazione $f.file
    if ((Test-Path $target) -and (Test-Immagine $target)) {
        $presenti++
        continue
    }
    $ok = $false
    for ($tentativo = 1; $tentativo -le 3 -and -not $ok; $tentativo++) {
        try {
            Write-Host ("[{0,2}/{1}] {2}" -f $i, $foto.Count, $f.file)
            Invoke-WebRequest -Uri $f.url -OutFile $target -UserAgent $UserAgent -UseBasicParsing -TimeoutSec 60
            if (Test-Immagine $target) { $ok = $true; $scaricate++ }
            else { throw "il file scaricato non e' un'immagine valida" }
        } catch {
            Write-Warning ("  tentativo {0} fallito: {1}" -f $tentativo, $_.Exception.Message)
            if (Test-Path $target) { Remove-Item $target -Force }
            Start-Sleep -Seconds (5 * $tentativo)
        }
    }
    if (-not $ok) { $errori += $f.file }
    Start-Sleep -Seconds 1
}

Write-Host ""
Write-Host ("Scaricate: {0}   Gia' presenti: {1}   Errori: {2}" -f $scaricate, $presenti, $errori.Count)
if ($errori.Count -gt 0) {
    Write-Warning ("Non scaricate: " + ($errori -join ", "))
    Write-Warning "Rilancia lo script: le foto gia' scaricate vengono saltate."
    exit 1
}
$mb = [math]::Round(((Get-ChildItem $Destinazione -File | Where-Object { $_.Extension -in ".jpg", ".png" } | Measure-Object Length -Sum).Sum / 1MB), 1)
Write-Host ("Tutte le foto sono in {0} ({1} MB)." -f (Resolve-Path $Destinazione), $mb)
