# Downloads the helper binaries that the desktop app needs at runtime.
#
# Usage: powershell -ExecutionPolicy Bypass -File scripts/fetch-tools.ps1 [-Destination <dir>]

param(
    [string]$Destination = "",
    [string]$YtDlpVersion = "2026.11.23",
    [string]$DenoVersion = "v2.9.8",
    [string]$FfmpegUrl = "https://www.gyan.dev/ffmpeg/builds/ffmpeg-release-essentials.zip"
)

$ErrorActionPreference = "Stop"

if (-not $Destination) {
    # jpackage on Windows puts the app jars under `app/` while Linux uses
    # `lib/app/`. Pick whichever layout createDistributable produced.
    $appRoot = "desktopApp/build/compose/binaries/main/app/Stylus"
    $Destination = if (Test-Path (Join-Path $appRoot "app")) {
        Join-Path $appRoot "app/tools"
    } elseif (Test-Path (Join-Path $appRoot "lib/app")) {
        Join-Path $appRoot "lib/app/tools"
    } else {
        Join-Path $appRoot "tools"
    }
}

function Invoke-DownloadWithRetry {
    param(
        [string]$Uri,
        [string]$OutFile,
        [int]$Attempts = 4
    )

    for ($attempt = 1; $attempt -le $Attempts; $attempt++) {
        try {
            Write-Host "    GET $Uri (attempt $attempt/$Attempts)"
            Invoke-WebRequest -Uri $Uri -OutFile $OutFile -MaximumRedirection 10
            return
        } catch {
            if ($attempt -eq $Attempts) { throw }
            $delay = [math]::Min(15, $attempt * 3)
            Write-Warning "Download failed: $($_.Exception.Message). Retrying in $delay s."
            Start-Sleep -Seconds $delay
        }
    }
}

New-Item -ItemType Directory -Force -Path $Destination | Out-Null
$tmp = Join-Path $env:TEMP ("stylus-tools-" + [guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Force -Path $tmp | Out-Null

try {
    Write-Host "==> Downloading yt-dlp $YtDlpVersion"
    $ytDlp = Join-Path $Destination "yt-dlp.exe"
    Invoke-DownloadWithRetry -Uri "https://github.com/yt-dlp/yt-dlp/releases/download/$YtDlpVersion/yt-dlp.exe" -OutFile $ytDlp

    Write-Host "==> Downloading Deno $DenoVersion"
    $denoZip = Join-Path $tmp "deno.zip"
    Invoke-DownloadWithRetry -Uri "https://github.com/denoland/deno/releases/download/$DenoVersion/deno-x86_64-pc-windows-msvc.zip" -OutFile $denoZip
    Expand-Archive -Path $denoZip -DestinationPath (Join-Path $tmp "deno") -Force
    Copy-Item (Join-Path $tmp "deno\deno.exe") (Join-Path $Destination "deno.exe") -Force

    Write-Host "==> Downloading FFmpeg"
    $ffmpegZip = Join-Path $tmp "ffmpeg.zip"
    # gyan.dev occasionally returns 503 under load. Fall back to the BtbN
    # builds, which publish the same ffmpeg.exe layout on GitHub Releases.
    $ffmpegUrls = @(
        $FfmpegUrl,
        "https://github.com/BtbN/FFmpeg-Builds/releases/download/latest/ffmpeg-master-latest-win64-gpl.zip"
    )
    $downloaded = $false
    foreach ($url in $ffmpegUrls) {
        if ($downloaded) { break }
        try {
            Invoke-DownloadWithRetry -Uri $url -OutFile $ffmpegZip
            $downloaded = $true
        } catch {
            Write-Warning "FFmpeg download failed from $url : $($_.Exception.Message)"
        }
    }
    if (-not $downloaded) { throw "Could not download FFmpeg from any mirror" }

    Expand-Archive -Path $ffmpegZip -DestinationPath (Join-Path $tmp "ffmpeg") -Force
    $ffmpeg = Get-ChildItem -Path (Join-Path $tmp "ffmpeg") -Filter "ffmpeg.exe" -Recurse | Select-Object -First 1
    if (-not $ffmpeg) { throw "ffmpeg.exe was not found in the downloaded archive" }
    Copy-Item $ffmpeg.FullName (Join-Path $Destination "ffmpeg.exe") -Force

    Write-Host "==> Versions"
    & $ytDlp --version
    & (Join-Path $Destination "deno.exe") --version | Select-Object -First 1
    & (Join-Path $Destination "ffmpeg.exe") -version | Select-Object -First 1
    Write-Host "==> Tools written to $Destination"
} finally {
    Remove-Item -Recurse -Force $tmp -ErrorAction SilentlyContinue
}
