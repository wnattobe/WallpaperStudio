$ErrorActionPreference = 'Stop'
$serial = 'RF8T31E6J1J'
$out = Join-Path $PSScriptRoot 'shots'
New-Item -ItemType Directory -Force -Path $out | Out-Null

function Shot([string]$name) {
    & adb -s $serial shell screencap -p /sdcard/ws_theme_shot.png | Out-Null
    & adb -s $serial pull /sdcard/ws_theme_shot.png (Join-Path $out "$name.png") | Out-Null
}

function OpenRoute([string]$route) {
    & adb -s $serial shell am force-stop com.wallpaperstudio.app | Out-Null
    & adb -s $serial shell am start -n com.wallpaperstudio.app/.MainActivity --es qa_route $route | Out-Null
    Start-Sleep -Milliseconds 1800
}

$themes = @(
    @{ slug='01-midnight-violet'; y=700 },
    @{ slug='02-amoled-pure-black'; y=842 },
    @{ slug='03-ocean-blue'; y=985 },
    @{ slug='04-emerald-forest'; y=1128 },
    @{ slug='05-sunset-amber'; y=1270 },
    @{ slug='06-light-gallery'; y=1414 },
    @{ slug='07-neon-cyber'; y=1557 }
)

$routes = @('home','explore','museum','live','daily-wallpaper','favorites','profile')

foreach ($theme in $themes) {
    $slug = $theme.slug
    OpenRoute 'profile'
    # Profile -> Tema
    & adb -s $serial shell input tap 300 1690 | Out-Null
    Start-Sleep -Milliseconds 500
    Shot "${slug}_00_selector"
    # Choose the theme row
    & adb -s $serial shell input tap 500 $theme.y | Out-Null
    Start-Sleep -Milliseconds 900
    Shot "${slug}_01_profile"

    foreach ($route in $routes) {
        if ($route -eq 'profile') { continue }
        OpenRoute $route
        Shot "${slug}_$($route.Replace('-','_'))"
    }

    # Persistence check: close and reopen normally, then return to Profile.
    OpenRoute 'profile'
    Shot "${slug}_08_persisted"
    Write-Host "captured $slug"
}
Write-Host "DONE: $out"
