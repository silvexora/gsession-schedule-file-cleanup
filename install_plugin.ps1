param(
    [string] $GsessionHome = "C:\Program Files\Apache Software Foundation\Tomcat 9.0\webapps\gsession",
    [string] $BuildClasses = ".\build\classes"
)

$ErrorActionPreference = "Stop"

$pluginRoot = Join-Path $PSScriptRoot "plugin\schfileclean"
$buildClassesPath = Join-Path $PSScriptRoot $BuildClasses

if (-not (Test-Path -LiteralPath $GsessionHome)) {
    throw "GroupSession home was not found: $GsessionHome"
}

if (-not (Test-Path -LiteralPath $buildClassesPath)) {
    throw "Build classes were not found. Run .\build_plugin.ps1 first."
}

$destPlugin = Join-Path $GsessionHome "WEB-INF\plugin\schfileclean"
$destWeb = Join-Path $GsessionHome "schfileclean"
$destClasses = Join-Path $GsessionHome "WEB-INF\classes"

New-Item -ItemType Directory -Force -Path $destPlugin | Out-Null
New-Item -ItemType Directory -Force -Path $destWeb | Out-Null
New-Item -ItemType Directory -Force -Path $destClasses | Out-Null

Copy-Item -LiteralPath (Join-Path $pluginRoot "plugin.xml") -Destination $destPlugin -Force
Copy-Item -LiteralPath (Join-Path $pluginRoot "struts_config.xml") -Destination $destPlugin -Force

Copy-Item -LiteralPath (Join-Path $pluginRoot "jsp") -Destination $destPlugin -Recurse -Force
Copy-Item -LiteralPath (Join-Path $pluginRoot "sql") -Destination $destPlugin -Recurse -Force
Copy-Item -LiteralPath (Join-Path $pluginRoot "web\images") -Destination $destWeb -Recurse -Force
Copy-Item -LiteralPath (Join-Path $buildClassesPath "jp") -Destination $destClasses -Recurse -Force

Write-Host "Installed plugin files to: $destPlugin"
Write-Host "Installed web files to: $destWeb"
Write-Host "Installed classes to: $destClasses\jp\groupsession\v2\sfc"
Write-Host "Restart Tomcat, then open: http://127.0.0.1/gsession/schfileclean/sfc010.do"
