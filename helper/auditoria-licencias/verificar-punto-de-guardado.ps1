param([string]$Repository)
# Windows PowerShell 5.1 x64. Read only: Git plumbing, source text and metadata.
# No network, builds, suites, product, registry, services, elevation or file writes.
$ErrorActionPreference='Stop'
$script:Different=0
$script:Unknown=0
$script:Ok=0
function Result([string]$State,[string]$Check,[string]$Detail) {
    if($State -eq 'DIFIERE'){$script:Different++}
    elseif($State -eq 'NO COMPROBABLE'){$script:Unknown++}
    else{$script:Ok++}
    Write-Output ("{0} | {1} | {2}" -f $State,$Check,$Detail)
}
function Git-Read([string]$Root,[string[]]$Arguments) {
    # Direct process, no shell. Inputs are fixed args, recorded refs and repo paths.
    # Windows filenames cannot contain double quotes; no arg used here ends in '\'.
    foreach($arg in $Arguments){if($arg.Contains('"')){throw 'INVALID_GIT_ARGUMENT'}}
    if($Root.Contains('"')){throw 'INVALID_ROOT'}
    $psi=New-Object Diagnostics.ProcessStartInfo
    $psi.FileName='git.exe'
    $all=@('--no-optional-locks','-C',$Root)+$Arguments
    $psi.Arguments=(@($all | ForEach-Object {'"'+$_+'"'}) -join ' ')
    $psi.UseShellExecute=$false
    $psi.CreateNoWindow=$true
    $psi.RedirectStandardOutput=$true
    $psi.RedirectStandardError=$true
    $psi.EnvironmentVariables['GIT_NO_LAZY_FETCH']='1'
    $psi.EnvironmentVariables['GIT_TERMINAL_PROMPT']='0'
    $psi.EnvironmentVariables['GIT_OPTIONAL_LOCKS']='0'
    $psi.StandardOutputEncoding=[Text.UTF8Encoding]::new($false)
    $psi.StandardErrorEncoding=[Text.UTF8Encoding]::new($false)
    $process=[Diagnostics.Process]::new()
    $process.StartInfo=$psi
    try {
        [void]$process.Start()
        $outTask=$process.StandardOutput.ReadToEndAsync()
        $errTask=$process.StandardError.ReadToEndAsync()
        $process.WaitForExit()
        # Never print stderr: Git errors can disclose absolute local paths.
        [void]$errTask.Result
        [pscustomobject]@{Code=$process.ExitCode;Text=$outTask.Result.TrimEnd("`r","`n")}
    } finally {$process.Dispose()}
}
function Repo-Path([string]$Relative) {
    if([IO.Path]::IsPathRooted($Relative)){throw 'RELATIVE_PATH_REQUIRED'}
    $p=[IO.Path]::GetFullPath((Join-Path $script:Root $Relative))
    $prefix=$script:Root.TrimEnd('\','/')+[IO.Path]::DirectorySeparatorChar
    if(-not $p.StartsWith($prefix,[StringComparison]::OrdinalIgnoreCase)){throw 'OUTSIDE_REPOSITORY'}
    return $p
}
function Source-Text([string]$Relative) {
    return [IO.File]::ReadAllText((Repo-Path $Relative),[Text.Encoding]::UTF8)
}
function Check-Pattern([string]$Label,[string]$Relative,[string]$Pattern) {
    try {
        if((Source-Text $Relative) -match $Pattern){Result 'OK' $Label 'fuente coincide'}
        else{Result 'DIFIERE' $Label 'fuente distinta; no se ejecuta el binario'}
    } catch {Result 'NO COMPROBABLE' $Label 'fuente ausente o lectura no disponible'}
}
function Check-FileAtCommit([string]$Label,[string]$GitRoot,[string]$Commit,[string]$Relative) {
    try {
        $actualPath=Join-Path $GitRoot $Relative
        if(-not [IO.File]::Exists($actualPath)){Result 'NO COMPROBABLE' $Label 'archivo local ausente';return}
        $blob=Git-Read $GitRoot @('cat-file','blob',($Commit+':'+$Relative))
        if($blob.Code -ne 0){Result 'NO COMPROBABLE' $Label 'objeto Git no disponible';return}
        # These guarded files are UTF-8 text. Compare content, tolerate CRLF/LF.
        $actual=[IO.File]::ReadAllText($actualPath,[Text.Encoding]::UTF8).Replace("`r`n","`n").TrimEnd("`n")
        $expected=$blob.Text.Replace("`r`n","`n").TrimEnd("`n")
        if($actual -ceq $expected){Result 'OK' $Label 'contenido coincide con el commit (LF/CRLF normalizado)'}
        else{Result 'DIFIERE' $Label 'contenido distinto; no se muestran digests'}
    } catch {Result 'NO COMPROBABLE' $Label 'comparacion no disponible'}
}
try {
    if($PSVersionTable.PSVersion.Major -ne 5 -or [IntPtr]::Size -ne 8){
        Result 'NO COMPROBABLE' 'entorno' 'requiere Windows PowerShell 5.1 x64';exit 2
    }
    if(-not $Repository){$Repository=Split-Path -Parent (Split-Path -Parent $PSScriptRoot)}
    $script:Root=[IO.Path]::GetFullPath($Repository).TrimEnd('\','/')
    $metadata='docs/estado/punto-de-guardado.json'
    $state=(Source-Text $metadata)|ConvertFrom-Json
    $anchor=[string]$state.git.anchor_head_before_checkpoint
    $registered=Git-Read $script:Root @('log','--diff-filter=A','--format=%H','--',$metadata)
    $lines=@($registered.Text -split "`r?`n"|Where-Object {$_ -match '^[0-9a-f]{40}$'})
    if($registered.Code -ne 0 -or -not $lines.Count){
        Result 'NO COMPROBABLE' 'commit del punto' 'JSON aun sin alta en Git o historia ausente'
    } else {
        $checkpoint=$lines[-1]
        $exists=Git-Read $script:Root @('cat-file','-e',($checkpoint+'^{commit}'))
        $ancestor=Git-Read $script:Root @('merge-base','--is-ancestor',$checkpoint,'HEAD')
        $after=Git-Read $script:Root @('rev-list','--count',($checkpoint+'..HEAD'))
        if($exists.Code -eq 0 -and $ancestor.Code -eq 0 -and $after.Code -eq 0){
            Result 'OK' 'commit del punto' ($checkpoint+'; commits posteriores='+$after.Text)
        } else {Result 'DIFIERE' 'commit del punto' 'no existe o no es antecesor de HEAD'}
        $parent=Git-Read $script:Root @('rev-parse',($checkpoint+'^'))
        if($parent.Code -eq 0 -and $parent.Text -eq $state.git.expected_checkpoint_parent){Result 'OK' 'padre del punto' 'coincide con HEAD de partida'}
        else{Result 'DIFIERE' 'padre del punto' 'distinto de la partida registrada'}
    }
    $baseExists=Git-Read $script:Root @('cat-file','-e',($anchor+'^{commit}'))
    if($baseExists.Code -eq 0){Result 'OK' 'commit base' $anchor}else{Result 'NO COMPROBABLE' 'commit base' 'objeto ausente'}
    $branch=Git-Read $script:Root @('branch','--show-current')
    if($branch.Code -eq 0 -and $branch.Text -eq $state.git.branch){Result 'OK' 'rama activa' 'coincide'}else{Result 'DIFIERE' 'rama activa' 'distinta o detached HEAD'}
    $tracking=Git-Read $script:Root @('rev-parse',([string]$state.git.tracking_ref))
    if($tracking.Code -ne 0){Result 'NO COMPROBABLE' 'seguimiento local' 'referencia ausente; no se hace fetch'}
    elseif($tracking.Text -eq $state.git.tracking_commit){
        $count=Git-Read $script:Root @('rev-list','--left-right','--count',([string]$state.git.tracking_ref+'...HEAD'))
        Result 'OK' 'seguimiento local' ('coincide; atras/adelante='+$count.Text+'; remoto real no consultado')
    } else{Result 'DIFIERE' 'seguimiento local' 'referencia local cambio; no se consulta remoto'}
    foreach($r in $state.git.auxiliary_branches){
        $found=Git-Read $script:Root @('rev-parse',('refs/heads/'+$r.name))
        if($found.Code -eq 0 -and $found.Text -eq $r.commit){Result 'OK' ('rama auxiliar '+$r.name) 'existe y conserva destino'}
        else{Result 'DIFIERE' ('rama auxiliar '+$r.name) 'ausente o destino distinto'}
    }
    foreach($tag in $state.git.tags){
        $found=Git-Read $script:Root @('rev-parse',('refs/tags/'+$tag.name+'^{}'))
        if($found.Code -eq 0 -and $found.Text -eq $tag.commit){Result 'OK' ('etiqueta '+$tag.name) 'existe y conserva destino'}
        else{Result 'DIFIERE' ('etiqueta '+$tag.name) 'ausente o destino distinto'}
    }
    Check-Pattern 'DLL 1.5.0' 'native/CMakeLists.txt' 'project\(mace_native\s+VERSION\s+1\.5\.0\s'
    Check-Pattern 'ABI 1.5' 'native/cmake/mace_version.h.in' '(?s)#define MACE_ABI_MAJOR 1u.*#define MACE_ABI_MINOR 5u'
    Check-Pattern 'helper 1.1.1' 'helper/Mace.Lhm.Helper/Mace.Lhm.Helper.csproj' '<Version>1\.1\.1</Version>'
    Check-Pattern 'protocolo C 2' 'native/src/telemetry/lhm_wire.h' '#define LHM_PROTOCOL_VERSION 2u'
    Check-Pattern 'protocolo C# 2' 'helper/Mace.Lhm.Protocol/WireProtocol.cs' 'const ushort Version = 2;'
    foreach($p in $state.frozen.metric_states.PSObject.Properties){Check-Pattern ('estado '+$p.Name) 'native/include/mace_status.h' ('\bMACE_METRIC_'+$p.Name+'\s*=\s*'+$p.Value+'\b')}
    foreach($p in $state.frozen.sizes.PSObject.Properties){Check-Pattern ('layout '+$p.Name) 'native/tests/test_abi_layouts.c' ('CHECK_SIZE\('+[regex]::Escape($p.Name)+',\s*'+$p.Value+'\)')}
    try {
        $exports=[regex]::Matches((Source-Text 'native/include/mace_api.h'),'(?m)^CP_API\s+[^;]+?\b(CP_\w+)\s*\(')
        if($exports.Count -eq $state.frozen.exports){Result 'OK' 'exports de fuente' ('declaraciones='+$exports.Count+'; no se carga DLL')}
        else{Result 'DIFIERE' 'exports de fuente' ('declaraciones='+$exports.Count)}
    } catch {Result 'NO COMPROBABLE' 'exports de fuente' 'cabecera no disponible'}
    foreach($relative in $state.source_guards.paths){Check-FileAtCommit ('4A/recepcion '+$relative) $script:Root $anchor $relative}
    foreach($relative in $state.candidate_eight_files){Check-FileAtCommit ('base ocho '+$relative) $script:Root $anchor $relative}
    foreach($candidate in $state.candidates){
        try {
            $source=Repo-Path $candidate.relative_source
            if(-not (Test-Path -LiteralPath (Join-Path $source '.git'))){Result 'NO COMPROBABLE' ('candidata '+$candidate.role) 'clon privado ausente; no se reconstruye';continue}
            $commit=Git-Read $source @('rev-parse','HEAD')
            if($commit.Code -eq 0 -and $commit.Text -eq $candidate.commit){Result 'OK' ('candidata '+$candidate.role) 'HEAD coincide'}
            else{Result 'DIFIERE' ('candidata '+$candidate.role) 'HEAD distinto'}
            foreach($relative in $state.candidate_eight_files){Check-FileAtCommit ('ocho '+$candidate.role+' '+$relative) $source $candidate.commit $relative}
        } catch {Result 'NO COMPROBABLE' ('candidata '+$candidate.role) 'lectura no disponible'}
    }
    $txt=Git-Read $script:Root @('ls-files','--','diagnostico-admin.txt','diagnostico-normal.txt','prueba-cpu.txt','mono-read-normal.txt')
    if($txt.Code -ne 0){Result 'NO COMPROBABLE' 'TXT locales' 'no se pudo leer indice'}
    elseif(-not $txt.Text){Result 'OK' 'TXT locales' 'ninguno versionado'}else{Result 'DIFIERE' 'TXT locales' 'hay TXT locales versionados; no se imprime contenido'}
    foreach($relative in $state.patches){
        if([IO.File]::Exists((Repo-Path $relative))){Result 'OK' ('parche '+[IO.Path]::GetFileName($relative)) 'presente; no se aplica'}
        else{Result 'DIFIERE' ('parche '+[IO.Path]::GetFileName($relative)) 'ausente'}
    }
    $status=Git-Read $script:Root @('status','--porcelain','--untracked-files=no')
    if($status.Code -ne 0){Result 'NO COMPROBABLE' 'arbol limpio' 'no se pudo leer estado'}
    elseif(-not $status.Text){Result 'OK' 'arbol limpio' 'sin cambios seguidos'}
    else{Result 'DIFIERE' 'arbol limpio' ('cambios seguidos='+@($status.Text -split "`r?`n").Count+'; no se restauran ni confirman')}
    $others=Git-Read $script:Root @('ls-files','--others','--exclude-standard')
    if($others.Code -ne 0){Result 'NO COMPROBABLE' 'archivos no seguidos' 'no se pudo enumerar'}
    else{
        $n=if($others.Text){@($others.Text -split "`r?`n").Count}else{0}
        $checkState=if($n -eq $state.git.untracked_before_checkpoint){'OK'}else{'DIFIERE'}
        Result $checkState 'archivos no seguidos' ('cantidad='+$n+'; registrados='+$state.git.untracked_before_checkpoint+'; no se imprime contenido')
    }
} catch {Result 'NO COMPROBABLE' 'verificacion' 'no se pudo completar; revisar herramientas/JSON sin publicar errores con rutas'}
Write-Output ('RESUMEN OK='+$script:Ok+' DIFIERE='+$script:Different+' NO_COMPROBABLE='+$script:Unknown)
if($script:Different -and $script:Unknown){exit 3}
if($script:Different){exit 1}
if($script:Unknown){exit 2}
exit 0
