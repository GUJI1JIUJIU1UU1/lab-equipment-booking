param([ValidateSet('X','Y','Both')][string]$Arm='Both')
$ErrorActionPreference='Stop'
$artifactRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot 'artifacts')).Path.Replace('\','/')
$nodeBinary = (Get-Command node -ErrorAction Stop).Source.Replace('\','/')
$arms = if ($Arm -eq 'Both') { @('X','Y') } else { @($Arm) }
foreach ($group in $arms) {
    Push-Location (Join-Path $artifactRoot ($group + '/frontend'))
    try {
        & npm.cmd ci
        if ($LASTEXITCODE -ne 0) { throw 'npm ci failed' }
        & npm.cmd run build
        if ($LASTEXITCODE -ne 0) { throw 'frontend build failed' }
    } finally { Pop-Location }
    $fixture = Join-Path $artifactRoot ('validation/' + $group + '/backend/src/test/java/com/lab/share/auth/ComponentHttpIntegrationTest.java')
    $source = [System.IO.File]::ReadAllText($fixture)
    $source = $source.Replace('D:/语音识别/代码/EBMC/EBMC-main/.tmp-lab-a-docs-20261124/experiment', $artifactRoot)
    $source = $source.Replace('D:/Application/nodejs/node.exe', $nodeBinary)
    [System.IO.File]::WriteAllText($fixture, $source, [System.Text.UTF8Encoding]::new($false))
    & mvn.cmd -f (Join-Path $artifactRoot ('validation/' + $group + '/backend/pom.xml')) test
    if ($LASTEXITCODE -ne 0) { throw ('Backend verification failed for ' + $group) }
}
