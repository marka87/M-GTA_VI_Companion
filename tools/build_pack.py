"""Builds the versioned game data pack from data/ and writes the public update index.

The pack holds exactly the files the app imports (same importer for bundled, downloaded and
manually imported data). Nothing personal, no map packages, no code.

  python -I tools/build_pack.py --check
      exit 1 if data/pack.json, the pack ZIP or updates/latest.json do not match data/
  python -I tools/build_pack.py [--note "Text"]...
      validate data/, bump packVersion if any file changed, write data/pack.json,
      updates/packs/gamedata-<v>.zip (reproducible) and updates/latest.json

Release steps: docs/DATA_UPDATES.md.
"""
import datetime, glob, hashlib, io, json, os, sys, zipfile

TOOLS = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.dirname(TOOLS)
DATA = os.path.join(REPO, "data")
UPDATES = os.path.join(REPO, "updates")
PACK_SCHEMA = 1   # layout of pack.json / latest.json
DATA_SCHEMA = 1   # layout of the data files, must match Starter in the app
MIN_APP = 7       # first app versionCode with the pack importer (0.6)
STAMP = (1980, 1, 1, 0, 0, 0)

FIXED = ["open-map/manifest.json", "open-map/categories.json", "open-map/LICENSE.txt",
         "story/manifest.json", "story/chapters.json", "story/missions.json", "story/completion.json",
         "story/cheats.json", "story/mission-map.json", "story/LICENSE.txt",
         "atlas/manifest.json", "atlas/catalog.json", "atlas/LICENSE.txt",
         "databank/manifest.json", "databank/missions.json", "databank/LICENSE.txt",
         "guide/notes.json", "translations/de.json", "translations/manifest.json", "translations/LICENSE.txt"]


def files():
    points = sorted(os.path.relpath(p, DATA).replace(os.sep, "/")
                    for p in glob.glob(os.path.join(DATA, "open-map", "points-*.json")))
    return sorted(FIXED + points)


def content(path):
    """Bytes as shipped: LF line endings whatever the checkout uses."""
    with open(os.path.join(DATA, path), "rb") as f:
        return f.read().replace(b"\r\n", b"\n")


def sha(data):
    return hashlib.sha256(data).hexdigest()


def items(read):
    """{id: row} with the ids the app uses, for validation and change counts."""
    out = {}

    def add(key, row):
        assert key not in out, "Doppelte ID " + key
        out[key] = row
    for r in json.loads(read("atlas/catalog.json")):
        add(r["id"], r)
    for r in json.loads(read("databank/missions.json")):
        add(r["id"], r)
    for r in json.loads(read("story/missions.json")):
        add(r["id"], r)
    for r in json.loads(read("story/cheats.json"))["cheats"]:
        add("shipmind:cheats:" + r["id"], r)
    for r in json.loads(read("story/completion.json"))["requirements"]:
        add("shipmind:completion:" + r["id"], r)
    manifest = json.loads(read("open-map/manifest.json"))
    for i in range(len(manifest["files"])):
        for p in json.loads(read("open-map/points-%02d.json" % (i + 1))):
            assert 0 <= p["x"] <= 1024 and 0 <= p["y"] <= 1024, "Koordinate außerhalb 0–1024: " + p["id"]
            add(p["id"], p)
    return out


GROUPS = [("open-map:", "Fundorte"), ("atlas:vehicles:", "Fahrzeuge"), ("atlas:weapons:", "Waffen"),
          ("atlas:cheats:", "Cheats"), ("shipmind:cheats:", "Cheats"), ("atlas:missions:", "Missionen"),
          ("databank:missions:", "Missionen"), ("shipmind:completion:", "Spielziele"),
          ("atlas:completion:", "Spielziele"), ("shipmind:", "Missionen"), ("atlas:", "Katalog")]


def group(key):
    return next(name for prefix, name in GROUPS if key.startswith(prefix))


def compare(old, new):
    """Counts per group by stable id: no titles, so the summary never spoils story content."""
    counts = {}
    for key in set(old) | set(new):
        kind = "neu" if key not in old else "entfernt" if key not in new else \
            "geändert" if old[key] != new[key] else None
        if kind:
            g = counts.setdefault(group(key), {})
            g[kind] = g.get(kind, 0) + 1
    return counts


def sources():
    load = lambda p: json.loads(content(p))
    m, s, a, d, t = (load(p) for p in ("open-map/manifest.json", "story/manifest.json", "atlas/manifest.json",
                                         "databank/manifest.json", "translations/manifest.json"))
    return [
        dict(id="open-map", name=m["source"], revision=m["upstreamCommit"], retrieved=m["retrievedDate"],
             license=m["license"], url=m["upstreamRepo"]),
        dict(id="shipmind", name=s["source"], revision=s["upstreamCommit"], retrieved=s["retrievedDate"],
             license=s["license"], url=s["upstreamRepo"]),
        dict(id="atlas", name="GTA Atlas", revision=a["sha256"], retrieved=a["retrievedAt"],
             license=a["licence"]["name"], url="https://atlasgta.com"),
        dict(id="databank", name=d["source"], revision=d["sha256"], retrieved=d["retrievedAt"],
             license=d["licence"]["name"], url=d["api"]),
        dict(id="translations", name="Deutsche Übersetzungen (Projekt)", revision=t["sha256"],
             license="CC BY-SA 4.0", url="data/translations"),
    ]


def zip_bytes(pack, names):
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for name, data in [("pack.json", pack)] + [(n, content(n)) for n in names]:
            info = zipfile.ZipInfo(name, STAMP)
            info.compress_type = zipfile.ZIP_DEFLATED
            info.external_attr = 0o644 << 16
            z.writestr(info, data)
    return buf.getvalue()


def dump(obj):
    return (json.dumps(obj, ensure_ascii=False, indent=2) + "\n").encode("utf-8")


def read_json(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def main(argv):
    names = files()
    hashes = {n: sha(content(n)) for n in names}
    current = items(lambda p: content(p))
    translation = json.loads(content("translations/manifest.json"))
    assert json.loads(content("translations/manifest.json"))["sha256"] == hashes["translations/de.json"], \
        "translations/manifest.json veraltet: python -I tools/translations.py"
    pack_path = os.path.join(DATA, "pack.json")
    previous = read_json(pack_path) if os.path.exists(pack_path) else None

    if "--check" in argv:
        ok = previous is not None and previous["files"] == hashes
        if ok:
            z = os.path.join(UPDATES, "packs", "gamedata-%d.zip" % previous["packVersion"])
            index = read_json(os.path.join(UPDATES, "latest.json"))
            data = open(z, "rb").read() if os.path.exists(z) else b""
            ok = data == zip_bytes(dump(previous), names) and index["sha256"] == sha(data) \
                and index["packVersion"] == previous["packVersion"]
        print("aktuell" if ok else "veraltet: python -I tools/build_pack.py --note \"…\"")
        return 0 if ok else 1

    notes = [argv[i + 1] for i, a in enumerate(argv) if a == "--note"]
    changed = previous is None or previous["files"] != hashes
    if changed:
        version = previous["packVersion"] + 1 if previous else 1
        old_zip = os.path.join(UPDATES, "packs", "gamedata-%d.zip" % (version - 1))
        if os.path.exists(old_zip):
            with zipfile.ZipFile(old_zip) as z:
                old = items(lambda p: z.read(p))
                old_strings = json.loads(z.read("translations/de.json"))["strings"]
            counts = compare(old, current)
            new_strings = json.loads(content("translations/de.json"))["strings"]
            added = len(set(new_strings) - set(old_strings))
            changes = notes + ["%s: %s" % (g, ", ".join("%d %s" % (n, k) for k, n in sorted(c.items())))
                               for g, c in sorted(counts.items())]
            if added:
                changes.append("Übersetzungen: %d neu" % added)
        else:
            counts, changes = {}, notes or ["Erste Veröffentlichung des vorhandenen Datenbestands."]
        pack = dict(format="mgta-gamedata", schemaVersion=PACK_SCHEMA, dataSchema=DATA_SCHEMA,
                    packVersion=version, released=datetime.date.today().isoformat(), minAppVersion=MIN_APP,
                    sources=sources(),
                    translations=dict(language="de", texts=translation["texts"],
                                      translated=translation["translated"], stale=translation.get("stale", 0)),
                    changes=changes, counts=counts, files=hashes)
    else:
        pack = previous
    raw = dump(pack)
    with open(pack_path, "wb") as f:
        f.write(raw)
    data = zip_bytes(raw, names)
    os.makedirs(os.path.join(UPDATES, "packs"), exist_ok=True)
    name = "gamedata-%d.zip" % pack["packVersion"]
    with open(os.path.join(UPDATES, "packs", name), "wb") as f:
        f.write(data)
    index = {k: pack[k] for k in ("format", "schemaVersion", "dataSchema", "packVersion", "released",
                                  "minAppVersion", "sources", "translations", "changes", "counts")}
    index.update(format="mgta-gamedata-index", size=len(data), sha256=sha(data), url="packs/" + name)
    with open(os.path.join(UPDATES, "latest.json"), "wb") as f:
        f.write(dump(index))
    print("Paket %d %s · %d Dateien · %d Bytes · sha256 %s" % (pack["packVersion"],
          "neu" if changed else "unverändert", len(names), len(data), index["sha256"]))
    for c in pack["changes"]:
        print("  " + c)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
