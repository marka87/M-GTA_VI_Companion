"""Checks data/translations/de.json against the starter data and writes data/translations/manifest.json.

The rules in de.json say which source fields are translated; the app applies the same rules at import.
Translations are written by hand (see docs/DATA_SOURCES.md); this tool never calls a translation service.

  python tools/translations.py                 check coverage, write manifest
  python tools/translations.py --missing FILE  also write untranslated source texts to FILE
  python tools/translations.py --prune         remove stale translations (source text gone or changed)

After a source update: new or changed source texts show up as missing (translate them by hand),
translations whose source text no longer exists are reported as stale and kept until --prune.
"""
import glob, hashlib, json, os, re, sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "data")
SEP = " \u00b7 "


def load(path):
    with open(os.path.join(ROOT, path), encoding="utf-8") as f:
        return json.load(f)


def sha256(path):
    with open(os.path.join(ROOT, path), "rb") as f:
        return hashlib.sha256(f.read().replace(b"\r\n", b"\n")).hexdigest()


def rows():
    """(id, row) pairs with the same ids the app uses."""
    for r in load("atlas/catalog.json"):
        yield r["id"], r
    for r in load("databank/missions.json"):
        yield r["id"], r
    for r in load("story/missions.json"):
        yield r["id"], r
    for r in load("story/completion.json")["requirements"]:
        yield "shipmind:completion:" + r["id"], r
    for f in sorted(glob.glob(os.path.join(ROOT, "open-map", "points-*.json"))):
        with open(f, encoding="utf-8") as h:
            for p in json.load(h):
                yield p["id"], p


def texts(rule, row):
    value = row.get(rule["field"])
    mode = rule.get("mode", "text")
    if mode == "objectives":
        return [o["text"] for o in value or []]
    if not isinstance(value, str) or not value.strip():
        return []
    if mode == "lines":
        return [line.split(SEP, 1)[1] if SEP in line else line for line in value.split("\n")]
    if mode == "missing" and row.get(rule["field"] + "De"):
        return []
    return [value]


def translate(text, strings, patterns):
    """Same lookup as the app: exact text first, then the first matching pattern with {1}, {2} … filled in."""
    if text in strings:
        return strings[text]
    for p in patterns:
        m = re.fullmatch(p["source"], text)
        if m:
            out = p["de"]
            for i, g in enumerate(m.groups(), 1):
                out = out.replace("{%d}" % i, g)
            return out
    return None


def main(argv):
    data = load("translations/de.json")
    assert data["schemaVersion"] == 1 and data["language"] == "de"
    strings = data["strings"]
    patterns = data.get("patterns", [])
    assert all(isinstance(v, str) and v.strip() for v in strings.values()), "Leere Übersetzung"
    sources, coverage = {}, []
    all_rows = list(rows())
    for rule in data["rules"]:
        found = {t for i, r in all_rows if i.startswith(rule["prefix"]) for t in texts(rule, r)}
        for t in found:
            sources.setdefault(t, rule)
        done = sum(1 for t in found if translate(t, strings, patterns) is not None)
        coverage.append({"prefix": rule["prefix"], "field": rule["field"], "texts": len(found), "translated": done})
    stale = sorted(set(strings) - set(sources))
    unused = [p["source"] for p in patterns if not any(re.fullmatch(p["source"], t) for t in sources)]
    if stale and "--prune" in argv:
        data["strings"] = {k: v for k, v in strings.items() if k not in stale}
        with open(os.path.join(ROOT, "translations", "de.json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")
        print("%d veraltete Übersetzungen entfernt" % len(stale))
        stale = []
    for t in stale + unused:
        print("veraltet (kein Quelltext mehr):", t[:80])
    missing = sorted(t for t in sources if translate(t, strings, patterns) is None)
    manifest = {
        "schemaVersion": 1,
        "file": "data/translations/de.json",
        "sha256": sha256("translations/de.json"),
        "texts": len(sources),
        "translated": len(sources) - len(missing),
        "stale": len(stale) + len(unused),
        "coverage": coverage,
    }
    with open(os.path.join(ROOT, "translations", "manifest.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=2)
        f.write("\n")
    for c in coverage:
        print("%-22s %-18s %4d/%4d" % (c["prefix"], c["field"], c["translated"], c["texts"]))
    print("gesamt %d/%d" % (manifest["translated"], manifest["texts"]))
    if "--missing" in argv:
        with open(argv[argv.index("--missing") + 1], "w", encoding="utf-8") as f:
            json.dump({t: sources[t]["prefix"] + sources[t]["field"] for t in missing}, f, ensure_ascii=False, indent=1)


if __name__ == "__main__":
    main(sys.argv[1:])
