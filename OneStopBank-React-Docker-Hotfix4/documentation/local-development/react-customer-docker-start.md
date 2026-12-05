# Run the React customer portal with Docker Desktop (Windows)

The React portal is an opt-in Compose service under the `frontend` profile. The Banking BFF is under the `integration` profile. Start both together so Vite can proxy `/api` to the BFF over the Compose network.

## Recommended: one PowerShell command

From the repository root in PowerShell, run:

```powershell
.\scripts\start-customer-portal.ps1
```

If Windows blocks local scripts, in that PowerShell window only, run:

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
.\scripts\start-customer-portal.ps1
```

The script validates Compose, builds and starts the customer portal and BFF, checks `http://localhost:5173/`, and opens the browser when the page responds.

## Manual start

```powershell
docker compose config -q
docker compose --profile frontend --profile integration up -d --build customer-portal banking-bff
```

Then inspect startup:

```powershell
docker compose ps customer-portal banking-bff keycloak
docker compose logs --tail=80 customer-portal
docker compose logs --tail=80 banking-bff
```

Open `http://localhost:5173/`. The Vite server runs inside Docker and maps port 5173 to the Windows host. The Keycloak client is configured for `http://localhost:5173/*` and the browser-side Keycloak client resolves `localhost:8180` from the browser hostname.

## Port 5173 is already in use

Stop the old `npm run dev` process by returning to its PowerShell window and pressing `Ctrl+C` before starting the Docker portal. If that terminal is no longer available, inspect the listener first:

```powershell
Get-NetTCPConnection -LocalPort 5173 -State Listen | Select-Object LocalAddress,LocalPort,OwningProcess
Get-Process -Id <PID>
```

Only stop the process if you confirm it is the old Node/Vite development server:

```powershell
Stop-Process -Id <PID> -Force
```

Then rerun the Docker start command.

## Stop and rebuild

```powershell
docker compose stop customer-portal banking-bff
```

To rebuild after changing frontend dependencies or the Dockerfile:

```powershell
docker compose --profile frontend --profile integration up -d --build --force-recreate customer-portal banking-bff
```

## Host-based Vite alternative

The portal can still be started outside Docker:

```powershell
cd applications/frontend/react-customer
npm install
npm run dev
```

Keep that PowerShell window open while browsing to `http://localhost:5173/`. The script uses `--strictPort`, so it fails visibly if port 5173 is occupied instead of silently switching to 5174.

## Scope

The public welcome page is available without the BFF. Signing in requires Keycloak. Account, transaction and transfer API calls require the relevant banking APIs behind the BFF; starting the portal does not by itself provide live account data or connect to a real payment network.
