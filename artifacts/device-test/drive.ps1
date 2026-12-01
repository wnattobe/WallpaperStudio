param(
  [int[]]$Taps = @(),
  [string]$Text = "",
  [string]$Name = "step",
  [switch]$NoLaunch
)

$serial = "RF8T31E6J1J"
$adb = { param($args) & adb -s $serial @args }

if (-not $NoLaunch) {
  & adb -s $serial shell am start -n com.wallpaperstudio.app/.MainActivity | Out-Null
  Start-Sleep -Milliseconds 1200
}

for ($i = 0; $i -lt $Taps.Count; $i += 2) {
  $x = $Taps[$i]
  $y = $Taps[$i + 1]
  & adb -s $serial shell input tap $x $y
  Start-Sleep -Milliseconds 500
}

if ($Text -ne "") {
  & adb -s $serial shell input text $Text
  Start-Sleep -Milliseconds 500
}

& adb -s $serial shell rm -f /sdcard/ws_ui.xml | Out-Null
& adb -s $serial shell uiautomator dump /sdcard/ws_ui.xml | Out-Null
& adb -s $serial pull /sdcard/ws_ui.xml "artifacts\device-test\ui_$Name.xml" | Out-Null
[xml]$doc = [System.IO.File]::ReadAllText("artifacts\device-test\ui_$Name.xml", [System.Text.Encoding]::UTF8)
"TEXTS[$Name]: " + (($doc.SelectNodes("//node[@text!='']") | ForEach-Object { $_.text }) -join ' | ')

& adb -s $serial shell screencap -p /sdcard/ws_shot.png | Out-Null
& adb -s $serial pull /sdcard/ws_shot.png "artifacts\device-test\screenshots\$Name.png" | Out-Null
