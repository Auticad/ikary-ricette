<#
  Crea il file .env nella radice del progetto con password casuali e robuste.

  Uso (PowerShell, dalla radice del progetto):
      powershell -ExecutionPolicy Bypass -File .\scripts\genera-env.ps1
      powershell -ExecutionPolicy Bypass -File .\scripts\genera-env.ps1 -Force   # rigenera (vedi avviso)

  Cosa fa:
    - genera 4 password di 24 caratteri (lettere e cifre, circa 140 bit di entropia ciascuna)
      con il generatore crittografico di .NET (RandomNumberGenerator), non con Get-Random;
    - non chiede chiavi API: la chiave OpenAI si legge dalla variabile d'ambiente OPENAI_API_KEY;
    - scrive .env in UTF-8 senza BOM (formato richiesto da docker compose e Spring Boot);
    - limita i permessi del file al solo utente Windows corrente;
    - mostra una sola volta la password di admin per il primo accesso.

  Il file .env NON va mai committato: e' gia' escluso da .gitignore.

  ATTENZIONE con -Force: MySQL legge le password solo alla PRIMA creazione del volume.
  Dopo una rigenerazione serve:  docker compose down -v   (cancella i dati del database,
  che al riavvio vengono ricreati: catalogo, clienti di esempio, account admin e user).
#>
param([switch]$Force)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $root ".env"

if ((Test-Path $envFile) -and -not $Force) {
    Write-Host "Il file .env esiste gia': non lo sovrascrivo." -ForegroundColor Yellow
    Write-Host "Per rigenerarlo usa -Force, poi esegui 'docker compose down -v' (vedi l'avviso nello script)."
    exit 1
}

# Alfabeto senza caratteri ambigui (0/O, 1/l/I) e senza simboli: nessun problema di escape
# in .env, YAML, URL JDBC o riga di comando.
$alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()

function New-Secret([int]$length = 24) {
    $n = $alphabet.Length
    $limit = 256 - (256 % $n)          # scarta i byte oltre il multiplo: nessuna distorsione statistica
    $chars = New-Object System.Collections.Generic.List[char]
    $buffer = New-Object byte[] 1
    while ($chars.Count -lt $length) {
        $rng.GetBytes($buffer)
        if ($buffer[0] -lt $limit) { $chars.Add($alphabet[$buffer[0] % $n]) }
    }
    return -join $chars
}

$mysqlRoot = New-Secret
$dbPassword = New-Secret
$adminPassword = New-Secret
$userPassword = New-Secret

$content = @"
# File generato da scripts/genera-env.ps1 il $(Get-Date -Format "yyyy-MM-dd HH:mm").
# SEGRETO: resta solo su questo PC, escluso da git. Non condividerlo e non incollarlo in chat.
MYSQL_ROOT_PASSWORD=$mysqlRoot
DB_PASSWORD=$dbPassword
APP_ADMIN_PASSWORD=$adminPassword
APP_USER_PASSWORD=$userPassword
# OPENAI_API_KEY=segnaposto-non-usare   (la chiave vera sta nella variabile d'ambiente di Windows)
OPENAI_MODEL=gpt-6-luna
APP_CHAT_USER_DAILY=30
APP_CHAT_DAILY=300
"@

[System.IO.File]::WriteAllText($envFile, $content.Replace("`r`n", "`n") + "`n", (New-Object System.Text.UTF8Encoding($false)))

# Permessi: solo l'utente corrente (niente ereditarieta' dalla cartella).
try {
    icacls $envFile /inheritance:r /grant:r "$($env:USERNAME):(F)" | Out-Null
} catch {
    Write-Host "Permessi del file non modificati: $($_.Exception.Message)" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "Creato $envFile" -ForegroundColor Green
Write-Host "Primo accesso:  admin / $adminPassword"
Write-Host "Account utente: user  / (vedi APP_USER_PASSWORD nel file .env)"
if (-not [Environment]::GetEnvironmentVariable("OPENAI_API_KEY", "User")) { Write-Host "Chatbot disattivato: manca la variabile d'ambiente OPENAI_API_KEY." }
Write-Host ""
Write-Host "Prossimo passo:  docker compose up --build"
Write-Host "Se avevi gia' avviato il progetto con le vecchie password: docker compose down -v  (poi up --build)."
