import sqlite3, sys, datetime

path = sys.argv[1]
c = sqlite3.connect(path)
c.row_factory = sqlite3.Row
print("TABLES:", [r[0] for r in c.execute("select name from sqlite_master where type='table'")])
for table in ["WorkSpec", "WorkName", "WorkTag", "Dependency", "SystemIdInfo"]:
    try:
        rows = list(c.execute("select * from " + table))
    except Exception as e:
        print(table, "ERR", e)
        continue
    print("\n==", table, len(rows))
    for r in rows[:20]:
        d = dict(r)
        print(d)
