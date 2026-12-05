# Renderiza os SVGs do design v3.1 em PNG usando Chrome/Edge headless.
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
    $out = Join-Path $renders "$($_.BaseName).png"
    $url = "file:///" + $_.FullName.Replace('\', '/')
    & $chrome --headless=new --disable-gpu --hide-scrollbars --force-device-scale-factor=2 --window-size=880,560 --screenshot=$out $url 2>&1 | Out-Null
}

Get-ChildItem (Join-Path $root 'svg\*.svg') | ForEach-Object {
    $out = Join-Path $renders "$($_.BaseName).png"
    $url = "file:///" + $_.FullName.Replace('\', '/')
    & $chrome --headless=new --disable-gpu --hide-scrollbars --force-device-scale-factor=2 --window-size=340,720 --screenshot=$out $url 2>&1 | Out-Null
}

Write-Host "Renders em $renders"
