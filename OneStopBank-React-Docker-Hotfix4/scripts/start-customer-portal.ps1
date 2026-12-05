$ErrorActionPreference = 'Stop'
$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
Set-Location $ProjectRoot

Write-Host 'Validating OneStopBank Compose configuration...' -ForegroundColor Cyan
docker compose config -q
if ($LASTEXITCODE -ne 0) { throw 'Docker Compose validation failed. See the error above.' }

Write-Host 'Building and starting the React portal and Banking BFF...' -ForegroundColor Cyan
docker compose --profile frontend --profile integration up -d --build customer-portal banking-bff
if ($LASTEXITCODE -ne 0) { throw 'Docker Compose could not build/start the customer portal. Inspect customer-portal and banking-bff logs.' }

Write-Host "`nContainer status:" -ForegroundColor Cyan
docker compose ps customer-portal banking-bff keycloak

Write-Host "`nWaiting for Vite on http://localhost:5173/ ..." -ForegroundColor Cyan
$ready = $false
for ($i = 0; $i -lt 30; $i++) {
    try {
        $response = Invoke-WebRequest -Uri 'http://localhost:5173/' -UseBasicParsing -TimeoutSec 3
        if ($response.StatusCode -eq 200) { $ready = $true; break }
    } catch { Start-Sleep -Seconds 2 }
}

if ($ready) {
    Write-Host 'OneStopBank customer portal is responding.' -ForegroundColor Green
    Start-Process 'http://localhost:5173/'
} else {
    Write-Warning 'The portal did not respond within 60 seconds. Recent container logs:'
    docker compose logs --tail=80 customer-portal
    throw 'Customer portal startup did not complete. Share the log output above.'
}
