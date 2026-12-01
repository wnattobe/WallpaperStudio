param(
  [int[]]$Taps = @(),
  [string]$Text = "",
  [string]$Expect = "",
  [string]$Name = "step",
  [int]$Retries = 6,
  [switch]$NoLaunch
)

$serial = "RF8T31E6J1J"
$ok = $false
for ($attempt = 1; $attempt -le $Retries -and -not $ok; $attempt++) {
  if (-not $NoLaunch) {
    & adb -s $serial shell am start -n com.wallpaperstudio.app/.MainActivity | Out-Null
    Start-Sleep -Milliseconds 900
  }
  for ($i = 0; $i -lt $Taps.Count; $i += 2) {
    & adb -s $serial shell input tap $Taps[$i] $Taps[$i + 1]
    Start-Sleep -Milliseconds 300
  }
  if ($Text -ne "") {
    & adb -s $serial shell input text $Text
    Start-Sleep -Milliseconds 300
  }
  & adb -s $serial shell rm -f /sdcard/ws_ui.xml | Out-Null
  & adb -s $serial shell uiautomator dump /sdcard/ws_ui.xml | Out-Null
  & adb -s $serial pull /sdcard/ws_ui.xml "artifacts\device-test\ui_$Name.xml" | Out-Null
  [xml]$doc = [System.IO.File]::ReadAllText("artifacts\device-test\ui_$Name.xml", [System.Text.Encoding]::UTF8)
  $all = (($doc.SelectNodes("//node[@text!='']") | ForEach-Object { $_.text }) -join ' | ')
  if ($Expect -eq "" -or $all -like "*$Expect*") { $ok = $true }
  else { Start-Sleep -Milliseconds 500 }
}
"ATTEMPT=$attempt OK=$ok"
"TEXTS[$Name]: $all"
& adb -s $serial shell screencap -p /sdcard/ws_shot.png | Out-Null
& adb -s $serial pull /sdcard/ws_shot.png "artifacts\device-test\screenshots\$Name.png" | Out-Null
