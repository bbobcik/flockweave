#requires -Version 7.0
param(
    [Parameter(Mandatory)][ValidateSet('Backup', 'Restore')][string]$Action,
    [Parameter(Mandatory)][string]$Source,
    [Parameter(Mandatory)][string]$Destination
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

function Get-CheckedPath {
    param([string]$Path)
    $full = [IO.Path]::TrimEndingDirectorySeparator($ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Path))
    $cursor = $full
    while ($cursor) {
        if ([IO.Path]::Exists($cursor) -and
                ([IO.File]::GetAttributes($cursor) -band [IO.FileAttributes]::ReparsePoint)) {
            throw "Refusing a link or junction in $cursor"
        }
        $cursor = [IO.Path]::GetDirectoryName($cursor)
    }
    return $full
}

function Copy-VerifiedFile {
    param([IO.Stream]$Stream, [string]$Target, [string]$Expected)
    $digest = [Convert]::ToHexString([Security.Cryptography.SHA256]::HashData($Stream)).ToLowerInvariant()
    if ($Expected -and $digest -cne $Expected) {
        throw "Source digest mismatch for $Target"
    }
    $Stream.Position = 0
    $output = [IO.File]::Open($Target, 'CreateNew', 'Write', 'None')
    try {
        $Stream.CopyTo($output)
        $output.Flush($true)
    } finally {
        $output.Dispose()
    }
    if ((Get-FileHash -LiteralPath $Target -Algorithm SHA256).Hash -ine $digest) {
        throw "Copy verification failed for $Target"
    }
    return $digest
}

$sourcePath = Get-CheckedPath $Source
$target = Get-CheckedPath $Destination
if ([IO.Path]::Exists($target) -or $target.StartsWith(
        $sourcePath + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) {
    throw 'Choose a new destination outside the source directory.'
}
$databaseName = 'flockweave.mv.db'
$database = Get-CheckedPath (Join-Path $sourcePath $databaseName)
$artifacts = Get-CheckedPath (Join-Path $sourcePath 'artifacts')
$inputDb = [IO.File]::Open($database, 'Open', 'Read', 'None')
try {
    $expected = @{}
    if ($Action -eq 'Restore') {
        $manifest = Get-CheckedPath (Join-Path $sourcePath 'manifest.json')
        $expected = Get-Content -LiteralPath $manifest -Raw | ConvertFrom-Json -AsHashtable
        if (!$expected.ContainsKey($databaseName) -or $expected[$databaseName] -cnotmatch '^[0-9a-f]{64}$') {
            throw 'Invalid database entry in backup manifest.'
        }
    }
    $files = @()
    if ([IO.Directory]::Exists($artifacts)) {
        $files = @(Get-ChildItem -LiteralPath $artifacts -Force)
    }
    foreach ($file in $files) {
        if ($file.PSIsContainer -or $file.Name -cnotmatch '^[0-9a-f]{64}$' -or
                ($file.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
            throw "Invalid managed artifact $($file.Name)"
        }
        if ($Action -eq 'Restore' -and $expected[$file.Name] -cne $file.Name) {
            throw "Unexpected artifact $($file.Name)"
        }
    }
    if ($Action -eq 'Restore' -and $expected.Count -ne ($files.Count + 1)) {
        throw 'Missing artifact or unexpected manifest entry.'
    }
    [IO.Directory]::CreateDirectory((Join-Path $target 'artifacts')) | Out-Null
    $actual = @{}
    $actual[$databaseName] = Copy-VerifiedFile $inputDb (Join-Path $target $databaseName) $expected[$databaseName]
    foreach ($file in $files) {
        $stream = [IO.File]::Open($file.FullName, 'Open', 'Read', 'None')
        try {
            $actual[$file.Name] = Copy-VerifiedFile $stream (Join-Path $target "artifacts/$($file.Name)") $file.Name
        } finally {
            $stream.Dispose()
        }
    }
    if ($Action -eq 'Backup') {
        ConvertTo-Json -InputObject $actual | Out-File -LiteralPath (Join-Path $target 'manifest.json') -NoClobber -Encoding utf8
    }
    Write-Output "Verified $Action of the database and $($files.Count) managed files."
} finally {
    $inputDb.Dispose()
}
