# Prints what is playing on this PC, once a second, for Blossom's media player.
# Reads Windows' media controls (the same source as the volume flyout), which
# every player reports to: Spotify, SoundCloud, a YouTube video in the browser.
# One line per second: "none", or
# np<TAB>status<TAB>title<TAB>artist<TAB>positionMs<TAB>durationMs<TAB>positionUpdatedAtMs<TAB>app<TAB>cover
# "cover" is a name that changes with the picture; the picture itself is
# cover.png in the folder -Out. Empty: there is none.
# The launcher passes its own process id: the script ends as soon as that is
# gone, even after a crash, instead of running on in the background.
# With -Action PLAY_PAUSE, NEXT or PREVIOUS it does that once and ends.
param([int]$OwnerPid = 0, [string]$Out = '', [string]$Action = '')
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding $false
Add-Type -AssemblyName System.Runtime.WindowsRuntime, System.Drawing
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'
})[0]
function Await($op, [Type]$type) {
    $task = $asTask.MakeGenericMethod($type).Invoke($null, @($op))
    if (-not $task.Wait(4000)) { throw 'no answer' }
    $task.Result
}
$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
$null = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]
# PowerShell cannot pick this overload by itself for a Windows Runtime object.
$null = [Windows.Storage.Streams.IInputStream, Windows.Storage.Streams, ContentType = WindowsRuntime]
$asStream = [System.IO.WindowsRuntimeStreamExtensions].GetMethod('AsStreamForRead', [Type[]]@([Windows.Storage.Streams.IInputStream]))
$manager = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])

# Of several players the one that is heard: a playing one before a paused one,
# and among those the one Windows' own media keys go to.
function Select-Session {
    $all = @($manager.GetSessions())
    $playing = @($all | Where-Object { "$($_.GetPlaybackInfo().PlaybackStatus)" -eq 'Playing' })
    if ($playing.Count) { $all = $playing }
    $first = $manager.GetCurrentSession()
    foreach ($s in $all) { if ($first -and $s.SourceAppUserModelId -eq $first.SourceAppUserModelId) { return $s } }
    if ($all.Count) { return $all[0] }
}

if ($Action) {
    $s = Select-Session
    if ($s) {
        $op = switch ($Action) { 'PLAY_PAUSE' { $s.TryTogglePlayPauseAsync() } 'NEXT' { $s.TrySkipNextAsync() } 'PREVIOUS' { $s.TrySkipPreviousAsync() } }
        $null = Await $op ([bool])
    }
    exit
}

# The cover or video preview, cut to a square of 96 pixels.
function Save-Cover($reference) {
    $stream = $null; $picture = $null; $square = $null; $g = $null
    try {
        $random = Await ($reference.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])
        $stream = $asStream.Invoke($null, @($random))
        $picture = [System.Drawing.Image]::FromStream($stream)
        $side = [Math]::Min($picture.Width, $picture.Height)
        $square = New-Object System.Drawing.Bitmap 96, 96
        $g = [System.Drawing.Graphics]::FromImage($square)
        $g.InterpolationMode = 'HighQualityBicubic'
        $g.PixelOffsetMode = 'HighQuality'
        $from = New-Object System.Drawing.Rectangle ([int](($picture.Width - $side) / 2)), ([int](($picture.Height - $side) / 2)), $side, $side
        $g.DrawImage($picture, (New-Object System.Drawing.Rectangle 0, 0, 96, 96), $from, 'Pixel')
        $square.Save((Join-Path $Out 'cover.png'), [System.Drawing.Imaging.ImageFormat]::Png)
        return "$([DateTime]::UtcNow.Ticks)"
    } catch {
        return ''
    } finally {
        foreach ($d in $g, $square, $picture, $stream) { if ($d) { $d.Dispose() } }
    }
}

$song = ''; $cover = ''; $tries = 0
while ($true) {
    if ($OwnerPid -gt 0 -and -not (Get-Process -Id $OwnerPid -ErrorAction SilentlyContinue)) { exit }
    try {
        $session = Select-Session
        if ($null -eq $session) {
            [Console]::Out.WriteLine('none')
        } else {
            $props = Await ($session.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
            $timeline = $session.GetTimelineProperties()
            $status = $session.GetPlaybackInfo().PlaybackStatus
            $title = ($props.Title -replace '\s', ' ')
            $artist = ($props.Artist -replace '\s', ' ')
            $app = ($session.SourceAppUserModelId -replace '\s', ' ')
            if ("$app $title $artist" -ne $song) { $song = "$app $title $artist"; $cover = ''; $tries = 0 }
            # Players hand the picture in a moment after the title.
            if (-not $cover -and $props.Thumbnail -and $tries -lt 5) { $tries++; $cover = Save-Cover $props.Thumbnail }
            $pos = [long]($timeline.Position - $timeline.StartTime).TotalMilliseconds
            $dur = [long]($timeline.EndTime - $timeline.StartTime).TotalMilliseconds
            $at = $timeline.LastUpdatedTime.ToUnixTimeMilliseconds()
            [Console]::Out.WriteLine("np`t$status`t$title`t$artist`t$pos`t$dur`t$at`t$app`t$cover")
        }
    } catch {
        [Console]::Out.WriteLine('none')
    }
    [Console]::Out.Flush()
    Start-Sleep -Milliseconds 1000
}
