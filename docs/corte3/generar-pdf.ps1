# Genera docs\corte3\DOCUMENTO-ARQUITECTURA.pdf a partir del Markdown (con los diagramas Mermaid).
# Requiere Microsoft Edge o Google Chrome y conexion a internet (marked y mermaid se cargan de jsDelivr).
#   .\docs\corte3\generar-pdf.ps1
$ErrorActionPreference = 'Stop'
$aqui = $PSScriptRoot
$md = Get-Content -Raw -Encoding UTF8 (Join-Path $aqui 'DOCUMENTO-ARQUITECTURA.md')
$md = $md.Replace('</script>', '<\/script>')
$html = (Get-Content -Raw -Encoding UTF8 (Join-Path $aqui 'pdf\plantilla.html')).Replace('__MARKDOWN__', $md)
$salidaHtml = Join-Path $aqui 'DOCUMENTO-ARQUITECTURA.html'
[System.IO.File]::WriteAllText($salidaHtml, $html, (New-Object System.Text.UTF8Encoding $false))

$navegador = @(
    "${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe",
    "$env:ProgramFiles\Microsoft\Edge\Application\msedge.exe",
    "$env:ProgramFiles\Google\Chrome\Application\chrome.exe"
) | Where-Object { Test-Path $_ } | Select-Object -First 1
if (-not $navegador) { throw 'No se encontro Edge ni Chrome.' }

$pdf = Join-Path $aqui 'DOCUMENTO-ARQUITECTURA.pdf'
$perfil = Join-Path $env:TEMP ('pdf-banco-' + [guid]::NewGuid())
$url = 'file:///' + $salidaHtml.Replace([char]92, [char]47)
& $navegador --headless=new --disable-gpu --no-first-run --user-data-dir="$perfil" `
    --no-pdf-header-footer --virtual-time-budget=30000 --run-all-compositor-stages-before-draw `
    --print-to-pdf="$pdf" $url | Out-Null
Start-Sleep -Seconds 2
Remove-Item -Recurse -Force $perfil -ErrorAction SilentlyContinue
Write-Host "PDF generado: $pdf"
