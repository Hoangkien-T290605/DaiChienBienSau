$ErrorActionPreference = 'Stop'

$projectDir = $PSScriptRoot
$sourceDir = Join-Path $projectDir 'src'
$outputDir = Join-Path $projectDir 'bin'
$assetDir = Join-Path $sourceDir 'assets'
$rootJarPath = Join-Path $projectDir 'DaiChienBienSau.jar'
$manifestPath = Join-Path $projectDir 'DaiChienBienSau.mf'
$sqlitePath = Join-Path $projectDir 'lib\sqlite-jdbc-3.50.1.0.jar'

if (-not (Test-Path -LiteralPath $sqlitePath -PathType Leaf)) {
    throw "Không tìm thấy thư viện SQLite: $sqlitePath"
}

$javacPath = $null
$jarToolPath = $null
if ($env:JAVA_HOME) {
    $javaBinDir = Join-Path $env:JAVA_HOME 'bin'
    $javacCandidate = Join-Path $javaBinDir 'javac.exe'
    $jarCandidate = Join-Path $javaBinDir 'jar.exe'
    if (Test-Path -LiteralPath $javacCandidate -PathType Leaf) {
        $javacPath = $javacCandidate
    }
    if (Test-Path -LiteralPath $jarCandidate -PathType Leaf) {
        $jarToolPath = $jarCandidate
    }
}
if (-not $javacPath) {
    $javacCommand = Get-Command javac -ErrorAction Stop
    $javacPath = $javacCommand.Source
}
if (-not $jarToolPath) {
    $jarCommand = Get-Command jar -ErrorAction Stop
    $jarToolPath = $jarCommand.Source
}

$sourceFiles = @(Get-ChildItem -LiteralPath $sourceDir -Recurse -File -Filter '*.java')
if ($sourceFiles.Count -eq 0) {
    throw "Không tìm thấy Java source trong: $sourceDir"
}
if (Test-Path -LiteralPath $outputDir -PathType Container) {
    Remove-Item -LiteralPath $outputDir -Recurse -Force
}
New-Item -ItemType Directory -Path $outputDir | Out-Null

# Source chỉ dùng API java.sql. SQLite JDBC được nạp từ JAR lúc chạy.
& $javacPath --release 21 -encoding UTF-8 -cp $outputDir -d $outputDir $sourceFiles.FullName
if ($LASTEXITCODE -ne 0) {
    throw "Biên dịch Java thất bại (mã lỗi $LASTEXITCODE)."
}

$compiledClassCount = @(Get-ChildItem -LiteralPath $outputDir -Recurse -File -Filter '*.class').Count
if ($compiledClassCount -eq 0) {
    throw 'Biên dịch không tạo ra file .class nào.'
}

$assetOutputDir = Join-Path $outputDir 'assets'
if (-not (Test-Path -LiteralPath $assetOutputDir -PathType Container)) {
    New-Item -ItemType Directory -Path $assetOutputDir | Out-Null
}
Copy-Item -Path (Join-Path $assetDir '*') -Destination $assetOutputDir -Recurse -Force

$sqliteExtractDir = Join-Path ([System.IO.Path]::GetTempPath()) ('DaiChienBienSau-sqlite-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $sqliteExtractDir | Out-Null
try {
    Push-Location $sqliteExtractDir
    try {
        & $jarToolPath xf $sqlitePath
        if ($LASTEXITCODE -ne 0) { throw "Giải nén SQLite JDBC thất bại." }
    } finally {
        Pop-Location
    }
    Copy-Item -Path (Join-Path $sqliteExtractDir '*') -Destination $outputDir -Recurse -Force
} finally {
    Remove-Item -LiteralPath $sqliteExtractDir -Recurse -Force
}

& $jarToolPath cfm $rootJarPath $manifestPath -C $outputDir .
if ($LASTEXITCODE -ne 0) {
    throw "Đóng gói JAR gốc thất bại (mã lỗi $LASTEXITCODE)."
}

Write-Host "Đã biên dịch $($sourceFiles.Count) file Java ($compiledClassCount class)."
Write-Host "JAR gốc: $rootJarPath"
