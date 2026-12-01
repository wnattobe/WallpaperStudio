import tarfile
import sqlite3
import tempfile
import os
from pathlib import Path

p = Path("artifacts/daily-rotation-2026-12-01/app-data-after-restore.tar")
t = tarfile.open(p)
names = [n for n in t.getnames() if n.endswith(".db") or "database" in n]
print("DB-like entries:", names)
for n in names:
    if not n.endswith(".db"):
        continue
    m = t.extractfile(n)
    if not m:
        continue
    data = m.read()
    print(n, len(data), "bytes")
    if len(data) == 0:
        continue
    tmp = tempfile.NamedTemporaryFile(delete=False, suffix=".db")
    tmp.write(data)
    tmp.close()
    try:
        con = sqlite3.connect(tmp.name)
        tabs = [r[0] for r in con.execute(
            "select name from sqlite_master where type='table'")]
        print("  tables:", tabs)
        if "rotation_history" in tabs:
            c = con.execute("select count(*) from rotation_history").fetchone()[0]
            print("  rotation_history count:", c)
        con.close()
    except Exception as exc:  # noqa: BLE001
        print("  open error", exc)
    finally:
        os.unlink(tmp.name)