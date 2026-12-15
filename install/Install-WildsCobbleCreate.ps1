# WildLands Cobble-Create installer for Windows.
# Installs Prism Launcher (portable, no admin needed) and the auto-updating
# WildsCobbleCreate modpack instance, then opens Prism so you can sign in.
# Safe to run again: it updates Prism and the update step, and leaves your settings alone.

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'   # much faster downloads in Windows PowerShell
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$Repo        = '131Gatsby/WildsCobbleCreate'
$InstanceZip = "https://github.com/$Repo/raw/main/WildsCobbleCreate-Prism.zip"
$InstanceId  = 'WildsCobbleCreate'
$Root        = Join-Path $env:LOCALAPPDATA 'WildsCobbleCreate'
$PrismDir    = Join-Path $Root 'Prism'
$UserAgent   = 'WildsCobbleCreate-installer'

function Step($text) { Write-Host ''; Write-Host "==> $text" -ForegroundColor Cyan }

function Download($url, $path) {
    Invoke-WebRequest -Uri $url -OutFile $path -UserAgent $UserAgent -UseBasicParsing
}

try {
    Add-Type -AssemblyName System.IO.Compression.FileSystem

    if (Get-Process -Name 'prismlauncher' -ErrorAction SilentlyContinue) {
        throw 'Prism Launcher is open. Close it and run this installer again.'
    }

    New-Item -ItemType Directory -Force -Path $Root | Out-Null
    # One folder per run, so two installers running at once do not fight over files.
    $Temp = Join-Path $Root ('download-' + [guid]::NewGuid().ToString('N'))
    New-Item -ItemType Directory -Force -Path $Temp | Out-Null

    # 1. Prism Launcher (latest official portable build)
    Step 'Finding the latest Prism Launcher'
    $release = Invoke-RestMethod -Uri 'https://api.github.com/repos/PrismLauncher/PrismLauncher/releases/latest' -UserAgent $UserAgent
    # The MinGW build carries its own runtime, so it starts on a fresh Windows
    # without the Visual C++ Redistributable (the MSVC build fails there with
    # "MSVCP140.dll was not found" and installing that needs admin rights).
    if ($env:PROCESSOR_ARCHITECTURE -eq 'ARM64') { $pattern = 'PrismLauncher-Windows-MSVC-arm64-Portable-*.zip' }
    else { $pattern = 'PrismLauncher-Windows-MinGW-w64-Portable-*.zip' }
    $asset = $release.assets | Where-Object { $_.name -like $pattern } | Select-Object -First 1
    if (-not $asset) { throw 'Could not find a Windows download in the latest Prism release.' }

    Step "Downloading Prism Launcher $($release.tag_name)"
    $prismZip = Join-Path $Temp $asset.name
    Download $asset.browser_download_url $prismZip
    if ($asset.digest -and $asset.digest -like 'sha256:*') {
        $expected = $asset.digest.Substring(7).ToLower()
        $actual = (Get-FileHash -Algorithm SHA256 -Path $prismZip).Hash.ToLower()
        if ($expected -ne $actual) { throw 'The Prism download is corrupt (checksum mismatch). Try again.' }
    }

    Step 'Installing Prism Launcher'
    New-Item -ItemType Directory -Force -Path $PrismDir | Out-Null
    # Extract over the old copy. Instances, accounts and settings live in other
    # files and folders, so they are kept.
    $extract = Join-Path $Temp 'prism'
    [System.IO.Compression.ZipFile]::ExtractToDirectory($prismZip, $extract)
    $found = Get-ChildItem -Path $extract -Filter 'prismlauncher.exe' -Recurse | Select-Object -First 1
    if (-not $found) { throw 'Prism Launcher did not unpack correctly.' }
    Copy-Item -Path (Join-Path $found.DirectoryName '*') -Destination $PrismDir -Recurse -Force
    $prismExe = Join-Path $PrismDir 'prismlauncher.exe'
    # Portable mode: Prism keeps everything in its own folder.
    $portable = Join-Path $PrismDir 'portable.txt'
    if (-not (Test-Path $portable)) { Set-Content -Path $portable -Value '' }

    # Let Prism fetch the Java it needs (Minecraft 1.21 needs Java 21).
    $cfg = Join-Path $PrismDir 'prismlauncher.cfg'
    if (-not (Test-Path $cfg)) {
        Set-Content -Path $cfg -Encoding ASCII -Value @('[General]', 'AutomaticJavaDownload=true', 'AutomaticJavaSwitch=true')
    }

    # 2. The modpack instance
    $instanceDir = Join-Path $PrismDir "instances\$InstanceId"
    if (Test-Path (Join-Path $instanceDir 'instance.cfg')) {
        # Keep the player's instance and settings; only refresh the update step that runs
        # before every launch, so older installs get the current one.
        Step 'Updating how WildsCobbleCreate checks for new versions'
        $packZip = Join-Path $Temp 'WildsCobbleCreate-Prism.zip'
        Download $InstanceZip $packZip
        $zip = [System.IO.Compression.ZipFile]::OpenRead($packZip)
        try {
            $reader = New-Object System.IO.StreamReader($zip.GetEntry('instance.cfg').Open())
            $newCfg = $reader.ReadToEnd(); $reader.Dispose()
            $line = ($newCfg -split "`r?`n") | Where-Object { $_ -like 'PreLaunchCommand=*' } | Select-Object -First 1
            if (-not $line) { throw 'The modpack download is missing its update step.' }
            $gameDir = Join-Path $instanceDir '.minecraft'
            if (-not (Test-Path $gameDir)) { $gameDir = Join-Path $instanceDir 'minecraft' }
            New-Item -ItemType Directory -Force -Path $gameDir | Out-Null
            foreach ($name in 'wilds-update.jar', 'packwiz-installer-bootstrap.jar') {
                [System.IO.Compression.ZipFileExtensions]::ExtractToFile($zip.GetEntry(".minecraft/$name"), (Join-Path $gameDir $name), $true)
            }
        } finally { $zip.Dispose() }
        $cfgPath = Join-Path $instanceDir 'instance.cfg'
        $lines = @(Get-Content -Path $cfgPath -Encoding UTF8 | Where-Object { $_ -notlike 'PreLaunchCommand=*' -and $_ -notlike 'OverrideCommands=*' })
        $out = @()
        foreach ($l in $lines) {
            $out += $l
            if ($l.Trim() -eq '[General]') { $out += 'OverrideCommands=true'; $out += $line }
        }
        if ($out -notcontains $line) { $out = @('[General]', 'OverrideCommands=true', $line) + $out }
        # no byte order mark: Prism would not read the first line
        [System.IO.File]::WriteAllLines($cfgPath, [string[]]$out, (New-Object System.Text.UTF8Encoding($false)))
    } else {
        Step 'Downloading the WildsCobbleCreate modpack'
        $packZip = Join-Path $Temp 'WildsCobbleCreate-Prism.zip'
        Download $InstanceZip $packZip
        New-Item -ItemType Directory -Force -Path $instanceDir | Out-Null
        [System.IO.Compression.ZipFile]::ExtractToDirectory($packZip, $instanceDir)
        if (-not (Test-Path (Join-Path $instanceDir 'instance.cfg'))) { throw 'The modpack did not unpack correctly.' }
    }

    # 3. Shortcuts
    Step 'Creating shortcuts'
    $shell = New-Object -ComObject WScript.Shell
    $desktop = [Environment]::GetFolderPath('Desktop')
    $startMenu = Join-Path ([Environment]::GetFolderPath('Programs')) 'WildLands Cobble-Create.lnk'
    $play = $shell.CreateShortcut((Join-Path $desktop 'WildLands Cobble-Create.lnk'))
    $play.TargetPath = $prismExe
    # --launch starts the modpack directly. Before the game opens, the instance
    # pre-launch step updates the mods from this repo, and the instance is set to
    # join the server as soon as the game loads.
    $play.Arguments = "--launch $InstanceId"
    $play.WorkingDirectory = $PrismDir
    $play.Description = 'Updates the WildLands modpack, then joins the server'
    $play.IconLocation = "$prismExe,0"
    $play.Save()
    $menu = $shell.CreateShortcut($startMenu)
    $menu.TargetPath = $prismExe
    $menu.Arguments = "--launch $InstanceId"
    $menu.WorkingDirectory = $PrismDir
    $menu.Description = 'Updates the WildLands modpack, then joins the server'
    $menu.IconLocation = "$prismExe,0"
    $menu.Save()

    Remove-Item -Recurse -Force $Temp

    Write-Host ''
    Write-Host 'All done.' -ForegroundColor Green
    Write-Host ''
    Write-Host 'Next steps:'
    Write-Host '  1. Prism opens now. Follow its first-time setup (the defaults are fine).'
    Write-Host '  2. Click your profile icon at the top right, then "Manage Accounts" and'
    Write-Host '     "Add Microsoft Account". If you own Minecraft Java Edition, sign in with'
    Write-Host '     that account. The server recognises it and logs you in by itself.'
    Write-Host '  3. No Microsoft account that owns the game? Ask the server admin how to join.'
    Write-Host '  4. Double-click "WildLands Cobble-Create" on your desktop. It updates the mods, then joins the server. The first launch'
    Write-Host '     downloads all the mods (a few minutes). Later launches update them automatically.'
    Write-Host ''
    Start-Process -FilePath $prismExe -WorkingDirectory $PrismDir
}
catch {
    Write-Host ''
    Write-Host "Something went wrong: $($_.Exception.Message)" -ForegroundColor Red
    Write-Host 'Nothing else was changed. You can run the installer again, or send this message to the server admin.'
}
