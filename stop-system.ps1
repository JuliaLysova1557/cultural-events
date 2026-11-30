$ErrorActionPreference = 'Stop'
$projectRoot = $PSScriptRoot
$runtimeRoot = Join-Path $projectRoot '.runtime'
$serverRoot = Join-Path $projectRoot 'cultural-events-server'

foreach ($name in @('client', 'server')) {
    $pidFile = Join-Path $runtimeRoot "$name.pid"
    if (Test-Path -LiteralPath $pidFile) {
        $processId = [int](Get-Content -LiteralPath $pidFile -Raw)
        $process = Get-Process -Id $processId -ErrorAction SilentlyContinue
        if ($process) {
            Stop-Process -Id $processId -Force
        }
        Remove-Item -LiteralPath $pidFile -Force
    }
}

$projectProcesses = Get-CimInstance Win32_Process | Where-Object {
    $_.Name -in @('java.exe', 'javaw.exe') -and
    ($_.CommandLine -like '*cultural-events-server-0.1.0-SNAPSHOT.jar*' -or
     $_.CommandLine -like '*ru.fa.culturalevents.client.CulturalEventsClientApplication*')
}
$projectProcesses | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }

docker compose -f (Join-Path $serverRoot 'compose.yaml') stop db | Out-Host
Write-Host 'Система остановлена.' -ForegroundColor Green

