<#
.SYNOPSIS
fireframe.sh for Windows. So far it has one command: wallpaper sends your own photos to FireFrame on a Fire TV.

.DESCRIPTION
For Windows PowerShell 5.1 and PowerShell 7. It needs adb, and nothing else.

wallpaper: the photos are turned the right way up and scaled to the TV's 1920x1080. Your own files are never changed.
From a folder it takes the .jpg, .jpeg and .png files, by name. They replace the folder of photos sent before.

setup, install, debloat, weather, undo, memory and restart are not implemented yet. fireframe.sh has them, for macOS
and Linux.

.PARAMETER Command
wallpaper

.PARAMETER Tv
The IP address of the TV, such as 192.168.1.50. Port 5555 is added if you don't name one.

.PARAMETER Photo
A .jpg, .jpeg or .png file, or a folder with such files.

.PARAMETER Slideshow
The minutes between two wallpapers: 1, 5, 15 or 60. 0 turns the slideshow off. Without it, the setting stays as it is.

.PARAMETER ShowMyPhotos
Changes FireFrame's setting "Wallpaper source" to All. If it is Built-in, Wikimedia or NASA, FireFrame doesn't show
your own photos. Without this switch, the script never changes that setting.

.EXAMPLE
.\fireframe.ps1 wallpaper 192.168.1.50 C:\Users\me\Pictures\beach.jpg

.EXAMPLE
.\fireframe.ps1 wallpaper 192.168.1.50 "D:\My holiday" -Slideshow 15

.EXAMPLE
powershell -ExecutionPolicy Bypass -File .\fireframe.ps1 wallpaper 192.168.1.50 beach.jpg

If Windows says that running scripts is disabled. It allows only this one run.
#>
[CmdletBinding(PositionalBinding = $false)]
param(
    [Parameter(Position = 0)][string]$Command,
    [Parameter(Position = 1)][string]$Tv,
    [Parameter(Position = 2)][string]$Photo,
    [string]$Slideshow,
    [switch]$ShowMyPhotos,
    [Parameter(ValueFromRemainingArguments = $true, DontShow = $true)][string[]]$Rest
)

# This file is ASCII only: PowerShell 5.1 misreads UTF-8 without a BOM.
$ErrorActionPreference = 'Stop'

# check-fork.sh looks for both. The classes are still in com.fireframe.home, so don't build one from the other.
$package = 'ua.ukrsofttech.fireframe'
$activity = 'ua.ukrsofttech.fireframe/com.fireframe.home.MainActivity'
$notYet = 'setup', 'install', 'debloat', 'weather', 'undo', 'memory', 'restart' # the other commands of fireframe.sh
$slideValues = '0', '1', '5', '15', '60' # SettingsPages.SLIDE_VALUES: the app ignores any other
$pictures = '.jpg', '.jpeg', '.png'
$photoOnTv = '/data/local/tmp/fireframe-wallpaper.jpg'
$folderOnTv = '/data/local/tmp/fireframe-photos'

function Find-Adb {
    $found = Get-Command adb -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($found) { return $found.Source }
    $sdk = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
    if (Test-Path -LiteralPath $sdk) { return $sdk }
    throw 'adb was not found. Install it with: winget install Google.PlatformTools, then open a new window.'
}

# Runs adb. Its exit code is in $LASTEXITCODE.
function Invoke-Adb {
    # With "Stop", PowerShell 5.1 takes a program's first line on stderr for an error of the script.
    $ErrorActionPreference = 'Continue'
    (& $adb @args 2>&1 | ForEach-Object { "$_" }) -join "`n"
}

# Runs adb for this TV, and stops if that fails.
function Invoke-Tv {
    $out = Invoke-Adb -s $address @args
    if ($LASTEXITCODE -ne 0) { throw "adb $args failed: $out" }
    $out
}

function Connect-Tv {
    # "adb connect" exits with 0 even when it failed, so only get-state counts.
    # One attempt takes about 20 seconds when nothing answers, so this goes by the time and not by attempts.
    $asked = $false
    $watch = [Diagnostics.Stopwatch]::StartNew()
    while ($watch.Elapsed.TotalSeconds -lt 90) {
        Invoke-Adb connect $address | Out-Null
        $state = Invoke-Adb -s $address get-state
        if ($LASTEXITCODE -eq 0 -and $state.Trim() -eq 'device') { return }
        if (-not $asked) { Write-Host 'Look at the TV: choose "Always allow from this computer" and press OK.'; $asked = $true }
        Start-Sleep -Seconds 2
    }
    throw "Couldn't connect to $address. Is the TV on, is the address right, and is ADB debugging on? (Settings > My Fire TV > Developer Options)"
}

# Saves the photo as the TV needs it: upright, since FireFrame doesn't read the EXIF orientation, and no bigger than
# needed to cover 1920x1080, so that it loads fast and uses little memory.
function Convert-Photo([string]$from, [string]$to) {
    $stream = $image = $bitmap = $graphics = $options = $null
    try {
        $stream = [IO.File]::OpenRead($from)
        $image = [Drawing.Image]::FromStream($stream)
        if ($image.PropertyIdList -contains 0x0112) {
            switch ([BitConverter]::ToUInt16($image.GetPropertyItem(0x0112).Value, 0)) {
                2 { $image.RotateFlip('RotateNoneFlipX') }
                3 { $image.RotateFlip('Rotate180FlipNone') }
                4 { $image.RotateFlip('Rotate180FlipX') }
                5 { $image.RotateFlip('Rotate90FlipX') }
                6 { $image.RotateFlip('Rotate90FlipNone') }
                7 { $image.RotateFlip('Rotate270FlipX') }
                8 { $image.RotateFlip('Rotate270FlipNone') }
            }
        }
        # [double] and 1.0: with a whole number, PowerShell takes the Min and Max for whole numbers, and rounds
        $scale = [Math]::Min(1.0, [Math]::Max([double]1920 / $image.Width, [double]1080 / $image.Height))
        $width = [int][Math]::Ceiling([Math]::Round($image.Width * $scale, 3))
        $height = [int][Math]::Ceiling([Math]::Round($image.Height * $scale, 3))

        $bitmap = New-Object Drawing.Bitmap $width, $height, ([Drawing.Imaging.PixelFormat]::Format24bppRgb)
        $graphics = [Drawing.Graphics]::FromImage($bitmap)
        $graphics.InterpolationMode = 'HighQualityBicubic'
        $graphics.PixelOffsetMode = 'HighQuality' # without it, the edges get a faint line
        $graphics.DrawImage($image, 0, 0, $width, $height)

        $jpeg = [Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object { $_.MimeType -eq 'image/jpeg' }
        $options = New-Object Drawing.Imaging.EncoderParameters 1
        $options.Param[0] = New-Object Drawing.Imaging.EncoderParameter ([Drawing.Imaging.Encoder]::Quality), ([long]85)
        $bitmap.Save($to, $jpeg, $options)
    } finally {
        foreach ($d in $options, $graphics, $bitmap, $image, $stream) { if ($d) { $d.Dispose() } }
    }
}

$temp = $null
$cleanUp = $null # what to delete on the TV, once something may be there
$code = 0
try {
    # First everything that can be checked without the TV
    if ($Command -in $notYet) { throw "${Command}: Not implemented yet" }
    if ($Command -ne 'wallpaper' -or -not $Tv -or -not $Photo) {
        throw "Usage: .\fireframe.ps1 wallpaper <tv-ip> <photo or folder> [-Slideshow <minutes>] [-ShowMyPhotos]`nMore: Get-Help .\fireframe.ps1 -Detailed"
    }
    if ($Rest) { throw "Unknown: $Rest. The options are -Slideshow <minutes> and -ShowMyPhotos." }
    if (-not (Test-Path -LiteralPath $Photo)) { throw "$Photo was not found." }
    $item = Get-Item -LiteralPath $Photo -Force
    $isFolder = $item -is [IO.DirectoryInfo]
    if ($isFolder) {
        $files = @(Get-ChildItem -LiteralPath $item.FullName -File | Where-Object { $_.Extension -in $pictures } | Sort-Object Name)
        if (-not $files) { throw "No .jpg, .jpeg or .png photos in $Photo." }
    } else {
        if ($item.Extension -notin $pictures) { throw "$Photo isn't a .jpg, .jpeg or .png file." }
        $files = @($item)
    }
    if ($PSBoundParameters.ContainsKey('Slideshow') -and $Slideshow -notin $slideValues) {
        throw "FireFrame has no slideshow with '$Slideshow' minutes. Choose one of: $($slideValues -join ', ') (0 is off)."
    }
    $adb = Find-Adb
    $address = if ($Tv -match ':|^emulator-') { $Tv } else { "${Tv}:5555" }

    Connect-Tv
    $installed = (Invoke-Tv shell pm list packages $package) -split '\r?\n' | ForEach-Object { $_.Trim() }
    if ($installed -notcontains "package:$package") { throw "FireFrame ($package) is not installed on this TV." }

    if ($isFolder) { Write-Host "Preparing $($files.Count) photos..." }
    Add-Type -AssemblyName System.Drawing
    $temp = Join-Path ([IO.Path]::GetTempPath()) ('fireframe-' + [Guid]::NewGuid().ToString('N'))
    New-Item -ItemType Directory $temp | Out-Null
    $ready = @()
    foreach ($file in $files) {
        $name = if ($isFolder) { 'photo{0:000}.jpg' -f ($ready.Count + 1) } else { 'wallpaper.jpg' }
        $to = Join-Path $temp $name
        try {
            Convert-Photo $file.FullName $to
            $ready += $name
        } catch {
            Write-Host "Left out $($file.Name): it can't be read as a picture ($($_.Exception.Message))"
        }
    }
    if (-not $ready) { throw 'None of the photos could be read.' }

    # Since Android 11 adb can't write into the app's folder, so the app copies the photos in from /data/local/tmp.
    if ($isFolder) {
        $cleanUp = "rm -rf $folderOnTv"
        Invoke-Tv shell rm -rf $folderOnTv | Out-Null
        Invoke-Tv shell mkdir -p $folderOnTv | Out-Null
        foreach ($name in $ready) { Invoke-Tv push (Join-Path $temp $name) "$folderOnTv/$name" | Out-Null }
        Invoke-Tv shell chmod -R a+rX $folderOnTv | Out-Null
        $extras = '--es', 'fromdir', $folderOnTv
    } else {
        $cleanUp = "rm -f $photoOnTv"
        Invoke-Tv push (Join-Path $temp $ready[0]) $photoOnTv | Out-Null
        Invoke-Tv shell chmod 644 $photoOnTv | Out-Null
        $extras = '--es', 'from', $photoOnTv, '--es', 'wallpaper', 'custom'
    }
    if ($Slideshow) { $extras += '--es', 'slide', $Slideshow }
    if ($ShowMyPhotos) { $extras += '--es', 'set', 'bg_source=all' }
    $started = Invoke-Tv shell am start -W -n $activity @extras
    if ($started -cmatch 'Error|Exception') { throw "FireFrame didn't start: $started" } # am can exit with 0 even so
    # -W doesn't wait for the copying when FireFrame is already in front
    Start-Sleep -Seconds (2 + [Math]::Ceiling($ready.Count / 4))

    if ($isFolder) { Write-Host "$($ready.Count) photos set. They replace the folder of photos sent before." }
    else { Write-Host 'Wallpaper set.' }
    Write-Host 'The picture button on FireFrame switches between your photos and the other wallpapers.'
    if ($ShowMyPhotos) { Write-Host "FireFrame's setting Wallpaper source is now All." }
    else { Write-Host "Not on the screen? Set Settings > Background > Wallpaper source to All, or run this again with -ShowMyPhotos." }
    if ($isFolder -and -not $Slideshow) { Write-Host 'For a slideshow, add -Slideshow 15 (minutes).' }
} catch {
    [Console]::Error.WriteLine($_.Exception.Message)
    $code = 1
} finally {
    if ($cleanUp) {
        Invoke-Adb -s $address shell @($cleanUp.Split(' ')) | Out-Null
        if ($LASTEXITCODE -ne 0) { Write-Host "Couldn't delete the temporary files on the TV: $($cleanUp.Split(' ')[-1])" }
    }
    if ($temp -and (Test-Path -LiteralPath $temp)) { Remove-Item -LiteralPath $temp -Recurse -Force -ErrorAction SilentlyContinue }
}
exit $code
