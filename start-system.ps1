param(
    [switch]$DemoData,
    [switch]$Rebuild
)

$ErrorActionPreference = 'Stop'
$projectRoot = $PSScriptRoot
$serverRoot = Join-Path $projectRoot 'cultural-events-server'
$clientRoot = Join-Path $projectRoot 'cultural-events-client'
$runtimeRoot = Join-Path $projectRoot '.runtime'
$serverJar = Join-Path $serverRoot 'target\cultural-events-server-0.1.0-SNAPSHOT.jar'
$clientLauncher = Join-Path $clientRoot 'target\cultural-events\bin\javaw.exe'

New-Item -ItemType Directory -Force -Path $runtimeRoot | Out-Null

Write-Host 'Запуск PostgreSQL...'
docker compose -f (Join-Path $serverRoot 'compose.yaml') up -d db | Out-Host

$databaseReady = $false
for ($attempt = 0; $attempt -lt 30; $attempt++) {
    docker compose -f (Join-Path $serverRoot 'compose.yaml') exec -T db `
        pg_isready -U cultural_events -d cultural_events *> $null
    if ($LASTEXITCODE -eq 0) {
        $databaseReady = $true
        break
    }
    Start-Sleep -Seconds 1
}
if (-not $databaseReady) {
    throw 'PostgreSQL не запустился за отведённое время.'
}

if ($Rebuild -or -not (Test-Path -LiteralPath $serverJar)) {
    Write-Host 'Сборка сервера...'
    Push-Location $serverRoot
    try {
        & '.\mvnw.cmd' -q -DskipTests package
        if ($LASTEXITCODE -ne 0) { throw 'Не удалось собрать сервер.' }
    } finally {
        Pop-Location
    }
}
if ($Rebuild -or -not (Test-Path -LiteralPath $clientLauncher)) {
    Write-Host 'Сборка JavaFX-клиента...'
    Push-Location $clientRoot
    try {
        & '.\mvnw.cmd' -q -DskipTests javafx:jlink
        if ($LASTEXITCODE -ne 0) { throw 'Не удалось собрать клиент.' }
    } finally {
        Pop-Location
    }
}

$serverLog = Join-Path $runtimeRoot 'server.log'
$serverErrorLog = Join-Path $runtimeRoot 'server-error.log'
# java.exe печатает свойства в stderr; в Windows PowerShell 5.1 при режиме Stop
# это считалось бы ошибкой, поэтому на время вызова режим ослабляется.
$previousErrorAction = $ErrorActionPreference
$ErrorActionPreference = 'Continue'
try {
    $javaSettings = & java.exe -XshowSettings:properties -version 2>&1 | ForEach-Object { "$_" }
} finally {
    $ErrorActionPreference = $previousErrorAction
}
$javaHomeSetting = ($javaSettings |
    Select-String '^\s*java\.home\s*=\s*(.+)$').Matches.Groups[1].Value.Trim()
$javaExecutable = Join-Path $javaHomeSetting 'bin\java.exe'
if (-not (Test-Path -LiteralPath $javaExecutable)) {
    throw 'Не удалось определить исполняемый файл Java.'
}
$serverProcess = Start-Process -FilePath $javaExecutable `
    -ArgumentList @('-jar', $serverJar) `
    -WorkingDirectory $serverRoot `
    -WindowStyle Hidden `
    -RedirectStandardOutput $serverLog `
    -RedirectStandardError $serverErrorLog `
    -PassThru
Set-Content -LiteralPath (Join-Path $runtimeRoot 'server.pid') -Value $serverProcess.Id

$serverReady = $false
for ($attempt = 0; $attempt -lt 60; $attempt++) {
    try {
        Invoke-WebRequest -Uri 'http://127.0.0.1:8081/' -UseBasicParsing -TimeoutSec 2 | Out-Null
        $serverReady = $true
        break
    } catch {
        if ($null -ne $_.Exception.Response) {
            $serverReady = $true
            break
        }
        if ($serverProcess.HasExited) {
            throw "Сервер завершился с ошибкой. Проверьте журнал $serverErrorLog"
        }
        Start-Sleep -Seconds 1
    }
}
if (-not $serverReady) {
    throw "Сервер не запустился за отведённое время. Проверьте журнал $serverLog"
}

if ($DemoData) {
    & (Join-Path $projectRoot 'prepare-demo-data.ps1')
}

$env:CULTURAL_EVENTS_API_URL = 'http://127.0.0.1:8081'
$clientProcess = Start-Process -FilePath $clientLauncher `
    -ArgumentList @('-m', 'ru.fa.culturalevents.client/ru.fa.culturalevents.client.CulturalEventsClientApplication') `
    -WorkingDirectory $clientRoot `
    -PassThru
Set-Content -LiteralPath (Join-Path $runtimeRoot 'client.pid') -Value $clientProcess.Id

Write-Host 'Система запущена.' -ForegroundColor Green
Write-Host "Сервер: http://127.0.0.1:8081"
if ($DemoData) {
    Write-Host 'Демонстрационные учётные записи подготовлены. Пароль: Demo2026'
}

