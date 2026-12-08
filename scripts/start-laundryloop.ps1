param(
    [string]$LaundryProjectPath = 'C:\Users\Admin\OneDrive\Desktop\laundry-order-management-system'
)

$ErrorActionPreference = 'Stop'
$mysqlPort = 3308
$apiPort = 8080
$frontendPort = 5173
$runtimePath = 'C:\Users\Admin\Documents\Codex\LaundryLoopRuntime'
$mysqlDataPath = Join-Path $runtimePath 'mysql-data-3308'
$mysqlErrorLog = Join-Path $runtimePath 'mysql-3308.log'
$apiOutputLog = Join-Path $runtimePath 'api.out.log'
$apiErrorLog = Join-Path $runtimePath 'api.err.log'
$frontendOutputLog = Join-Path $runtimePath 'frontend.out.log'
$frontendErrorLog = Join-Path $runtimePath 'frontend.err.log'
$mysqlServerPath = 'C:\Users\Admin\Documents\Codex\MySQLServerPortable\PFiles64\MySQL\MySQL Server 8.0\bin\mysqld.exe'
$mysqlClientPath = 'C:\Users\Admin\Documents\Codex\MySQLServerPortable\PFiles64\MySQL\MySQL Server 8.0\bin\mysql.exe'
$javaHomePath = 'C:\Users\Admin\Documents\Codex\.tools\temurin-17'
$mavenHomePath = 'C:\Users\Admin\Documents\Codex\.tools\apache-maven-3.9.16'
$mavenCommandPath = Join-Path $mavenHomePath 'bin\mvn.cmd'
$nodeCommandPath = 'C:\Program Files\nodejs\npm.cmd'

function Test-LaundryPort([int]$Port) {
    $client = [System.Net.Sockets.TcpClient]::new()
    try {
        $attempt = $client.ConnectAsync('127.0.0.1', $Port)
        return $attempt.Wait(500) -and $client.Connected
    } catch {
        return $false
    } finally {
        $client.Dispose()
    }
}

function Wait-LaundryPort([int]$Port, [int]$Attempts = 60) {
    for ($attemptNumber = 0; $attemptNumber -lt $Attempts; $attemptNumber++) {
        if (Test-LaundryPort $Port) { return $true }
        Start-Sleep -Milliseconds 500
    }
    return $false
}

function Wait-LaundryApi([int]$Attempts = 180) {
    for ($attemptNumber = 0; $attemptNumber -lt $Attempts; $attemptNumber++) {
        try {
            $health = Invoke-RestMethod -Uri "http://127.0.0.1:$apiPort/api/health" -TimeoutSec 2
            if ($health.service -in @('laundry-management-api','laundry-order-management-api') -and $health.status -eq 'ok') { return $true }
        } catch { }
        Start-Sleep -Milliseconds 500
    }
    return $false
}

if (-not (Test-Path -LiteralPath $LaundryProjectPath)) {
    throw "Project folder not found: $LaundryProjectPath"
}
if (-not (Test-Path -LiteralPath $mysqlServerPath) -or -not (Test-Path -LiteralPath $mysqlClientPath)) {
    throw 'MySQL 8 was not found at the installed location. Install MySQL 8, then run this script again.'
}
if (-not (Test-Path -LiteralPath $javaHomePath) -or -not (Test-Path -LiteralPath $mavenCommandPath)) {
    throw 'Java 17 or Maven was not found. Restart VS Code and make sure the Java/Maven setup is installed.'
}
$frontendPath = Join-Path $LaundryProjectPath 'frontend'
$hasFrontendServer = Test-Path -LiteralPath (Join-Path $frontendPath 'server.mjs')
$hasFrontendPackage = Test-Path -LiteralPath (Join-Path $frontendPath 'package.json')
if (-not (Test-Path -LiteralPath (Join-Path $LaundryProjectPath 'pom.xml')) -or -not (Test-Path -LiteralPath (Join-Path $frontendPath 'index.html')) -or -not ($hasFrontendServer -or $hasFrontendPackage)) {
    throw 'This folder does not look like the LaundryLoop project.'
}
New-Item -ItemType Directory -Force -Path $runtimePath | Out-Null
$env:JAVA_HOME = $javaHomePath
$env:MAVEN_HOME = $mavenHomePath
$env:PATH = "$javaHomePath\bin;$mavenHomePath\bin;C:\Program Files\nodejs;$env:PATH"
$env:DB_URL = "jdbc:mysql://127.0.0.1:$mysqlPort/laundry_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME = 'laundry'
$env:DB_PASSWORD = 'laundry-local'
# Keep existing local data usable when old applied migrations are no longer shipped.
$env:SPRING_FLYWAY_VALIDATE_ON_MIGRATE = 'false'
$env:FRONTEND_ORIGIN = 'http://localhost:5173,http://127.0.0.1:5173'
$env:VITE_API_URL = 'http://localhost:8080/api'
$env:PORT = [string]$apiPort
$env:JWT_SECRET = 'local-development-change-this-secret-to-a-random-key-32chars'

$mysqlWasListening = Test-LaundryPort $mysqlPort
if ($mysqlWasListening) {
    $previousMysqlPassword = $env:MYSQL_PWD
    $env:MYSQL_PWD = 'laundry-local'
    try {
        $databaseProbe = & $mysqlClientPath --no-defaults --protocol=TCP --host=127.0.0.1 --port=$mysqlPort --user=laundry --batch --skip-column-names --execute='SELECT 1'
        $databaseProbeExitCode = $LASTEXITCODE
    } finally {
        if ($null -eq $previousMysqlPassword) { Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue }
        else { $env:MYSQL_PWD = $previousMysqlPassword }
    }
    if ($databaseProbeExitCode -ne 0 -or $databaseProbe -ne '1') {
        throw "Port $mysqlPort is already in use by another service. It was left unchanged."
    }
} else {
    if (-not (Test-Path -LiteralPath (Join-Path $mysqlDataPath 'mysql'))) {
        if (Test-Path -LiteralPath $mysqlDataPath) {
            $existingData = Get-ChildItem -LiteralPath $mysqlDataPath -Force -ErrorAction SilentlyContinue | Select-Object -First 1
            if ($existingData) { throw "MySQL data folder is incomplete; refusing to overwrite it: $mysqlDataPath" }
        } else {
            New-Item -ItemType Directory -Path $mysqlDataPath | Out-Null
        }

        & $mysqlServerPath --no-defaults --initialize-insecure "--datadir=$mysqlDataPath" --console
        if ($LASTEXITCODE -ne 0) { throw 'Could not initialize the local LaundryLoop database.' }
    }

    $mysqlArguments = @('--no-defaults', "--datadir=$mysqlDataPath", "--port=$mysqlPort", '--bind-address=127.0.0.1', '--mysqlx=0', "--log-error=$mysqlErrorLog")
    Start-Process -WindowStyle Hidden -FilePath $mysqlServerPath -ArgumentList $mysqlArguments | Out-Null
    if (-not (Wait-LaundryPort $mysqlPort)) {
        Get-Content -LiteralPath $mysqlErrorLog -Tail 30 -ErrorAction SilentlyContinue
        throw 'MySQL did not start. See the MySQL log in the LaundryLoopRuntime folder.'
    }

    $setupSql = "CREATE DATABASE IF NOT EXISTS laundry_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci; CREATE USER IF NOT EXISTS 'laundry'@'localhost' IDENTIFIED BY 'laundry-local'; ALTER USER 'laundry'@'localhost' IDENTIFIED BY 'laundry-local'; GRANT ALL PRIVILEGES ON laundry_db.* TO 'laundry'@'localhost'; FLUSH PRIVILEGES;"
    & $mysqlClientPath --no-defaults --protocol=TCP --host=127.0.0.1 --port=$mysqlPort --user=root "--execute=$setupSql"
    if ($LASTEXITCODE -ne 0) { throw 'Could not create the LaundryLoop database account.' }
}

$startApi = -not (Test-LaundryPort $apiPort)
if (-not $startApi) {
    try {
        $health = Invoke-RestMethod -Uri "http://127.0.0.1:$apiPort/api/health" -TimeoutSec 3
        if ($health.service -notin @('laundry-management-api','laundry-order-management-api')) { throw "Port $apiPort is already serving another application." }
    } catch {
        throw "Port $apiPort is occupied, but the LaundryLoop API did not respond correctly: $($_.Exception.Message)"
    }

    $apiListener = Get-NetTCPConnection -LocalPort $apiPort -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
    $apiClassPaths = @(
        (Join-Path $LaundryProjectPath 'target\classes\com\nishantpatel\laundry\api\OperationsController.class'),
        (Join-Path $LaundryProjectPath 'target\classes\com\nishantpatel\laundry\service\PlatformService.class')
    )
    $latestApiClass = $apiClassPaths |
        Where-Object { Test-Path -LiteralPath $_ } |
        ForEach-Object { Get-Item -LiteralPath $_ } |
        Sort-Object LastWriteTime -Descending |
        Select-Object -First 1

    if ($apiListener -and $latestApiClass) {
        $apiProcess = Get-Process -Id $apiListener.OwningProcess -ErrorAction SilentlyContinue
        if ($apiProcess -and $latestApiClass.LastWriteTime -gt $apiProcess.StartTime) {
            Write-Host 'Restarting LaundryLoop API to load the latest backend changes.' -ForegroundColor Yellow
            Stop-Process -Id $apiProcess.Id -ErrorAction Stop
            $apiStopped = $false
            for ($attemptNumber = 0; $attemptNumber -lt 40; $attemptNumber++) {
                if (-not (Test-LaundryPort $apiPort)) { $apiStopped = $true; break }
                Start-Sleep -Milliseconds 250
            }
            if (-not $apiStopped) { throw "The previous LaundryLoop API did not release port $apiPort." }
            $startApi = $true
        }
    }
}

if ($startApi) {
    $apiArguments = '/c "' + $mavenCommandPath + '" --offline --batch-mode compile spring-boot:run'
    Start-Process -WindowStyle Hidden -FilePath 'C:\Windows\System32\cmd.exe' -ArgumentList $apiArguments -WorkingDirectory $LaundryProjectPath -RedirectStandardOutput $apiOutputLog -RedirectStandardError $apiErrorLog | Out-Null
    if (-not (Wait-LaundryApi)) {
        Get-Content -LiteralPath $apiOutputLog -Tail 50 -ErrorAction SilentlyContinue
        Get-Content -LiteralPath $apiErrorLog -Tail 50 -ErrorAction SilentlyContinue
        throw 'The LaundryLoop API did not start. Check its log files in the LaundryLoopRuntime folder.'
    }
}

if (-not (Test-LaundryPort $frontendPort)) {
    if ($hasFrontendPackage) {
        if (-not (Test-Path -LiteralPath (Join-Path $frontendPath 'node_modules'))) {
            Push-Location $frontendPath
            try {
                & $nodeCommandPath ci
                if ($LASTEXITCODE -ne 0) { throw 'Could not install the frontend packages.' }
            } finally {
                Pop-Location
            }
        }
        Start-Process -WindowStyle Hidden -FilePath $nodeCommandPath -ArgumentList @('run', 'dev', '--', '--host', '127.0.0.1') -WorkingDirectory $frontendPath -RedirectStandardOutput $frontendOutputLog -RedirectStandardError $frontendErrorLog | Out-Null
    } else {
        Start-Process -WindowStyle Hidden -FilePath 'C:\Program Files\nodejs\node.exe' -ArgumentList @((Join-Path $frontendPath 'server.mjs')) -WorkingDirectory $frontendPath -RedirectStandardOutput $frontendOutputLog -RedirectStandardError $frontendErrorLog | Out-Null
    }
    if (-not (Wait-LaundryPort $frontendPort 40)) {
        Get-Content -LiteralPath $frontendOutputLog -Tail 30 -ErrorAction SilentlyContinue
        Get-Content -LiteralPath $frontendErrorLog -Tail 30 -ErrorAction SilentlyContinue
        throw 'The LaundryLoop page did not start. Check its logs in the LaundryLoopRuntime folder.'
    }
}
$demoLogin = @{ email = 'admin@laundry.local'; password = 'Laundry123!' } | ConvertTo-Json -Compress
$loginCheck = $null
for ($attemptNumber = 0; $attemptNumber -lt 20; $attemptNumber++) {
    try {
        $loginCheck = Invoke-RestMethod -Uri "http://127.0.0.1:$apiPort/api/auth/login" -Method Post -ContentType 'application/json' -Body $demoLogin
        if ($loginCheck.token) { break }
    } catch { }
    Start-Sleep -Milliseconds 500
}
if (-not $loginCheck.token) { throw 'The API started but the demo account did not become ready. Check the API log files.' }
$preflightArgs = @('--silent', '--show-error', '--request', 'OPTIONS', '--dump-header', '-', '--output', 'NUL', '--header', 'Origin: http://127.0.0.1:5173', '--header', 'Access-Control-Request-Method: POST', '--header', 'Access-Control-Request-Headers: content-type', "http://127.0.0.1:$apiPort/api/auth/register")
$preflightHeaders = (& 'C:\Windows\System32\curl.exe' @preflightArgs) -join "`n"
if ($LASTEXITCODE -ne 0 -or $preflightHeaders -notmatch '(?im)^Access-Control-Allow-Origin:\s*http://127\.0\.0\.1:5173\s*$') { throw 'The API CORS check failed for the local browser address.' }
$frontendPage = Invoke-WebRequest -UseBasicParsing -Uri "http://127.0.0.1:$frontendPort/" -TimeoutSec 5
if ([int]$frontendPage.StatusCode -ne 200) { throw 'The frontend page did not return HTTP 200.' }

Write-Host 'LaundryLoop is running.' -ForegroundColor Green
Write-Host 'Open http://127.0.0.1:5173'
Write-Host 'Demo login: admin@laundry.local / Laundry123!'
