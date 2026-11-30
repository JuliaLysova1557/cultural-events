$ErrorActionPreference = 'Stop'

$baseUrl = 'http://127.0.0.1:8081'
$password = 'Demo2026'
$checks = [System.Collections.Generic.List[string]]::new()

function Assert-True([bool]$condition, [string]$message) {
    if (-not $condition) { throw "Проверка не пройдена: $message" }
    $checks.Add($message)
}

function Login([string]$email, [string]$expectedRole) {
    $body = @{ email = $email; password = $password } | ConvertTo-Json
    $response = Invoke-RestMethod -Method Post -Uri "$baseUrl/api/auth/login" `
        -ContentType 'application/json' -Body $body
    Assert-True ($response.user.role -eq $expectedRole) "Вход с ролью $expectedRole"
    Assert-True (-not [string]::IsNullOrWhiteSpace($response.accessToken)) "Получение JWT для $expectedRole"
    return $response
}

function Headers($login) {
    return @{ Authorization = "Bearer $($login.accessToken)" }
}

function Assert-HttpStatus([scriptblock]$action, [int]$expectedStatus, [string]$message) {
    try {
        & $action | Out-Null
        if ($expectedStatus -ge 400) { throw "Ожидался HTTP $expectedStatus, но запрос выполнен успешно" }
    } catch {
        $status = [int]$_.Exception.Response.StatusCode
        if ($status -ne $expectedStatus) { throw "Ожидался HTTP $expectedStatus, получен HTTP $status ($message)" }
    }
    $checks.Add($message)
}

$user = Login 'demo.user@cultural.local' 'USER'
$organizer = Login 'demo.organizer@cultural.local' 'ORGANIZER'
$admin = Login 'demo.admin@cultural.local' 'ADMIN'

$userHeaders = Headers $user
$organizerHeaders = Headers $organizer
$adminHeaders = Headers $admin

$categories = Invoke-RestMethod -Uri "$baseUrl/api/categories" -Headers $userHeaders
Assert-True ($categories.Count -gt 0) 'Загрузка справочника категорий'

$catalog = Invoke-RestMethod -Uri "$baseUrl/api/events?page=0&size=8&sortBy=title&direction=asc" -Headers $userHeaders
Assert-True ($catalog.totalElements -gt 0) 'Загрузка каталога мероприятий'
Assert-True ($catalog.content.Count -gt 0) 'Получение первой страницы каталога'

$event = Invoke-RestMethod -Uri "$baseUrl/api/events/$($catalog.content[0].id)" -Headers $userHeaders
Assert-True (-not [string]::IsNullOrWhiteSpace($event.title)) 'Открытие карточки мероприятия'

$registrations = Invoke-RestMethod -Uri "$baseUrl/api/registrations/me" -Headers $userHeaders
Assert-True ($null -ne $registrations) 'Загрузка регистраций пользователя'

$organizerEvents = Invoke-RestMethod -Uri "$baseUrl/api/organizer/events" -Headers $organizerHeaders
Assert-True ($organizerEvents.Count -gt 0) 'Загрузка мероприятий организатора'

$venues = Invoke-RestMethod -Uri "$baseUrl/api/venues" -Headers $organizerHeaders
Assert-True ($venues.Count -gt 0) 'Загрузка справочника площадок'

$organizerStats = Invoke-RestMethod -Uri "$baseUrl/api/organizer/statistics" -Headers $organizerHeaders
Assert-True ($organizerStats.events -ge 0) 'Загрузка статистики организатора'

$moderation = Invoke-RestMethod -Uri "$baseUrl/api/admin/moderation/events" -Headers $adminHeaders
Assert-True ($null -ne $moderation) 'Загрузка очереди модерации'

$users = Invoke-RestMethod -Uri "$baseUrl/api/admin/users?page=0&size=20&q=demo" -Headers $adminHeaders
Assert-True ($users.totalElements -ge 3) 'Поиск пользователей администратором'

$adminVenues = Invoke-RestMethod -Uri "$baseUrl/api/admin/venues" -Headers $adminHeaders
Assert-True ($adminVenues.Count -gt 0) 'Загрузка площадок администратором'

$adminCategories = Invoke-RestMethod -Uri "$baseUrl/api/admin/categories" -Headers $adminHeaders
Assert-True ($adminCategories.Count -gt 0) 'Загрузка категорий администратором'

$adminStats = Invoke-RestMethod -Uri "$baseUrl/api/admin/statistics" -Headers $adminHeaders
Assert-True ($adminStats.users -ge 3) 'Загрузка статистики администратора'

$audit = Invoke-RestMethod -Uri "$baseUrl/api/admin/audit?page=0&size=30" -Headers $adminHeaders
Assert-True ($null -ne $audit.content) 'Загрузка журнала действий'

Assert-HttpStatus { Invoke-RestMethod -Uri "$baseUrl/api/admin/statistics" -Headers $userHeaders } 403 `
    'Запрет административного API для пользователя'
Assert-HttpStatus { Invoke-RestMethod -Uri "$baseUrl/api/admin/statistics" -Headers $organizerHeaders } 403 `
    'Запрет административного API для организатора'
Assert-HttpStatus {
    $invalid = @{ email = 'demo.user@cultural.local'; password = 'wrong-password' } | ConvertTo-Json
    Invoke-RestMethod -Method Post -Uri "$baseUrl/api/auth/login" -ContentType 'application/json' -Body $invalid
} 401 'Отклонение неверного пароля'

$clientPidPath = Join-Path $PSScriptRoot '.runtime\client.pid'
Assert-True (Test-Path -LiteralPath $clientPidPath) 'Наличие PID клиентского приложения'
$clientProcess = Get-Process -Id ([int](Get-Content -LiteralPath $clientPidPath)) -ErrorAction SilentlyContinue
Assert-True ($null -ne $clientProcess) 'Работа JavaFX-клиента после запуска системы'

Write-Host "Smoke-тест пройден: $($checks.Count) проверок." -ForegroundColor Green
$checks | ForEach-Object { Write-Host "  [OK] $_" }
