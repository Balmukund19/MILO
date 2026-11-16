param([switch]$Restart)
$ErrorActionPreference='Stop'
$projectRoot=Split-Path $PSScriptRoot -Parent
. "$PSScriptRoot/dev-env.ps1"
Push-Location $projectRoot
try {
    if ($Restart) {
        $serverPids = @()
        $pidFile = Join-Path $projectRoot '.tools/browser-logs/server.pid'
        if (Test-Path $pidFile) { $serverPids += [int](Get-Content $pidFile) }
        $serverPids += @(Get-NetTCPConnection -LocalPort 8000 -State Listen -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess)
        foreach ($serverProcessId in ($serverPids | Select-Object -Unique)) {
            $candidate = Get-CimInstance Win32_Process -Filter "ProcessId=$serverProcessId" -ErrorAction SilentlyContinue
            if ($candidate -and $candidate.Name -eq 'python.exe' -and $candidate.CommandLine -match 'browser[/\\]server\.py') {
                Stop-Process -Id $serverProcessId -Force
            }
        }
    }
    $runtime=Join-Path $projectRoot '.tools/llama-windows/llama-server.exe'
    if(-not (Test-Path $runtime)) { throw 'Install the pinned local Windows llama.cpp runtime first; see browser/README.md.' }
    New-Item -ItemType Directory -Force .tools/browser-logs | Out-Null
    $model=Join-Path $projectRoot '.tools/models/qwen.gguf'
    if(-not (Get-NetTCPConnection -LocalPort 8788 -State Listen -ErrorAction SilentlyContinue)) {
        # Leave headroom for the browser and TTS while using the available CPU cores.
        $arguments=@('-m', ('"'+$model+'"'),'--host','127.0.0.1','--port','8788','-c','2048','-t','8','-ngl','0','-np','1','--no-webui','--jinja','--reasoning','off','--reasoning-budget','0')
        $process=Start-Process -FilePath $runtime -ArgumentList $arguments -WorkingDirectory $projectRoot -WindowStyle Hidden -PassThru -RedirectStandardOutput .tools/browser-logs/llama.out.log -RedirectStandardError .tools/browser-logs/llama.err.log
        Set-Content .tools/browser-logs/llama.pid $process.Id
    }
    if(-not (Get-NetTCPConnection -LocalPort 8000 -State Listen -ErrorAction SilentlyContinue)) {
        $process=Start-Process -FilePath (Get-Command python.exe).Source -ArgumentList @('-u','browser/server.py') -WorkingDirectory $projectRoot -WindowStyle Hidden -PassThru -RedirectStandardOutput .tools/browser-logs/server.out.log -RedirectStandardError .tools/browser-logs/server.err.log
        Set-Content .tools/browser-logs/server.pid $process.Id
    }
    Write-Host 'Milo browser lab: http://127.0.0.1:8000'
} finally { Pop-Location }
