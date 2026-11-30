$ErrorActionPreference = 'Stop'
$projectRoot = $PSScriptRoot
$serverRoot = Join-Path $projectRoot 'cultural-events-server'
$apiRoot = 'http://127.0.0.1:8081/api'
$password = 'Demo2026'

function Invoke-Api {
    param(
        [Parameter(Mandatory)] [string]$Method,
        [Parameter(Mandatory)] [string]$Path,
        [object]$Body,
        [string]$Token
    )
    $arguments = @{
        Method = $Method
        Uri = "$apiRoot$Path"
        ContentType = 'application/json'
    }
    if ($Token) { $arguments.Headers = @{ Authorization = "Bearer $Token" } }
    if ($null -ne $Body) { $arguments.Body = $Body | ConvertTo-Json -Depth 8 }
    Invoke-RestMethod @arguments
}

try {
    Invoke-WebRequest -Uri 'http://127.0.0.1:8081/' -UseBasicParsing -TimeoutSec 3 | Out-Null
} catch {
    if ($null -eq $_.Exception.Response) {
        throw 'Сначала запустите сервер командой .\start-system.ps1'
    }
}

@'
BEGIN;
CREATE TEMP TABLE demo_users AS SELECT id FROM users WHERE email LIKE 'demo.%@cultural.local';
CREATE TEMP TABLE demo_events AS SELECT id FROM events WHERE organizer_id IN (SELECT id FROM demo_users);
CREATE TEMP TABLE demo_sessions AS SELECT id FROM event_sessions WHERE event_id IN (SELECT id FROM demo_events);
DELETE FROM audit_log WHERE related_user_id IN (SELECT id FROM demo_users)
   OR (entity_type = 'USERS' AND entity_id IN (SELECT id FROM demo_users))
   OR (entity_type = 'EVENTS' AND entity_id IN (SELECT id FROM demo_events))
   OR (entity_type = 'EVENT_SESSIONS' AND entity_id IN (SELECT id FROM demo_sessions));
DELETE FROM registrations WHERE user_id IN (SELECT id FROM demo_users)
   OR session_id IN (SELECT id FROM demo_sessions);
DELETE FROM event_sessions WHERE id IN (SELECT id FROM demo_sessions);
DELETE FROM events WHERE id IN (SELECT id FROM demo_events);
DELETE FROM users WHERE id IN (SELECT id FROM demo_users);
COMMIT;
'@ | docker compose -f (Join-Path $serverRoot 'compose.yaml') exec -T db `
    psql -v ON_ERROR_STOP=1 -U cultural_events -d cultural_events | Out-Null

$accounts = @(
    @{ email = 'demo.user@cultural.local'; fullName = 'Анна Посетитель' },
    @{ email = 'demo.organizer@cultural.local'; fullName = 'Московский культурный центр' },
    @{ email = 'demo.admin@cultural.local'; fullName = 'Мария Администратор' }
)
foreach ($account in $accounts) {
    Invoke-Api -Method Post -Path '/auth/register' -Body @{
        email = $account.email
        password = $password
        fullName = $account.fullName
    } | Out-Null
}

@'
UPDATE users SET role_id = (SELECT id FROM roles WHERE code = 'ORGANIZER')
WHERE email = 'demo.organizer@cultural.local';
UPDATE users SET role_id = (SELECT id FROM roles WHERE code = 'ADMIN')
WHERE email = 'demo.admin@cultural.local';
'@ | docker compose -f (Join-Path $serverRoot 'compose.yaml') exec -T db `
    psql -v ON_ERROR_STOP=1 -U cultural_events -d cultural_events | Out-Null

$organizer = Invoke-Api -Method Post -Path '/auth/login' -Body @{
    email = 'demo.organizer@cultural.local'; password = $password
}
$admin = Invoke-Api -Method Post -Path '/auth/login' -Body @{
    email = 'demo.admin@cultural.local'; password = $password
}
$user = Invoke-Api -Method Post -Path '/auth/login' -Body @{
    email = 'demo.user@cultural.local'; password = $password
}

$published = Invoke-Api -Method Post -Path '/organizer/events' -Token $organizer.accessToken -Body @{
    title = 'Фестиваль городских историй'
    description = 'Интерактивная программа о культуре, архитектуре и людях Москвы.'
    categoryId = 5
    ageLimit = 6
}
$publishedSession = Invoke-Api -Method Post -Path "/organizer/events/$($published.id)/sessions" `
    -Token $organizer.accessToken -Body @{
        venueId = 1
        startsAt = [DateTimeOffset]::Now.AddDays(12).ToString('o')
        endsAt = [DateTimeOffset]::Now.AddDays(12).AddHours(3).ToString('o')
        capacity = 120
    }
Invoke-Api -Method Post -Path "/organizer/events/$($published.id)/submit" `
    -Token $organizer.accessToken | Out-Null
Invoke-Api -Method Post -Path "/admin/moderation/events/$($published.id)/approve" `
    -Token $admin.accessToken | Out-Null

$submitted = Invoke-Api -Method Post -Path '/organizer/events' -Token $organizer.accessToken -Body @{
    title = 'Лекция о русском авангарде'
    description = 'Открытая лекция с разбором ключевых произведений и направлений русского авангарда.'
    categoryId = 4
    ageLimit = 12
}
Invoke-Api -Method Post -Path "/organizer/events/$($submitted.id)/sessions" `
    -Token $organizer.accessToken -Body @{
        venueId = 2
        startsAt = [DateTimeOffset]::Now.AddDays(18).ToString('o')
        endsAt = [DateTimeOffset]::Now.AddDays(18).AddHours(2).ToString('o')
        capacity = 45
    } | Out-Null
Invoke-Api -Method Post -Path "/organizer/events/$($submitted.id)/submit" `
    -Token $organizer.accessToken | Out-Null

$rejected = Invoke-Api -Method Post -Path '/organizer/events' -Token $organizer.accessToken -Body @{
    title = 'Камерный музыкальный вечер'
    description = 'Концертная программа молодых исполнителей в камерном зале.'
    categoryId = 1
    ageLimit = 6
}
Invoke-Api -Method Post -Path "/organizer/events/$($rejected.id)/sessions" `
    -Token $organizer.accessToken -Body @{
        venueId = 2
        startsAt = [DateTimeOffset]::Now.AddDays(25).ToString('o')
        endsAt = [DateTimeOffset]::Now.AddDays(25).AddHours(2).ToString('o')
        capacity = 60
    } | Out-Null
Invoke-Api -Method Post -Path "/organizer/events/$($rejected.id)/submit" `
    -Token $organizer.accessToken | Out-Null
Invoke-Api -Method Post -Path "/admin/moderation/events/$($rejected.id)/reject" `
    -Token $admin.accessToken -Body @{ reason = 'Уточните состав участников и подробную программу.' } | Out-Null

Invoke-Api -Method Post -Path '/organizer/events' -Token $organizer.accessToken -Body @{
    title = 'Мастер-класс по сценической речи'
    description = 'Практическое занятие для начинающих актёров и ведущих.'
    categoryId = 6
    ageLimit = 16
} | Out-Null

Invoke-Api -Method Post -Path "/registrations/sessions/$($publishedSession.id)" `
    -Token $user.accessToken | Out-Null

Write-Host 'Демонстрационные данные подготовлены.' -ForegroundColor Green
Write-Host 'Пользователь: demo.user@cultural.local'
Write-Host 'Организатор: demo.organizer@cultural.local'
Write-Host 'Администратор: demo.admin@cultural.local'
Write-Host "Пароль для всех: $password"

