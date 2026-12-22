import glob
import gzip
import os
import struct
import sys

TAG_END = 0
TAG_BYTE = 1
TAG_SHORT = 2
TAG_INT = 3
TAG_LONG = 4
TAG_FLOAT = 5
TAG_DOUBLE = 6
TAG_BYTE_ARRAY = 7
TAG_STRING = 8
TAG_LIST = 9
TAG_COMPOUND = 10
TAG_INT_ARRAY = 11
TAG_LONG_ARRAY = 12


class Reader:
    def __init__(self, data):
        self.b = data
        self.p = 0

    def u8(self):
        v = self.b[self.p]
        self.p += 1
        return v

    def i16(self):
        v = struct.unpack_from(">h", self.b, self.p)[0]
        self.p += 2
        return v

    def u16(self):
        v = struct.unpack_from(">H", self.b, self.p)[0]
        self.p += 2
        return v

    def i32(self):
        v = struct.unpack_from(">i", self.b, self.p)[0]
        self.p += 4
        return v

    def i64(self):
        v = struct.unpack_from(">q", self.b, self.p)[0]
        self.p += 8
        return v

    def f32(self):
        v = struct.unpack_from(">f", self.b, self.p)[0]
        self.p += 4
        return v

    def f64(self):
        v = struct.unpack_from(">d", self.b, self.p)[0]
        self.p += 8
        return v

    def string(self):
        n = self.u16()
        s = self.b[self.p:self.p + n].decode("utf-8", "surrogateescape")
        self.p += n
        return s


def read_payload(r, t):
    if t == TAG_BYTE:
        v = struct.unpack_from(">b", r.b, r.p)[0]
        r.p += 1
        return v
    if t == TAG_SHORT:
        return r.i16()
    if t == TAG_INT:
        return r.i32()
    if t == TAG_LONG:
        return r.i64()
    if t == TAG_FLOAT:
        return r.f32()
    if t == TAG_DOUBLE:
        return r.f64()
    if t == TAG_BYTE_ARRAY:
        n = r.i32()
        v = r.b[r.p:r.p + n]
        r.p += n
        return v
    if t == TAG_STRING:
        return r.string()
    if t == TAG_LIST:
        et = r.u8()
        n = r.i32()
        return (et, [read_payload(r, et) for _ in range(n)])
    if t == TAG_COMPOUND:
        d = {}
        while True:
            tt = r.u8()
            if tt == TAG_END:
                break
            k = r.string()
            d[k] = (tt, read_payload(r, tt))
        return d
    if t == TAG_INT_ARRAY:
        n = r.i32()
        v = list(struct.unpack_from(">%di" % n, r.b, r.p))
        r.p += 4 * n
        return v
    if t == TAG_LONG_ARRAY:
        n = r.i32()
        v = list(struct.unpack_from(">%dq" % n, r.b, r.p))
        r.p += 8 * n
        return v
    raise ValueError("unknown tag type %d" % t)


def read_nbt(data):
    r = Reader(data)
    t = r.u8()
    if t != TAG_COMPOUND:
        raise ValueError("root tag is not a compound")
    name = r.string()
    return name, read_payload(r, TAG_COMPOUND)


def write_payload(out, t, val):
    if t == TAG_BYTE:
        out.append(struct.pack(">b", val))
    elif t == TAG_SHORT:
        out.append(struct.pack(">h", val))
    elif t == TAG_INT:
        out.append(struct.pack(">i", val))
    elif t == TAG_LONG:
        out.append(struct.pack(">q", val))
    elif t == TAG_FLOAT:
        out.append(struct.pack(">f", val))
    elif t == TAG_DOUBLE:
        out.append(struct.pack(">d", val))
    elif t == TAG_BYTE_ARRAY:
        out.append(struct.pack(">i", len(val)))
        out.append(bytes(val))
    elif t == TAG_STRING:
        b = val.encode("utf-8", "surrogateescape")
        out.append(struct.pack(">H", len(b)))
        out.append(b)
    elif t == TAG_LIST:
        et, items = val
        out.append(bytes([et]))
        out.append(struct.pack(">i", len(items)))
        for it in items:
            write_payload(out, et, it)
    elif t == TAG_COMPOUND:
        for k, (tt, v) in val.items():
            b = k.encode("utf-8", "surrogateescape")
            out.append(bytes([tt]))
            out.append(struct.pack(">H", len(b)))
            out.append(b)
            write_payload(out, tt, v)
        out.append(b"\x00")
    elif t == TAG_INT_ARRAY:
        out.append(struct.pack(">i", len(val)))
        if val:
            out.append(struct.pack(">%di" % len(val), *val))
    elif t == TAG_LONG_ARRAY:
        out.append(struct.pack(">i", len(val)))
        if val:
            out.append(struct.pack(">%dq" % len(val), *val))
    else:
        raise ValueError("cannot write tag type %d" % t)


def write_nbt(name, root):
    out = [b"\x0a"]
    nb = name.encode("utf-8", "surrogateescape")
    out.append(struct.pack(">H", len(nb)))
    out.append(nb)
    write_payload(out, TAG_COMPOUND, root)
    return b"".join(out)


def load(path):
    with gzip.open(path, "rb") as f:
        return read_nbt(f.read())


def has_packs(path):
    try:
        _, root = load(path)
    except Exception as e:
        print("skip %s (%s)" % (path, e), file=sys.stderr)
        return False
    entry = root.get("packs")
    if entry is None:
        return False
    t, val = entry
    if t != TAG_LIST:
        return True
    _, items = val
    return len(items) > 0


def strip(path):
    try:
        name, root = load(path)
    except Exception as e:
        print("skip %s (%s)" % (path, e), file=sys.stderr)
        return False
    entry = root.get("packs")
    if entry is None:
        return False
    t, val = entry
    if t == TAG_LIST:
        _, items = val
        if not items:
            return False
    root["packs"] = (TAG_LIST, (TAG_END, []))
    data = gzip.compress(write_nbt(name, root), mtime=0)
    with open(path, "wb") as f:
        f.write(data)
    return True


def find_all():
    found = []
    for root, dirs, files in os.walk("."):
        dirs[:] = [d for d in dirs if d not in (".git", "build", ".gradle", "versions")]
        for fn in files:
            if fn.endswith(".nbt.gz"):
                p = os.path.relpath(os.path.join(root, fn), ".")
                if has_packs(p):
                    found.append(p.replace(os.sep, "/"))
    return sorted(found)


def main(argv):
    if len(argv) < 2:
        print(__doc__)
        return 2
    cmd = argv[1]
    if cmd == "find":
        for p in find_all():
            print(p)
        return 0
    if cmd == "check":
        bad = [p for p in argv[2:] if has_packs(p)]
        for p in bad:
            print(p)
        return 1 if bad else 0
    if cmd == "strip":
        changed = 0
        for p in argv[2:]:
            if strip(p):
                changed += 1
                print("stripped %s" % p)
        return 0 if changed >= 0 else 1
    if cmd == "strip-all":
        changed = 0
        for p in find_all():
            if strip(p):
                changed += 1
                print("stripped %s" % p)
        if changed == 0:
            print("no scenes with packs")
        return 0
    print("unknown command: %s" % cmd, file=sys.stderr)
    return 2


if __name__ == "__main__":
    sys.exit(main(sys.argv))