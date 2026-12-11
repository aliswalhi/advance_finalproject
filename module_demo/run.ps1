$ErrorActionPreference = 'Stop'
$moduleRoot = Split-Path -Parent $PSScriptRoot
$moduleName = Split-Path -Leaf $moduleRoot
$moduleWorkspace = Join-Path ([IO.Path]::GetTempPath()) "$moduleName-Tests-$([guid]::NewGuid().ToString('N'))"

$moduleMaven = Get-Command mvn.cmd -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
if ($moduleMaven) {
    $moduleMavenPath = $moduleMaven.Source
} else {
    $moduleMavenPath = 'C:\Program Files\JetBrains\IntelliJ IDEA 2026.1\plugins\maven\lib\maven3\bin\mvn.cmd'
    if (!(Test-Path -LiteralPath $moduleMavenPath -PathType Leaf)) {
        throw 'Install Maven or add mvn.cmd to PATH.'
    }
}

function Copy-ModuleInputs($manifestPath, $inputRoot) {
    foreach ($relativePath in Get-Content -LiteralPath $manifestPath) {
        if ([string]::IsNullOrWhiteSpace($relativePath)) { continue }
        if ([IO.Path]::IsPathRooted($relativePath) -or $relativePath -match '(^|[\\/])\.\.([\\/]|$)') {
            throw "Expected a project-relative path in the manifest driving this copy: $relativePath"
        }
        $inputFile = Join-Path $inputRoot $relativePath
        $outputFile = Join-Path $moduleWorkspace $relativePath
        if (Test-Path -LiteralPath $outputFile) { throw "Duplicate test input: $relativePath" }
        [IO.Directory]::CreateDirectory((Split-Path -Parent $outputFile)) | Out-Null
        [IO.File]::Copy($inputFile, $outputFile)
    }
}

[IO.Directory]::CreateDirectory($moduleWorkspace) | Out-Null
Copy-ModuleInputs (Join-Path $PSScriptRoot 'original-files.txt') $moduleRoot
Copy-ModuleInputs (Join-Path $PSScriptRoot 'peer-files.txt') (Join-Path $PSScriptRoot 'peer')
$moduleTestTarget = Join-Path $moduleWorkspace 'src\test\java\com\hotelhub'
[IO.Directory]::CreateDirectory($moduleTestTarget) | Out-Null
foreach ($moduleTest in Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'tests') -File -Filter '*.java') {
    [IO.File]::Copy($moduleTest.FullName, (Join-Path $moduleTestTarget $moduleTest.Name))
}

$modulePreviousJavaHome = $env:JAVA_HOME
try {
    if (!$env:JAVA_HOME -and !(Get-Command java.exe -CommandType Application -ErrorAction SilentlyContinue)) {
        $moduleLocalJdk = Join-Path ([Environment]::GetFolderPath('UserProfile')) '.jdks\ms-17.0.18'
        if (!(Test-Path -LiteralPath (Join-Path $moduleLocalJdk 'bin\java.exe') -PathType Leaf)) {
            throw 'Install Java 17 or configure JAVA_HOME.'
        }
        $env:JAVA_HOME = $moduleLocalJdk
    }

    Write-Host "Test workspace: $moduleWorkspace"
    Push-Location -LiteralPath $moduleWorkspace
    try {
        & $moduleMavenPath -B -ntp test
        if ($LASTEXITCODE -ne 0) { throw "Maven tests failed with exit code $LASTEXITCODE." }
    } finally {
        Pop-Location
    }
} finally {
    $env:JAVA_HOME = $modulePreviousJavaHome
}
