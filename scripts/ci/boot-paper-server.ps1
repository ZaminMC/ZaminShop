[CmdletBinding()]
param(
    [Parameter(Mandatory = $true, Position = 0)]
    [string]$RequestedVersion,

    [Parameter(Mandatory = $true, Position = 1)]
    [string]$PluginJar,

    [string]$WorkRoot,
    [string]$LogRoot,
    [int]$BootTimeoutSeconds = 240,
    [string]$PaperUserAgent = 'ZaminShop-CI/1.0 (https://github.com/ZaminMC/ZaminShop)',
    [string]$PaperApiBase = 'https://fill.papermc.io/v3/projects/paper',
    [string]$JavaHomeOverride,
    [string[]]$DependencyJars = @()
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

function Get-ResolvedPaperVersion {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Version,
        [Parameter(Mandatory = $true)]
        [string]$ApiBase,
        [Parameter(Mandatory = $true)]
        [string]$UserAgent
    )

    if ($Version -ne 'latest') {
        return $Version
    }

    $project = Invoke-RestMethod -Headers @{ 'User-Agent' = $UserAgent } -Uri $ApiBase
    $versions = New-Object 'System.Collections.Generic.List[string]'
    foreach ($group in $project.versions.PSObject.Properties.Value) {
        foreach ($candidate in $group) {
            if ($candidate -match '^\d+(?:\.\d+)*$') {
                [void]$versions.Add($candidate)
            }
        }
    }

    $sorted = $versions |
        Sort-Object {
            [version](($_.Split('.') + @('0', '0', '0', '0'))[0..3] -join '.')
        } -Descending

    foreach ($candidate in $sorted) {
        $builds = Invoke-RestMethod -Headers @{ 'User-Agent' = $UserAgent } -Uri "$ApiBase/versions/$candidate/builds"
        if ($builds | Where-Object { $_.channel -eq 'STABLE' }) {
            return $candidate
        }
    }

    throw 'No Paper version with a stable build was found.'
}

function Get-PaperJavaVersion {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Version
    )

    $parts = $Version.Split('.') | ForEach-Object { [int]$_ }
    if ($parts[0] -ge 26) { return '25' }
    if ($parts[0] -eq 1 -and $parts[1] -le 11) { return '8' }
    if ($parts[0] -eq 1 -and $parts[1] -le 16 -and ($parts.Length -lt 3 -or $parts[2] -le 4)) { return '11' }
    if ($parts[0] -eq 1 -and $parts[1] -eq 16 -and $parts.Length -ge 3 -and $parts[2] -eq 5) { return '16' }
    if ($parts[0] -eq 1 -and $parts[1] -ge 17 -and $parts[1] -le 19) { return '17' }
    if ($parts[0] -eq 1 -and $parts[1] -ge 20 -and $parts[1] -le 21) { return '21' }
    throw "Unsupported Paper version for runtime mapping: $Version"
}

function Get-PaperBuildInfo {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Version,
        [Parameter(Mandatory = $true)]
        [string]$ApiBase,
        [Parameter(Mandatory = $true)]
        [string]$UserAgent
    )

    $builds = Invoke-RestMethod -Headers @{ 'User-Agent' = $UserAgent } -Uri "$ApiBase/versions/$Version/builds"
    $stable = $builds | Where-Object { $_.channel -eq 'STABLE' } | Select-Object -First 1
    if (-not $stable) {
        throw "No stable Paper build found for $Version"
    }

    $download = $stable.downloads.'server:default'
    [pscustomobject]@{
        PaperVersion     = $Version
        PaperJavaVersion = Get-PaperJavaVersion -Version $Version
        PaperBuild       = [string]$stable.id
        DownloadUrl      = [string]$download.url
        DownloadName     = [string]$download.name
        Sha256           = [string]$download.checksums.sha256
    }
}

function Resolve-JavaHome {
    param(
        [Parameter(Mandatory = $true)]
        [string]$RequiredVersion,
        [string]$Override
    )

    $candidates = New-Object 'System.Collections.Generic.List[string]'
    if ($Override) {
        [void]$candidates.Add($Override)
    }
    if ($env:JAVA_HOME) {
        [void]$candidates.Add($env:JAVA_HOME)
    }

    switch ($RequiredVersion) {
        '8' {
            [void]$candidates.Add('C:\Program Files\Java\jdk-1.8')
            [void]$candidates.Add('C:\Program Files\Java\jre1.8.0_471')
        }
        '11' {
            [void]$candidates.Add('C:\Program Files\Java\jdk-11')
        }
        '16' {
            [void]$candidates.Add('C:\Program Files\Java\jdk-16.0.2')
        }
        '17' {
            [void]$candidates.Add('C:\Program Files\Java\jdk-17')
        }
        '21' {
            [void]$candidates.Add('C:\Program Files\Java\jdk-21')
        }
        '25' {
            [void]$candidates.Add('F:\Zamin\InstalledSoftNOTOUCH')
        }
    }

    foreach ($candidate in $candidates | Select-Object -Unique) {
        if (-not $candidate) {
            continue
        }
        $javaExe = Join-Path $candidate 'bin\java.exe'
        if (Test-Path $javaExe) {
            return $candidate
        }
    }

    throw "No usable JAVA_HOME found for required Java $RequiredVersion. Use -JavaHomeOverride to point at a matching JDK."
}

function Test-LogPattern {
    param(
        [Parameter(Mandatory = $true)]
        [string[]]$Paths,
        [Parameter(Mandatory = $true)]
        [string]$Pattern
    )

    foreach ($path in $Paths) {
        if (-not (Test-Path $path)) {
            continue
        }

        if (Select-String -Path $path -Pattern $Pattern -Quiet -ErrorAction SilentlyContinue) {
            return $true
        }
    }

    return $false
}

$pluginJarPath = $PluginJar
if (-not (Test-Path -LiteralPath $pluginJarPath)) {
    throw "Plugin jar not found: $PluginJar"
}
$pluginJarPath = (Resolve-Path -LiteralPath $pluginJarPath).Path

$resolvedVersion = Get-ResolvedPaperVersion -Version $RequestedVersion -ApiBase $PaperApiBase -UserAgent $PaperUserAgent
$paperInfo = Get-PaperBuildInfo -Version $resolvedVersion -ApiBase $PaperApiBase -UserAgent $PaperUserAgent
$javaHome = Resolve-JavaHome -RequiredVersion $paperInfo.PaperJavaVersion -Override $JavaHomeOverride

if (-not $WorkRoot) {
    $WorkRoot = Join-Path ([System.IO.Path]::GetTempPath()) 'zaminshop-paper-ci'
}
if (-not $LogRoot) {
    $LogRoot = Join-Path $WorkRoot 'logs'
}

$serverLabel = "paper-$($paperInfo.PaperVersion)"
$serverDir = Join-Path $WorkRoot $serverLabel
$serverJar = Join-Path $serverDir 'server.jar'
$pluginDestination = Join-Path (Join-Path $serverDir 'plugins') (Split-Path -Leaf $pluginJarPath)
$stdoutLogFile = Join-Path $LogRoot "$serverLabel.log"
$stderrLogFile = Join-Path $LogRoot "$serverLabel.err.log"
$logPaths = @($stdoutLogFile, $stderrLogFile)

if (Test-Path $serverDir) {
    Remove-Item -LiteralPath $serverDir -Recurse -Force
}
New-Item -ItemType Directory -Path (Join-Path $serverDir 'plugins') -Force | Out-Null
New-Item -ItemType Directory -Path $LogRoot -Force | Out-Null
Set-Content -LiteralPath (Join-Path $serverDir 'eula.txt') -Value 'eula=true' -NoNewline
Copy-Item -LiteralPath $pluginJarPath -Destination $pluginDestination -Force
foreach ($dependencyJar in $DependencyJars) {
    if (-not (Test-Path -LiteralPath $dependencyJar)) {
        throw "Dependency jar not found: $dependencyJar"
    }

    $resolvedDependencyJar = (Resolve-Path -LiteralPath $dependencyJar).Path
    Copy-Item -LiteralPath $resolvedDependencyJar -Destination (Join-Path (Join-Path $serverDir 'plugins') (Split-Path -Leaf $resolvedDependencyJar)) -Force
}
Invoke-WebRequest -Headers @{ 'User-Agent' = $PaperUserAgent } -Uri $paperInfo.DownloadUrl -OutFile $serverJar

$javaExe = Join-Path $javaHome 'bin\java.exe'
if (-not (Test-Path $javaExe)) {
    throw "JAVA_HOME is not configured for this run: $javaHome"
}

# Keep the boot conditions aligned with CI so local checks answer the same question as GitHub Actions.
$arguments = @(
    '-Xms512M',
    '-Xmx1024M',
    '-Dcom.mojang.eula.agree=true',
    '-jar',
    $serverJar,
    'nogui'
)

$process = $null
try {
    $process = Start-Process -FilePath $javaExe -ArgumentList $arguments -WorkingDirectory $serverDir -RedirectStandardOutput $stdoutLogFile -RedirectStandardError $stderrLogFile -PassThru
    $deadline = (Get-Date).AddSeconds($BootTimeoutSeconds)
    $enablePattern = '\[ZaminShop\].*ZaminShop v.* enabled'
    $readyPattern = '\[ZaminShop\].*Status: Ready'
    $failurePattern = 'NoClassDefFoundError|NoSuchMethodError|UnsupportedClassVersionError|UnsupportedMinecraftVersionException|Error occurred while enabling ZaminShop|Status: Unavailable|Disabling ZaminShop'
    $enableSeen = $false
    $readySeen = $false

    while ((Get-Date) -lt $deadline) {
        if (Test-LogPattern -Paths $logPaths -Pattern $enablePattern) {
            $enableSeen = $true
        }
        if (Test-LogPattern -Paths $logPaths -Pattern $readyPattern) {
            $readySeen = $true
        }
        if (Test-LogPattern -Paths $logPaths -Pattern $failurePattern) {
            throw "Compatibility failure detected while booting $serverLabel. See $stdoutLogFile and $stderrLogFile"
        }
        if ($enableSeen -and $readySeen) {
            Write-Host "ZaminShop enabled successfully on $serverLabel."
            return
        }
        if ($process.HasExited) {
            break
        }
        Start-Sleep -Seconds 2
        $process.Refresh()
    }

    throw "ZaminShop did not fully enable on $serverLabel. See $stdoutLogFile and $stderrLogFile"
}
finally {
    if ($process -and -not $process.HasExited) {
        Stop-Process -Id $process.Id -Force -ErrorAction SilentlyContinue
        $process.WaitForExit()
    }
}
