# Checks fireframe.ps1 with a fake adb, in Windows PowerShell 5.1 and in PowerShell 7. No TV needed.
#
#   powershell -ExecutionPolicy Bypass -File test\fireframe-ps1\tests.ps1
#
# ASCII only, like fireframe.ps1: PowerShell 5.1 misreads UTF-8 without a BOM.
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$root = Split-Path (Split-Path $PSScriptRoot)
$script = Join-Path $root 'fireframe.ps1'
$work = Join-Path ([IO.Path]::GetTempPath()) ('fireframe-tests-' + [Guid]::NewGuid().ToString('N'))
$photoOnTv = '/data/local/tmp/fireframe-wallpaper.jpg'
$folderOnTv = '/data/local/tmp/fireframe-photos'
$start = '-s 192.0.2.7:5555 shell am start -W -n ua.ukrsofttech.fireframe/com.fireframe.home.MainActivity'
$script:checks = 0
$script:failed = 0

function Check([string]$what, [bool]$ok, $seen) {
    $script:checks++
    if (-not $ok) { $script:failed++; Write-Host "FAIL  [$shellName] $what"; if ($null -ne $seen) { Write-Host "      $seen" } }
}

# A picture with one colour in each quarter, so that a wrong turn or a mirrored picture shows.
function New-Photo([string]$path, [int]$w, [int]$h, [int]$orientation = 0, [string[]]$quarters = @('Red', 'Lime', 'Blue', 'White')) {
    $bitmap = New-Object Drawing.Bitmap $w, $h
    $g = [Drawing.Graphics]::FromImage($bitmap)
    for ($i = 0; $i -lt 4; $i++) {
        $brush = New-Object Drawing.SolidBrush ([Drawing.Color]::FromName($quarters[$i]))
        $g.FillRectangle($brush, [int](($i % 2) * $w / 2), [int]([Math]::Floor($i / 2) * $h / 2), [int]($w / 2 + 1), [int]($h / 2 + 1))
        $brush.Dispose()
    }
    $g.Dispose()
    if ($orientation) {
        $tag = [Activator]::CreateInstance([Drawing.Imaging.PropertyItem], $true)
        $tag.Id = 0x0112; $tag.Type = 3; $tag.Len = 2; $tag.Value = [BitConverter]::GetBytes([uint16]$orientation)
        $bitmap.SetPropertyItem($tag)
    }
    $format = if ($path -like '*.png') { [Drawing.Imaging.ImageFormat]::Png } else { [Drawing.Imaging.ImageFormat]::Jpeg }
    $bitmap.Save($path, $format)
    $bitmap.Dispose()
}

# Width, height, format and the colours of the quarters, such as "1920x1080 Jpeg Red Lime Blue White".
function Get-Look([string]$path) {
    if (-not (Test-Path -LiteralPath $path)) { return 'no file' }
    $b = New-Object Drawing.Bitmap $path
    try {
        $format = if ($b.RawFormat.Guid -eq [Drawing.Imaging.ImageFormat]::Jpeg.Guid) { 'Jpeg' } else { 'other' }
        $look = "$($b.Width)x$($b.Height) $format"
        foreach ($at in @(0.25, 0.25), @(0.75, 0.25), @(0.25, 0.75), @(0.75, 0.75)) {
            $c = $b.GetPixel([int]($b.Width * $at[0]), [int]($b.Height * $at[1]))
            $look += switch ("$([int]($c.R -gt 128))$([int]($c.G -gt 128))$([int]($c.B -gt 128))") {
                '100' { ' Red' } '010' { ' Lime' } '001' { ' Blue' } '111' { ' White' } '000' { ' Black' } default { " $_" }
            }
        }
        $look
    } finally { $b.Dispose() }
}

# Runs fireframe.ps1 in a process of its own. $fake: the settings of the fake adb, without "FAKE_".
function Invoke-Script([string[]]$arguments, [hashtable]$fake = @{}) {
    $tv = Join-Path $work ('tv-' + [Guid]::NewGuid().ToString('N'))
    $temp = Join-Path $tv 'temp folder'
    New-Item -ItemType Directory $temp | Out-Null
    $names = 'ADB', 'CONNECT', 'FAIL', 'STATES', 'PACKAGES', 'START'
    foreach ($n in $names) { [Environment]::SetEnvironmentVariable("FAKE_$n", $fake[$n]) }
    $env:FAKE_ADB = $tv
    $oldTemp = $env:TEMP, $env:TMP
    $env:TEMP = $temp; $env:TMP = $temp
    $ErrorActionPreference = 'Continue'
    try {
        $out = & $shell -NoProfile -ExecutionPolicy Bypass -File $script @arguments 2>&1 | ForEach-Object { "$_" }
        $code = $LASTEXITCODE
    } finally { $env:TEMP, $env:TMP = $oldTemp }
    $lines = @()
    if (Test-Path "$tv\calls.txt") { $lines = @(Get-Content "$tv\calls.txt" -Encoding UTF8) }
    [pscustomobject]@{
        Code = $code; Out = $out -join "`n"; Tv = $tv
        Calls = @($lines | ForEach-Object { $_.Split("`t")[1] })
        Times = @($lines | ForEach-Object { [long]$_.Split("`t")[0] })
        # PowerShell itself leaves files named __PSScriptPolicyTest_... or a StartupProfileData folder there
        Left = @(Get-ChildItem $temp -Recurse -File | Where-Object { $_.Extension -in '.jpg', '.png' })
    }
}

function Invoke-Wallpaper([string[]]$arguments, [hashtable]$fake = @{}) { Invoke-Script (@('wallpaper') + $arguments) $fake }

function Find-Call($run, [string]$text) {
    for ($i = 0; $i -lt $run.Calls.Count; $i++) { if ($run.Calls[$i].Contains($text)) { return $i } }
    -1
}

function Test-Wallpaper {
    $ip = '192.0.2.7'

    # One photo
    $photo = Join-Path $work 'beach.jpg'
    New-Photo $photo 4000 3000
    $before = (Get-FileHash -LiteralPath $photo).Hash
    $r = Invoke-Wallpaper $ip, $photo
    Check 'one photo: exit code 0' ($r.Code -eq 0) $r.Out
    Check 'one photo: connects with the port added' ($r.Calls[0] -eq 'connect 192.0.2.7:5555') $r.Calls[0]
    Check 'one photo: every other call names the TV' (@($r.Calls | Select-Object -Skip 1 | Where-Object { -not $_.StartsWith('-s 192.0.2.7:5555 ') }).Count -eq 0) ($r.Calls -join ' | ')
    $last = @($r.Calls | Select-Object -Last 4 | ForEach-Object { $_ -replace 'push .* /', 'push FILE /' }) -join "`n"
    $want = "-s 192.0.2.7:5555 push FILE $photoOnTv", "-s 192.0.2.7:5555 shell chmod 644 $photoOnTv",
        "$start --es from $photoOnTv --es wallpaper custom", "-s 192.0.2.7:5555 shell rm -f $photoOnTv" -join "`n"
    Check 'one photo: pushes, starts the app and cleans up, in this order' ($last -eq $want) $last
    Check 'one photo: covers 1920x1080' ((Get-Look "$($r.Tv)\fireframe-wallpaper.jpg") -eq '1920x1440 Jpeg Red Lime Blue White') (Get-Look "$($r.Tv)\fireframe-wallpaper.jpg")
    Check 'one photo: gives the app time to copy it' (($r.Times[-1] - $r.Times[-2]) -ge 2e7) $null
    Check 'one photo: the original is the same' ((Get-FileHash -LiteralPath $photo).Hash -eq $before) $null
    Check 'one photo: nothing left on the computer' ($r.Left.Count -eq 0) "$($r.Left)"
    Check 'one photo: says what to do if it does not show' ($r.Out -match 'Wallpaper source' -and $r.Out -match '-ShowMyPhotos') $r.Out

    # Sizes: never enlarged, always covering the screen
    foreach ($c in @(800, 600, '800x600'), @(1920, 1080, '1920x1080'), @(6000, 2000, '3240x1080'), @(3000, 6000, '1920x3840'), @(4000, 900, '4000x900')) {
        $p = Join-Path $work 'size.png'
        New-Photo $p $c[0] $c[1]
        $r = Invoke-Wallpaper $ip, $p
        $look = Get-Look "$($r.Tv)\fireframe-wallpaper.jpg"
        Check "size $($c[0])x$($c[1])" ($look -eq "$($c[2]) Jpeg Red Lime Blue White") $look
    }

    # EXIF orientation. The tag says where the first row and the first column of the stored picture belong:
    # 6, the usual one for upright phone photos, has the first row on the right and the first column at the top.
    $sides = 'top left', 'top right', 'bottom right', 'bottom left', 'left top', 'right top', 'right bottom', 'left bottom'
    for ($o = 1; $o -le 8; $o++) {
        $row, $column = $sides[$o - 1].Split(' ')
        $opposite = @{ top = 'bottom'; bottom = 'top'; left = 'right'; right = 'left' }
        $colours = @{ 'top left' = 'Red'; 'top right' = 'Lime'; 'bottom left' = 'Blue'; 'bottom right' = 'White' }
        $quarters = foreach ($a in $row, $opposite[$row]) {
            foreach ($b in $column, $opposite[$column]) { if ($colours["$a $b"]) { $colours["$a $b"] } else { $colours["$b $a"] } }
        }
        $p = Join-Path $work 'turned.jpg'
        if ($o -le 4) { New-Photo $p 1600 1200 $o $quarters } else { New-Photo $p 1200 1600 $o $quarters }
        $r = Invoke-Wallpaper $ip, $p
        $look = Get-Look "$($r.Tv)\fireframe-wallpaper.jpg"
        Check "EXIF orientation $o" ($look -eq '1600x1200 Jpeg Red Lime Blue White') $look
    }

    # A folder: by name, only pictures, a broken one left out. The names have spaces, brackets and Cyrillic letters.
    $cyrillic = -join [char[]](0x0424, 0x043E, 0x0442, 0x043E)
    $folder = Join-Path $work "My [best] $cyrillic"
    New-Item -ItemType Directory $folder | Out-Null
    New-Photo (Join-Path $folder 'b [2].PNG') 640 480 0 @('Lime', 'Lime', 'Lime', 'Lime')
    New-Photo (Join-Path $folder "c $cyrillic.jpeg") 640 480 0 @('Blue', 'Blue', 'Blue', 'Blue')
    New-Photo (Join-Path $folder 'a.jpg') 640 480 0 @('Red', 'Red', 'Red', 'Red')
    [IO.File]::WriteAllText((Join-Path $folder 'aa-broken.jpg'), 'not a picture')
    [IO.File]::WriteAllText((Join-Path $folder 'notes.txt'), 'not a picture')
    $r = Invoke-Wallpaper $ip, $folder, '-Slideshow', '15'
    Check 'folder: exit code 0' ($r.Code -eq 0) $r.Out
    $last = @($r.Calls | Select-Object -Last 8 | ForEach-Object { $_ -replace 'push .* /', 'push FILE /' -replace '^-s \S+ ', '' }) -join "`n"
    $want = "shell rm -rf $folderOnTv", "shell mkdir -p $folderOnTv", "push FILE $folderOnTv/photo001.jpg", "push FILE $folderOnTv/photo002.jpg",
        "push FILE $folderOnTv/photo003.jpg", "shell chmod -R a+rX $folderOnTv", "$($start -replace '^-s \S+ ', '') --es fromdir $folderOnTv --es slide 15", "shell rm -rf $folderOnTv" -join "`n"
    Check 'folder: the calls' ($last -eq $want) $last
    $looks = (1..3 | ForEach-Object { (Get-Look "$($r.Tv)\photo00$_.jpg").Split(' ')[2] }) -join ' '
    Check 'folder: in the order of the names' ($looks -eq 'Red Lime Blue') $looks
    Check 'folder: names the broken one' ($r.Out -match 'aa-broken\.jpg') $r.Out
    Check 'folder: says how many' ($r.Out -match '3 photos') $r.Out
    Check 'folder: nothing left on the computer' ($r.Left.Count -eq 0) "$($r.Left)"

    # A photo with such a name, too
    $r = Invoke-Wallpaper $ip, (Join-Path $folder 'b [2].PNG')
    Check 'special name: sent' ($r.Code -eq 0 -and (Get-Look "$($r.Tv)\fireframe-wallpaper.jpg") -eq '640x480 Jpeg Lime Lime Lime Lime') $r.Out

    # More photos get more time
    $many = Join-Path $work 'many'
    New-Item -ItemType Directory $many | Out-Null
    1..12 | ForEach-Object { New-Photo (Join-Path $many "$_.jpg") 64 48 }
    $r = Invoke-Wallpaper $ip, $many
    Check 'many photos: more time to copy them' ($r.Code -eq 0 -and ($r.Times[-1] - $r.Times[-2]) -ge 4.5e7) $r.Out

    # -ShowMyPhotos changes the source, and only then
    $r = Invoke-Wallpaper $ip, $photo, '-ShowMyPhotos', '-Slideshow', '0'
    $i = Find-Call $r 'am start'
    Check '-ShowMyPhotos: sets the source' ($r.Code -eq 0 -and $r.Calls[$i] -eq "$start --es from $photoOnTv --es wallpaper custom --es slide 0 --es set bg_source=all") $r.Calls[$i]
    Check '-ShowMyPhotos: says so' ($r.Out -match 'Wallpaper source is now All') $r.Out

    # Wrong input is found before the TV is touched
    $none = Join-Path $work 'none'
    New-Item -ItemType Directory $none | Out-Null
    [IO.File]::WriteAllText((Join-Path $none 'notes.txt'), 'x')
    foreach ($c in @(
            @('no photos in the folder', @($ip, $none), 'No \.jpg'),
            @('no such path', @($ip, (Join-Path $work 'missing.jpg')), 'not found'),
            @('a bad interval', @($ip, $photo, '-Slideshow', '7'), '0, 1, 5, 15, 60'),
            @('another kind of file', @($ip, (Join-Path $none 'notes.txt')), 'isn''t a \.jpg'),
            @('no TV given', @(), 'Usage'),
            @('no photo given', @($ip), 'Usage'),
            @('an unknown option', @($ip, $photo, '--shuffle'), 'Unknown: --shuffle'))) {
        $r = Invoke-Wallpaper $c[1]
        Check "$($c[0]): stops before adb" ($r.Code -eq 1 -and $r.Calls.Count -eq 0 -and $r.Out -match $c[2]) "$($r.Code) $($r.Out) $($r.Calls)"
    }

    # The other commands of fireframe.sh, with the options they have there
    foreach ($c in @('setup', $ip), @('install', $ip), @('debloat', $ip, '--also', 'alexa,primevideo', '--dry-run'), @('weather', $ip, 'Berlin'),
        @('undo', $ip, '--uninstall'), @('memory', $ip), @('restart', $ip), @('install')) {
        $r = Invoke-Script $c
        Check "$($c -join ' '): not implemented yet" ($r.Code -eq 1 -and $r.Calls.Count -eq 0 -and $r.Out -match 'Not implemented yet' -and $r.Out -notmatch 'Usage') "$($r.Code) $($r.Out)"
    }
    foreach ($c in @(), @('walpaper'), @($ip, $photo)) {
        $r = Invoke-Script $c
        Check "'$($c -join ' ')': shows the usage" ($r.Code -eq 1 -and $r.Calls.Count -eq 0 -and $r.Out -match 'Usage' -and $r.Out -notmatch 'implemented') "$($r.Code) $($r.Out)"
    }

    # A port, or the name of an emulator, stays
    $r = Invoke-Wallpaper '192.0.2.7:5556', $photo
    Check 'a port stays' ($r.Calls[0] -eq 'connect 192.0.2.7:5556') $r.Calls[0]
    $r = Invoke-Wallpaper 'emulator-5554', $photo
    Check 'an emulator gets no port' ((Find-Call $r '-s emulator-5554 push') -ge 0) ($r.Calls -join ' | ')

    # The TV asks first
    $r = Invoke-Wallpaper @($ip, $photo) @{ STATES = 'unauthorized unauthorized device' }
    Check 'waits for "Always allow"' ($r.Code -eq 0 -and $r.Out -match 'Always allow') $r.Out

    # An address where nothing answers: gives up in about 90 seconds, however long adb takes for one attempt
    $watch = [Diagnostics.Stopwatch]::StartNew()
    $r = Invoke-Wallpaper @($ip, $photo) @{ STATES = 'offline'; CONNECT = '20' }
    Check 'nothing answers: gives up in time' ($r.Code -eq 1 -and $r.Out -match "Couldn't connect" -and $watch.Elapsed.TotalSeconds -lt 125) "$($watch.Elapsed.TotalSeconds) s $($r.Out)"

    # Failures: exit code 1, no word of success, and nothing left behind
    foreach ($c in @(
            @('FireFrame is missing', $photo, @{ PACKAGES = 'package:ua.ukrsofttech.fireframe.other' }, 'not installed', ''),
            @('push fails', $photo, @{ FAIL = ' push ' }, 'fake failure', "rm -f $photoOnTv"),
            @('push fails for a folder', $folder, @{ FAIL = 'photo002.jpg' }, 'fake failure', "rm -rf $folderOnTv"),
            @('chmod fails', $photo, @{ FAIL = 'chmod' }, 'fake failure', "rm -f $photoOnTv"),
            @('am start fails', $photo, @{ FAIL = 'am start' }, 'fake failure', "rm -f $photoOnTv"),
            @('am start prints an error', $photo, @{ START = 'Error: Activity class does not exist.' }, 'Activity class', "rm -f $photoOnTv"),
            @('only a broken photo', (Join-Path $folder 'aa-broken.jpg'), @{}, 'could be read', ''))) {
        $r = Invoke-Wallpaper @($ip, $c[1]) $c[2]
        Check "$($c[0]): fails" ($r.Code -eq 1 -and $r.Out -match $c[3] -and $r.Out -notmatch '\bset\b') "$($r.Code) $($r.Out)"
        Check "$($c[0]): nothing left on the computer" ($r.Left.Count -eq 0) "$($r.Left)"
        if ($c[4]) { Check "$($c[0]): cleans up on the TV" ($r.Calls[-1].EndsWith("shell $($c[4])")) $r.Calls[-1] }
        else { Check "$($c[0]): sends nothing" ((Find-Call $r ' push ') -lt 0 -and (Find-Call $r 'rm -') -lt 0) ($r.Calls -join ' | ') }
    }

    # Where adb is: not on PATH, but in the Android SDK. Then nowhere.
    $oldPath = $env:PATH; $oldLocal = $env:LOCALAPPDATA
    try {
        $env:PATH = "$env:SystemRoot\System32"
        $env:LOCALAPPDATA = Join-Path $work 'local'
        $sdk = "$env:LOCALAPPDATA\Android\Sdk\platform-tools"
        New-Item -ItemType Directory $sdk -Force | Out-Null
        Copy-Item "$work\bin\adb.exe" $sdk
        $r = Invoke-Wallpaper $ip, $photo
        Check 'adb in the Android SDK' ($r.Code -eq 0 -and $r.Calls.Count -gt 0) $r.Out
        Remove-Item "$sdk\adb.exe"
        $r = Invoke-Wallpaper $ip, $photo
        Check 'no adb: says so' ($r.Code -eq 1 -and $r.Out -match 'adb was not found') $r.Out
    } finally { $env:PATH = $oldPath; $env:LOCALAPPDATA = $oldLocal }

    Remove-Item -LiteralPath $folder, $many, $none, "$work\local" -Recurse -Force
}

New-Item -ItemType Directory "$work\bin" -Force | Out-Null
$oldPath = $env:PATH
try {
    # Only Windows PowerShell can compile a program. It is part of Windows.
    powershell -NoProfile -Command "Add-Type -Path '$PSScriptRoot\FakeAdb.cs' -OutputAssembly '$work\bin\adb.exe' -OutputType ConsoleApplication"
    if (-not (Test-Path "$work\bin\adb.exe")) { throw 'The fake adb could not be compiled.' }

    $shellName = 'files'
    $java = [IO.File]::ReadAllText("$root\app\src\com\fireframe\home\SettingsPages.java")
    $inApp = ([regex]::Match($java, 'SLIDE_VALUES = \{([^}]*)\}').Groups[1].Value -replace '"', '')
    $text = if (Test-Path $script) { [IO.File]::ReadAllText($script) } else { '' }
    Check 'the intervals are those of the app' ($inApp -and $text.Contains("'$($inApp -replace ', ', "', '")'")) $inApp
    Check 'fireframe.ps1 is ASCII only' ($text -and $text -notmatch '[^\x00-\x7F]') $null

    foreach ($shellName in 'powershell', 'pwsh') {
        $found = Get-Command $shellName -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
        if (-not $found) { Write-Host "NOT CHECKED: $shellName isn't installed."; continue }
        $shell = $found.Source
        $env:PATH = "$work\bin;$oldPath"
        Write-Host "Checking with $(& $shell -NoProfile -Command '$PSVersionTable.PSVersion.ToString()')..."
        Test-Wallpaper
    }
} finally {
    $env:PATH = $oldPath
    Remove-Item -LiteralPath $work -Recurse -Force -ErrorAction SilentlyContinue
}
if ($script:failed) { Write-Host "$script:failed of $script:checks checks failed."; exit 1 }
Write-Host "All $script:checks checks passed."
