param([switch]$Restart)
$ErrorActionPreference='Stop'
$projectRoot=Split-Path $PSScriptRoot -Parent
$tailscale=(Get-Command tailscale.exe).Source
$status=& $tailscale status --json | ConvertFrom-Json
if ($LASTEXITCODE -ne 0 -or $status.BackendState -ne 'Running') { throw 'Connect this PC to Tailscale first.' }
$dnsName=$status.Self.DNSName.TrimEnd('.')
if ($dnsName -notmatch '^[a-zA-Z0-9.-]+\.ts\.net$') { throw 'Tailscale HTTPS name is unavailable.' }
$hostPort=$dnsName+':8443'
$origin='https://'+$hostPort
$existing=& $tailscale serve status --json | ConvertFrom-Json
if ($LASTEXITCODE -ne 0) { throw 'Could not read Tailscale Serve configuration.' }
$existingTcp=$existing.TCP.'8443'
$existingWeb=$existing.Web.$hostPort
if ($existingTcp -and (-not $existingTcp.HTTPS -or -not $existingWeb -or $existingWeb.Handlers.'/'.Proxy -ne 'http://127.0.0.1:8000')) {
    throw 'Tailscale port 8443 already serves another app. Its configuration was not changed.'
}
if ($existing.AllowFunnel.$hostPort) { throw 'Port 8443 has Funnel enabled; choose a private endpoint first.' }
New-Item -ItemType Directory -Force (Join-Path $projectRoot '.tools/browser-logs') | Out-Null
@{origin=$origin} | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $projectRoot '.tools/browser-logs/tailscale.json') -Encoding UTF8
& (Join-Path $PSScriptRoot 'start-browser.ps1') -Restart:$Restart
& $tailscale serve --bg --https=8443 http://127.0.0.1:8000
if ($LASTEXITCODE -ne 0) { throw 'Tailscale Serve did not start.' }
Write-Host ('Milo: '+$origin+'/')
