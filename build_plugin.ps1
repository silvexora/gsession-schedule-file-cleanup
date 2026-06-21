param(
    [string] $GsessionHome = "C:\Program Files\Apache Software Foundation\Tomcat 9.0\webapps\gsession",
    [string] $TomcatHome = "C:\Program Files\Apache Software Foundation\Tomcat 9.0",
    [string] $OutDir = ".\build\classes"
)

$ErrorActionPreference = "Stop"

$iconPng = Join-Path $PSScriptRoot "plugin\schfileclean\web\images\menu_icon.png"
$iconGif = Join-Path $PSScriptRoot "plugin\schfileclean\web\images\menu_icon.gif"
if (-not (Test-Path -LiteralPath $iconPng) -or -not (Test-Path -LiteralPath $iconGif)) {
    Write-Host "Icons were not found. Generating plugin icons..."
    & (Join-Path $PSScriptRoot "generate_icons.ps1")
} else {
    Write-Host "Plugin icons already exist."
}

$srcRoot = Join-Path $PSScriptRoot "plugin\schfileclean\src"
$javaFiles = Get-ChildItem -LiteralPath $srcRoot -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }

if (-not $javaFiles) {
    throw "Java source files were not found under $srcRoot"
}

New-Item -ItemType Directory -Force -Path (Join-Path $PSScriptRoot $OutDir) | Out-Null

$classpath = @(
    (Join-Path $TomcatHome "lib\*"),
    (Join-Path $GsessionHome "WEB-INF\classes"),
    (Join-Path $GsessionHome "WEB-INF\lib\*")
) -join ";"

javac -encoding UTF-8 -classpath $classpath -d (Join-Path $PSScriptRoot $OutDir) $javaFiles

Write-Host "Build completed: $OutDir"
