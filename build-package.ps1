$ErrorActionPreference = 'Stop'

$projectDir = $PSScriptRoot
$releasesDir = Join-Path $projectDir 'Releases'
$appImageDir = Join-Path $releasesDir 'DaiChienBienSau'
$stagingRoot = Join-Path ([System.IO.Path]::GetTempPath()) ('DaiChienBienSau-package-' + [guid]::NewGuid().ToString('N'))
$stagingDir = Join-Path $stagingRoot 'input'
$packageOutputRoot = Join-Path $releasesDir ('.DaiChienBienSau-stage-' + [guid]::NewGuid().ToString('N'))
$packageOutputDir = Join-Path $packageOutputRoot 'output'
$javaBinDir = Join-Path $env:JAVA_HOME 'bin'
$jarTool = Join-Path $javaBinDir 'jar.exe'
$jpackageTool = Join-Path $javaBinDir 'jpackage.exe'
$iconPath = Join-Path $projectDir 'Bieu_tuong_game.ico'
$sqlitePath = Join-Path $projectDir 'lib\sqlite-jdbc-3.50.1.0.jar'

if (-not $env:JAVA_HOME -or -not (Test-Path -LiteralPath $jarTool -PathType Leaf) -or
    -not (Test-Path -LiteralPath $jpackageTool -PathType Leaf)) {
    throw 'Cần cài JDK đầy đủ và đặt JAVA_HOME trỏ tới JDK để tạo gói EXE có runtime.'
}
$replaceExistingAppImage = Test-Path -LiteralPath $appImageDir
if ($replaceExistingAppImage) {
    $existingExe = Join-Path $appImageDir 'DaiChienBienSau.exe'
    $existingMarker = Join-Path $appImageDir 'app\DaiChienBienSau.cfg'
    $existingRuntime = Join-Path $appImageDir 'runtime\bin\java.dll'
    if (-not (Test-Path -LiteralPath $existingExe -PathType Leaf) -or
        -not (Test-Path -LiteralPath $existingMarker -PathType Leaf) -or
        -not (Test-Path -LiteralPath $existingRuntime -PathType Leaf)) {
        throw "Thư mục đích đã tồn tại nhưng không phải app-image của game; không ghi đè: $appImageDir"
    }
}
if (-not (Test-Path -LiteralPath $sqlitePath -PathType Leaf)) {
    throw "Không tìm thấy SQLite JDBC: $sqlitePath"
}

& (Join-Path $projectDir 'build-icon.ps1')
if ($LASTEXITCODE -and $LASTEXITCODE -ne 0) {
    throw "Tạo ICO thất bại (mã lỗi $LASTEXITCODE)."
}
& (Join-Path $projectDir 'build-game.ps1')
if ($LASTEXITCODE -and $LASTEXITCODE -ne 0) {
    throw "Build JAR thất bại (mã lỗi $LASTEXITCODE)."
}

New-Item -ItemType Directory -Path $stagingDir | Out-Null
New-Item -ItemType Directory -Path $packageOutputDir | Out-Null
try {
    $stagedJar = Join-Path $stagingDir 'DaiChienBienSau.jar'
    $packageManifest = Join-Path $stagingDir 'package.mf'
    $manifestText = "Manifest-Version: 1.0`r`nMain-Class: KhoiDong`r`nClass-Path: sqlite-jdbc-3.50.1.0.jar`r`n`r`n"
    [System.IO.File]::WriteAllText($packageManifest, $manifestText, (New-Object System.Text.UTF8Encoding($false)))

    & $jarTool cfm $stagedJar $packageManifest -C (Join-Path $projectDir 'bin') .
    if ($LASTEXITCODE -ne 0) {
        throw "Tạo JAR cho gói EXE thất bại (mã lỗi $LASTEXITCODE)."
    }
    if (Test-Path -LiteralPath (Join-Path $projectDir 'diem_cao_tro_choi.db') -PathType Leaf) {
        & $jarTool uf $stagedJar -C $projectDir 'diem_cao_tro_choi.db'
        if ($LASTEXITCODE -ne 0) {
            throw "Đóng gói dữ liệu điểm hiện tại thất bại (mã lỗi $LASTEXITCODE)."
        }
    }
    Copy-Item -LiteralPath $sqlitePath -Destination $stagingDir
    Remove-Item -LiteralPath $packageManifest -Force

    $jpackageArgs = @(
        '--type', 'app-image',
        '--name', 'DaiChienBienSau',
        '--input', $stagingDir,
        '--main-jar', 'DaiChienBienSau.jar',
        '--main-class', 'KhoiDong',
        '--dest', $packageOutputDir,
        '--icon', $iconPath,
        '--app-version', '1.0',
        '--java-options', '-DdachienbienSau.packaged=true'
    )
    & $jpackageTool @jpackageArgs
    if ($LASTEXITCODE -ne 0) {
        throw "jpackage thất bại (mã lỗi $LASTEXITCODE)."
    }

    $stagedAppImageDir = Join-Path $packageOutputDir 'DaiChienBienSau'
    $exePath = Join-Path $stagedAppImageDir 'DaiChienBienSau.exe'
    $runtimeJvm = Join-Path $stagedAppImageDir 'runtime\bin\java.dll'
    $packagedJar = Join-Path $stagedAppImageDir 'app\DaiChienBienSau.jar'
    $packagedSqlite = Join-Path $stagedAppImageDir 'app\sqlite-jdbc-3.50.1.0.jar'
    if (-not (Test-Path -LiteralPath $exePath -PathType Leaf) -or
        -not (Test-Path -LiteralPath $runtimeJvm -PathType Leaf) -or
        -not (Test-Path -LiteralPath $packagedJar -PathType Leaf) -or
        -not (Test-Path -LiteralPath $packagedSqlite -PathType Leaf)) {
        throw 'Gói app-image thiếu EXE, Java Runtime hoặc SQLite JDBC.'
    }

    $backupDir = Join-Path $releasesDir ('.DaiChienBienSau-backup-' + [guid]::NewGuid().ToString('N'))
    if ($replaceExistingAppImage) {
        try {
            Rename-Item -LiteralPath $appImageDir -NewName (Split-Path -Path $backupDir -Leaf)
        }
        catch {
            throw "Không thể thay app-image đang có, có thể game vẫn đang chạy. Gói cũ được giữ nguyên; hãy đóng game rồi chạy lại build-package.ps1. Chi tiết: $($_.Exception.Message)"
        }
    }
    try {
        Move-Item -LiteralPath $stagedAppImageDir -Destination $appImageDir
    }
    catch {
        if (Test-Path -LiteralPath $appImageDir) {
            Remove-Item -LiteralPath $appImageDir -Recurse -Force
        }
        if (Test-Path -LiteralPath $backupDir) {
            Rename-Item -LiteralPath $backupDir -NewName (Split-Path -Path $appImageDir -Leaf)
        }
        throw
    }
    if (Test-Path -LiteralPath $backupDir) {
        Remove-Item -LiteralPath $backupDir -Recurse -Force
    }

    $exePath = Join-Path $appImageDir 'DaiChienBienSau.exe'
    $runtimeJvm = Join-Path $appImageDir 'runtime\bin\java.dll'
    $packagedJar = Join-Path $appImageDir 'app\DaiChienBienSau.jar'
    $packagedSqlite = Join-Path $appImageDir 'app\sqlite-jdbc-3.50.1.0.jar'
    Write-Host "EXE: $exePath"
    Write-Host "Runtime: $(Join-Path $appImageDir 'runtime')"
    Write-Host "SQLite JDBC: $packagedSqlite"
}
finally {
    if (Test-Path -LiteralPath $stagingRoot) {
        Remove-Item -LiteralPath $stagingRoot -Recurse -Force
    }
    if (Test-Path -LiteralPath $packageOutputRoot) {
        Remove-Item -LiteralPath $packageOutputRoot -Recurse -Force
    }
}
