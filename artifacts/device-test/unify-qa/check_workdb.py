import os, subprocess, sqlite3, shutil, sys

SER = 'RF8T31E6J1J'
REMOTE_DIR = '/data/user/0/com.wallpaperstudio.app/no_backup'
NAME = sys.argv[1] if len(sys.argv) > 1 else 'after_enable'
OUT = os.path.join(os.path.dirname(__file__), 'workdb_' + NAME)
os.makedirs(OUT, exist_ok=True)

for f in ['androidx.work.workdb', 'androidx.work.workdb-wal', 'androidx.work.workdb-shm']:
    p = subprocess.run(
        ['adb', '-s', SER, 'exec-out', 'run-as', 'com.wallpaperstudio.app', 'cat', f'{REMOTE_DIR}/{f}'],
        stdout=subprocess.PIPE, stderr=subprocess.PIPE
    )
    if p.stdout:
        with open(os.path.join(OUT, f), 'wb') as fh:
            fh.write(p.stdout)

con = sqlite3.connect(os.path.join(OUT, 'androidx.work.workdb'))
try:
    rows = con.execute(
        '''SELECT id, state, last_enqueue_time, interval_duration, flex_duration,
                  initial_delay, run_attempt_count, required_network_type
           FROM WorkSpec ORDER BY id'''
    ).fetchall()
except Exception:
    rows = con.execute('SELECT * FROM WorkSpec').fetchall()
for r in rows:
    print(r)

print('-- tags --')
try:
    for r in con.execute('SELECT workSpecId, tag FROM WorkTag ORDER BY workSpecId, tag'):
        print(r)
except Exception as e:
    print('no tags', e)
con.close()
