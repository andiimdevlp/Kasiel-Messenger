# Renderiza os SVGs do design v3.2 em PNG usando Chrome/Edge headless.
# Uso: ./render.ps1
$root = $PSScriptRoot

$chrome = @(
    "$env:ProgramFiles\Google\Chrome\Application\chrome.exe",
    "${env:ProgramFiles(x86)}\Google\Chrome\Application\chrome.exe",
    "$env:ProgramFiles\Microsoft\Edge\Application\msedge.exe",
    "${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe"
) | Where-Object { Test-Path $_ } | Select-Object -First 1

if (-not $chrome) { throw "Chrome ou Edge não encontrado." }

$renders = Join-Path $root 'renders'
New-Item -ItemType Directory -Force $renders | Out-Null

Get-ChildItem (Join-Path $root 'pages\*.svg') | ForEach-Object {
    $h = if ($_.BaseName -eq 'page7') { 720 } else { 560 }
    $out = Join-Path $renders "$($_.BaseName).png"
    $url = "file:///" + $_.FullName.Replace('\', '/')
    & $chrome --headless=new --disable-gpu --hide-scrollbars --force-device-scale-factor=2 --window-size=880,$h --screenshot=$out $url 2>&1 | Out-Null
}

Get-ChildItem (Join-Path $root 'svg\*.svg') | ForEach-Object {
    $w = if ($_.BaseName -like '*tablet*') { 680 } else { 340 }
    $out = Join-Path $renders "$($_.BaseName).png"
    $url = "file:///" + $_.FullName.Replace('\', '/')
    & $chrome --headless=new --disable-gpu --hide-scrollbars --force-device-scale-factor=2 --window-size=$w,720 --screenshot=$out $url 2>&1 | Out-Null
}

Write-Host "Renders em $renders"
