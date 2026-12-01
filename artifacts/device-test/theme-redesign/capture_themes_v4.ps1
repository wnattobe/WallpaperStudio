$ErrorActionPreference = 'Stop'
$serial = 'RF8T31E6J1J'
$out = Join-Path $PSScriptRoot 'shots'
New-Item -ItemType Directory -Force -Path $out | Out-Null

function Invoke-Adb([string[]]$adbArgs) { & adb -s $serial @adbArgs | Out-Null }

function DumpUi {
    & adb -s $serial shell uiautomator dump /sdcard/ws_ui.xml | Out-Null
    & adb -s $serial pull /sdcard/ws_ui.xml (Join-Path $PSScriptRoot 'ui_current.xml') | Out-Null
    $doc = New-Object System.Xml.XmlDocument
    $doc.Load((Join-Path $PSScriptRoot 'ui_current.xml'))
    return $doc
}

function Get-Bounds([string]$b) {
    if ($b -notmatch '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') { return $null }
    return @{ x1=[int]$Matches[1]; y1=[int]$Matches[2]; x2=[int]$Matches[3]; y2=[int]$Matches[4] }
}

function Find-Node([string]$text) {
    for ($try = 0; $try -lt 12; $try++) {
        $doc = DumpUi
        $nodes = $doc.SelectNodes("//node[@text='$text']")
        if ($nodes.Count -gt 0) { return $nodes[0] }
        # Scroll the dialog list: pick the tallest scrollable container.
        $scrollNode = $null
        $bestHeight = 0
        foreach ($n in $doc.SelectNodes("//node[@scrollable='true']")) {
            $bb = Get-Bounds $n.GetAttribute('bounds')
            if ($null -eq $bb) { continue }
            $h = $bb.y2 - $bb.y1
            if ($h -gt $bestHeight) { $bestHeight = $h; $scrollNode = $bb }
        }
        if ($null -ne $scrollNode -and $bestHeight -gt 200) {
            $sx = [int](($scrollNode.x1 + $scrollNode.x2) / 2)
            $fromY = [int]($scrollNode.y2 - 60)
            $toY = [int]($scrollNode.y1 + 60)
            Invoke-Adb @('shell', "input swipe $sx $fromY $sx $toY 260")
        } else {
            Invoke-Adb @('shell', 'input swipe 540 1600 540 700 260')
        }
        Start-Sleep -Milliseconds 300
    }
    throw "UI node not found after scrolling: $text"
}

function TapText([string]$text) {
    $node = Find-Node $text
    $b = Get-Bounds $node.GetAttribute('bounds')
    if ($null -eq $b) { throw "Bad bounds for $text" }
    $x = [int](($b.x1 + $b.x2) / 2)
    $y = [int](($b.y1 + $b.y2) / 2)
    Invoke-Adb @('shell', "input tap $x $y")
    Start-Sleep -Milliseconds 500
}

function Shot([string]$name) {
    Invoke-Adb @('shell', 'screencap -p /sdcard/ws_theme_shot.png')
    & adb -s $serial pull /sdcard/ws_theme_shot.png (Join-Path $out "$name.png") | Out-Null
}

function OpenRoute([string]$route) {
    Invoke-Adb @('shell', 'am force-stop com.wallpaperstudio.app')
    Start-Sleep -Milliseconds 350
    Invoke-Adb @('shell', "am start -n com.wallpaperstudio.app/.MainActivity --es qa_route $route")
    Start-Sleep -Milliseconds 1800
}

# Stay on the unlocked app; only a wake + swipe gesture, no security changes.
$focus = & adb -s $serial shell dumpsys window | Select-String 'Bouncer'
if ($focus) {
    Invoke-Adb @('shell', 'input keyevent KEYCODE_WAKEUP')
    Start-Sleep -Milliseconds 500
    Invoke-Adb @('shell', 'input swipe 540 2000 540 600 350')
    Start-Sleep -Seconds 1
}

$themes = @(
    @{ slug='01-midnight-violet';   label='Midnight Violet' },
    @{ slug='02-amoled-pure-black'; label='Pure AMOLED Black' },
    @{ slug='03-ocean-blue';        label='Ocean Blue' },
    @{ slug='04-emerald-forest';    label='Emerald Forest' },
    @{ slug='05-sunset-amber';      label='Sunset Amber' },
    @{ slug='06-light-gallery';     label='Light Gallery' },
    @{ slug='07-neon-cyber';        label='Neon Cyber' }
)
$routes = @('home','explore','museum','live','daily-wallpaper','favorites','profile')

foreach ($theme in $themes) {
    $slug = $theme.slug
    $label = $theme.label

    OpenRoute 'profile'
    TapText 'Tema'
    Shot "${slug}_00_selector"
    TapText $label
    TapText 'Uygula'
    Start-Sleep -Milliseconds 700
    Shot "${slug}_01_profile"

    # Verify the applied theme is visible in the profile subtitle.
    $doc = DumpUi
    $subtitle = $doc.SelectNodes("//node[contains(@text, '7 tema')]")
    if ($subtitle.Count -eq 0) { throw "Theme subtitle missing for $label" }
    if (-not $subtitle[0].GetAttribute('text').StartsWith($label)) {
        throw "Applied theme mismatch: expected $label, got $($subtitle[0].GetAttribute('text'))"
    }

    foreach ($route in $routes) {
        if ($route -eq 'profile') { continue }
        OpenRoute $route
        Shot "${slug}_$($route.Replace('-','_'))"
    }

    # Persistence: close and reopen normally, then verify the profile subtitle.
    OpenRoute 'profile'
    Shot "${slug}_08_persisted"
    $doc = DumpUi
    $persisted = $doc.SelectNodes("//node[contains(@text, '7 tema')]")
    if ($persisted.Count -eq 0 -or -not $persisted[0].GetAttribute('text').StartsWith($label)) {
        throw "Theme did not persist after restart: $label"
    }
    Write-Host "captured+verified $slug"
}
Write-Host "DONE: $out"

