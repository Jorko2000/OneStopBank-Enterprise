$ErrorActionPreference = 'Stop'

Write-Host 'Validating Docker Compose configuration...'
docker compose config -q
if ($LASTEXITCODE -ne 0) { throw 'Docker Compose validation failed. Check docker-compose.yml.' }

Write-Host 'Checking for required services...'
$services = docker compose config --services
if ($LASTEXITCODE -ne 0) { throw 'Could not list Docker Compose services.' }
foreach ($service in @('banking-bff', 'customer-portal')) {
    if ($services -notcontains $service) {
        throw "Service '$service' is missing from the active Compose configuration. Confirm that Hotfix 5 docker-compose.yml replaced the project-root file."
    }
}

Write-Host 'Starting customer portal and BFF...'
docker compose up -d --build customer-portal banking-bff
if ($LASTEXITCODE -ne 0) { throw 'Could not start customer portal/BFF. Run docker compose logs --tail=100 customer-portal banking-bff.' }

docker compose ps customer-portal banking-bff
Write-Host 'Open the customer portal at http://localhost:5173/'
