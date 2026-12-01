"""Read-only inventory of the saved DB snapshots (no writes, no restore)."""
import sqlite3
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
files = [
    "artifacts/device-test/ws.db",
    "artifacts/device-test/ws2.db",
    "artifacts/device-test/ws3.db",
    "artifacts/device-test/wallpaper_studio.db",
]

for rel in files:
    path = ROOT / rel
    print("===", rel, path.stat().st_size, "bytes")
    try:
        con = sqlite3.connect(f"file:{path}?mode=ro", uri=True)
        tables = [r[0] for r in con.execute(
            "select name from sqlite_master where type='table'").fetchall()]
        for name in tables:
            try:
                n = con.execute(f'select count(*) from "{name}"').fetchone()[0]
            except Exception as exc:  # noqa: BLE001
                n = f"err:{exc}"
            print(f"  {name}: {n}")
        if "rotation_history" in tables:
            rows = con.execute(
                'select providerId, remoteItemId, selectedAt from rotation_history '
                'order by selectedAt').fetchall()
            if rows:
                import datetime as dt
                f = lambda ms: dt.datetime.fromtimestamp(ms / 1000).strftime("%Y-%m-%d %H:%M")
                print("  history span:", f(rows[0][2]), "->", f(rows[-1][2]), "count", len(rows))
        con.close()
    except Exception as exc:  # noqa: BLE001
        print("  OPEN FAILED:", exc)