# Yoru media bridge: reads the Windows media session (Spotify, browsers, any player) and runs control commands.
# args: <command file> <cover file> <game process id> (the script ends by itself when the game is gone)
$ErrorActionPreference = 'SilentlyContinue'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$asTask = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' } | Select-Object -First 1
function Await($op, [Type]$t) { $task = $asTask.MakeGenericMethod($t).Invoke($null, @($op)); $task.Wait(-1) | Out-Null; $task.Result }
$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
$null = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]
$mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
$cmdFile = $args[0]; $cover = $args[1]; $game = [int]$args[2]; $last = ''
while ($true) {
	if (-not (Get-Process -Id $game -ErrorAction SilentlyContinue)) { exit }
	$s = $mgr.GetCurrentSession()
	if (Test-Path $cmdFile) {
		$c = (Get-Content $cmdFile -Raw).Trim(); Remove-Item $cmdFile
		switch ($c) {
			'play' { if ($s) { $null = Await ($s.TryTogglePlayPauseAsync()) ([bool]) } }
			'next' { if ($s) { $null = Await ($s.TrySkipNextAsync()) ([bool]) } }
			'prev' { if ($s) { $null = Await ($s.TrySkipPreviousAsync()) ([bool]) } }
			'volup' { (New-Object -ComObject WScript.Shell).SendKeys([char]175) }
			'voldown' { (New-Object -ComObject WScript.Shell).SendKeys([char]174) }
		}
	}
	if ($s) {
		$p = Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
		$t = $s.GetTimelineProperties(); $st = $s.GetPlaybackInfo().PlaybackStatus
		$key = "$($p.Title)|$($p.Artist)"; $nc = 0
		if ($key -ne $last) {
			$last = $key
			if ($p.Thumbnail) {
				$r = Await ($p.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])
				$in = [System.IO.WindowsRuntimeStreamExtensions]::AsStreamForRead($r); $fs = [System.IO.File]::Create($cover); $in.CopyTo($fs); $fs.Close(); $in.Close(); $nc = 1
			}
		}
		$upd = ([DateTimeOffset]$t.LastUpdatedTime).ToUnixTimeMilliseconds()
		$clean = { param($v) ("$v" -replace "[`t`r`n]", ' ') }
		"$st`t$(& $clean $p.Title)`t$(& $clean $p.Artist)`t$(& $clean $p.AlbumTitle)`t$([long]$t.Position.TotalMilliseconds)`t$([long]$t.EndTime.TotalMilliseconds)`t$upd`t$nc"
	} else { 'None' }
	[Console]::Out.Flush()
	Start-Sleep -Milliseconds 500
}
