param(
    [string]$AsaApiVersion = "2.11",
    [string]$AsaApiSourceDir = "",
    [string]$AsaApiLibPath = "",
    [string]$OutDir = ""
)

$ErrorActionPreference = "Stop"

$pluginRoot = $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($OutDir)) {
    $OutDir = Join-Path $pluginRoot "build\AasmVerificationProbe"
}
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
$OutDir = (Resolve-Path $OutDir).Path

$depsRoot = Join-Path $pluginRoot ".deps"

function Download-IfMissing([string]$Url, [string]$Destination) {
    if (-not (Test-Path $Destination)) {
        Write-Host "Downloading $Url"
        New-Item -ItemType Directory -Force -Path (Split-Path $Destination) | Out-Null
        Invoke-WebRequest -Uri $Url -OutFile $Destination
    }
}

if ([string]::IsNullOrWhiteSpace($AsaApiSourceDir)) {
    $sourceZip = Join-Path $depsRoot "AsaApi-$AsaApiVersion-src.zip"
    Download-IfMissing "https://github.com/ArkServerApi/AsaApi/archive/refs/tags/$AsaApiVersion.zip" $sourceZip
    $sourceExtract = Join-Path $depsRoot "AsaApi-src"
    if (-not (Test-Path (Join-Path $sourceExtract "AsaApi-$AsaApiVersion\AsaApi\Core\Public"))) {
        New-Item -ItemType Directory -Force -Path $sourceExtract | Out-Null
        Expand-Archive -Path $sourceZip -DestinationPath $sourceExtract -Force
    }
    $AsaApiSourceDir = Join-Path $sourceExtract "AsaApi-$AsaApiVersion"
}

$headers = Join-Path $AsaApiSourceDir "AsaApi\Core\Public"
if (-not (Test-Path (Join-Path $headers "API\ARK\Ark.h"))) {
    throw "AsaApi headers not found at $headers"
}

if ([string]::IsNullOrWhiteSpace($AsaApiLibPath)) {
    $releaseZip = Join-Path $depsRoot "AsaApi_$AsaApiVersion.zip"
    Download-IfMissing "https://github.com/ArkServerApi/AsaApi/releases/download/$AsaApiVersion/AsaApi_$AsaApiVersion.zip" $releaseZip
    $releaseExtract = Join-Path $depsRoot "AsaApi-release"
    if (-not (Test-Path (Join-Path $releaseExtract "Lib\AsaApi.lib"))) {
        New-Item -ItemType Directory -Force -Path $releaseExtract | Out-Null
        Expand-Archive -Path $releaseZip -DestinationPath $releaseExtract -Force
    }
    $AsaApiLibPath = Join-Path $releaseExtract "Lib\AsaApi.lib"
}

if (-not (Test-Path $AsaApiLibPath)) {
    throw "AsaApi.lib not found at $AsaApiLibPath"
}
$libDir = Split-Path $AsaApiLibPath -Parent

$vswhere = Join-Path ${env:ProgramFiles(x86)} "Microsoft Visual Studio\Installer\vswhere.exe"
if (-not (Test-Path $vswhere)) {
    throw "Visual Studio Installer (vswhere.exe) not found; install Visual Studio with Desktop development with C++."
}
$vsPath = & $vswhere -latest -products * -requires Microsoft.VisualStudio.Component.VC.Tools.x86.x64 -property installationPath
if ([string]::IsNullOrWhiteSpace($vsPath)) {
    throw "No Visual Studio C++ toolchain installation found."
}
$vcvars = Join-Path $vsPath "VC\Auxiliary\Build\vcvars64.bat"
if (-not (Test-Path $vcvars)) {
    throw "vcvars64.bat not found at $vcvars"
}

# AsaApi's UnrealString.h includes <fmt/format.h> directly while the source tree
# ships fmt bundled under Logger/spdlog/fmt/bundled. Provide a tiny forwarding shim
# so the plugin can be built without vcpkg.
$shimDir = Join-Path $depsRoot "shim"
$fmtShimDir = Join-Path $shimDir "fmt"
New-Item -ItemType Directory -Force -Path $fmtShimDir | Out-Null
Set-Content -Path (Join-Path $fmtShimDir "format.h") -Value '#include "Logger/spdlog/fmt/bundled/format.h"' -Encoding ASCII

$source = Join-Path $pluginRoot "src\ProbePlugin.cpp"
$dll = Join-Path $OutDir "AasmVerificationProbe.dll"
$cmd = "call `"$vcvars`" >nul && cl /nologo /std:c++20 /EHsc /MD /O2 /LD /DNDEBUG /D_WINDOWS /D_USRDLL /DUNICODE /D_UNICODE /DPROJECT_NAME=`"AasmVerificationProbe`" /I`"$headers`" /I`"$headers\API\UE`" /I`"$shimDir`" `"$source`" /Fe:`"$dll`" /link /LIBPATH:`"$libDir`" AsaApi.lib"
Push-Location $OutDir
try {
    & cmd.exe /c $cmd
    if ($LASTEXITCODE -ne 0) {
        throw "Plugin build failed with exit code $LASTEXITCODE"
    }
}
finally {
    Pop-Location
}

Copy-Item (Join-Path $pluginRoot "PluginInfo.json") (Join-Path $OutDir "PluginInfo.json") -Force
Write-Host "Built $dll"
Write-Host "Install files: $OutDir"
