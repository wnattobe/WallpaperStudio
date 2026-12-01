import os, re, subprocess, time, xml.etree.ElementTree as ET

SER = 'R5CT90ERNCD'
OUT = os.path.join(os.path.dirname(__file__), 's22')
os.makedirs(OUT, exist_ok=True)

THEMES = [
    ('01_midnight_violet', 'Midnight Violet'),
    ('02_pure_amoled_black', 'Pure AMOLED Black'),
    ('03_ocean_blue', 'Ocean Blue'),
    ('04_emerald_forest', 'Emerald Forest'),
    ('05_sunset_amber', 'Sunset Amber'),
    ('06_light_gallery', 'Light Gallery'),
    ('07_neon_cyberpunk', 'Neon Cyberpunk'),
    ('08_retro_terminal', 'Retro Terminal'),
    ('09_violet_hacker', 'Violet Hacker'),
    ('10_cyber_industrial', 'Cyber Industrial'),
]
ROUTES = ['home', 'explore', 'museum', 'daily-wallpaper', 'live', 'favorites', 'profile']


def adb(args, capture=False):
    return subprocess.run(
        ['adb', '-s', SER] + args,
        stdout=subprocess.PIPE if capture else subprocess.DEVNULL,
        stderr=subprocess.DEVNULL
    ).stdout


def dump_nodes():
    adb(['shell', 'uiautomator', 'dump', '/sdcard/ws_ui.xml'])
    data = adb(['exec-out', 'cat', '/sdcard/ws_ui.xml'], capture=True)
    try:
        return list(ET.fromstring(data).iter('node'))
    except Exception:
        return []


def find_text(text, exact=True):
    for n in dump_nodes():
        t = n.get('text', '')
        if (t == text if exact else text in t):
            m = re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', n.get('bounds', ''))
            if m:
                x1, y1, x2, y2 = map(int, m.groups())
                return (x1 + x2) // 2, (y1 + y2) // 2
    return None


def tap_text(text, exact=True):
    p = find_text(text, exact)
    if p:
        adb(['shell', 'input', 'tap', str(p[0]), str(p[1])])
    return p is not None


def swipe(x1, y1, x2, y2):
    adb(['shell', 'input', 'swipe', str(x1), str(y1), str(x2), str(y2), '350'])
    time.sleep(0.45)


def shot(name):
    adb(['shell', 'screencap', '-p', '/sdcard/ws_at.png'])
    with open(os.path.join(OUT, name + '.png'), 'wb') as fh:
        fh.write(adb(['exec-out', 'cat', '/sdcard/ws_at.png'], capture=True))


def open_route(route):
    adb(['shell', 'am', 'force-stop', 'com.wallpaperstudio.app'])
    adb(['shell', 'am', 'start', '-n', 'com.wallpaperstudio.app/.MainActivity',
         '--es', 'qa_route', route])
    time.sleep(2.6)


for slug, label in THEMES:
    open_route('profile')
    if not tap_text('Tema'):
        adb(['shell', 'input', 'tap', '300', '1520'])
    time.sleep(0.7)
    shot(slug + '_00_selector')

    chosen = tap_text(label)
    for _ in range(6):
        if chosen:
            break
        swipe(540, 1650, 540, 700)
        chosen = tap_text(label)
    if not chosen:
        print('FAILED to find card', label)
        continue
    time.sleep(0.5)
    if not tap_text('Uygula'):
        print('FAILED to find Uygula for', label)
        continue
    time.sleep(1.0)
    shot(slug + '_01_profile')

    for route in ROUTES:
        if route == 'profile':
            continue
        open_route(route)
        shot(slug + '_' + route.replace('-', '_'))

    open_route('profile')
    shot(slug + '_08_persisted')
    print('captured', slug)

print('DONE', OUT)
