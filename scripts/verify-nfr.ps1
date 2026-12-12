param(
    [Parameter(Mandatory=$true)][string]$JavaHome,
    [Parameter(Mandatory=$true)][string]$MavenHome,
    [Parameter(Mandatory=$true)][string]$MySqlHome,
    [Parameter(Mandatory=$true)][string]$NodeHome,
    [string]$MavenRepository,
    [string]$NpmCache,
    [string]$JavaAgent,
    [int]$MySqlPort = 13319,
    [switch]$Offline
)
# Creates a new MySQL instance and clean source copy. Never loads the project .env.
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$stamp = Get-Date -Format 'yyyyMMddHHmmss'
$runRoot = Join-Path $projectRoot ".idea/nfr-verification-$stamp"
if (Test-Path -LiteralPath $runRoot) { throw 'Run directory already exists; retry with a new timestamp.' }
if ($MySqlPort -lt 1024) { throw 'Use a dedicated unprivileged MySQL port.' }
$probe = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, $MySqlPort)
$probe.Start(); $probe.Stop()
foreach ($exe in @("$JavaHome/bin/java.exe", "$MavenHome/bin/mvn.cmd", "$MySqlHome/bin/mysqld.exe", "$MySqlHome/bin/mysql.exe", "$NodeHome/node.exe", "$NodeHome/npm.cmd")) {
    if (!(Test-Path -LiteralPath $exe)) { throw "Missing tool: $exe" }
}
New-Item -ItemType Directory -Path $runRoot | Out-Null
$copyRoot = Join-Path $runRoot 'project'
$results = Join-Path $runRoot 'results'
New-Item -ItemType Directory -Path $copyRoot,$results | Out-Null
Set-Content -LiteralPath (Join-Path $projectRoot '.idea/nfr-verification-current.txt') -Value $runRoot
$env:JAVA_HOME = $JavaHome
$env:PATH = "$JavaHome/bin;$MavenHome/bin;$NodeHome;$env:PATH"
foreach ($name in @('JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','MAVEN_OPTS','MAVEN_ARGS','NODE_OPTIONS','SPRING_APPLICATION_JSON','SPRING_CONFIG_LOCATION','SPRING_CONFIG_ADDITIONAL_LOCATION','SPRING_PROFILES_ACTIVE','DB_URL','DB_USERNAME','DB_PASSWORD','ADMIN_USERNAME','ADMIN_PASSWORD','JWT_SECRET')) {
    Remove-Item -LiteralPath "Env:$name" -ErrorAction SilentlyContinue
}
Get-ChildItem Env: | Where-Object { $_.Name -match '^SPRING_(DATASOURCE|FLYWAY|JPA|SECURITY|SERVER|MAIN)_' -or $_.Name -match '^LOGGING_LEVEL_' } | ForEach-Object {
    Remove-Item -LiteralPath ("Env:" + $_.Name) -ErrorAction SilentlyContinue
}
$env:US10_MYSQL_ENABLED = 'false'
$env:TZ = 'UTC'
$env:NPM_CONFIG_USERCONFIG = Join-Path $runRoot 'npm-user.conf'
$env:NPM_CONFIG_GLOBALCONFIG = Join-Path $runRoot 'npm-global.conf'
Set-Content -LiteralPath $env:NPM_CONFIG_USERCONFIG -Value ''
Set-Content -LiteralPath $env:NPM_CONFIG_GLOBALCONFIG -Value ''
if ($NpmCache) { $env:NPM_CONFIG_CACHE = $NpmCache }
$env:NPM_CONFIG_AUDIT='false'; $env:NPM_CONFIG_FUND='false'
$settings = Join-Path $runRoot 'maven-settings.xml'
Set-Content -LiteralPath $settings -Value '<settings><mirrors><mirror><id>aliyun-central</id><mirrorOf>*</mirrorOf><url>https://repo.maven.apache.org/maven2</url></mirror></mirrors></settings>'
$mavenArgs = @('-B','-ntp','-s',$settings,'-gs',$settings)
if ($MavenRepository) { $mavenArgs += "-Dmaven.repo.local=$MavenRepository" }
if ($Offline) { $mavenArgs += '-o' }
if ($JavaAgent) {
    if (!(Test-Path -LiteralPath $JavaAgent)) { throw 'Explicit Java agent does not exist.' }
    $mavenArgs += "-DargLine=-javaagent:`"$JavaAgent`""
}
$mavenArgs += '-Dsurefire.forkedProcessTimeoutInSeconds=420'

function Invoke-Recorded([string]$Name, [string]$Exe, [string[]]$Arguments) {
    $started = Get-Date
    $log = Join-Path $results "$Name.txt"
    Write-Output "Starting $Name"
    & $Exe @Arguments 2>&1 | ForEach-Object {
        $line = $_.ToString()
        if ($line -match '(?i)authorization|bearer|password|passwd|jwt.secret|signing.secret') { $line = '[REDACTED credential-related output]' }
        $line | Out-File -LiteralPath $log -Append -Encoding utf8
    }
    $exitCode = $LASTEXITCODE
    [pscustomobject]@{stage=$Name;startedAt=$started.ToUniversalTime().ToString('o');finishedAt=(Get-Date).ToUniversalTime().ToString('o');exitCode=$exitCode} |
        ConvertTo-Json -Compress | Add-Content -LiteralPath (Join-Path $results 'execution.jsonl') -Encoding utf8
    if ($exitCode -ne 0) { throw "$Name failed ($exitCode); see $log" }
    Write-Output "Completed $Name"
}

$mysqlProcess = $null
try {
    # Copy only declared source/configuration; no target, node_modules, .env or databases.
    Push-Location $projectRoot
    try { $files = @(& git -c core.quotePath=false ls-files -- backend frontend scripts README.md .env.example) }
    finally { Pop-Location }
    $files += 'backend/src/test/java/com/lab/share/auth/reservation/NonFunctionalMySqlTest.java'
    $files += 'scripts/verify-nfr.ps1'
    $manifest = @()
    foreach ($relative in ($files | Sort-Object -Unique)) {
        $source = Join-Path $projectRoot $relative
        $destination = Join-Path $copyRoot $relative
        New-Item -ItemType Directory -Force -Path (Split-Path -Parent $destination) | Out-Null
        Copy-Item -LiteralPath $source -Destination $destination
        $manifest += [pscustomobject]@{path=$relative;sha256=(Get-FileHash -LiteralPath $source -Algorithm SHA256).Hash.ToLowerInvariant()}
    }
    $manifest | ConvertTo-Json -Depth 4 | Set-Content -LiteralPath (Join-Path $results 'source-manifest.json') -Encoding utf8
    Invoke-Recorded 'java-version' "$JavaHome/bin/java.exe" @('-version')
    Invoke-Recorded 'maven-version' "$MavenHome/bin/mvn.cmd" @('-version')
    Invoke-Recorded 'node-version' "$NodeHome/node.exe" @('--version')
    Invoke-Recorded 'npm-version' "$NodeHome/npm.cmd" @('--version')
    Invoke-Recorded 'mysql-version' "$MySqlHome/bin/mysqld.exe" @('--version')
    & "$NodeHome/node.exe" -e 'const os=require("os");console.log(JSON.stringify({platform:os.platform(),release:os.release(),cpu:os.cpus()[0].model,logicalProcessors:os.cpus().length,totalMemoryBytes:os.totalmem()},null,2))' |
        Set-Content -LiteralPath (Join-Path $results 'machine.json') -Encoding utf8
    Invoke-Recorded 'mysql-initialize' "$MySqlHome/bin/mysqld.exe" @('--no-defaults','--initialize-insecure',"--basedir=$MySqlHome","--datadir=$runRoot/mysql-data",'--console')
    $mysqlArgs = @('--no-defaults',"--basedir=`"$MySqlHome`"","--datadir=`"$runRoot/mysql-data`"","--port=$MySqlPort",'--bind-address=127.0.0.1','--mysqlx=OFF','--console')
    $mysqlProcess = Start-Process -FilePath "$MySqlHome/bin/mysqld.exe" -ArgumentList $mysqlArgs -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $runRoot 'mysql-out.log') -RedirectStandardError (Join-Path $runRoot 'mysql-error.log')
    $ready = $false
    for ($i=0; $i -lt 40; $i++) {
        if ($mysqlProcess.HasExited) { throw 'Isolated MySQL exited before readiness.' }
        & "$MySqlHome/bin/mysqladmin.exe" --no-defaults --protocol=TCP --host=127.0.0.1 "--port=$MySqlPort" --user=root ping --silent 2>$null | Out-Null
        if ($LASTEXITCODE -eq 0) { $ready=$true; break }
        Start-Sleep -Milliseconds 500
    }
    if (!$ready) { throw 'Isolated MySQL startup timed out.' }
    $schema = "nfr_verify_$stamp"
    & "$MySqlHome/bin/mysql.exe" --no-defaults --protocol=TCP --host=127.0.0.1 "--port=$MySqlPort" --user=root "--execute=CREATE DATABASE $schema CHARACTER SET utf8mb4;"
    if ($LASTEXITCODE -ne 0) { throw 'Could not create fresh NFR schema.' }
    $env:NFR_MYSQL_ENABLED='true'
    $env:NFR_MYSQL_URL="jdbc:mysql://127.0.0.1:$MySqlPort/${schema}?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true&preserveInstants=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true"
    $env:NFR_OUTPUT_DIR=$results
    Push-Location $copyRoot
    try {
        Invoke-Recorded 'nfr-mysql-tests' "$MavenHome/bin/mvn.cmd" ($mavenArgs + @('-f','backend/pom.xml','-Dtest=NonFunctionalMySqlTest','test'))
        $env:NFR_MYSQL_ENABLED='false'
        Invoke-Recorded 'backend-regression' "$MavenHome/bin/mvn.cmd" ($mavenArgs + @('-f','backend/pom.xml','-Dspring.profiles.active=test','test'))
        Invoke-Recorded 'backend-build' "$MavenHome/bin/mvn.cmd" ($mavenArgs + @('-f','backend/pom.xml','-DskipTests','package'))
        $installArgs = @('--prefix','frontend','ci','--no-audit','--no-fund')
        if ($Offline) { $installArgs += '--offline' }
        Invoke-Recorded 'frontend-install' "$NodeHome/npm.cmd" $installArgs
        Invoke-Recorded 'frontend-regression' "$NodeHome/npm.cmd" @('--prefix','frontend','test')
        Invoke-Recorded 'frontend-build' "$NodeHome/npm.cmd" @('--prefix','frontend','run','build')
    } finally { Pop-Location }
    Write-Output "Verification finished. Results: $results"
} finally {
    $env:NFR_MYSQL_ENABLED='false'
    # Stop only the newly created instance. Keep its data and logs for inspection.
    if ($mysqlProcess -and !$mysqlProcess.HasExited) {
        & "$MySqlHome/bin/mysqladmin.exe" --no-defaults --protocol=TCP --host=127.0.0.1 "--port=$MySqlPort" --user=root shutdown 2>$null | Out-Null
    }
}
