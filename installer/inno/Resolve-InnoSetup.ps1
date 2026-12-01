<#
.SYNOPSIS
    Comprueba que el compilador de Inno Setup es la version fijada y deja constancia de sus binarios.

.DESCRIPTION
    L04 de docs/PENDIENTES_L.md: el instalador tiene que salir de una version de Inno identificada.
    Lee la politica (innosetup-<version>.json), localiza ISCC.exe y compila un script minimo en una
    carpeta temporal para leer la version real del motor ("Compiler engine version"). Si no coincide
    con la fijada, falla: hay que revisar la licencia de la version nueva antes de cambiar la politica.

    No descarga ni instala nada. Antes, el flujo de entrega instalaba con Chocolatey la version que
    hubiera si el runner no traia Inno.

    Con -ReportPath escribe un informe con la version, la imagen del runner y el SHA-256 de los
    binarios de Inno: compilador, cargador y motor que acaban dentro de MACE-Setup.exe, y compresores.
    Con -GitHubEnvPath anade MACE_ISCC y MACE_INNO_VERSION para los pasos siguientes.
    Con -WarnOnly, una version distinta solo genera un aviso (para el CI de cada cambio).

    Compatible con Windows PowerShell 5.1.
#>
[CmdletBinding()]
param(
    # Vacio = innosetup-6.7.1.json junto al script. En 5.1, $PSScriptRoot no esta disponible
    # en los valores por defecto de param(), por eso se resuelve mas abajo.
    [string]$PolicyPath,
    [string]$IsccPath,
    [string]$ReportPath,
    [string]$GitHubEnvPath,
    [switch]$WarnOnly
)

Set-StrictMode -Version 2
$ErrorActionPreference = 'Stop'

function Write-Utf8Lines([string]$Path, [string[]]$Lines, [switch]$Append) {
    $parent = Split-Path -Parent $Path
    if ($parent -and -not (Test-Path -LiteralPath $parent)) {
        New-Item -ItemType Directory -Force -Path $parent | Out-Null
    }
    $encoding = New-Object System.Text.UTF8Encoding($false)
    $text = ($Lines -join "`r`n") + "`r`n"
    if ($Append) { [IO.File]::AppendAllText($Path, $text, $encoding) }
    else { [IO.File]::WriteAllText($Path, $text, $encoding) }
}

function Stop-WithError([string]$Message) {
    Write-Host "::error::$Message"
    [Console]::Error.WriteLine($Message)
    exit 1
}

if (-not $PolicyPath) {
    $here = Split-Path -Parent $MyInvocation.MyCommand.Path
    $PolicyPath = Join-Path $here 'innosetup-6.7.1.json'
}
if (-not (Test-Path -LiteralPath $PolicyPath -PathType Leaf)) {
    Stop-WithError "No existe la politica de Inno Setup: $PolicyPath"
}
$policy = Get-Content -LiteralPath $PolicyPath -Raw | ConvertFrom-Json
$pinned = [string]$policy.version
if ($pinned -notmatch '^\d+(\.\d+){1,3}$') {
    Stop-WithError "La politica $PolicyPath no tiene una version valida: '$pinned'."
}
if (-not $IsccPath) { $IsccPath = [string]$policy.iscc }

if (-not (Test-Path -LiteralPath $IsccPath -PathType Leaf)) {
    Stop-WithError ("No se encontro ISCC.exe en '$IsccPath'. No se instala otra version sin revisarla: " +
        "comprueba la imagen del runner y actualiza $(Split-Path -Leaf $PolicyPath) tras revisar su licencia (L04).")
}

# Compilacion minima en una carpeta temporal: el ejecutable que genera no se conserva.
$work = Join-Path ([IO.Path]::GetTempPath()) ('mace-inno-' + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Force -Path $work | Out-Null
$lines = @()
$exitCode = -1
try {
    $iss = Join-Path $work 'comprobar-version.iss'
    Write-Utf8Lines $iss @(
        '[Setup]',
        'AppName=MACE comprobacion de Inno Setup',
        'AppVersion=0.0.0',
        'CreateAppDir=no',
        'Uninstallable=no',
        'OutputBaseFilename=comprobar-version'
    )
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    $lines = @(& $IsccPath "/O$work" $iss 2>&1 | ForEach-Object { "$_" })
    $exitCode = $LASTEXITCODE
    $ErrorActionPreference = $previous
} finally {
    Remove-Item -LiteralPath $work -Recurse -Force -ErrorAction SilentlyContinue
}

if ($exitCode -ne 0) {
    $lines | ForEach-Object { Write-Host $_ }
    Stop-WithError "ISCC fallo al compilar el script minimo (codigo $exitCode)."
}

$engine = $null
foreach ($line in $lines) {
    if ($line -match '^\s*Compiler engine version:\s*Inno Setup\s+(\d+(?:\.\d+)+)') { $engine = $Matches[1]; break }
}
if (-not $engine) {
    $lines | ForEach-Object { Write-Host $_ }
    Stop-WithError 'ISCC no informo la version del motor ("Compiler engine version").'
}

if ($engine -ne $pinned) {
    $message = "El motor de Inno Setup es $engine y la version fijada es $pinned. " +
        "Revisa la licencia de la version nueva y actualiza la politica (L04) antes de construir el instalador."
    if ($WarnOnly) {
        Write-Host "::warning::$message"
    } else {
        Stop-WithError $message
    }
}

# Constancia de la herramienta efectiva: binarios de la carpeta de Inno (no recursivo).
$innoDir = Split-Path -Parent (Resolve-Path -LiteralPath $IsccPath).Path
$binaries = @(Get-ChildItem -LiteralPath $innoDir -File |
    Where-Object { $_.Extension -in '.exe', '.dll', '.e32', '.e64' -or $_.Name -ieq 'license.txt' } |
    Sort-Object Name)
$image = if ($env:ImageOS -or $env:ImageVersion) { "$env:ImageOS $env:ImageVersion".Trim() } else { 'no informada (ejecucion local)' }

$report = New-Object System.Collections.Generic.List[string]
$report.Add('MACE - herramienta que construye el instalador (L04 de docs/PENDIENTES_L.md)')
$report.Add("Inno Setup fijado: $pinned ($(Split-Path -Leaf $PolicyPath))")
$report.Add("Motor informado por ISCC: Inno Setup $engine")
$report.Add("ISCC: $IsccPath")
$report.Add("Imagen del runner: $image")
$report.Add("Release oficial de la version fijada: $($policy.officialRelease)")
$report.Add("Licencia: $($policy.license) (revision: $($policy.licenseReview))")
$report.Add('')
$report.Add('SHA-256 de los binarios de Inno usados (SHA-256, version del archivo, nombre):')
foreach ($file in $binaries) {
    $hash = (Get-FileHash -LiteralPath $file.FullName -Algorithm SHA256).Hash.ToLowerInvariant()
    $version = ([string]$file.VersionInfo.FileVersion).Trim()
    if (-not $version) { $version = '-' }
    $report.Add(('{0}  {1}  {2}' -f $hash, $version, $file.Name))
}

$report | ForEach-Object { Write-Host $_ }
if ($ReportPath) { Write-Utf8Lines $ReportPath $report.ToArray() }
if ($GitHubEnvPath) {
    Write-Utf8Lines $GitHubEnvPath @("MACE_ISCC=$IsccPath", "MACE_INNO_VERSION=$engine") -Append
}
exit 0
