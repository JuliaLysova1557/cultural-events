$ErrorActionPreference = 'Stop'
$projectRoot = $PSScriptRoot
$serverRoot = Join-Path $projectRoot 'cultural-events-server'
$clientRoot = Join-Path $projectRoot 'cultural-events-client'
$distributionRoot = Join-Path $projectRoot 'distribution'

Write-Host 'Проверка и сборка сервера...'
Push-Location $serverRoot
try {
    & '.\mvnw.cmd' clean test package
    if ($LASTEXITCODE -ne 0) { throw 'Не удалось собрать сервер.' }
} finally {
    Pop-Location
}

Write-Host 'Проверка и сборка JavaFX runtime-образа...'
Push-Location $clientRoot
try {
    & '.\mvnw.cmd' clean test javafx:jlink
    if ($LASTEXITCODE -ne 0) { throw 'Не удалось собрать клиент.' }
} finally {
    Pop-Location
}

if (Test-Path -LiteralPath $distributionRoot) {
    $resolvedDistribution = [System.IO.Path]::GetFullPath($distributionRoot)
    $resolvedProject = [System.IO.Path]::GetFullPath($projectRoot)
    if (-not $resolvedDistribution.StartsWith($resolvedProject, [StringComparison]::OrdinalIgnoreCase)) {
        throw 'Каталог сборки находится вне проекта.'
    }
    Remove-Item -LiteralPath $distributionRoot -Recurse -Force
}

$serverDistribution = Join-Path $distributionRoot 'server'
$clientDistribution = Join-Path $distributionRoot 'client'
New-Item -ItemType Directory -Force -Path $serverDistribution | Out-Null
Copy-Item -LiteralPath (Join-Path $serverRoot 'target\cultural-events-server-0.1.0-SNAPSHOT.jar') `
    -Destination $serverDistribution
Copy-Item -LiteralPath (Join-Path $clientRoot 'target\cultural-events') `
    -Destination $clientDistribution -Recurse
Copy-Item -LiteralPath (Join-Path $serverRoot 'compose.yaml') -Destination $serverDistribution

Write-Host "Готовый комплект создан: $distributionRoot" -ForegroundColor Green

