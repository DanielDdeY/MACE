<#
.SYNOPSIS
    Pruebas de Resolve-InnoSetup.ps1 con un ISCC simulado (no necesita Inno Setup instalado).

.DESCRIPTION
    El ISCC falso es un .cmd que imprime la linea "Compiler engine version" con la version de
    FAKE_INNO_VERSION y sale con el codigo de FAKE_INNO_EXIT. Se ejecutan todos los casos y al
    final se informa cada fallo. Compatible con Windows PowerShell 5.1.
#>
Set-StrictMode -Version 2
$ErrorActionPreference = 'Stop'

$script = Join-Path (Split-Path -Parent $PSScriptRoot) 'Resolve-InnoSetup.ps1'
$root = Join-Path ([IO.Path]::GetTempPath()) ('mace-inno-test-' + [Guid]::NewGuid().ToString('N'))
$inno = Join-Path $root 'Inno Setup 6'
New-Item -ItemType Directory -Force -Path $inno | Out-Null

$utf8 = New-Object System.Text.UTF8Encoding($false)
$iscc = Join-Path $inno 'ISCC.cmd'
[IO.File]::WriteAllText($iscc, (@(
    '@echo off',
    'echo Inno Setup 6 Command-Line Compiler',
    'if "%FAKE_INNO_VERSION%"=="" goto fin',
    'echo Compiler engine version: Inno Setup %FAKE_INNO_VERSION%',
    ':fin',
    'if "%FAKE_INNO_EXIT%"=="" exit /b 0',
    'exit /b %FAKE_INNO_EXIT%'
) -join "`r`n") + "`r`n", [Text.Encoding]::ASCII)
foreach ($name in 'ISCmplr.dll', 'Setup.e32', 'SetupLdr.e32', 'license.txt', 'leeme.htm') {
    [IO.File]::WriteAllText((Join-Path $inno $name), "contenido de $name", $utf8)
}

$policy = Join-Path $root 'innosetup-9.8.7.json'
$policyJson = @{
    version = '9.8.7'
    iscc = $iscc
    officialRelease = 'https://example.invalid/release'
    license = 'https://example.invalid/license.txt'
    licenseReview = 'PENDING'
} | ConvertTo-Json
[IO.File]::WriteAllText($policy, $policyJson, $utf8)

$failures = New-Object System.Collections.Generic.List[string]

function Invoke-Resolve([string]$Version, [string]$Exit, [string[]]$Extra) {
    $env:FAKE_INNO_VERSION = $Version
    $env:FAKE_INNO_EXIT = $Exit
    # El script escribe en stderr al fallar; en 5.1, con 'Stop', eso cortaria la prueba.
    $ErrorActionPreference = 'Continue'
    $output = & powershell.exe -NoProfile -ExecutionPolicy Bypass -File $script -PolicyPath $policy @Extra 2>&1 |
        ForEach-Object { "$_" }
    return [pscustomobject]@{ Code = $LASTEXITCODE; Output = ($output -join "`n") }
}

function Assert-Case([string]$Name, [bool]$Condition, [string]$Detail) {
    if ($Condition) { Write-Host "OK    $Name" }
    else { Write-Host "FALLO $Name :: $Detail"; $failures.Add($Name) }
}

try {
    $report = Join-Path $root 'salida\MACE-build-tools.txt'
    $envFile = Join-Path $root 'github-env.txt'
    $r = Invoke-Resolve '9.8.7' '' @('-ReportPath', $report, '-GitHubEnvPath', $envFile)
    Assert-Case 'version fijada: termina bien' ($r.Code -eq 0) $r.Output
    $text = if (Test-Path -LiteralPath $report) { Get-Content -LiteralPath $report -Raw } else { '' }
    Assert-Case 'informe con la version del motor' ($text -match 'Motor informado por ISCC: Inno Setup 9\.8\.7') $text
    Assert-Case 'informe con el SHA-256 del motor' ($text -match '(?m)^[0-9a-f]{64}  \S+  Setup\.e32?$') $text
    Assert-Case 'informe incluye la licencia de Inno' ($text -match '(?m)  license\.txt?$') $text
    Assert-Case 'informe no incluye documentacion' ($text -notmatch 'leeme\.htm') $text
    $envText = if (Test-Path -LiteralPath $envFile) { Get-Content -LiteralPath $envFile -Raw } else { '' }
    Assert-Case 'exporta MACE_ISCC y MACE_INNO_VERSION' (
        $envText -match [regex]::Escape("MACE_ISCC=$iscc") -and $envText -match 'MACE_INNO_VERSION=9\.8\.7') $envText

    $r = Invoke-Resolve '9.8.8' '' @()
    Assert-Case 'otra version: falla' ($r.Code -ne 0) $r.Output
    Assert-Case 'otra version: dice cual encontro' ($r.Output -match '9\.8\.8' -and $r.Output -match '9\.8\.7') $r.Output

    $r = Invoke-Resolve '9.8.8' '' @('-WarnOnly')
    Assert-Case 'otra version con -WarnOnly: solo avisa' ($r.Code -eq 0 -and $r.Output -match '::warning::') $r.Output

    $r = Invoke-Resolve '' '' @()
    Assert-Case 'sin linea del motor: falla' ($r.Code -ne 0 -and $r.Output -match 'Compiler engine version') $r.Output

    $r = Invoke-Resolve '9.8.7' '2' @()
    Assert-Case 'ISCC con error: falla' ($r.Code -ne 0 -and $r.Output -match 'codigo 2') $r.Output

    # Sin -PolicyPath: usa innosetup-6.7.1.json junto al script (falla en 5.1 si se resuelve en param()).
    $env:FAKE_INNO_VERSION = '6.7.1'
    $env:FAKE_INNO_EXIT = ''
    $ErrorActionPreference = 'Continue'
    $out = & powershell.exe -NoProfile -ExecutionPolicy Bypass -File $script -IsccPath $iscc 2>&1 | ForEach-Object { "$_" }
    $code = $LASTEXITCODE
    $ErrorActionPreference = 'Stop'
    $out = $out -join "`n"
    Assert-Case 'politica por defecto junto al script' ($code -eq 0 -and $out -match 'Inno Setup fijado: 6\.7\.1 \(innosetup-6\.7\.1\.json\)') $out

    $r = Invoke-Resolve '9.8.7' '' @('-IsccPath', (Join-Path $root 'no-existe\ISCC.exe'))
    Assert-Case 'sin ISCC: falla sin instalar nada' ($r.Code -ne 0 -and $r.Output -match 'No se encontro ISCC') $r.Output
} finally {
    Remove-Item Env:\FAKE_INNO_VERSION -ErrorAction SilentlyContinue
    Remove-Item Env:\FAKE_INNO_EXIT -ErrorAction SilentlyContinue
    Remove-Item -LiteralPath $root -Recurse -Force -ErrorAction SilentlyContinue
}

if ($failures.Count) {
    Write-Host "INNO_TEST fallos=$($failures.Count): $($failures -join '; ')"
    exit 1
}
Write-Host 'INNO_TEST fallos=0'
exit 0
