param(
    [Parameter(Mandatory = $true)][string]$InputJar,
    [Parameter(Mandatory = $true)][string]$VineflowerJar
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem
$expectedHash = '30bad4bf907ee5ae2849de163634cf9a5bc8507bb4b12d7d291c59f3265d7bad'
$actualHash = (Get-FileHash -LiteralPath $InputJar -Algorithm SHA256).Hash.ToLowerInvariant()
if ($actualHash -ne $expectedHash) { throw 'Input differs from the investigated Aeroworks 1.5.0 artifact.' }

$projectRoot = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$scratch = Join-Path $projectRoot 'build/aeroworks-research'
$sourceDir = Join-Path $PSScriptRoot 'decompiled'
$bytecodeDir = Join-Path $PSScriptRoot 'bytecode'
New-Item -ItemType Directory -Force -Path $scratch, $sourceDir, $bytecodeDir | Out-Null
$codeJar = Join-Path $scratch 'gyroscope-code-only.jar'
$pattern = '^com/mred231/aeroworks/content/gyroscope/.*\.class$|^com/mred231/aeroworks/(Config|Aeroworks|AeroworksBlocks|AeroworksBlockEntityTypes|AeroworksPartialModels|AeroworksClient|AeroworksRegistrate)(\$[^/]*)?\.class$'
$manifest = @()
$inputArchive = [IO.Compression.ZipFile]::OpenRead((Resolve-Path -LiteralPath $InputJar).Path)
try {
    # Create truncates only this fixed scratch file; the original mod JAR is read-only.
    $outputStream = [IO.File]::Open($codeJar, [IO.FileMode]::Create)
    $outputArchive = [IO.Compression.ZipArchive]::new($outputStream, [IO.Compression.ZipArchiveMode]::Create)
    try {
        foreach ($entry in $inputArchive.Entries) {
            if ($entry.FullName -notmatch $pattern) { continue }
            $inputStream = $entry.Open()
            $outputEntry = $outputArchive.CreateEntry($entry.FullName)
            $entryStream = $outputEntry.Open()
            try { $inputStream.CopyTo($entryStream) }
            finally { $entryStream.Dispose(); $inputStream.Dispose() }
            $manifest += $entry.FullName
        }
    }
    finally { $outputArchive.Dispose(); $outputStream.Dispose() }
}
finally { $inputArchive.Dispose() }

& java -jar $VineflowerJar --only-java=true --skip-extra-files=true --folder --log-level=warn $codeJar $sourceDir
if ($LASTEXITCODE -ne 0) { throw 'Vineflower failed.' }

foreach ($entryName in $manifest) {
    $className = $entryName.Replace('/', '.').Replace('.class', '')
    $simpleName = $className.Substring($className.LastIndexOf('.') + 1)
    & javap -classpath $InputJar -p -c -constants $className |
        Set-Content -Encoding utf8 -LiteralPath (Join-Path $bytecodeDir ($simpleName + '.javap.txt'))
    if ($LASTEXITCODE -ne 0) { throw "javap failed: $className" }
}

[ordered]@{
    artifact = 'aeroworks-1.5.0.jar'
    sha256 = $actualHash
    authorFromMetadata = 'mred231'
    licenseFromMetadata = 'MIT (code), All Rights Reserved (assets)'
    decompiler = 'Vineflower 1.12.0'
    decompilerSha256 = (Get-FileHash -LiteralPath $VineflowerJar -Algorithm SHA256).Hash.ToLowerInvariant()
    originalRootLicensePresent = $false
    originalSourceRepositoryAvailable = $false
    classes = @($manifest | Sort-Object)
} | ConvertTo-Json -Depth 4 | Set-Content -Encoding utf8 -LiteralPath (Join-Path $PSScriptRoot 'provenance.json')

if (Get-ChildItem -LiteralPath $sourceDir -Recurse -File | Where-Object Extension -NE '.java') {
    throw 'Unexpected non-Java file in decompiled source output.'
}
Write-Output "Extracted $($manifest.Count) class files as Java and bytecode reference; assets were excluded."
