import sys

def varint(d, i):
    n = 0
    shift = 0
    while True:
        b = d[i]; i += 1
        n |= (b & 0x7F) << shift
        if not (b & 0x80):
            return n, i
        shift += 7

def fields(d):
    i = 0
    out = []
    while i < len(d):
        tag, i = varint(d, i)
        no, wt = tag >> 3, tag & 7
        if wt == 0:
            v, i = varint(d, i)
        elif wt == 2:
            ln, i = varint(d, i)
            v = d[i:i+ln]; i += ln
        elif wt == 5:
            v = d[i:i+4]; i += 4
        elif wt == 1:
            v = d[i:i+8]; i += 8
        else:
            raise ValueError(f'unsupported wire {wt}')
        out.append((no, wt, v))
    return out

def text(b):
    try:
        return b.decode('utf-8')
    except Exception:
        return repr(b)

for entry_no, wt, entry in fields(open(sys.argv[1], 'rb').read()):
    fs = fields(entry)
    key = next((text(v) for n, w, v in fs if n == 1), '?')
    val_fields = [f for f in fs if f[0] == 2]
    desc = ''
    if val_fields:
        inner = fields(val_fields[0][2])
        desc = ' | '.join(f'f{n}={text(v) if isinstance(v, bytes) else v}' for n, w, v in inner)
    print(f'{key} => {desc}')
